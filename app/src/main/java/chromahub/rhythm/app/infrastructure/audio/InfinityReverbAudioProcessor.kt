/*
 * SPDX-FileCopyrightText: 2026 POKO-dev
 * SPDX-License-Identifier: GPL-3.0-or-later
 *
 * Freeverb stereo comb/allpass room topology adapted from Mochy Music
 * (https://github.com/realidkroo/Mochy-Music, GPL-3.0).
 */

package chromahub.rhythm.app.infrastructure.audio

import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.util.UnstableApi
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.tanh

/**
 * Immutable parameter bundle for [InfinityReverbAudioProcessor].
 */
data class InfinityReverbConfig(
    val enabled: Boolean = false,
    val mix: Float = 0.35f,
    val roomSize: Float = 0.65f,
    val decay: Float = 0.60f,
    val damping: Float = 0.45f,
    val stereoWidth: Float = 0.85f,
    val preDelayMs: Float = 14f,
    val lowPassCutoffHz: Float = 20000f,
)

/**
 * Real-time stereo Freeverb room + optional 12 dB/oct lo-fi low-pass processor.
 *
 * Accepts 8/16/24/32-bit integer and 32-bit float PCM through [RhythmAudioProcessor],
 * runs 8 damped combs into 4 allpasses per channel in IEEE-754 Double precision,
 * applies a pre-delay and 180 Hz input high-pass so sub-bass stays tight, and glides
 * wet/dry gains smoothly across each buffer to prevent zipper noise.
 */
@OptIn(UnstableApi::class)
@Suppress("OVERRIDE_DEPRECATION")
class InfinityReverbAudioProcessor : RhythmAudioProcessor() {

    companion object {
        private const val TAG = "InfinityReverb"
        private const val REFERENCE_RATE = 44_100.0
        private const val STEREO_SPREAD = 23
        private const val FIXED_GAIN = 0.015
        private const val SCALE_WET = 3.0
        private const val MAX_PRE_DELAY_MS = 80f
        private const val INPUT_HIGH_PASS_HZ = 180.0
        private const val LPF_BYPASS_THRESHOLD_HZ = 19_500f
        private const val TOGGLE_GLIDE_SECONDS = 0.025
        private const val ANTI_DENORMAL = 1e-25

        private val COMB_TUNING = intArrayOf(1116, 1188, 1277, 1356, 1422, 1491, 1557, 1617)
        private val ALLPASS_TUNING = intArrayOf(556, 441, 341, 225)
    }

    @Volatile
    private var parentProcessor: InfinityReverbAudioProcessor? = null

    @Volatile
    private var config: InfinityReverbConfig = InfinityReverbConfig()

    private var combsL: Array<Comb> = emptyArray()
    private var combsR: Array<Comb> = emptyArray()
    private var allpassL: Array<Allpass> = emptyArray()
    private var allpassR: Array<Allpass> = emptyArray()
    private var preDelay = DoubleArray(1)
    private var preDelayIndex = 0
    private var lowCutState = 0.0
    private var lowCutInput = 0.0

    // Cascaded 2-stage stereo one-pole low-pass filter (12 dB/oct) for muffled / dreamy tape presets
    private var lpfL1 = 0.0
    private var lpfL2 = 0.0
    private var lpfR1 = 0.0
    private var lpfR2 = 0.0

    // Smoothly gliding runtime gains
    @Volatile
    private var amount = 0.0
    private var wet1 = 0.0
    private var wet2 = 0.0
    private var mix = 0.0
    private var roomEmpty = true
    private var builtSampleRate = 0

    fun setParent(parent: InfinityReverbAudioProcessor?) {
        parentProcessor = parent
    }

    fun updateConfig(next: InfinityReverbConfig) {
        config = next.copy(
            mix = next.mix.coerceIn(0f, 1f),
            roomSize = next.roomSize.coerceIn(0f, 1f),
            decay = next.decay.coerceIn(0f, 1f),
            damping = next.damping.coerceIn(0f, 1f),
            stereoWidth = next.stereoWidth.coerceIn(0f, 1f),
            preDelayMs = next.preDelayMs.coerceIn(0f, MAX_PRE_DELAY_MS),
            lowPassCutoffHz = next.lowPassCutoffHz.coerceIn(600f, 20_000f),
        )
    }

    fun getConfig(): InfinityReverbConfig = parentProcessor?.getConfig() ?: config

    override fun isEnabled(): Boolean = getConfig().enabled

