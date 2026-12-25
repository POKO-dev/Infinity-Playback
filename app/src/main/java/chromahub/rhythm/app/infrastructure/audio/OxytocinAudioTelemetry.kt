/*
 * SPDX-FileCopyrightText: 2026 POKO-dev
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.infrastructure.audio

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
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
 * Live 3D soundstage vector computed from actual PCM energy, L/R panning,
 * Mid/Side directness, and spectral height (unique to every song and moment).
 *
 * Coordinate space:
 * - x: -1f (stage left) .. +1f (stage right)
 * - y:  0f (floor) .. +1f (overhead canopy)
 * - z: -1f (rear/ambient) .. +1f (front/stage edge)
 */
@Immutable
data class StageSourceVector(
    val id: String,
    val label: String,
    val x: Float,
    val y: Float,
    val z: Float,
    val energy: Float,
    val spread: Float,
)

/**
 * Snapshot emitted at ~30 Hz when UI observers are attached.
 * Zone mapping for [zoneEnergies] (size 7, retained for compatibility):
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
    val estimatedBpm: Float = 0f,
    val bpmConfidence: Float = 0f,
    val overallEnergy: Float = 0f,
    val isMultichannel: Boolean = false,
    val channelCount: Int = 2,
    val activeTrackId: String? = null,
    val zoneEnergies: List<Float> = DEFAULT_ZONES,
    val sources: List<StageSourceVector> = emptyList(),
) {
    companion object {
        val DEFAULT_ZONES = listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f)
    }
}

/**
 * Zero-permission, bit-identical PCM analysis hub fed from [MusicHapticsTapProcessor].
 * Computes:
 * - Multi-band spectral-flux onset envelope + 6-second normalized autocorrelation BPM (68–176 BPM)
 * - Per-song live 3D source positions from L/R pan, Mid/Side directness, and spectral elevation
 * - Discrete multichannel positions (FL/FR/FC/LFE/SL/SR/RL/RR + overhead height) for Atmos/surround
 * Runs only while at least one UI observer is attached (zero CPU overhead when backgrounded).
 */
object OxytocinAudioTelemetry {
    private const val ONSET_FRAME_MS = 25L // 40 Hz onset envelope
    private const val ONSET_HZ = 40.0
    private const val ONSET_RING_SIZE = 240 // 6.0 seconds
    private const val MIN_FRAMES_FOR_BPM = 72 // 1.8 seconds
    private const val BPM_UPDATE_INTERVAL_MS = 400L

    /** Invoked on observer 0<->1 transitions or POV enabled toggles so Audio Offload yields immediately. */
    @Volatile
    var onAudioPipelineNeededChanged: (() -> Unit)? = null

    private val observerCount = AtomicInteger(0)

    private val _state = MutableStateFlow(OxytocinAudioTelemetrySnapshot())
    val state: StateFlow<OxytocinAudioTelemetrySnapshot> = _state.asStateFlow()

    private val _listenerPov = MutableStateFlow(ListenerPovConfig())
    val listenerPov: StateFlow<ListenerPovConfig> = _listenerPov.asStateFlow()

    @Volatile
    var currentPov: ListenerPovConfig = ListenerPovConfig()
        private set

    fun setListenerPov(config: ListenerPovConfig) {
        val wasEnabled = currentPov.enabled
        val clamped = config.copy(
            x = config.x.coerceIn(-1f, 1f),
            z = config.z.coerceIn(-1f, 1f),
            yawDeg = config.yawDeg.coerceIn(-90f, 90f),
        )
        currentPov = clamped
        _listenerPov.value = clamped
        if (wasEnabled != clamped.enabled) {
            onAudioPipelineNeededChanged?.invoke()
        }
    }

    fun acquireObserver() {
        val count = observerCount.incrementAndGet()
        if (count == 1) {
            onAudioPipelineNeededChanged?.invoke()
        }
    }

    fun releaseObserver() {
        val next = observerCount.decrementAndGet()
        if (next <= 0) {
            observerCount.set(0)
            resetAnalysis()
            _state.value = OxytocinAudioTelemetrySnapshot()
            onAudioPipelineNeededChanged?.invoke()
        }
    }

    fun hasObservers(): Boolean = observerCount.get() > 0

    // Audio-thread analysis state (guarded by lock for thread-safe track changes & resets)
    private val lock = Any()
    private var activeTrackId: String? = null

