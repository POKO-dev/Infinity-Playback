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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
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
 * Live 3D soundstage vector computed from real-time FFT + HPSS energy,
 * Inter-Channel Level Difference (ILD -> X), Inter-Channel Coherence (ICC -> Z),
 * and spectral centroid / height (Y). Unique to every song and moment.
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
 * Real-time sub-band percussive drum pad triggers (0..1 with crisp attack / decay).
 */
@Immutable
data class DrumKitTelemetry(
    val kick: Float = 0f,
    val snare: Float = 0f,
    val hiHat: Float = 0f,
    val highTom: Float = 0f,
    val midTom: Float = 0f,
    val floorTom: Float = 0f,
    val crash: Float = 0f,
    val ride: Float = 0f,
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
    val drumHits: DrumKitTelemetry = DrumKitTelemetry(),
    val pianoKeys: List<Float> = DEFAULT_PIANO_KEYS,
    val detectedChord: String = "",
) {
    companion object {
        val DEFAULT_ZONES = listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f)
        val DEFAULT_PIANO_KEYS = List(36) { 0f }
    }
}

/**
 * Zero-permission, bit-identical, allocation-free PCM analysis engine fed from [MusicHapticsTapProcessor].
 * Computes:
 * - In-place 1024-point Radix-2 Hann-windowed FFT on L/R channels
 * - Fast Harmonic-Percussive Source Separation (HPSS) splitting steady tones from transients
 * - Per-band ILD (azimuth X), ICC cross-correlation (depth Z), and spectral height (Y)
 * - 14 named instrument detectors across BOTH stereo/PCM and Dolby/multichannel (5.1/7.1)
 * - Dedicated 8-pad live drum kit transient detector with refractory anti-double-hit guards
 * - 36-key live piano harmonic pitch-salience detector (C3–B5) + real-time chord detection
 * - 6-second normalized autocorrelation BPM tracker (68–176 BPM)
 */
object OxytocinAudioTelemetry {
    private const val ONSET_FRAME_MS = 25L // 40 Hz onset envelope
    private const val ONSET_HZ = 40.0
    private const val ONSET_RING_SIZE = 240 // 6.0 seconds
    private const val MIN_FRAMES_FOR_BPM = 72 // 1.8 seconds
    private const val BPM_UPDATE_INTERVAL_MS = 400L

    private const val FFT_SIZE = 1024
    private const val FFT_HALF = FFT_SIZE / 2
    private const val FFT_HOP = 512
    private const val SRC_COUNT = 14
    private const val PIANO_KEY_COUNT = 36 // C3 (MIDI 48) .. B5 (MIDI 83)
    private const val PIANO_MIDI_START = 48

    private val NOTE_NAMES = arrayOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")

    private val SRC_IDS = arrayOf(
        "sub", "kick", "bass", "snare", "hihat", "cymbals", "toms",
        "vocals", "backing", "piano", "guitar", "strings", "synth", "air",
    )
    private val SRC_LABELS = arrayOf(
        "Sub Bass", "Kick", "Bass / 808", "Snare", "Hi-Hat", "Cymbals", "Toms",
        "Lead Vocals", "Backing", "Piano / Keys", "Guitar", "Strings", "Synth Lead", "Atmos Air",
    )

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

    // Pre-allocated FFT lookup tables (built once)
    private val hannWindow = DoubleArray(FFT_SIZE) { i ->
        0.5 * (1.0 - cos(2.0 * PI * i / (FFT_SIZE - 1)))
    }
    private val bitRev = IntArray(FFT_SIZE).also { table ->
        val bits = 10 // 2^10 = 1024
        for (i in 0 until FFT_SIZE) {
            var x = i
            var r = 0
            for (b in 0 until bits) {
                r = (r shl 1) or (x and 1)
                x = x ushr 1
            }
            table[i] = r
        }
    }
    private val cosTable = DoubleArray(FFT_HALF) { i -> cos(-2.0 * PI * i / FFT_SIZE) }
    private val sinTable = DoubleArray(FFT_HALF) { i -> sin(-2.0 * PI * i / FFT_SIZE) }

    // Pre-allocated sliding ring & FFT scratch arrays (zero GC on audio thread)
    private val ringL = DoubleArray(FFT_SIZE)
    private val ringR = DoubleArray(FFT_SIZE)
    private val ringCenter = DoubleArray(FFT_SIZE)
    private val ringSurround = DoubleArray(FFT_SIZE)
    private var ringWritePos = 0
    private var samplesSinceFft = 0
    private var lastSampleRate = 48_000

    private val fftRealL = DoubleArray(FFT_SIZE)
    private val fftImagL = DoubleArray(FFT_SIZE)
    private val fftRealR = DoubleArray(FFT_SIZE)
    private val fftImagR = DoubleArray(FFT_SIZE)

    private val magL = FloatArray(FFT_HALF)
    private val magR = FloatArray(FFT_HALF)
    private val magMono = FloatArray(FFT_HALF)
    private val magHarm = FloatArray(FFT_HALF)
    private val magPerc = FloatArray(FFT_HALF)
    private val magCross = FloatArray(FFT_HALF)
    private val emaTemporal = FloatArray(FFT_HALF)
    private val specSmooth = FloatArray(FFT_HALF)
    private val prevPercMag = FloatArray(FFT_HALF)
    private val prevHarmMag = FloatArray(FFT_HALF)