    override fun isBypassed(): Boolean {
        val cfg = getConfig()
        val lpfActive = cfg.enabled && cfg.lowPassCutoffHz < LPF_BYPASS_THRESHOLD_HZ
        if (!cfg.enabled && amount <= 0.0001 && !lpfActive) {
            if (!roomEmpty) clearState()
            return true
        }
        return false
    }

    override fun configure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        val outputFormat = super.configure(inputAudioFormat)
        if (sampleRate > 0 && (sampleRate != builtSampleRate || combsL.isEmpty())) {
            buildRoom(sampleRate)
        } else {
            clearState()
        }
        snapGainsToConfig(getConfig())
        Log.d(TAG, "configure() rate=$sampleRate ch=$channelCount enc=$encoding")
        return outputFormat
    }

    override fun flush() {
        super.flush()
        clearState()
        snapGainsToConfig(getConfig())
    }

    override fun processSamples(samples: ShortArray, sampleCount: Int) {
        // Unused: RhythmAudioProcessor dispatches through processDoubleSamples directly.
    }

    override fun processDoubleSamples(samples: DoubleArray, sampleCount: Int) {
        val ch = channelCount
        if (ch <= 0 || sampleRate <= 0) return
        val frames = sampleCount / ch
        if (frames <= 0) return
        if (combsL.isEmpty() || builtSampleRate != sampleRate) {
            buildRoom(sampleRate)
        }

        val cfg = getConfig()
        val targetAmount = if (cfg.enabled) 1.0 else 0.0
        val lpfActive = cfg.enabled && cfg.lowPassCutoffHz < LPF_BYPASS_THRESHOLD_HZ
        if (targetAmount == 0.0 && amount <= 0.0001 && !lpfActive) {
            amount = 0.0
            if (!roomEmpty) clearState()
            return
        }
        roomEmpty = false

        val combinedRoom = (cfg.roomSize * 0.55 + cfg.decay * 0.45).coerceIn(0.0, 1.0)
        val feedback = (combinedRoom * 0.28 + 0.70).coerceIn(0.68, 0.985)
        val damp = cfg.damping.coerceIn(0f, 1f) * 0.48
        for (c in combsL) c.set(feedback, damp)
        for (c in combsR) c.set(feedback, damp)

        val delayFrames = ((cfg.preDelayMs.coerceIn(0f, MAX_PRE_DELAY_MS) / 1000.0) * sampleRate)
            .roundToInt()
            .coerceIn(0, preDelay.size - 1)
        val lowCut = exp(-2.0 * PI * INPUT_HIGH_PASS_HZ / sampleRate)

        val width = cfg.stereoWidth.coerceIn(0f, 1f).toDouble()
        val wetScale = 0.62 * SCALE_WET
        val targetWet1 = wetScale * (width * 0.5 + 0.5)
        val targetWet2 = wetScale * ((1.0 - width) * 0.5)
        val targetMix = cfg.mix.coerceIn(0f, 1f).toDouble()

        val lpfAlpha = if (lpfActive) {
            (1.0 - exp(-2.0 * PI * cfg.lowPassCutoffHz.coerceIn(600f, 20_000f) / sampleRate)).coerceIn(0.001, 1.0)
        } else {
            1.0
        }

        val invFrames = 1.0 / frames
        val toggleStep = 1.0 / (sampleRate * TOGGLE_GLIDE_SECONDS)
        val dWet1 = (targetWet1 - wet1) * invFrames
        val dWet2 = (targetWet2 - wet2) * invFrames
        val dMix = (targetMix - mix) * invFrames

        var idx = 0
        for (f in 0 until frames) {
            val inL = samples[idx]
            val inR = if (ch >= 2) samples[idx + 1] else inL

            amount = if (targetAmount > amount) {
                minOf(targetAmount, amount + toggleStep)
            } else {
                maxOf(targetAmount, amount - toggleStep)
            }
            wet1 += dWet1
            wet2 += dWet2
            mix += dMix

            // Mono pre-delayed high-passed send keeps sub-bass focused
            val send = (inL + inR) * FIXED_GAIN
            preDelay[preDelayIndex] = send
            var read = preDelayIndex - delayFrames
            if (read < 0) read += preDelay.size
            preDelayIndex = if (preDelayIndex + 1 == preDelay.size) 0 else preDelayIndex + 1
            val delayed = preDelay[read]
            lowCutState = lowCut * (lowCutState + delayed - lowCutInput)
            lowCutInput = delayed
            val input = lowCutState + ANTI_DENORMAL

            var accL = 0.0
            var accR = 0.0
            for (c in combsL) accL += c.process(input)
            for (a in allpassL) accL = a.process(accL)
            if (ch >= 2) {
                for (c in combsR) accR += c.process(input)
                for (a in allpassR) accR = a.process(accR)
            }

            val g = amount * mix
            var outL: Double
            var outR: Double
            if (ch >= 2) {
                val roomL = accL * wet1 + accR * wet2 + inL
                val roomR = accR * wet1 + accL * wet2 + inR
                outL = inL + (roomL - inL) * g
                outR = inR + (roomR - inR) * g
            } else {
                val room = accL * (wet1 + wet2) + inL
                outL = inL + (room - inL) * g
                outR = outL
            }

            if (g > 0.0) {
                outL = tanh(outL)
                if (ch >= 2) outR = tanh(outR)
            }

            if (lpfActive) {
                lpfL1 += lpfAlpha * (outL - lpfL1)
                lpfL2 += lpfAlpha * (lpfL1 - lpfL2)
                outL = lpfL2
                if (ch >= 2) {
                    lpfR1 += lpfAlpha * (outR - lpfR1)
                    lpfR2 += lpfAlpha * (lpfR1 - lpfR2)
                    outR = lpfR2
                }
            }

            samples[idx] = outL.coerceIn(-1.0, 1.0)
            if (ch >= 2) {
                samples[idx + 1] = outR.coerceIn(-1.0, 1.0)
            }
            idx += ch
        }

        wet1 = targetWet1
        wet2 = targetWet2
        mix = targetMix
        if (targetAmount == 0.0 && amount <= 0.0001) {
            amount = 0.0
            clearState()
        }
    }

    private fun buildRoom(rate: Int) {
        val k = rate / REFERENCE_RATE
        combsL = Array(COMB_TUNING.size) { Comb((COMB_TUNING[it] * k).roundToInt()) }
        combsR = Array(COMB_TUNING.size) { Comb(((COMB_TUNING[it] + STEREO_SPREAD) * k).roundToInt()) }
        allpassL = Array(ALLPASS_TUNING.size) { Allpass((ALLPASS_TUNING[it] * k).roundToInt()) }
        allpassR = Array(ALLPASS_TUNING.size) { Allpass(((ALLPASS_TUNING[it] + STEREO_SPREAD) * k).roundToInt()) }
        preDelay = DoubleArray((rate * MAX_PRE_DELAY_MS / 1000.0).roundToInt() + 2)
        preDelayIndex = 0
        builtSampleRate = rate
        roomEmpty = false
        clearState()
    }

    private fun clearState() {
        combsL.forEach { it.clear() }
        combsR.forEach { it.clear() }
        allpassL.forEach { it.clear() }
        allpassR.forEach { it.clear() }
        preDelay.fill(0.0)
        preDelayIndex = 0
        lowCutState = 0.0
        lowCutInput = 0.0
        lpfL1 = 0.0
        lpfL2 = 0.0
        lpfR1 = 0.0
        lpfR2 = 0.0
        roomEmpty = true
    }

    private fun snapGainsToConfig(cfg: InfinityReverbConfig) {
        amount = if (cfg.enabled) 1.0 else 0.0
        val width = cfg.stereoWidth.coerceIn(0f, 1f).toDouble()
        val wetScale = 0.62 * SCALE_WET
        wet1 = wetScale * (width * 0.5 + 0.5)
        wet2 = wetScale * ((1.0 - width) * 0.5)
        mix = cfg.mix.coerceIn(0f, 1f).toDouble()
    }

    private class Comb(size: Int) {
        private val line = DoubleArray(size.coerceAtLeast(1))
        private var index = 0
        private var store = 0.0
        private var feedback = 0.84
        private var damp1 = 0.2
        private var damp2 = 0.8

        fun set(feedback: Double, damp: Double) {
            this.feedback = feedback
            damp1 = damp
            damp2 = 1.0 - damp
        }

        fun process(input: Double): Double {
            val output = line[index]
            store = output * damp2 + store * damp1
            line[index] = input + store * feedback
            index = if (index + 1 == line.size) 0 else index + 1
            return output
        }

        fun clear() {
            line.fill(0.0)
            store = 0.0
            index = 0
        }
    }

    private class Allpass(size: Int) {
        private val line = DoubleArray(size.coerceAtLeast(1))
        private var index = 0

        fun process(input: Double): Double {
            val buffered = line[index]
            line[index] = input + buffered * 0.5
            index = if (index + 1 == line.size) 0 else index + 1
            return buffered - input
        }

        fun clear() {
            line.fill(0.0)
            index = 0
        }
    }
}