    // Separate L/R 1-pole crossover filters: 130 Hz (sub), 380 Hz (punch), 1800 Hz (vocals), 4500 Hz (presence/air)
    private var lpSubL = 0.0
    private var lpSubR = 0.0
    private var lpPunchL = 0.0
    private var lpPunchR = 0.0
    private var lpVocalL = 0.0
    private var lpVocalR = 0.0
    private var lpAirL = 0.0
    private var lpAirR = 0.0

    // Spectral flux onset ring buffer (~40 Hz x 6s)
    private var prevLogSub = 0.0
    private var prevLogPunch = 0.0
    private var prevLogVocal = 0.0
    private var fluxAccum = 0.0
    private var fluxAccumCount = 0
    private var fluxAvg = 0.08
    private var lastOnsetSampleMs = 0L
    private var lastBpmEvalMs = 0L
    private val onsetRing = FloatArray(ONSET_RING_SIZE)
    private var onsetWriteIdx = 0
    private var onsetFilled = 0

    private var lastBeatMs = 0L
    private var lastEmitMs = 0L
    private var beatPulse = 0f
    private var estimatedBpm = 0f
    private var bpmConfidence = 0f
    private var bpmSeeded = false
    private val ioiRing = LongArray(6)
    private var ioiIdx = 0
    private var ioiCount = 0

    private val smoothZones = FloatArray(7)

    // Smoothed 3D source coordinates so each song organically settles into its own unique stage geometry
    private val srcCountMax = 8
    private val srcX = FloatArray(srcCountMax)
    private val srcY = FloatArray(srcCountMax)
    private val srcZ = FloatArray(srcCountMax)
    private val srcE = FloatArray(srcCountMax)
    private val srcSpread = FloatArray(srcCountMax)
    private var srcInitialized = false

    fun onTrackChanged(trackId: String?, metadataBpm: Float? = null) {
        synchronized(lock) {
            if (trackId != null && trackId == activeTrackId && metadataBpm == null) return
            activeTrackId = trackId
            resetFiltersAndBuffersLocked()
            val validMeta = metadataBpm?.takeIf { it in 58f..210f }
            if (validMeta != null) {
                estimatedBpm = validMeta
                bpmConfidence = 0.72f
                bpmSeeded = true
            } else {
                estimatedBpm = 0f
                bpmConfidence = 0f
                bpmSeeded = false
            }
            _state.value = OxytocinAudioTelemetrySnapshot(
                estimatedBpm = estimatedBpm,
                bpmConfidence = bpmConfidence,
                activeTrackId = activeTrackId,
            )
        }
    }

    fun resetAnalysis() {
        synchronized(lock) {
            resetFiltersAndBuffersLocked()
            estimatedBpm = 0f
            bpmConfidence = 0f
            bpmSeeded = false
        }
    }