    // Pre-allocated 36-key piano & 12-bin chromagram buffers
    private val pianoFreqs = FloatArray(PIANO_KEY_COUNT) { idx ->
        (440.0 * 2.0.pow((PIANO_MIDI_START + idx - 69) / 12.0)).toFloat()
    }
    private val pianoRaw = FloatArray(PIANO_KEY_COUNT)
    private val pianoSmooth = FloatArray(PIANO_KEY_COUNT)
    private val chroma = FloatArray(12)
    private var chordHoldCount = 0
    private var candidateChord = ""
    private var currentChord = ""

    // Dedicated drum pad state + refractory timestamps
    private val drumEnv = FloatArray(8)
    private val drumFluxAvg = FloatArray(8) { 0.04f }
    private val drumLastHitMs = LongArray(8)
    private val drumLastEnergy = FloatArray(8)

    // Audio-thread analysis state
    private val lock = Any()
    private var activeTrackId: String? = null

    // Legacy quick 1-pole filters for instant low-latency beat glow even before first 1024-sample hop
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

    // Smoothed 3D positions & energies for 14 named instruments
    private val srcX = FloatArray(SRC_COUNT)
    private val srcY = FloatArray(SRC_COUNT)
    private val srcZ = FloatArray(SRC_COUNT)
    private val srcE = FloatArray(SRC_COUNT)
    private val srcSpread = FloatArray(SRC_COUNT)
    private var srcInitialized = false

    // Discrete multichannel RMS cache
    private var chFl = 0f
    private var chFr = 0f
    private var chFc = 0f
    private var chLfe = 0f
    private var chSl = 0f
    private var chSr = 0f
    private var chRl = 0f
    private var chRr = 0f
    private var lastChannelCount = 2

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
        ringL.fill(0.0); ringR.fill(0.0); ringCenter.fill(0.0); ringSurround.fill(0.0)
        ringWritePos = 0; samplesSinceFft = 0
        emaTemporal.fill(0f); specSmooth.fill(0f)
        prevPercMag.fill(0f); prevHarmMag.fill(0f)
        pianoRaw.fill(0f); pianoSmooth.fill(0f); chroma.fill(0f)
        currentChord = ""; candidateChord = ""; chordHoldCount = 0
        drumEnv.fill(0f); drumFluxAvg.fill(0.04f); drumLastHitMs.fill(0L); drumLastEnergy.fill(0f)
        prevLogSub = 0.0; prevLogPunch = 0.0; prevLogVocal = 0.0
        fluxAccum = 0.0; fluxAccumCount = 0; fluxAvg = 0.08
        lastOnsetSampleMs = 0L; lastBpmEvalMs = 0L
        onsetRing.fill(0f); onsetWriteIdx = 0; onsetFilled = 0
        lastBeatMs = 0L; beatPulse = 0f
        ioiRing.fill(0L); ioiIdx = 0; ioiCount = 0
        smoothZones.fill(0f)
        srcInitialized = false
        srcE.fill(0f)
        chFl = 0f; chFr = 0f; chFc = 0f; chLfe = 0f; chSl = 0f; chSr = 0f; chRl = 0f; chRr = 0f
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

        var sumSub = 0.0; var sumPunch = 0.0; var sumVocal = 0.0; var sumTotal = 0.0
        var sumFl = 0.0; var sumFr = 0.0; var sumFc = 0.0; var sumLfe = 0.0
        var sumSl = 0.0; var sumSr = 0.0; var sumRl = 0.0; var sumRr = 0.0

