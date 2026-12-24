/*
 * SPDX-FileCopyrightText: 2026 POKO-dev
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.infrastructure.audio

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sqrt

/**
 * Listener point-of-view coordinates inside the interactive 3D soundstage.
 * x: -1f (stage left) .. +1f (stage right)
 * z: -1f (rear/far from stage) .. +1f (front/close to performers)
 * yawDeg: -90f (turned left) .. +90f (turned right)
 */
@Immutable
data class ListenerPovConfig(
    val enabled: Boolean = false,
    val x: Float = 0f,
    val z: Float = 0f,
    val yawDeg: Float = 0f,
)

/**
 * Snapshot emitted at ~30 Hz when UI observers are attached.
 * Zone mapping for [zoneEnergies] (size 7):
 *   0 = Vocals (front center presence)
 *   1 = Bass / Sub (center low)
 *   2 = Drums / Punch (transient mid-low)
 *   3 = Left Instruments (mid-left / FL)
 *   4 = Right Instruments (mid-right / FR)
 *   5 = Air / Surround Left (SL / RL / shimmer)
 *   6 = Air / Surround Right (SR / RR / shimmer)
 */
@Immutable
data class OxytocinAudioTelemetrySnapshot(
    val beatPulse: Float = 0f,
    val estimatedBpm: Float = 116f,
    val overallEnergy: Float = 0f,
    val isMultichannel: Boolean = false,
    val channelCount: Int = 2,
    val zoneEnergies: List<Float> = DEFAULT_ZONES,
) {
    companion object {
        val DEFAULT_ZONES = listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f)
    }
}

/**
 * Zero-permission, bit-identical PCM analysis hub fed from [MusicHapticsTapProcessor].
 * Computes beat onset pulses, estimated BPM (60–180), and 7-zone soundstage energy only
 * when at least one UI surface is actively observing (zero overhead when backgrounded).
 */
object OxytocinAudioTelemetry {
    private val observerCount = AtomicInteger(0)

    private val _state = MutableStateFlow(OxytocinAudioTelemetrySnapshot())
    val state: StateFlow<OxytocinAudioTelemetrySnapshot> = _state.asStateFlow()

    private val _listenerPov = MutableStateFlow(ListenerPovConfig())
    val listenerPov: StateFlow<ListenerPovConfig> = _listenerPov.asStateFlow()

    @Volatile
    var currentPov: ListenerPovConfig = ListenerPovConfig()
        private set

    fun setListenerPov(config: ListenerPovConfig) {
        val clamped = config.copy(
            x = config.x.coerceIn(-1f, 1f),
            z = config.z.coerceIn(-1f, 1f),
            yawDeg = config.yawDeg.coerceIn(-90f, 90f),
        )
        currentPov = clamped
        _listenerPov.value = clamped
    }

    fun acquireObserver() {
        observerCount.incrementAndGet()
    }

    fun releaseObserver() {
        val next = observerCount.decrementAndGet()
        if (next <= 0) {
            observerCount.set(0)
            resetAnalysis()
            _state.value = OxytocinAudioTelemetrySnapshot()
        }
    }

    fun hasObservers(): Boolean = observerCount.get() > 0

    // Lightweight 1-pole filter states (audio thread only, guarded by lock for reset)
    private val lock = Any()
    private var lpBass = 0.0
    private var lpMidLow = 0.0
    private var lpPresence = 0.0
    private var bassAvg = 0.02
    private var lastBeatMs = 0L
    private var lastEmitMs = 0L
    private var beatPulse = 0f
    private var estimatedBpm = 116f
    private val smoothZones = FloatArray(7)

    fun resetAnalysis() {
        synchronized(lock) {
            lpBass = 0.0
            lpMidLow = 0.0
            lpPresence = 0.0
            bassAvg = 0.02
            lastBeatMs = 0L
            beatPulse = 0f
            smoothZones.fill(0f)
        }
    }