    private fun resetFiltersAndBuffersLocked() {
        lpSubL = 0.0; lpSubR = 0.0
        lpPunchL = 0.0; lpPunchR = 0.0
        lpVocalL = 0.0; lpVocalR = 0.0
        lpAirL = 0.0; lpAirR = 0.0
        prevLogSub = 0.0; prevLogPunch = 0.0; prevLogVocal = 0.0
        fluxAccum = 0.0; fluxAccumCount = 0; fluxAvg = 0.08
        lastOnsetSampleMs = 0L; lastBpmEvalMs = 0L
        onsetRing.fill(0f)
        onsetWriteIdx = 0; onsetFilled = 0
        lastBeatMs = 0L; beatPulse = 0f
        ioiRing.fill(0L); ioiIdx = 0; ioiCount = 0
        smoothZones.fill(0f)
        srcInitialized = false
        srcE.fill(0f)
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
        val dtSub = 1.0 - exp(-2.0 * PI * 130.0 / sampleRate)
        val dtPunch = 1.0 - exp(-2.0 * PI * 380.0 / sampleRate)
        val dtVocal = 1.0 - exp(-2.0 * PI * 1800.0 / sampleRate)
        val dtAir = 1.0 - exp(-2.0 * PI * 4500.0 / sampleRate)

        var sumSubL = 0.0; var sumSubR = 0.0
        var sumPunchL = 0.0; var sumPunchR = 0.0
        var sumVocalL = 0.0; var sumVocalR = 0.0
        var sumPresL = 0.0; var sumPresR = 0.0
        var sumAirL = 0.0; var sumAirR = 0.0
        var sumMidSub = 0.0; var sumSideSub = 0.0
        var sumMidPunch = 0.0; var sumSidePunch = 0.0
        var sumMidVocal = 0.0; var sumSideVocal = 0.0
        var sumMidAir = 0.0; var sumSideAir = 0.0
        var sumTotal = 0.0

        // Discrete surround accumulators when channelCount >= 6
        var sumFc = 0.0; var sumLfe = 0.0
        var sumFl = 0.0; var sumFr = 0.0
        var sumSl = 0.0; var sumSr = 0.0
        var sumRl = 0.0; var sumRr = 0.0

        synchronized(lock) {
            val stride = if (frames > 512) 2 else 1
            var processed = 0
            var frame = 0
            while (frame < frames) {
                val base = frame * channelCount
                val fl = samples[base]
                val fr = if (channelCount >= 2) samples[base + 1] else fl

                lpSubL += dtSub * (fl - lpSubL)
                lpSubR += dtSub * (fr - lpSubR)
                lpPunchL += dtPunch * (fl - lpPunchL)
                lpPunchR += dtPunch * (fr - lpPunchR)
                lpVocalL += dtVocal * (fl - lpVocalL)
                lpVocalR += dtVocal * (fr - lpVocalR)
                lpAirL += dtAir * (fl - lpAirL)
                lpAirR += dtAir * (fr - lpAirR)

                val subL = lpSubL; val subR = lpSubR
                val punchL = lpPunchL - lpSubL; val punchR = lpPunchR - lpSubR
                val vocalL = lpVocalL - lpPunchL; val vocalR = lpVocalR - lpPunchR
                val presL = lpAirL - lpVocalL; val presR = lpAirR - lpVocalR
                val airL = fl - lpAirL; val airR = fr - lpAirR

                sumSubL += subL * subL; sumSubR += subR * subR
                sumPunchL += punchL * punchL; sumPunchR += punchR * punchR
                sumVocalL += vocalL * vocalL; sumVocalR += vocalR * vocalR
                sumPresL += presL * presL; sumPresR += presR * presR
                sumAirL += airL * airL; sumAirR += airR * airR

                val mSub = (subL + subR) * 0.5; val sSub = (subL - subR) * 0.5
                val mPunch = (punchL + punchR) * 0.5; val sPunch = (punchL - punchR) * 0.5
                val mVocal = (vocalL + vocalR) * 0.5; val sVocal = (vocalL - vocalR) * 0.5
                val mAir = (airL + airR) * 0.5; val sAir = (airL - airR) * 0.5
                sumMidSub += mSub * mSub; sumSideSub += sSub * sSub
                sumMidPunch += mPunch * mPunch; sumSidePunch += sPunch * sPunch
                sumMidVocal += mVocal * mVocal; sumSideVocal += sVocal * sVocal
                sumMidAir += mAir * mAir; sumSideAir += sAir * sAir

                val mid = (fl + fr) * 0.5
                sumTotal += mid * mid

                if (channelCount >= 6) {
                    val fc = samples[base + 2]
                    val lfe = samples[base + 3]
                    val sl = samples[base + 4]
                    val sr = samples[base + 5]
                    sumFl += fl * fl; sumFr += fr * fr
                    sumFc += fc * fc; sumLfe += lfe * lfe
                    sumSl += sl * sl; sumSr += sr * sr
                    if (channelCount >= 8) {
                        val rl = samples[base + 6]
                        val rr = samples[base + 7]
                        sumRl += rl * rl; sumRr += rr * rr
                    }
                }

                processed++
                frame += stride
            }

            if (processed <= 0) return
            val inv = 1.0 / processed

            val rmsTotal = sqrt(sumTotal * inv).toFloat()
            val rmsSubL = sqrt(sumSubL * inv); val rmsSubR = sqrt(sumSubR * inv)
            val rmsPunchL = sqrt(sumPunchL * inv); val rmsPunchR = sqrt(sumPunchR * inv)
            val rmsVocalL = sqrt(sumVocalL * inv); val rmsVocalR = sqrt(sumVocalR * inv)
            val rmsPresL = sqrt(sumPresL * inv); val rmsPresR = sqrt(sumPresR * inv)
            val rmsAirL = sqrt(sumAirL * inv); val rmsAirR = sqrt(sumAirR * inv)

            val rmsSub = (rmsSubL + rmsSubR) * 0.5
            val rmsPunch = (rmsPunchL + rmsPunchR) * 0.5
            val rmsVocal = (rmsVocalL + rmsVocalR) * 0.5
            val rmsAir = (rmsAirL + rmsAirR) * 0.5

            // Log-compressed positive spectral flux for accurate onset detection across genres
            val logSub = ln(1.0 + 40.0 * rmsSub)
            val logPunch = ln(1.0 + 48.0 * rmsPunch)
            val logVocal = ln(1.0 + 52.0 * rmsVocal)
            val flux = max(0.0, logSub - prevLogSub) * 0.50 +
                max(0.0, logPunch - prevLogPunch) * 0.34 +
                max(0.0, logVocal - prevLogVocal) * 0.16
            prevLogSub = logSub
            prevLogPunch = logPunch
            prevLogVocal = logVocal

            // Push into 40 Hz onset ring buffer
            fluxAccum += flux
            fluxAccumCount++
            if (lastOnsetSampleMs == 0L || nowMs - lastOnsetSampleMs >= ONSET_FRAME_MS) {
                val frameFlux = (fluxAccum / max(1, fluxAccumCount)).toFloat()
                onsetRing[onsetWriteIdx] = frameFlux
                onsetWriteIdx = (onsetWriteIdx + 1) % ONSET_RING_SIZE
                if (onsetFilled < ONSET_RING_SIZE) onsetFilled++
                fluxAccum = 0.0
                fluxAccumCount = 0
                lastOnsetSampleMs = nowMs

                // Adaptive visual beat trigger + fast IOI warm-up BPM estimate
                fluxAvg = fluxAvg * 0.88 + frameFlux * 0.12
                val sinceBeat = nowMs - lastBeatMs
                if (frameFlux > 0.014f && frameFlux > fluxAvg * 1.28f && sinceBeat >= 250L) {
                    if (lastBeatMs > 0L && sinceBeat in 280L..1200L) {
                        ioiRing[ioiIdx] = sinceBeat
                        ioiIdx = (ioiIdx + 1) % ioiRing.size
                        if (ioiCount < ioiRing.size) ioiCount++
                        if (ioiCount >= 3 && !bpmSeeded && bpmConfidence < 0.20f) {
                            var sumIoi = 0L
                            for (i in 0 until ioiCount) sumIoi += ioiRing[i]
                            val avgIoi = sumIoi.toFloat() / ioiCount
                            val warmBpm = (60_000f / avgIoi).coerceIn(68f, 176f)
                            estimatedBpm = if (estimatedBpm <= 0f) warmBpm else estimatedBpm * 0.55f + warmBpm * 0.45f
                            bpmConfidence = max(bpmConfidence, 0.22f)
                        }
                    }
                    lastBeatMs = nowMs
                    beatPulse = (0.72f + (frameFlux / (fluxAvg.toFloat() + 0.008f) - 1.1f) * 0.25f).coerceIn(0.60f, 1f)
                } else {
                    beatPulse = (beatPulse * 0.84f).coerceAtLeast(0f)
                }
            } else {
                beatPulse = (beatPulse * 0.93f).coerceAtLeast(0f)
            }

            // Re-evaluate normalized autocorrelation BPM every ~450 ms once buffer warms up
            if (onsetFilled >= MIN_FRAMES_FOR_BPM && nowMs - lastBpmEvalMs >= BPM_UPDATE_INTERVAL_MS) {
                lastBpmEvalMs = nowMs
                evaluateAutocorrelationBpmLocked()
            }

            // Compute live Mid/Side directness and L/R pan for dynamic 3D source mapping
            val panSub = panOf(rmsSubL, rmsSubR)
            val panPunch = panOf(rmsPunchL, rmsPunchR)
            val panVocal = panOf(rmsVocalL, rmsVocalR)
            val panAir = panOf(rmsAirL, rmsAirR)

            val directSub = directnessOf(sumMidSub, sumSideSub)
            val directPunch = directnessOf(sumMidPunch, sumSidePunch)
            val directVocal = directnessOf(sumMidVocal, sumSideVocal)
            val directAir = directnessOf(sumMidAir, sumSideAir)

            val energySub = (rmsSub.toFloat() * 3.2f).coerceIn(0f, 1f)
            val energyPunch = (rmsPunch.toFloat() * 4.2f).coerceIn(0f, 1f)
            val energyVocal = (rmsVocal.toFloat() * 4.6f).coerceIn(0f, 1f)
            val energyInstrL = (((rmsVocalL + rmsPresL) * 0.5).toFloat() * 3.8f).coerceIn(0f, 1f)
            val energyInstrR = (((rmsVocalR + rmsPresR) * 0.5).toFloat() * 3.8f).coerceIn(0f, 1f)
            val energyAir = (rmsAir.toFloat() * 5.6f).coerceIn(0f, 1f)

            val sourcesList: List<StageSourceVector>
            val isMultich = channelCount >= 6
            if (isMultich) {
                val eFl = (sqrt(sumFl * inv).toFloat() * 3.2f).coerceIn(0f, 1f)
                val eFr = (sqrt(sumFr * inv).toFloat() * 3.2f).coerceIn(0f, 1f)
                val eFc = (sqrt(sumFc * inv).toFloat() * 3.8f).coerceIn(0f, 1f)
                val eLfe = (sqrt(sumLfe * inv).toFloat() * 3.6f).coerceIn(0f, 1f)
                val eSl = (sqrt(sumSl * inv).toFloat() * 4.2f).coerceIn(0f, 1f)
                val eSr = (sqrt(sumSr * inv).toFloat() * 4.2f).coerceIn(0f, 1f)
                val eHeight = (energyAir * 0.7f + (eSl + eSr) * 0.15f).coerceIn(0f, 1f)

                val targets = arrayOf(
                    floatArrayOf(-0.68f + (eFr - eFl) * 0.08f, 0.24f + eFl * 0.18f, 0.62f, eFl, 0.35f), // FL
                    floatArrayOf(0.68f + (eFr - eFl) * 0.08f, 0.24f + eFr * 0.18f, 0.62f, eFr, 0.35f),  // FR
                    floatArrayOf(0f, 0.34f + eFc * 0.20f, 0.80f, eFc, 0.26f),                             // FC
                    floatArrayOf(panSub * 0.25f, 0.08f + eLfe * 0.12f, 0.45f, eLfe, 0.60f),               // LFE
                    floatArrayOf(-0.84f, 0.28f + eSl * 0.24f, -0.14f, eSl, 0.48f),                        // SL
                    floatArrayOf(0.84f, 0.28f + eSr * 0.24f, -0.14f, eSr, 0.48f),                         // SR
                    floatArrayOf(-0.42f + panAir * 0.15f, 0.78f + eHeight * 0.16f, 0.10f, eHeight, 0.58f),// HL
                    floatArrayOf(0.42f + panAir * 0.15f, 0.78f + eHeight * 0.16f, 0.10f, eHeight, 0.58f), // HR
                )
                smoothSourcesLocked(targets)
                sourcesList = listOf(
                    StageSourceVector("fl", "FL", srcX[0], srcY[0], srcZ[0], srcE[0], srcSpread[0]),
                    StageSourceVector("fr", "FR", srcX[1], srcY[1], srcZ[1], srcE[1], srcSpread[1]),
                    StageSourceVector("fc", "Center", srcX[2], srcY[2], srcZ[2], srcE[2], srcSpread[2]),
                    StageSourceVector("lfe", "LFE", srcX[3], srcY[3], srcZ[3], srcE[3], srcSpread[3]),
                    StageSourceVector("sl", "SL", srcX[4], srcY[4], srcZ[4], srcE[4], srcSpread[4]),
                    StageSourceVector("sr", "SR", srcX[5], srcY[5], srcZ[5], srcE[5], srcSpread[5]),
                    StageSourceVector("hl", "Height L", srcX[6], srcY[6], srcZ[6], srcE[6], srcSpread[6]),
                    StageSourceVector("hr", "Height R", srcX[7], srcY[7], srcZ[7], srcE[7], srcSpread[7]),
                )

                val zoneTargets = floatArrayOf(eFc, eLfe, energyPunch, eFl, eFr, eSl, eSr)
                updateZonesLocked(zoneTargets)
            } else {
                // Live stereo per-song stage geometry driven by real pan, M/S width, and spectral height
                val spreadVocal = (1f - directVocal).coerceIn(0.1f, 1f)
                val spreadPunch = (1f - directPunch).coerceIn(0.1f, 1f)
                val spreadAir = (1f - directAir).coerceIn(0.15f, 1f)
                val airRatioL = (rmsAirL / (rmsVocalL + rmsAirL + 0.001)).toFloat().coerceIn(0f, 1f)
                val airRatioR = (rmsAirR / (rmsVocalR + rmsAirR + 0.001)).toFloat().coerceIn(0f, 1f)

                val targets = arrayOf(
                    floatArrayOf(panSub * 0.45f, 0.08f + energySub * 0.14f, 0.30f + directSub * 0.42f, energySub, 0.62f),
                    floatArrayOf(panPunch * 0.62f, 0.20f + energyPunch * 0.22f, 0.36f + directPunch * 0.38f, energyPunch, spreadPunch * 0.55f + 0.2f),
                    floatArrayOf(panVocal * 0.52f, 0.38f + energyVocal * 0.24f, 0.48f + directVocal * 0.38f, energyVocal, spreadVocal * 0.45f + 0.18f),
                    floatArrayOf((-0.42f - spreadVocal * 0.42f).coerceIn(-0.92f, -0.22f), 0.24f + airRatioL * 0.38f, 0.06f + directVocal * 0.46f, energyInstrL, 0.42f),
                    floatArrayOf((0.42f + spreadVocal * 0.42f).coerceIn(0.22f, 0.92f), 0.24f + airRatioR * 0.38f, 0.06f + directVocal * 0.46f, energyInstrR, 0.42f),
                    floatArrayOf(panAir * 0.68f, 0.64f + energyAir * 0.26f, -0.44f + directAir * 0.52f, energyAir, spreadAir * 0.65f + 0.25f),
                )
                smoothSourcesLocked(targets)
                sourcesList = listOf(
                    StageSourceVector("sub", "Sub", srcX[0], srcY[0], srcZ[0], srcE[0], srcSpread[0]),
                    StageSourceVector("drums", "Drums", srcX[1], srcY[1], srcZ[1], srcE[1], srcSpread[1]),
                    StageSourceVector("vocals", "Vocals", srcX[2], srcY[2], srcZ[2], srcE[2], srcSpread[2]),
                    StageSourceVector("instr_l", "Inst L", srcX[3], srcY[3], srcZ[3], srcE[3], srcSpread[3]),
                    StageSourceVector("instr_r", "Inst R", srcX[4], srcY[4], srcZ[4], srcE[4], srcSpread[4]),
                    StageSourceVector("air", "Air", srcX[5], srcY[5], srcZ[5], srcE[5], srcSpread[5]),
                )

                val zoneTargets = floatArrayOf(
                    energyVocal,
                    energySub,
                    energyPunch,
                    energyInstrL,
                    energyInstrR,
                    (energyAir * (if (panAir <= 0f) 1f else 0.72f)).coerceIn(0f, 1f),
                    (energyAir * (if (panAir >= 0f) 1f else 0.72f)).coerceIn(0f, 1f),
                )
                updateZonesLocked(zoneTargets)
            }

            if (nowMs - lastEmitMs >= 32L) {
                lastEmitMs = nowMs
                _state.value = OxytocinAudioTelemetrySnapshot(
                    beatPulse = beatPulse,
                    estimatedBpm = estimatedBpm,
                    bpmConfidence = bpmConfidence,
                    overallEnergy = (rmsTotal * 2.8f).coerceIn(0f, 1f),
                    isMultichannel = isMultich,
                    channelCount = channelCount,
                    activeTrackId = activeTrackId,
                    zoneEnergies = List(7) { smoothZones[it] },
                    sources = sourcesList,
                )
            }
        }
    }