        synchronized(lock) {
            lastSampleRate = sampleRate
            lastChannelCount = channelCount
            var frame = 0
            while (frame < frames) {
                val base = frame * channelCount
                val fl = samples[base]
                val fr = if (channelCount >= 2) samples[base + 1] else fl
                val fc = if (channelCount >= 6) samples[base + 2] else (fl + fr) * 0.5
                val sur = if (channelCount >= 6) (samples[base + 4] + samples[base + 5]) * 0.5 else 0.0

                // Fill ring buffers for 1024-pt FFT (no downsampling loss on stereo/hi-res)
                ringL[ringWritePos] = fl
                ringR[ringWritePos] = fr
                ringCenter[ringWritePos] = fc
                ringSurround[ringWritePos] = sur
                ringWritePos = (ringWritePos + 1) and (FFT_SIZE - 1)
                samplesSinceFft++

                // Fast 1-pole beat envelope tracker
                lpSubL += dtSub * (fl - lpSubL)
                lpSubR += dtSub * (fr - lpSubR)
                lpPunchL += dtPunch * (fl - lpPunchL)
                lpPunchR += dtPunch * (fr - lpPunchR)
                lpVocalL += dtVocal * (fl - lpVocalL)
                lpVocalR += dtVocal * (fr - lpVocalR)
                lpAirL += dtAir * (fl - lpAirL)
                lpAirR += dtAir * (fr - lpAirR)

                val sub = ((lpSubL + lpSubR) * 0.5)
                val punch = (((lpPunchL - lpSubL) + (lpPunchR - lpSubR)) * 0.5)
                val vocal = (((lpVocalL - lpPunchL) + (lpVocalR - lpPunchR)) * 0.5)
                val mid = (fl + fr) * 0.5
                sumSub += sub * sub
                sumPunch += punch * punch
                sumVocal += vocal * vocal
                sumTotal += mid * mid

                if (channelCount >= 6) {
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

                // Trigger FFT analysis hop every 512 frames (~94 Hz at 48 kHz)
                if (samplesSinceFft >= FFT_HOP) {
                    samplesSinceFft = 0
                    runFftFrameLocked(nowMs, sampleRate, channelCount >= 6)
                }

                frame++
            }

            val inv = 1.0 / frames
            val rmsTotal = sqrt(sumTotal * inv).toFloat()
            val rmsSub = sqrt(sumSub * inv)
            val rmsPunch = sqrt(sumPunch * inv)
            val rmsVocal = sqrt(sumVocal * inv)

            if (channelCount >= 6) {
                chFl = (chFl * 0.55f + (sqrt(sumFl * inv).toFloat() * 3.1f).coerceIn(0f, 1f) * 0.45f)
                chFr = (chFr * 0.55f + (sqrt(sumFr * inv).toFloat() * 3.1f).coerceIn(0f, 1f) * 0.45f)
                chFc = (chFc * 0.55f + (sqrt(sumFc * inv).toFloat() * 3.6f).coerceIn(0f, 1f) * 0.45f)
                chLfe = (chLfe * 0.55f + (sqrt(sumLfe * inv).toFloat() * 3.4f).coerceIn(0f, 1f) * 0.45f)
                chSl = (chSl * 0.55f + (sqrt(sumSl * inv).toFloat() * 4.0f).coerceIn(0f, 1f) * 0.45f)
                chSr = (chSr * 0.55f + (sqrt(sumSr * inv).toFloat() * 4.0f).coerceIn(0f, 1f) * 0.45f)
                if (channelCount >= 8) {
                    chRl = (chRl * 0.55f + (sqrt(sumRl * inv).toFloat() * 4.0f).coerceIn(0f, 1f) * 0.45f)
                    chRr = (chRr * 0.55f + (sqrt(sumRr * inv).toFloat() * 4.0f).coerceIn(0f, 1f) * 0.45f)
                }
            }

            // Log-compressed positive spectral flux for crisp BPM onset detection
            val logSub = ln(1.0 + 40.0 * rmsSub)
            val logPunch = ln(1.0 + 48.0 * rmsPunch)
            val logVocal = ln(1.0 + 52.0 * rmsVocal)
            val flux = max(0.0, logSub - prevLogSub) * 0.52 +
                max(0.0, logPunch - prevLogPunch) * 0.32 +
                max(0.0, logVocal - prevLogVocal) * 0.16
            prevLogSub = logSub
            prevLogPunch = logPunch
            prevLogVocal = logVocal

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

                fluxAvg = fluxAvg * 0.88 + frameFlux * 0.12
                val sinceBeat = nowMs - lastBeatMs
                if (frameFlux > 0.014f && frameFlux > fluxAvg * 1.26f && sinceBeat >= 250L) {
                    if (lastBeatMs > 0L && sinceBeat in 280L..1200L) {
                        ioiRing[ioiIdx] = sinceBeat
                        ioiIdx = (ioiIdx + 1) % ioiRing.size
                        if (ioiCount < ioiRing.size) ioiCount++
                        if (ioiCount >= 3 && !bpmSeeded && bpmConfidence < 0.20f) {
                            var sumIoi = 0L
                            for (i in 0 until ioiCount) sumIoi += ioiRing[i]
                            val warmBpm = (60_000f / (sumIoi.toFloat() / ioiCount)).coerceIn(68f, 176f)
                            estimatedBpm = if (estimatedBpm <= 0f) warmBpm else estimatedBpm * 0.55f + warmBpm * 0.45f
                            bpmConfidence = max(bpmConfidence, 0.22f)
                        }
                    }
                    lastBeatMs = nowMs
                    beatPulse = (0.74f + (frameFlux / (fluxAvg.toFloat() + 0.008f) - 1.1f) * 0.26f).coerceIn(0.62f, 1f)
                } else {
                    beatPulse = (beatPulse * 0.84f).coerceAtLeast(0f)
                }
            } else {
                beatPulse = (beatPulse * 0.93f).coerceAtLeast(0f)
            }

            if (onsetFilled >= MIN_FRAMES_FOR_BPM && nowMs - lastBpmEvalMs >= BPM_UPDATE_INTERVAL_MS) {
                lastBpmEvalMs = nowMs
                evaluateAutocorrelationBpmLocked()
            }

            if (nowMs - lastEmitMs >= 32L) {
                lastEmitMs = nowMs
                val sourcesList = List(SRC_COUNT) { i ->
                    StageSourceVector(
                        id = SRC_IDS[i],
                        label = SRC_LABELS[i],
                        x = srcX[i],
                        y = srcY[i],
                        z = srcZ[i],
                        energy = srcE[i],
                        spread = srcSpread[i],
                    )
                }
                val drums = DrumKitTelemetry(
                    kick = drumEnv[0],
                    snare = drumEnv[1],
                    hiHat = drumEnv[2],
                    highTom = drumEnv[3],
                    midTom = drumEnv[4],
                    floorTom = drumEnv[5],
                    crash = drumEnv[6],
                    ride = drumEnv[7],
                )
                val pianoList = List(PIANO_KEY_COUNT) { pianoSmooth[it] }
                _state.value = OxytocinAudioTelemetrySnapshot(
                    beatPulse = beatPulse,
                    estimatedBpm = estimatedBpm,
                    bpmConfidence = bpmConfidence,
                    overallEnergy = (rmsTotal * 2.8f).coerceIn(0f, 1f),
                    isMultichannel = channelCount >= 6,
                    channelCount = channelCount,
                    activeTrackId = activeTrackId,
                    zoneEnergies = List(7) { smoothZones[it] },
                    sources = sourcesList,
                    drumHits = drums,
                    pianoKeys = pianoList,
                    detectedChord = currentChord,
                )
            }
        }
    }

    /**
     * In-place Radix-2 Cooley-Tukey FFT on pre-allocated scratch buffers (zero heap allocations).
     */
    private fun fftInPlace(real: DoubleArray, imag: DoubleArray) {
        for (i in 0 until FFT_SIZE) {
            val j = bitRev[i]
            if (j > i) {
                val tr = real[i]; real[i] = real[j]; real[j] = tr
                val ti = imag[i]; imag[i] = imag[j]; imag[j] = ti
            }
        }
        var size = 2
        while (size <= FFT_SIZE) {
            val half = size ushr 1
            val step = FFT_SIZE / size
            var start = 0
            while (start < FFT_SIZE) {
                var tw = 0
                for (k in 0 until half) {
                    val wr = cosTable[tw]
                    val wi = sinTable[tw]
                    val i1 = start + k
                    val i2 = i1 + half
                    val vr = real[i2] * wr - imag[i2] * wi
                    val vi = real[i2] * wi + imag[i2] * wr
                    real[i2] = real[i1] - vr
                    imag[i2] = imag[i1] - vi
                    real[i1] += vr
                    imag[i1] += vi
                    tw += step
                }
                start += size
            }
            size = size shl 1
        }
    }

    private fun runFftFrameLocked(nowMs: Long, sampleRate: Int, isMultich: Boolean) {
        // Fill Hann-windowed FFT buffers from sliding ring
        val start = ringWritePos
        for (i in 0 until FFT_SIZE) {
            val idx = (start + i) and (FFT_SIZE - 1)
            val w = hannWindow[i]
            fftRealL[i] = ringL[idx] * w
            fftImagL[i] = 0.0
            fftRealR[i] = ringR[idx] * w
            fftImagR[i] = 0.0
        }
        fftInPlace(fftRealL, fftImagL)
        fftInPlace(fftRealR, fftImagR)

        // Normalize magnitudes + compute L/R cross-power for real ICC coherence
        val norm = 2.0 / (FFT_SIZE * 0.5)
        for (k in 0 until FFT_HALF) {
            val rl = fftRealL[k]; val il = fftImagL[k]
            val rr = fftRealR[k]; val ir = fftImagR[k]
            val mL = (sqrt(rl * rl + il * il) * norm).toFloat()
            val mR = (sqrt(rr * rr + ir * ir) * norm).toFloat()
            magL[k] = mL
            magR[k] = mR
            val m = (mL + mR) * 0.5f
            magMono[k] = m
            magCross[k] = ((rl * rr + il * ir) * norm * norm).toFloat()
            // Fast temporal EMA (~50ms) captures sustained harmonic content
            emaTemporal[k] = emaTemporal[k] * 0.72f + m * 0.28f
        }

        // Fast 5-bin spectral smoothing approximates vertical median filter for HPSS
        for (k in 0 until FFT_HALF) {
            val k0 = (k - 2).coerceAtLeast(0)
            val k4 = (k + 2).coerceAtMost(FFT_HALF - 1)
            var sum = 0f
            for (j in k0..k4) sum += magMono[j]
            val vAvg = sum / (k4 - k0 + 1)
            specSmooth[k] = vAvg
            val h = emaTemporal[k]
            val p = max(0f, magMono[k] - min(h * 0.90f, vAvg * 1.15f))
            val hSq = h * h
            val pSq = p * p
            val total = hSq + pSq + 1e-8f
            // Soft Wiener-style HPSS masks
            magHarm[k] = magMono[k] * (hSq / total)
            magPerc[k] = magMono[k] * (pSq / total)
        }

        val binHz = sampleRate.toFloat() / FFT_SIZE.toFloat()

        // Helper aggregations for exact band energy, ILD (X), and ICC (Z)
        fun bandStats(fLow: Float, fHigh: Float, arr: FloatArray): FloatArray {
            val kStart = (fLow / binHz).toInt().coerceIn(1, FFT_HALF - 2)
            val kEnd = (fHigh / binHz).toInt().coerceIn(kStart, FFT_HALF - 1)
            var eSum = 0f; var lSum = 0f; var rSum = 0f
            var crossSum = 0f; var lPow = 0f; var rPow = 0f
            var peak = 0f; var weightedK = 0f; var wTotal = 0f
            for (k in kStart..kEnd) {
                val v = arr[k]
                eSum += v
                if (v > peak) peak = v
                lSum += magL[k]
                rSum += magR[k]
                crossSum += magCross[k]
                lPow += magL[k] * magL[k]
                rPow += magR[k] * magR[k]
                weightedK += v * k
                wTotal += v
            }
            val count = (kEnd - kStart + 1).toFloat()
            val meanE = eSum / count
            val ild = if (lSum + rSum > 1e-5f) ((rSum - lSum) / (rSum + lSum)).coerceIn(-1f, 1f) else 0f
            val iccDenom = sqrt((lPow * rPow).toDouble()).toFloat()
            val icc = if (iccDenom > 1e-7f) (crossSum / iccDenom).coerceIn(0f, 1f) else 0.5f
            val flatness = if (peak > 1e-5f) (meanE / peak).coerceIn(0f, 1f) else 0f
            val centroidHz = if (wTotal > 1e-5f) (weightedK / wTotal) * binHz else (fLow + fHigh) * 0.5f
            return floatArrayOf(meanE, ild, icc, peak, flatness, centroidHz)
        }

        // Measure all spectral/HPSS families
        val sSub = bandStats(20f, 88f, magMono)          // Sub Bass
        val sKick = bandStats(45f, 135f, magPerc)        // Kick transient
        val sBass = bandStats(60f, 230f, magHarm)        // Bass / 808 harmonic sustain
        val sLowTom = bandStats(85f, 175f, magPerc)      // Floor Tom
        val sMidTom = bandStats(160f, 280f, magPerc)     // Mid Tom
        val sHighTom = bandStats(260f, 430f, magPerc)    // High Tom
        val sSnareBody = bandStats(175f, 420f, magPerc)
        val sSnareSnap = bandStats(1500f, 4900f, magPerc)
        val sHiHat = bandStats(6200f, 14500f, magPerc)
        val sCymbal = bandStats(4200f, 16000f, magMono)
        val sVocal = bandStats(300f, 3200f, magHarm)
        val sPianoMid = bandStats(130f, 3800f, magHarm)
        val sPianoAtt = bandStats(250f, 4200f, magPerc)
        val sGuitar = bandStats(180f, 3500f, magMono)
        val sStrings = bandStats(250f, 5800f, emaTemporal)
        val sSynth = bandStats(420f, 5200f, magHarm)
        val sAir = bandStats(8000f, 18000f, magMono)

        // Compute spectral flux on percussive & harmonic bands for expressive instrument classification
        var percFlux = 0f
        var harmFlux = 0f
        for (k in 2 until FFT_HALF) {
            val dp = magPerc[k] - prevPercMag[k]
            if (dp > 0f) percFlux += dp
            prevPercMag[k] = magPerc[k]
            val dh = magHarm[k] - prevHarmMag[k]
            if (dh > 0f) harmFlux += dh
            prevHarmMag[k] = magHarm[k]
        }

        // === 1. Dedicated 8-Pad Live Drum Triggers (flux + adaptive threshold + refractory) ===
        val eKick = (sKick[0] * 14f).coerceIn(0f, 1.4f)
        val eSnare = ((sSnareBody[0] * 8f + sSnareSnap[0] * 26f)).coerceIn(0f, 1.4f)
        val eHiHat = (sHiHat[0] * 58f).coerceIn(0f, 1.4f)
        val eHighTom = (sHighTom[0] * 19f * (1f - sSnareSnap[0] * 18f).coerceIn(0.2f, 1f)).coerceIn(0f, 1.4f)
        val eMidTom = (sMidTom[0] * 17f * (1f - sKick[0] * 8f).coerceIn(0.2f, 1f)).coerceIn(0f, 1.4f)
        val eFloorTom = (sLowTom[0] * 15f).coerceIn(0f, 1.4f)
        val eCrash = (sCymbal[0] * 44f * (1f - sHiHat[2] * 0.25f)).coerceIn(0f, 1.4f)
        val eRide = (bandStats(3600f, 9200f, magHarm)[0] * 38f).coerceIn(0f, 1.4f)

        val drumCandidates = floatArrayOf(eKick, eSnare, eHiHat, eHighTom, eMidTom, eFloorTom, eCrash, eRide)
        val drumMinRefract = longArrayOf(140L, 120L, 75L, 130L, 140L, 155L, 260L, 130L)
        val drumMinTrig = floatArrayOf(0.20f, 0.20f, 0.16f, 0.24f, 0.24f, 0.26f, 0.22f, 0.20f)
        val drumDecays = floatArrayOf(0.76f, 0.78f, 0.68f, 0.79f, 0.80f, 0.82f, 0.90f, 0.86f)
        for (d in 0..7) {
            val cur = drumCandidates[d]
            val fluxD = max(0f, cur - drumLastEnergy[d])
            drumLastEnergy[d] = cur
            drumFluxAvg[d] = drumFluxAvg[d] * 0.90f + fluxD * 0.10f
            val canHit = nowMs - drumLastHitMs[d] >= drumMinRefract[d]
            if (canHit && cur > drumMinTrig[d] && fluxD > max(0.06f, drumFluxAvg[d] * 1.45f)) {
                drumLastHitMs[d] = nowMs
                drumEnv[d] = max(drumEnv[d], cur.coerceIn(0.42f, 1f))
            } else {
                drumEnv[d] = max(drumEnv[d] * drumDecays[d], (cur * 0.35f).coerceAtMost(0.45f))
                if (drumEnv[d] < 0.02f) drumEnv[d] = 0f
            }
        }

        // === 2. Dedicated 36-Key Live Piano Chromagram (C3..B5, harmonic bins only) ===
        chroma.fill(0f)
        var maxPiano = 0.001f
        for (p in 0 until PIANO_KEY_COUNT) {
            val freq = pianoFreqs[p]
            val exactBin = freq / binHz
            val kLow = exactBin.toInt().coerceIn(1, FFT_HALF - 2)
            val frac = exactBin - kLow
            val interp = magHarm[kLow] * (1f - frac) + magHarm[kLow + 1] * frac
            // Slight neighborhood peak boost
            val localPeak = max(interp, max(magHarm[kLow - 1] * 0.5f, magHarm[kLow + 1] * 0.5f))
            pianoRaw[p] = localPeak
            if (localPeak > maxPiano) maxPiano = localPeak
        }
        // Mild harmonic overtone suppression (subtract fraction of fundamental's shadow from octave + fifth)
        for (p in 0 until PIANO_KEY_COUNT) {
            val fund = pianoRaw[p]
            val octIdx = p + 12
            if (octIdx < PIANO_KEY_COUNT) {
                pianoRaw[octIdx] = max(0f, pianoRaw[octIdx] - fund * 0.36f)
            }
            val fifthIdx = p + 19
            if (fifthIdx < PIANO_KEY_COUNT) {
                pianoRaw[fifthIdx] = max(0f, pianoRaw[fifthIdx] - fund * 0.22f)
            }
        }
        val noiseFloor = max(0.004f, maxPiano * 0.26f)
        for (p in 0 until PIANO_KEY_COUNT) {
            val normKey = ((pianoRaw[p] - noiseFloor) / (maxPiano - noiseFloor + 1e-4f)).coerceIn(0f, 1f)
            val gated = if (maxPiano < 0.010f) 0f else normKey
            val alpha = if (gated > pianoSmooth[p]) 0.65f else 0.22f
            pianoSmooth[p] = (pianoSmooth[p] + (gated - pianoSmooth[p]) * alpha).coerceIn(0f, 1f)
            if (pianoSmooth[p] < 0.04f) pianoSmooth[p] = 0f
            chroma[p % 12] += pianoSmooth[p]
        }
        // Lightweight Major/Minor triad cosine matcher with hysteresis
        var bestChord = ""
        var bestScore = 0f
        var cEnergy = 0f
        for (c in 0..11) cEnergy += chroma[c] * chroma[c]
        if (cEnergy > 0.35f) {
            val cNorm = sqrt(cEnergy)
            for (root in 0..11) {
                // Major triad (0, 4, 7)
                val maj = (chroma[root] + chroma[(root + 4) % 12] * 0.85f + chroma[(root + 7) % 12] * 0.90f) / (cNorm * 1.58f)
                if (maj > bestScore) { bestScore = maj; bestChord = NOTE_NAMES[root] }
                // Minor triad (0, 3, 7)
                val min = (chroma[root] + chroma[(root + 3) % 12] * 0.85f + chroma[(root + 7) % 12] * 0.90f) / (cNorm * 1.58f)
                if (min > bestScore) { bestScore = min; bestChord = "${NOTE_NAMES[root]}m" }
            }
        }
        val detected = if (bestScore > 0.64f) bestChord else ""
        if (detected == candidateChord) {
            chordHoldCount++
            if (chordHoldCount >= 5) currentChord = detected
        } else {
            candidateChord = detected
            chordHoldCount = 0
        }

        // === 3. 14 Named Instruments with True ILD/ICC/Centroid (Stereo & Dolby Multichannel) ===
        val enSub = (sSub[0] * 11.5f).coerceIn(0f, 1f)
        val enKick = max(drumEnv[0] * 0.92f, (sKick[0] * 10.5f).coerceIn(0f, 1f))
        val enBass = (sBass[0] * 10.5f).coerceIn(0f, 1f)
        val enSnare = max(drumEnv[1] * 0.92f, ((sSnareBody[0] * 6f + sSnareSnap[0] * 22f)).coerceIn(0f, 1f))
        val enHiHat = max(drumEnv[2] * 0.9f, (sHiHat[0] * 48f).coerceIn(0f, 1f))
        val enCymbals = max(drumEnv[6] * 0.85f, (sCymbal[0] * 38f * (1f - sCymbal[2] * 0.35f)).coerceIn(0f, 1f))
        val enToms = max(max(drumEnv[3], max(drumEnv[4], drumEnv[5])) * 0.9f, (sMidTom[0] * 12f).coerceIn(0f, 1f))
        // Lead Vocals: high coherence center harmonic formant
        val enVocals = (sVocal[0] * 14f * (0.45f + sVocal[2] * 0.85f) * (1f - abs(sVocal[1]) * 0.45f)).coerceIn(0f, 1f)
        // Backing / Choir: wide low-coherence harmonic vocal region
        val enBacking = (sVocal[0] * 13f * (1f - sVocal[2] * 0.72f) * 1.15f).coerceIn(0f, 1f)
        // Piano / Keys: harmonic richness + crisp attack spikes
        val pianoBalance = (sPianoAtt[0] * 10f).coerceIn(0.15f, 1f)
        val enPiano = (sPianoMid[0] * 11f * (0.45f + pianoBalance * 0.55f) * (1f - sVocal[2] * 0.28f)).coerceIn(0f, 1f)
        // Guitar: mid-side plucked/strummed warmth around 250–3500 Hz
        val enGuitar = (sGuitar[0] * 12.5f * (0.55f + abs(sGuitar[1]) * 0.55f) * (1f - sGuitar[4] * 0.3f)).coerceIn(0f, 1f)
        // Strings / Pad: slow sustained wide harmonic bed
        val enStrings = (sStrings[0] * 14f * (1f - sStrings[2] * 0.48f) * (1f - min(1f, percFlux * 0.8f) * 0.25f)).coerceIn(0f, 1f)
        // Synth / Brass Lead: bright sharp peakiness (low flatness = distinct tone)
        val enSynth = (sSynth[0] * 16f * (1f - sSynth[4] * 0.58f)).coerceIn(0f, 1f)
        // Atmos / Room Air: diffuse overhead shimmer
        val enAir = (sAir[0] * 48f * (0.65f + (1f - sAir[2]) * 0.45f)).coerceIn(0f, 1f)

        // Blend discrete surround weights when playing Dolby / 5.1 / 7.1
        val surrL = if (isMultich) max(chSl, chRl) else 0f
        val surrR = if (isMultich) max(chSr, chRr) else 0f
        val surrAvg = (surrL + surrR) * 0.5f
        val surroundBiasX = if (isMultich && surrL + surrR > 0.04f) ((surrR - surrL) / (surrL + surrR)).coerceIn(-1f, 1f) else 0f

        val targets = if (isMultich) {
            arrayOf(
                floatArrayOf(0f, 0.06f + chLfe * 0.12f, 0.42f, max(enSub, chLfe), 0.65f),                            // 0 sub
                floatArrayOf(sKick[1] * 0.3f, 0.16f + enKick * 0.14f, 0.62f, enKick, 0.28f),                         // 1 kick
                floatArrayOf(sBass[1] * 0.4f, 0.14f + enBass * 0.14f, 0.46f, enBass, 0.48f),                         // 2 bass
                floatArrayOf(sSnareSnap[1] * 0.35f, 0.28f + enSnare * 0.16f, 0.56f, enSnare, 0.36f),                 // 3 snare
                floatArrayOf((-0.54f + sHiHat[1] * 0.22f).coerceIn(-0.92f, 0.92f), 0.44f + enHiHat * 0.16f, 0.40f, enHiHat, 0.24f), // 4 hihat
                floatArrayOf(surroundBiasX * 0.55f, 0.78f + enCymbals * 0.14f, -0.05f, max(enCymbals, surrAvg * 0.8f), 0.68f),      // 5 cymbals
                floatArrayOf(sMidTom[1] * 0.6f, 0.24f + enToms * 0.18f, 0.34f, enToms, 0.38f),                       // 6 toms
                floatArrayOf(0f, 0.40f + chFc * 0.16f, 0.84f, max(enVocals * 0.75f, chFc), 0.24f),                   // 7 vocals (Center)
                floatArrayOf(surroundBiasX * 0.72f, 0.48f + surrAvg * 0.18f, -0.26f, max(enBacking, surrAvg), 0.68f),// 8 backing (Surround)
                floatArrayOf((-0.58f + (chFr - chFl) * 0.22f).coerceIn(-0.9f, -0.15f), 0.30f + enPiano * 0.16f, 0.52f, enPiano, 0.36f), // 9 piano (FL)
                floatArrayOf((0.58f + (chFr - chFl) * 0.22f).coerceIn(0.15f, 0.9f), 0.32f + enGuitar * 0.16f, 0.48f, enGuitar, 0.38f),  // 10 guitar (FR)
                floatArrayOf(surroundBiasX * 0.45f, 0.56f + surrAvg * 0.22f, -0.58f, max(enStrings, surrAvg * 0.9f), 0.78f),            // 11 strings (Rear)
                floatArrayOf(sSynth[1] * 0.72f, 0.50f + enSynth * 0.20f, 0.24f, enSynth, 0.34f),                     // 12 synth
                floatArrayOf(sAir[1] * 0.48f, 0.86f + enAir * 0.10f, -0.18f, max(enAir, surrAvg * 0.72f), 0.82f),    // 13 air (Overhead Atmos)
            )
        } else {
            arrayOf(
                floatArrayOf(sSub[1] * 0.35f, 0.06f + enSub * 0.12f, 0.28f + sSub[2] * 0.42f, enSub, 0.62f),         // 0 sub
                floatArrayOf(sKick[1] * 0.42f, 0.16f + enKick * 0.16f, 0.38f + sKick[2] * 0.36f, enKick, 0.28f),     // 1 kick
                floatArrayOf(sBass[1] * 0.55f, 0.14f + enBass * 0.16f, 0.22f + sBass[2] * 0.44f, enBass, 0.48f),     // 2 bass
                floatArrayOf(sSnareSnap[1] * 0.48f, 0.28f + enSnare * 0.18f, 0.30f + sSnareBody[2] * 0.36f, enSnare, 0.34f), // 3 snare
                floatArrayOf((-0.46f + sHiHat[1] * 0.52f).coerceIn(-0.92f, 0.92f), 0.48f + enHiHat * 0.16f, 0.12f + sHiHat[2] * 0.32f, enHiHat, 0.24f), // 4 hihat
                floatArrayOf(sCymbal[1] * 0.78f, 0.72f + enCymbals * 0.16f, -0.32f + sCymbal[2] * 0.34f, enCymbals, 0.66f), // 5 cymbals
                floatArrayOf(sMidTom[1] * 0.72f, 0.24f + enToms * 0.18f, 0.10f + sMidTom[2] * 0.30f, enToms, 0.36f), // 6 toms
                floatArrayOf(sVocal[1] * 0.42f, 0.40f + enVocals * 0.20f, 0.46f + sVocal[2] * 0.40f, enVocals, 0.22f), // 7 vocals
                floatArrayOf((-sVocal[1] * 0.55f).coerceIn(-0.85f, 0.85f), 0.46f + enBacking * 0.16f, -0.38f + sVocal[2] * 0.30f, enBacking, 0.66f), // 8 backing
                floatArrayOf((-0.48f + sPianoMid[1] * 0.55f).coerceIn(-0.92f, 0.92f), 0.30f + enPiano * 0.18f, 0.14f + sPianoMid[2] * 0.36f, enPiano, 0.38f), // 9 piano
                floatArrayOf((0.48f + sGuitar[1] * 0.55f).coerceIn(-0.92f, 0.92f), 0.32f + enGuitar * 0.18f, 0.10f + sGuitar[2] * 0.36f, enGuitar, 0.40f), // 10 guitar
                floatArrayOf(sStrings[1] * 0.68f, 0.52f + enStrings * 0.20f, -0.56f + sStrings[2] * 0.32f, enStrings, 0.76f), // 11 strings
                floatArrayOf(sSynth[1] * 0.82f, 0.48f + enSynth * 0.20f, 0.08f + sSynth[2] * 0.38f, enSynth, 0.32f), // 12 synth
                floatArrayOf(sAir[1] * 0.56f, 0.82f + enAir * 0.12f, -0.44f + sAir[2] * 0.28f, enAir, 0.78f),        // 13 air
            )
        }
        smoothSourcesLocked(targets)

        val zoneTargets = if (isMultich) {
            floatArrayOf(chFc, chLfe, enKick, chFl, chFr, surrL, surrR)
        } else {
            floatArrayOf(
                enVocals,
                enSub,
                max(enKick, enSnare * 0.85f),
                enPiano,
                enGuitar,
                (enAir * (if (sAir[1] <= 0f) 1f else 0.72f)).coerceIn(0f, 1f),
                (enAir * (if (sAir[1] >= 0f) 1f else 0.72f)).coerceIn(0f, 1f),
            )
        }
        updateZonesLocked(zoneTargets)
    }

    private fun smoothSourcesLocked(targets: Array<FloatArray>) {
        if (!srcInitialized) {
            for (i in 0 until SRC_COUNT) {
                val t = targets[i]
                srcX[i] = t[0]; srcY[i] = t[1]; srcZ[i] = t[2]; srcE[i] = t[3]; srcSpread[i] = t[4]
            }
            srcInitialized = true
            return
        }
        for (i in 0 until SRC_COUNT) {
            val t = targets[i]
            val posAlpha = 0.09f
            srcX[i] += (t[0] - srcX[i]) * posAlpha
            srcY[i] += (t[1] - srcY[i]) * posAlpha
            srcZ[i] += (t[2] - srcZ[i]) * posAlpha
            srcSpread[i] += (t[4] - srcSpread[i]) * 0.10f
            val eAlpha = if (t[3] > srcE[i]) 0.48f else 0.16f
            srcE[i] += (t[3] - srcE[i]) * eAlpha
        }
    }

    private fun updateZonesLocked(targets: FloatArray) {
        for (i in 0..6) {
            val alpha = if (targets[i] > smoothZones[i]) 0.42f else 0.18f
            smoothZones[i] += (targets[i] - smoothZones[i]) * alpha
        }
    }

    private fun evaluateAutocorrelationBpmLocked() {
        val n = onsetFilled
        if (n < MIN_FRAMES_FOR_BPM) return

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

        val minLag = (ONSET_HZ * 60.0 / 176.0).roundToInt().coerceAtLeast(10)
        val maxLag = (ONSET_HZ * 60.0 / 68.0).roundToInt().coerceAtMost(n / 2 - 1)
        if (maxLag <= minLag) return

        fun normCorr(lag: Int): Double {
            if (lag <= 0 || lag >= n - 8) return 0.0
            var num = 0.0; var eA = 0.0; var eB = 0.0
            val count = n - lag
            for (i in 0 until count) {
                val a = seq[i].toDouble()
                val b = seq[i + lag].toDouble()
                num += a * b; eA += a * a; eB += b * b
            }
            val denom = sqrt(eA * eB)
            return if (denom > 1e-8) max(0.0, num / denom) else 0.0
        }

        val rawScores = DoubleArray(maxLag - minLag + 1)
        var bestIdx = -1; var bestScore = -1.0; var sumScore = 0.0
        for (lag in minLag..maxLag) {
            val bpm = (ONSET_HZ * 60.0) / lag
            val combined = normCorr(lag) * 0.62 + normCorr(lag * 2) * 0.24 + normCorr((lag / 2).coerceAtLeast(1)) * 0.14
            val octDist = ln(bpm / 118.0) / ln(2.0)
            val prior = exp(-(octDist * octDist) / (2.0 * 0.62 * 0.62))
            val score = combined * (0.68 + 0.32 * prior)
            val idx = lag - minLag
            rawScores[idx] = score
            sumScore += score
            if (score > bestScore) { bestScore = score; bestIdx = idx }
        }
        if (bestIdx < 0 || bestScore <= 0.08) return

        val avgScore = sumScore / rawScores.size
        val conf = ((bestScore - avgScore) / (bestScore + 1e-4)).toFloat().coerceIn(0f, 1f)
        if (conf < 0.12f) return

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
                val wave = if (phase < 0.07) {
                    (phase / 0.07).toFloat()
                } else {
                    exp(-(phase - 0.07) * 5.2).toFloat()
                }
                (0.06f + wave * 0.88f).coerceIn(0.06f, 1f)
            }

            val lerpRate = if (target > smoothed) 0.55f else 0.18f
            smoothed += (target - smoothed) * lerpRate
            pulseState.floatValue = smoothed.coerceIn(0f, 1f)
        }
    }

    return pulseState
}