    fun analyzeInterleaved(
        samples: DoubleArray,
        sampleCount: Int,
        channelCount: Int,
        sampleRate: Int,
    ) {
        if (!hasObservers() || sampleCount <= 0 || channelCount <= 0 || sampleRate <= 0) return
        val frames = sampleCount / channelCount
        if (frames <= 0) return

        val nowMs = SystemClock.elapsedRealtime()
        val dtBass = 1.0 - exp(-2.0 * PI * 150.0 / sampleRate)
        val dtMidLow = 1.0 - exp(-2.0 * PI * 520.0 / sampleRate)
        val dtPresence = 1.0 - exp(-2.0 * PI * 2600.0 / sampleRate)

        var sumBass = 0.0
        var sumMidLow = 0.0
        var sumVocal = 0.0
        var sumLeft = 0.0
        var sumRight = 0.0
        var sumSurroundL = 0.0
        var sumSurroundR = 0.0
        var sumTotal = 0.0

        synchronized(lock) {
            val stride = if (frames > 512) 2 else 1
            var processed = 0

            var frame = 0
            while (frame < frames) {
                val base = frame * channelCount
                val fl = samples[base]
                val fr = if (channelCount >= 2) samples[base + 1] else fl
                val mid = (fl + fr) * 0.5
                val side = (fl - fr) * 0.5

                lpBass += dtBass * (mid - lpBass)
                lpMidLow += dtMidLow * (mid - lpMidLow)
                lpPresence += dtPresence * (mid - lpPresence)

                val bassBand = lpBass
                val midLowBand = lpMidLow - lpBass
                val vocalBand = lpPresence - lpMidLow
                val airBand = mid - lpPresence

                sumBass += bassBand * bassBand
                sumMidLow += midLowBand * midLowBand
                sumVocal += vocalBand * vocalBand
                sumTotal += mid * mid

                if (channelCount >= 6) {
                    // Discrete surround layout (FL, FR, FC, LFE, SL/RL, SR/RR, ...)
                    val fc = samples[base + 2]
                    val lfe = samples[base + 3]
                    val sl = samples[base + 4]
                    val sr = samples[base + 5]
                    sumVocal += fc * fc * 0.65
                    sumBass += lfe * lfe * 1.4
                    sumLeft += fl * fl
                    sumRight += fr * fr
                    sumSurroundL += sl * sl
                    sumSurroundR += sr * sr
                    if (channelCount >= 8) {
                        val rl = samples[base + 6]
                        val rr = samples[base + 7]
                        sumSurroundL += rl * rl * 0.75
                        sumSurroundR += rr * rr * 0.75
                    }
                } else {
                    val leftE = fl * fl + side * side * 0.35
                    val rightE = fr * fr + side * side * 0.35
                    sumLeft += leftE
                    sumRight += rightE
                    val sideAbs = abs(side)
                    sumSurroundL += (sideAbs * sideAbs * (if (side >= 0) 1.0 else 0.45)) + airBand * airBand * 0.4
                    sumSurroundR += (sideAbs * sideAbs * (if (side < 0) 1.0 else 0.45)) + airBand * airBand * 0.4
                }

                processed++
                frame += stride
            }

            if (processed <= 0) return

            val inv = 1.0 / processed
            val rmsTotal = sqrt(sumTotal * inv).toFloat()
            val rmsBass = sqrt(sumBass * inv)
            val rmsMidLow = sqrt(sumMidLow * inv).toFloat()
            val rmsVocal = sqrt(sumVocal * inv).toFloat()
            val rmsLeft = sqrt(sumLeft * inv).toFloat()
            val rmsRight = sqrt(sumRight * inv).toFloat()
            val rmsSurL = sqrt(sumSurroundL * inv).toFloat()
            val rmsSurR = sqrt(sumSurroundR * inv).toFloat()

            // Adaptive onset detection -> beat pulse & smoothed BPM
            bassAvg = bassAvg * 0.90 + rmsBass * 0.10
            val sinceBeat = nowMs - lastBeatMs
            if (rmsBass > 0.032 && rmsBass > bassAvg * 1.32 && sinceBeat in 260..1400) {
                val instantBpm = (60_000f / sinceBeat.toFloat()).coerceIn(60f, 180f)
                estimatedBpm = if (lastBeatMs == 0L) instantBpm else estimatedBpm * 0.78f + instantBpm * 0.22f
                lastBeatMs = nowMs
                beatPulse = 1f
            } else if (rmsBass > 0.035 && rmsBass > bassAvg * 1.38 && sinceBeat > 1400) {
                lastBeatMs = nowMs
                beatPulse = 0.85f
            } else {
                beatPulse = (beatPulse * 0.84f).coerceAtLeast(0f)
            }

            // Normalize zone levels into pleasant 0..1 visual range
            val targets = floatArrayOf(
                (rmsVocal * 4.2f).coerceIn(0f, 1f),
                (rmsBass.toFloat() * 3.1f).coerceIn(0f, 1f),
                (rmsMidLow * 4.0f).coerceIn(0f, 1f),
                (rmsLeft * 2.8f).coerceIn(0f, 1f),
                (rmsRight * 2.8f).coerceIn(0f, 1f),
                (rmsSurL * 4.6f).coerceIn(0f, 1f),
                (rmsSurR * 4.6f).coerceIn(0f, 1f),
            )
            for (i in 0..6) {
                val alpha = if (targets[i] > smoothZones[i]) 0.42f else 0.18f
                smoothZones[i] = smoothZones[i] + (targets[i] - smoothZones[i]) * alpha
            }

            // Throttle StateFlow updates to ~30 Hz for smooth, low-power Compose frames
            if (nowMs - lastEmitMs >= 32L) {
                lastEmitMs = nowMs
                _state.value = OxytocinAudioTelemetrySnapshot(
                    beatPulse = beatPulse,
                    estimatedBpm = estimatedBpm,
                    overallEnergy = (rmsTotal * 2.8f).coerceIn(0f, 1f),
                    isMultichannel = channelCount > 2,
                    channelCount = channelCount,
                    zoneEnergies = List(7) { smoothZones[it] },
                )
            }
        }
    }
}

/**
 * Acquires [OxytocinAudioTelemetry] while composed and returns a smooth 0..1 glow pulse
 * synchronized to detected beats (with soft breathing falloff when quiet or paused).
 */
@Composable
fun rememberBpmGlowPulse(isPlaying: Boolean): State<Float> {
    DisposableEffect(isPlaying) {
        if (isPlaying) {
            OxytocinAudioTelemetry.acquireObserver()
        }
        onDispose {
            if (isPlaying) {
                OxytocinAudioTelemetry.releaseObserver()
            }
        }
    }
    val telemetry by OxytocinAudioTelemetry.state.collectAsState()
    return remember(isPlaying) {
        derivedStateOf {
            if (!isPlaying) 0.18f
            else (0.22f + telemetry.beatPulse * 0.60f + telemetry.overallEnergy * 0.18f).coerceIn(0f, 1f)
        }
    }
}