    private fun panOf(leftRms: Double, rightRms: Double): Float {
        val denom = leftRms + rightRms
        if (denom <= 1e-6) return 0f
        return ((rightRms - leftRms) / denom).toFloat().coerceIn(-1f, 1f)
    }

    private fun directnessOf(midSq: Double, sideSq: Double): Float {
        val total = midSq + sideSq
        if (total <= 1e-9) return 0.5f
        return (midSq / total).toFloat().coerceIn(0f, 1f)
    }

    private fun smoothSourcesLocked(targets: Array<FloatArray>) {
        if (!srcInitialized) {
            for (i in targets.indices) {
                val t = targets[i]
                srcX[i] = t[0]
                srcY[i] = t[1]
                srcZ[i] = t[2]
                srcE[i] = t[3]
                srcSpread[i] = t[4]
            }
            srcInitialized = true
            return
        }
        for (i in targets.indices) {
            val t = targets[i]
            // Position drifts gently so each song breathes without jittering
            val posAlpha = 0.08f
            srcX[i] += (t[0] - srcX[i]) * posAlpha
            srcY[i] += (t[1] - srcY[i]) * posAlpha
            srcZ[i] += (t[2] - srcZ[i]) * posAlpha
            srcSpread[i] += (t[4] - srcSpread[i]) * 0.10f
            // Energy reacts rapidly on attack and decays smoothly
            val eAlpha = if (t[3] > srcE[i]) 0.44f else 0.18f
            srcE[i] += (t[3] - srcE[i]) * eAlpha
        }
    }

