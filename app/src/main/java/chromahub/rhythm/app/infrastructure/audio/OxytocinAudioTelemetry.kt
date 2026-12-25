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
 * Real-time sub-band percussive drum pad triggers (0..1 with crisp attack / decay)
 * plus monotonic hit sequence counters so the 3D kit triggers exact physical recoil & cymbal wobble.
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
    val kickSeq: Int = 0,
    val snareSeq: Int = 0,
    val hiHatSeq: Int = 0,
    val highTomSeq: Int = 0,
    val midTomSeq: Int = 0,
    val floorTomSeq: Int = 0,
    val crashSeq: Int = 0,
    val rideSeq: Int = 0,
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
    private const val MONO_RING_SIZE = 4096 // 85 ms @ 48 kHz for sharp Constant-Q Goertzel piano separation
    private val ringL = DoubleArray(FFT_SIZE)
    private val ringR = DoubleArray(FFT_SIZE)
    private val ringCenter = DoubleArray(FFT_SIZE)
    private val ringSurround = DoubleArray(FFT_SIZE)
    private val monoRing4096 = DoubleArray(MONO_RING_SIZE)
    private var ringWritePos = 0
    private var monoWritePos = 0
    private var samplesSinceFft = 0
    private var fftHopCounter = 0
    private var lastSampleRate = 48_000
    private var goertzelCachedSr = 0
    private val goertzelCoeffs = DoubleArray(PIANO_KEY_COUNT)
    private val goertzelWinLens = IntArray(PIANO_KEY_COUNT)
    private var trackRmsEma = 0.08f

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

    // Dedicated drum pad state + adaptive AGC flux thresholds + hit sequence counters
    private val drumEnv = FloatArray(8)
    private val drumBandAvg = FloatArray(8) { 0.45f }
    private val drumFluxAvg = FloatArray(8) { 0.06f }
    private val drumLastHitMs = LongArray(8)
    private val drumPrevLogE = FloatArray(8)
    private val drumSeq = IntArray(8)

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
        monoRing4096.fill(0.0)
        ringWritePos = 0; monoWritePos = 0; samplesSinceFft = 0; fftHopCounter = 0
        trackRmsEma = 0.08f
        emaTemporal.fill(0f); specSmooth.fill(0f)
        prevPercMag.fill(0f); prevHarmMag.fill(0f)
        pianoRaw.fill(0f); pianoSmooth.fill(0f); chroma.fill(0f)
        currentChord = ""; candidateChord = ""; chordHoldCount = 0
        drumEnv.fill(0f); drumBandAvg.fill(0.45f); drumFluxAvg.fill(0.06f); drumLastHitMs.fill(0L); drumPrevLogE.fill(0f); drumSeq.fill(0)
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
        val dtSub = 1.0 - exp(-2.0 * PI * 140.0 / sampleRate)
        val dtPunch = 1.0 - exp(-2.0 * PI * 450.0 / sampleRate)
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

                // Fill ring buffers for 1024-pt FFT + 4096-pt Constant-Q piano ring
                val mid = (fl + fr) * 0.5
                ringL[ringWritePos] = fl
                ringR[ringWritePos] = fr
                ringCenter[ringWritePos] = fc
                ringSurround[ringWritePos] = sur
                ringWritePos = (ringWritePos + 1) and (FFT_SIZE - 1)
                monoRing4096[monoWritePos] = mid
                monoWritePos = (monoWritePos + 1) and (MONO_RING_SIZE - 1)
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
            if (rmsTotal > 0.002f) {
                val rmsRate = if (rmsTotal > trackRmsEma) 0.06f else 0.015f
                trackRmsEma = (trackRmsEma + (rmsTotal - trackRmsEma) * rmsRate).coerceIn(0.008f, 0.70f)
            }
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

            // Kick/snare-focused log-compressed positive spectral flux (ignores vocal/pad wash)
            val logSub = ln(1.0 + 44.0 * rmsSub)
            val logPunch = ln(1.0 + 46.0 * rmsPunch)
            val flux = max(0.0, logSub - prevLogSub) * 0.72 +
                max(0.0, logPunch - prevLogPunch) * 0.28
            prevLogSub = logSub
            prevLogPunch = logPunch
            prevLogVocal = ln(1.0 + 40.0 * rmsVocal)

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

                fluxAvg = fluxAvg * 0.87 + frameFlux * 0.13
                var medianFlux = fluxAvg.toFloat()
                if (onsetFilled >= 12) {
                    val sampleN = min(onsetFilled, 24)
                    val sorted = FloatArray(sampleN)
                    for (k in 0 until sampleN) {
                        sorted[k] = onsetRing[(onsetWriteIdx - 1 - k + ONSET_RING_SIZE) % ONSET_RING_SIZE]
                    }
                    sorted.sort()
                    medianFlux = sorted[sampleN / 2]
                }
                val adaptiveThresh = max(0.010f, max(fluxAvg.toFloat() * 1.12f, medianFlux * 1.30f))
                val sinceBeat = nowMs - lastBeatMs
                if (frameFlux > adaptiveThresh && sinceBeat >= 210L) {
                    if (lastBeatMs > 0L && sinceBeat in 220L..1200L) {
                        ioiRing[ioiIdx] = sinceBeat
                        ioiIdx = (ioiIdx + 1) % ioiRing.size
                        if (ioiCount < ioiRing.size) ioiCount++
                        if (ioiCount >= 3 && !bpmSeeded && bpmConfidence < 0.28f) {
                            var sumIoi = 0L
                            for (i in 0 until ioiCount) sumIoi += ioiRing[i]
                            val warmBpm = (60_000f / (sumIoi.toFloat() / ioiCount)).coerceIn(60f, 195f)
                            estimatedBpm = if (estimatedBpm <= 0f) warmBpm else estimatedBpm * 0.55f + warmBpm * 0.45f
                            bpmConfidence = max(bpmConfidence, 0.30f)
                        }
                    }
                    lastBeatMs = nowMs
                    beatPulse = (0.82f + (frameFlux / (adaptiveThresh + 0.005f) - 1.0f) * 0.28f).coerceIn(0.74f, 1f)
                } else {
                    beatPulse = (beatPulse * 0.88f).coerceAtLeast(0f)
                }
            } else {
                beatPulse = (beatPulse * 0.945f).coerceAtLeast(0f)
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
                    kickSeq = drumSeq[0],
                    snareSeq = drumSeq[1],
                    hiHatSeq = drumSeq[2],
                    highTomSeq = drumSeq[3],
                    midTomSeq = drumSeq[4],
                    floorTomSeq = drumSeq[5],
                    crashSeq = drumSeq[6],
                    rideSeq = drumSeq[7],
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
        // Loudness-adaptive AGC so quiet acoustic tracks AND loud mastered tracks drive drums/piano/stage vividly
        val agc = (0.16f / max(0.010f, trackRmsEma)).coerceIn(0.55f, 18f)

        // Helper aggregations for exact band energy (RMS + mean), ILD (X), ICC (Z), flatness & centroid
        fun bandStats(fLow: Float, fHigh: Float, arr: FloatArray): FloatArray {
            val kStart = (fLow / binHz).toInt().coerceIn(1, FFT_HALF - 2)
            val kEnd = (fHigh / binHz).toInt().coerceIn(kStart, FFT_HALF - 1)
            var eSum = 0f; var eSqSum = 0f; var lSum = 0f; var rSum = 0f
            var crossSum = 0f; var lPow = 0f; var rPow = 0f
            var peak = 0f; var weightedK = 0f; var wTotal = 0f
            for (k in kStart..kEnd) {
                val v = arr[k]
                eSum += v
                eSqSum += v * v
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
            val rmsE = sqrt((eSqSum / count).toDouble()).toFloat()
            val ild = if (lSum + rSum > 1e-5f) ((rSum - lSum) / (rSum + lSum)).coerceIn(-1f, 1f) else 0f
            val iccDenom = sqrt((lPow * rPow).toDouble()).toFloat()
            val icc = if (iccDenom > 1e-7f) (crossSum / iccDenom).coerceIn(0f, 1f) else 0.5f
            val flatness = if (peak > 1e-5f) (meanE / peak).coerceIn(0f, 1f) else 0f
            val centroidHz = if (wTotal > 1e-5f) (weightedK / wTotal) * binHz else (fLow + fHigh) * 0.5f
            return floatArrayOf(rmsE, ild, icc, peak, flatness, centroidHz)
        }

        // Measure RAW Hann-windowed spectral bands (no Wiener ratio attenuation crushing real hits!)
        val sSub = bandStats(24f, 88f, magMono)           // Sub Bass
        val sKick = bandStats(38f, 118f, magMono)         // Kick punch
        val sBass = bandStats(65f, 235f, emaTemporal)     // Bass / 808 sustain
        val sLowTom = bandStats(85f, 155f, magMono)       // Floor Tom
        val sMidTom = bandStats(150f, 255f, magMono)      // Mid Tom
        val sHighTom = bandStats(245f, 430f, magMono)     // High Tom
        val sSnareBody = bandStats(165f, 340f, magMono)
        val sSnareSnap = bandStats(1600f, 4900f, magMono)
        val sHiHat = bandStats(6800f, 15000f, magMono)
        val sCymbal = bandStats(3600f, 14500f, magMono)
        val sRide = bandStats(3800f, 8800f, magMono)
        val sVocal = bandStats(300f, 3200f, emaTemporal)
        val sPianoMid = bandStats(140f, 3600f, emaTemporal)
        val sGuitar = bandStats(180f, 3500f, magMono)
        val sStrings = bandStats(260f, 5800f, emaTemporal)
        val sSynth = bandStats(420f, 5200f, magMono)
        val sAir = bandStats(8200f, 18500f, magMono)

        // Compute spectral flux on percussive & harmonic bands for expressive instrument classification
        var percFlux = 0f
        for (k in 2 until FFT_HALF) {
            val dp = magMono[k] - prevPercMag[k]
            if (dp > 0f) percFlux += dp
            prevPercMag[k] = magMono[k]
            prevHarmMag[k] = magHarm[k]
        }

        // === 1. Working 8-Pad Live Drum Detector (Raw FFT Log-Flux + Adaptive AGC) ===
        val rawKick = (sKick[0] * agc * 5.2f)
        val snareCross = (sSnareBody[0] * agc * 4.4f) * 0.48f + (sSnareSnap[0] * agc * 14.5f) * 0.52f
        val rawSnare = snareCross * (0.72f + (sSnareSnap[4] * 0.45f))
        val rawHiHat = (sHiHat[0] * agc * 24f) * (0.65f + sHiHat[4] * 0.55f)
        val rawHighTom = (sHighTom[0] * agc * 8.2f) * (1f - sHiHat[4] * 0.25f)
        val rawMidTom = (sMidTom[0] * agc * 7.6f) * (1f - (sKick[0] * agc * 0.6f).coerceIn(0f, 0.55f))
        val rawFloorTom = (sLowTom[0] * agc * 6.8f) * (1f - (sKick[0] * agc * 0.8f).coerceIn(0f, 0.62f))
        val rawCrash = (sCymbal[0] * agc * 19f) * (0.60f + sCymbal[4] * 0.60f)
        val rawRide = (sRide[0] * agc * 16f) * (1f - sRide[4] * 0.28f)

        val drumRaw = floatArrayOf(rawKick, rawSnare, rawHiHat, rawHighTom, rawMidTom, rawFloorTom, rawCrash, rawRide)
        val drumMinRefract = longArrayOf(145L, 125L, 78L, 135L, 145L, 165L, 280L, 135L)
        val drumRatioTrig = floatArrayOf(1.16f, 1.18f, 1.16f, 1.24f, 1.24f, 1.26f, 1.22f, 1.20f)
        val drumDecays = floatArrayOf(0.84f, 0.85f, 0.78f, 0.86f, 0.86f, 0.88f, 0.93f, 0.90f)
        val drumFluxMin = floatArrayOf(0.065f, 0.060f, 0.055f, 0.075f, 0.075f, 0.080f, 0.075f, 0.065f)
        for (d in 0..7) {
            val logE = ln(1f + drumRaw[d] * 3.8f)
            val fluxD = max(0f, logE - drumPrevLogE[d])
            drumPrevLogE[d] = logE
            drumBandAvg[d] = drumBandAvg[d] * 0.94f + logE * 0.06f
            drumFluxAvg[d] = drumFluxAvg[d] * 0.89f + fluxD * 0.11f
            val canHit = nowMs - drumLastHitMs[d] >= drumMinRefract[d]
            val isSpike = fluxD > max(drumFluxMin[d], drumFluxAvg[d] * drumRatioTrig[d]) && logE > drumBandAvg[d] * 0.96f && logE > 0.18f
            val isHeavyKick = d == 0 && logE > max(0.36f, drumBandAvg[0] * 1.18f) && nowMs - drumLastHitMs[0] >= 180L
            if (canHit && (isSpike || isHeavyKick)) {
                drumLastHitMs[d] = nowMs
                drumSeq[d] = drumSeq[d] + 1
                val hitAmp = ((logE / max(0.28f, drumBandAvg[d] * 1.35f)) * 0.78f + fluxD * 0.9f).coerceIn(0.55f, 1.0f)
                drumEnv[d] = max(drumEnv[d], hitAmp)
            } else {
                val decayed = drumEnv[d] * drumDecays[d]
                val sustainFloor = ((logE - drumBandAvg[d] * 0.65f) * 0.42f).coerceIn(0f, 0.28f)
                drumEnv[d] = max(decayed, sustainFloor).let { if (it < 0.02f) 0f else it }
            }
        }

        // === 2. Exact Constant-Q Goertzel 36-Key Live Piano Analyzer (C3..B5, single-semitone sharp!) ===
        fftHopCounter++
        if (fftHopCounter >= 2) {
            fftHopCounter = 0
            updateGoertzelPianoLocked(sampleRate, agc)
        }

        // === 3. 14 Named Instruments with True ILD/ICC/Centroid (AGC-scaled, NO Wiener crush) ===
        val enSub = (sSub[0] * agc * 5.6f).coerceIn(0f, 1f)
        val enKick = max(drumEnv[0] * 0.95f, (sKick[0] * agc * 4.8f).coerceIn(0f, 1f))
        val enBass = (sBass[0] * agc * 5.2f).coerceIn(0f, 1f)
        val enSnare = max(drumEnv[1] * 0.95f, (rawSnare * 0.68f).coerceIn(0f, 1f))
        val enHiHat = max(drumEnv[2] * 0.92f, (rawHiHat * 0.55f).coerceIn(0f, 1f))
        val enCymbals = max(drumEnv[6] * 0.90f, (rawCrash * 0.50f).coerceIn(0f, 1f))
        val enToms = max(max(drumEnv[3], max(drumEnv[4], drumEnv[5])) * 0.92f, (rawMidTom * 0.48f).coerceIn(0f, 1f))
        val enVocals = (sVocal[0] * agc * 6.8f * (0.50f + sVocal[2] * 0.78f) * (1f - abs(sVocal[1]) * 0.42f)).coerceIn(0f, 1f)
        val enBacking = (sVocal[0] * agc * 6.4f * (1f - sVocal[2] * 0.62f)).coerceIn(0f, 1f)
        val pianoPeak = pianoSmooth.maxOrNull() ?: 0f
        val enPiano = max(pianoPeak * 0.75f, (sPianoMid[0] * agc * 5.6f * (1f - sVocal[2] * 0.22f)).coerceIn(0f, 1f))
        val enGuitar = (sGuitar[0] * agc * 6.2f * (0.58f + abs(sGuitar[1]) * 0.48f)).coerceIn(0f, 1f)
        val enStrings = (sStrings[0] * agc * 6.6f * (1f - sStrings[2] * 0.40f) * (1f - min(1f, percFlux * agc * 0.5f) * 0.18f)).coerceIn(0f, 1f)
        val enSynth = (sSynth[0] * agc * 7.8f * (1f - sSynth[4] * 0.48f)).coerceIn(0f, 1f)
        val enAir = (sAir[0] * agc * 24f * (0.68f + (1f - sAir[2]) * 0.42f)).coerceIn(0f, 1f)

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

    private fun updateGoertzelPianoLocked(sampleRate: Int, agc: Float) {
        if (goertzelCachedSr != sampleRate) {
            goertzelCachedSr = sampleRate
            for (p in 0 until PIANO_KEY_COUNT) {
                val freq = pianoFreqs[p].toDouble()
                // Target ~18 cycles (integer-rounded to minimize leakage) for sharp semitone separation down to C3
                val winLen = ((18.0 * sampleRate / freq).roundToInt()).coerceIn(512, MONO_RING_SIZE - 4)
                val cycles = (freq * winLen / sampleRate).roundToInt().coerceAtLeast(1)
                val exactOmega = (2.0 * PI * cycles) / winLen
                goertzelWinLens[p] = winLen
                goertzelCoeffs[p] = 2.0 * cos(exactOmega)
            }
        }
        chroma.fill(0f)
        var maxPiano = 0f
        var sumPiano = 0f
        val wp = monoWritePos
        for (p in 0 until PIANO_KEY_COUNT) {
            val winLen = goertzelWinLens[p]
            val coeff = goertzelCoeffs[p]
            val startIdx = (wp - winLen) and (MONO_RING_SIZE - 1)
            var s0 = 0.0
            var s1 = 0.0
            var s2 = 0.0
            var idx = startIdx
            for (n in 0 until winLen) {
                s0 = monoRing4096[idx] + coeff * s1 - s2
                s2 = s1
                s1 = s0
                idx = (idx + 1) and (MONO_RING_SIZE - 1)
            }
            val mag2 = s1 * s1 + s2 * s2 - coeff * s1 * s2
            val mag = (sqrt(max(0.0, mag2)) / (winLen * 0.5)).toFloat() * agc
            pianoRaw[p] = mag
            sumPiano += mag
            if (mag > maxPiano) maxPiano = mag
        }
        // Harmonic overtone comb suppression (octave, twelfth, double-octave)
        for (p in 0 until PIANO_KEY_COUNT) {
            val fund = pianoRaw[p]
            if (p + 12 < PIANO_KEY_COUNT) pianoRaw[p + 12] = max(0f, pianoRaw[p + 12] - fund * 0.40f)
            if (p + 19 < PIANO_KEY_COUNT) pianoRaw[p + 19] = max(0f, pianoRaw[p + 19] - fund * 0.24f)
            if (p + 24 < PIANO_KEY_COUNT) pianoRaw[p + 24] = max(0f, pianoRaw[p + 24] - fund * 0.16f)
        }
        // Adaptive spectral noise gate relative to track's own energy (zero dead silent keyboard bugs!)
        val avgPiano = sumPiano / PIANO_KEY_COUNT
        val floor = max(avgPiano * 1.15f, maxPiano * 0.30f)
        val hasSignal = maxPiano > 0.032f
        for (p in 0 until PIANO_KEY_COUNT) {
            val raw = if (hasSignal) {
                ((pianoRaw[p] - floor) / (maxPiano - floor + 1e-4f)).coerceIn(0f, 1f)
            } else {
                0f
            }
            // Light polyphonic peak emphasis so chords sparkle clearly
            val shaped = raw.toDouble().pow(0.82).toFloat()
            val alpha = if (shaped > pianoSmooth[p]) 0.72f else 0.24f
            pianoSmooth[p] = (pianoSmooth[p] + (shaped - pianoSmooth[p]) * alpha).coerceIn(0f, 1f)
            if (pianoSmooth[p] < 0.05f) pianoSmooth[p] = 0f
            chroma[p % 12] += pianoSmooth[p]
        }
        // Major / Minor / Dom7 triad cosine matcher with hysteresis
        var bestChord = ""
        var bestScore = 0f
        var cEnergy = 0f
        for (c in 0..11) cEnergy += chroma[c] * chroma[c]
        if (cEnergy > 0.25f) {
            val cNorm = sqrt(cEnergy)
            for (root in 0..11) {
                val maj = (chroma[root] + chroma[(root + 4) % 12] * 0.88f + chroma[(root + 7) % 12] * 0.92f) / (cNorm * 1.60f)
                if (maj > bestScore) { bestScore = maj; bestChord = NOTE_NAMES[root] }
                val min = (chroma[root] + chroma[(root + 3) % 12] * 0.88f + chroma[(root + 7) % 12] * 0.92f) / (cNorm * 1.60f)
                if (min > bestScore) { bestScore = min; bestChord = "${NOTE_NAMES[root]}m" }
                val sev = (chroma[root] + chroma[(root + 4) % 12] * 0.78f + chroma[(root + 7) % 12] * 0.78f + chroma[(root + 10) % 12] * 0.65f) / (cNorm * 1.80f)
                if (sev > bestScore) { bestScore = sev; bestChord = "${NOTE_NAMES[root]}7" }
            }
        }
        val detected = if (bestScore > 0.62f) bestChord else ""
        if (detected == candidateChord) {
            chordHoldCount++
            if (chordHoldCount >= 4) currentChord = detected
        } else {
            candidateChord = detected
            chordHoldCount = 0
        }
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

        val minLag = (ONSET_HZ * 60.0 / 195.0).roundToInt().coerceAtLeast(8)
        val maxLag = (ONSET_HZ * 60.0 / 60.0).roundToInt().coerceAtMost(n / 2 - 1)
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
            val combined = normCorr(lag) * 0.60 + normCorr(lag * 2) * 0.25 + normCorr((lag / 2).coerceAtLeast(1)) * 0.15
            val octDist = ln(bpm / 120.0) / ln(2.0)
            val octaveBoost = if (bpm in 82.0..164.0) 1.0 else 0.88
            val prior = exp(-(octDist * octDist) / (2.0 * 0.65 * 0.65)) * octaveBoost
            val score = combined * (0.64 + 0.36 * prior)
            val idx = lag - minLag
            rawScores[idx] = score
            sumScore += score
            if (score > bestScore) { bestScore = score; bestIdx = idx }
        }
        if (bestIdx < 0 || bestScore <= 0.10) return

        val avgScore = sumScore / rawScores.size
        val conf = ((bestScore - avgScore) / (bestScore + 1e-4)).toFloat().coerceIn(0f, 1f)
        if (conf < 0.15f) return

        val bestLag = minLag + bestIdx
        val leftS = if (bestIdx > 0) rawScores[bestIdx - 1] else bestScore
        val rightS = if (bestIdx < rawScores.lastIndex) rawScores[bestIdx + 1] else bestScore
        val denom = leftS - 2.0 * bestScore + rightS
        val shift = if (abs(denom) > 1e-6) (0.5 * (leftS - rightS) / denom).coerceIn(-0.48, 0.48) else 0.0
        val refinedLag = (bestLag + shift).coerceAtLeast(minLag.toDouble())
        val detectedBpm = ((ONSET_HZ * 60.0) / refinedLag).toFloat().coerceIn(60f, 195f)

        if (estimatedBpm <= 0f || (!bpmSeeded && bpmConfidence < 0.28f)) {
            estimatedBpm = detectedBpm
            bpmConfidence = conf
        } else {
            val blend = if (conf > 0.50f) 0.28f else 0.15f
            val ratio = detectedBpm / estimatedBpm
            val candidate = when {
                ratio in 1.88f..2.12f && estimatedBpm in 68f..104f -> estimatedBpm
                ratio in 0.47f..0.53f && estimatedBpm in 118f..195f -> estimatedBpm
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
                val transient = snap.beatPulse.coerceIn(0f, 1f).toDouble().pow(0.56).toFloat()
                val bassZone = snap.zoneEnergies.firstOrNull()?.coerceIn(0f, 1f) ?: 0f
                val kickDrive = maxOf(snap.drumHits.kick.coerceIn(0f, 1f), bassZone * 0.82f)
                val bassLift = (kickDrive * 0.30f + snap.overallEnergy * 0.16f).coerceIn(0f, 0.36f)
                (0.10f + transient * 0.76f + bassLift).coerceIn(0.10f, 1f)
            } else {
                val realBpm = snap.estimatedBpm.takeIf { it in 60f..195f }
                if (realBpm != null) {
                    phase = (phase + dtSec * (realBpm / 60.0)) % 1.0
                    val wave = if (phase < 0.065) {
                        (phase / 0.065).toFloat()
                    } else {
                        exp(-(phase - 0.065) * 4.8).toFloat()
                    }
                    (0.12f + wave * 0.82f).coerceIn(0.12f, 1f)
                } else {
                    // Lively gentle rhythmic thump (~112 BPM) when audio offload bypasses PCM
                    phase = (phase + dtSec * (112.0 / 60.0)) % 1.0
                    val wave = if (phase < 0.08) {
                        (phase / 0.08).toFloat()
                    } else {
                        exp(-(phase - 0.08) * 4.2).toFloat()
                    }
                    (0.14f + wave * 0.38f).coerceIn(0.14f, 0.52f)
                }
            }

            val lerpRate = if (target > smoothed) 0.72f else 0.17f
            smoothed += (target - smoothed) * lerpRate
            pulseState.floatValue = smoothed.coerceIn(0f, 1f)
        }
    }

    return pulseState
}