    private fun updateZonesLocked(targets: FloatArray) {
        for (i in 0..6) {
            val alpha = if (targets[i] > smoothZones[i]) 0.42f else 0.18f
            smoothZones[i] += (targets[i] - smoothZones[i]) * alpha
        }
    }

    /**
     * Normalized autocorrelation comb filter over the 6s onset flux ring buffer.
     * Evaluates lags covering 68..176 BPM with harmonic/sub-harmonic reinforcement
     * and a gentle perceptual Gaussian octave prior around 118 BPM.
     */
    private fun evaluateAutocorrelationBpmLocked() {
        val n = onsetFilled
        if (n < MIN_FRAMES_FOR_BPM) return

        // Linearize newest `n` onset values & subtract mean
        val seq = FloatArray(n)
        val start = (onsetWriteIdx - n + ONSET_RING_SIZE) % ONSET_RING_SIZE
        var mean = 0.0
        for (i in 0 until n) {
            val v = onsetRing[(start + i) % ONSET_RING_SIZE]
            seq[i] = v
            mean += v
        }
        mean /= n
        var variance = 0.0
        for (i in 0 until n) {
            val d = seq[i] - mean
            seq[i] = d.toFloat()
            variance += d * d
        }
        if (variance < 1e-6) return

        val minLag = (ONSET_HZ * 60.0 / 176.0).roundToInt().coerceAtLeast(10) // ~14 frames
        val maxLag = (ONSET_HZ * 60.0 / 68.0).roundToInt().coerceAtMost(n / 2 - 1) // ~35 frames
        if (maxLag <= minLag) return

        fun normCorr(lag: Int): Double {
            if (lag <= 0 || lag >= n - 8) return 0.0
            var num = 0.0
            var eA = 0.0
            var eB = 0.0
            val count = n - lag
            for (i in 0 until count) {
                val a = seq[i].toDouble()
                val b = seq[i + lag].toDouble()
                num += a * b
                eA += a * a
                eB += b * b
            }
            val denom = sqrt(eA * eB)
            return if (denom > 1e-8) max(0.0, num / denom) else 0.0
        }

        val rawScores = DoubleArray(maxLag - minLag + 1)
        var bestIdx = -1
        var bestScore = -1.0
        var sumScore = 0.0
        for (lag in minLag..maxLag) {
            val bpm = (ONSET_HZ * 60.0) / lag
            val r1 = normCorr(lag)
            val r2 = normCorr(lag * 2)
            val rHalf = normCorr((lag / 2).coerceAtLeast(1))
            val combined = r1 * 0.62 + r2 * 0.24 + rHalf * 0.14
            // Perceptual tempo prior centered at 118 BPM in log2 octave space
            val octDist = ln(bpm / 118.0) / ln(2.0)
            val prior = exp(-(octDist * octDist) / (2.0 * 0.62 * 0.62))
            val score = combined * (0.68 + 0.32 * prior)
            val idx = lag - minLag
            rawScores[idx] = score
            sumScore += score
            if (score > bestScore) {
                bestScore = score
                bestIdx = idx
            }
        }
        if (bestIdx < 0 || bestScore <= 0.08) return

        val avgScore = sumScore / rawScores.size
        val conf = ((bestScore - avgScore) / (bestScore + 1e-4)).toFloat().coerceIn(0f, 1f)
        if (conf < 0.12f) return

        // Parabolic peak interpolation around best lag for sub-frame BPM accuracy
        val bestLag = minLag + bestIdx
        val leftS = if (bestIdx > 0) rawScores[bestIdx - 1] else bestScore
        val rightS = if (bestIdx < rawScores.lastIndex) rawScores[bestIdx + 1] else bestScore
        val denom = leftS - 2.0 * bestScore + rightS
        val shift = if (abs(denom) > 1e-6) (0.5 * (leftS - rightS) / denom).coerceIn(-0.48, 0.48) else 0.0
        val refinedLag = (bestLag + shift).coerceAtLeast(minLag.toDouble())
        val detectedBpm = ((ONSET_HZ * 60.0) / refinedLag).toFloat().coerceIn(68f, 176f)

        if (estimatedBpm <= 0f || (!bpmSeeded && bpmConfidence < 0.28f)) {
            estimatedBpm = detectedBpm
            bpmConfidence = conf
        } else {
            val blend = if (conf > 0.50f) 0.28f else 0.16f
            // Guard against spurious half/double jumps when current lock is confident
            val ratio = detectedBpm / estimatedBpm
            val candidate = when {
                ratio in 1.88f..2.12f && estimatedBpm in 68f..104f -> estimatedBpm
                ratio in 0.47f..0.53f && estimatedBpm in 118f..176f -> estimatedBpm
                else -> detectedBpm
            }
            estimatedBpm = estimatedBpm * (1f - blend) + candidate * blend
            bpmConfidence = bpmConfidence * 0.72f + conf * 0.28f
        }
    }
}

/**
 * Acquires [OxytocinAudioTelemetry] while composed and returns a vivid 0..1 beat-reactive pulse:
 * - Sharp attack + smooth exponential decay from real PCM beat hits (`0.06` valley -> `1.0` peak).
 * - Synchronized BPM-phase clock fallback whenever Android Audio Offload bypasses the PCM tap
 *   so the glow always breathes unmistakably on the beat while music is playing.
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
    val pulseState = remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isPlaying) {
        if (!isPlaying) {
            // Smooth decay to rest when paused
            val start = pulseState.floatValue
            if (start <= 0.01f) {
                pulseState.floatValue = 0f
                return@LaunchedEffect
            }
            val startNs = withFrameNanos { it }
            while (true) {
                val elapsed = (withFrameNanos { it } - startNs) / 1_000_000f
                val t = (elapsed / 260f).coerceIn(0f, 1f)
                pulseState.floatValue = start * (1f - t) * (1f - t)
                if (t >= 1f) break
            }
            return@LaunchedEffect
        }

        var lastPcmActiveNs = withFrameNanos { it }
        var phase = 0.0
        var lastFrameNs = lastPcmActiveNs
        var smoothed = pulseState.floatValue

        while (true) {
            val nowNs = withFrameNanos { it }
            val dtSec = ((nowNs - lastFrameNs) / 1_000_000_000.0).coerceIn(0.0, 0.08)
            lastFrameNs = nowNs

            val snap = OxytocinAudioTelemetry.state.value
            val pcmLive = snap.overallEnergy > 0.025f || snap.beatPulse > 0.05f
            if (pcmLive) {
                lastPcmActiveNs = nowNs
            }
            val useClockFallback = (nowNs - lastPcmActiveNs) > 350_000_000L

            val target = if (!useClockFallback) {
                val transient = snap.beatPulse.coerceIn(0f, 1f).toDouble().pow(0.68).toFloat()
                val energyLift = (snap.overallEnergy * 0.20f).coerceIn(0f, 0.16f)
                (0.06f + transient * 0.86f + energyLift).coerceIn(0.06f, 1f)
            } else {
                val bpm = snap.estimatedBpm.takeIf { it in 68f..176f } ?: 118f
                phase = (phase + dtSec * (bpm / 60.0)) % 1.0
                // Sharp beat attack in the first 7% of the beat, graceful exponential decay afterwards
                val wave = if (phase < 0.07) {
                    (phase / 0.07).toFloat()
                } else {
                    exp(-(phase - 0.07) * 5.2).toFloat()
                }
                (0.06f + wave * 0.88f).coerceIn(0.06f, 1f)
            }

            // Crisp fast rise on kick/attack, silky organic release on fall
            val lerpRate = if (target > smoothed) 0.55f else 0.18f
            smoothed += (target - smoothed) * lerpRate
            pulseState.floatValue = smoothed.coerceIn(0f, 1f)
        }
    }

    return pulseState
}
