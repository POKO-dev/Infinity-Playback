/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.infrastructure.audio

import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi

/**
 * Rhythm Spatialization Processor - Real-time 3D audio enhancement
 * 
 * Uses advanced mid-side (M/S) processing for stereo widening to create immersive spatial audio.
 * Provides immediate spatial enhancement without file I/O latency, optimized for the Rhythm player.
 * 
 * Algorithm: Mid-side stereo widening with soft clipping
 * - Mid (M) = (L + R) / 2 (mono/center content)
 * - Side (S) = (L - R) / 2 (stereo/width content)
 * - Enhanced L = M + S * width
 * - Enhanced R = M - S * width
 * 
 * Width range: 1.0x to 3.0x based on strength (0-1000)
 * Works on: All devices with stereo audio
 * Latency: <1ms per buffer
 */
@OptIn(UnstableApi::class)
class RhythmSpatializationProcessor : RhythmAudioProcessor() {
    
    companion object {
        private const val TAG = "RhythmSpatialization"
    }
    
    // Parent processor for dynamic configuration sharing (crossfade thread safety)
    @Volatile
    private var parentProcessor: RhythmSpatializationProcessor? = null

    // Spatialization strength (0-1000)
    @Volatile
    private var strength: Short = 0
    @Volatile
    private var enabled: Boolean = false
    @Volatile
    private var localPov: ListenerPovConfig? = null

    // Lightweight 1-pole distance warmth filter state (up to 8 discrete channels, audio thread)
    private var lpLeft = 0.0
    private var lpRight = 0.0
    private val lpMulti = DoubleArray(8)

    fun setListenerPov(config: ListenerPovConfig) {
        localPov = config
        OxytocinAudioTelemetry.setListenerPov(config)
    }

    private fun activePov(): ListenerPovConfig =
        parentProcessor?.localPov ?: localPov ?: OxytocinAudioTelemetry.currentPov
    
    /**
     * Set the parent processor for dynamic synchronization
     */
    fun setParent(parent: RhythmSpatializationProcessor?) {
        this.parentProcessor = parent
    }

    /**
     * Enable or disable spatialization
     */
    fun setEnabled(enable: Boolean) {
        Log.d(TAG, "Spatialization enabled: $enable")
        this.enabled = enable
    }
    
    /**
     * Set spatialization strength
     * @param strength Strength value from 0 to 1000
     */
    fun setStrength(strength: Short) {
        this.strength = strength.coerceIn(0, 1000)
        Log.d(TAG, "Spatialization strength set to: ${this.strength}")
    }
    
    /**
     * Get current strength
     */
    fun getStrength(): Short = parentProcessor?.getStrength() ?: strength
    
    override fun isEnabled(): Boolean =
        (parentProcessor?.isEnabled() ?: enabled) || activePov().enabled

    override fun isBypassed(): Boolean {
        val baseActive = (parentProcessor?.isEnabled() ?: enabled) && getStrength() != 0.toShort()
        val povActive = activePov().enabled
        val chOk = channelCount == 2 || channelCount == 6 || channelCount == 8
        return !chOk || (!baseActive && !(povActive)) || (channelCount != 2 && !povActive)
    }
    
    /**
     * Check if spatialization is available for current audio format
     * @return true if audio is stereo or 5.1 / 7.1 surround
     */
    fun isAvailable(): Boolean = channelCount == 2 || channelCount == 6 || channelCount == 8
    
    override fun processSamples(samples: ShortArray, sampleCount: Int) {
        if (isBypassed()) return
        val doubles = acquireDoubleArray(sampleCount)
        try {
            for (i in 0 until sampleCount) doubles[i] = samples[i] / 32768.0
            processDoubleSamples(doubles, sampleCount)
            for (i in 0 until sampleCount) {
                samples[i] = (doubles[i].coerceIn(-1.0, 1.0) * 32767.0).toInt().coerceIn(-32768, 32767).toShort()
            }
        } finally {
            releaseDoubleArray(doubles)
        }
    }

    override fun processDoubleSamples(samples: DoubleArray, sampleCount: Int) {
        val pov = activePov()
        if (channelCount == 6 || channelCount == 8) {
            if (!pov.enabled) return
            val yawRad = Math.toRadians(pov.yawDeg.toDouble())
            val povX = pov.x.toDouble()
            val povZ = pov.z.toDouble()
            val panBias = ((-povX * 0.38) + kotlin.math.sin(yawRad) * 0.32).coerceIn(-0.62, 0.62)
            val leftGain = (1.0 - panBias * 0.44).coerceIn(0.48, 1.28)
            val rightGain = (1.0 + panBias * 0.44).coerceIn(0.48, 1.28)
            // Moving closer to front stage emphasizes FL/FR/FC; stepping back warms front & raises surrounds
            val frontGain = (0.94 + povZ * 0.22).coerceIn(0.70, 1.18)
            val surrGain = (0.96 - povZ * 0.22).coerceIn(0.70, 1.20)
            val warmthFront = ((1.0 - povZ) * 0.16).coerceIn(0.0, 0.28)
            val lpAlpha = (1.0 - kotlin.math.exp(-2.0 * Math.PI * 5200.0 / sampleRate.coerceAtLeast(8000)))
            val step = channelCount
            var i = 0
            while (i + step <= sampleCount) {
                // Standard Android/Media3 PCM layout: FL, FR, FC, LFE, SL, SR [, RL, RR]
                for (ch in 0 until step) {
                    if (ch == 3) continue // Keep LFE clean
                    var v = samples[i + ch]
                    val isLeft = ch == 0 || ch == 4 || ch == 6
                    val isRight = ch == 1 || ch == 5 || ch == 7
                    val isFront = ch == 0 || ch == 1 || ch == 2
                    val gain = (if (isFront) frontGain else surrGain) *
                        (if (isLeft) leftGain else if (isRight) rightGain else 1.0)
                    lpMulti[ch] += lpAlpha * (v - lpMulti[ch])
                    if (isFront && warmthFront > 0.01) {
                        v = v * (1.0 - warmthFront) + lpMulti[ch] * warmthFront
                    }
                    samples[i + ch] = softClip((v * gain).toFloat()).toDouble()
                }
                i += step
            }
            return
        }
        if (channelCount != 2) return
        val baseActive = (parentProcessor?.isEnabled() ?: enabled) && getStrength() != 0.toShort()
        val currentStrength = getStrength()
        if (!baseActive && !pov.enabled) return

        val width = if (baseActive) {
            when {
                currentStrength == 0.toShort() -> 1.0
                currentStrength <= 300 -> 1.0 + (currentStrength / 300.0) * 0.5
                currentStrength <= 700 -> 1.5 + ((currentStrength - 300) / 400.0) * 0.8
                else -> 2.3 + ((currentStrength - 700) / 300.0) * 0.7
            }
        } else {
            1.0
        }

        // Precompute listener POV acoustic perspective parameters (head shadow, distance, yaw, crossfeed)
        val povActive = pov.enabled
        val yawRad = Math.toRadians(pov.yawDeg.toDouble())
        val povX = pov.x.toDouble()
        val povZ = pov.z.toDouble()
        val frontDist = (1.05 - povZ * 0.55).coerceIn(0.45, 1.65)
        // Lateral shift + head rotation -> smooth L/R energy balance
        val panBias = ((-povX * 0.42) + kotlin.math.sin(yawRad) * 0.36).coerceIn(-0.68, 0.68)
        val leftGain = (1.0 - panBias * 0.48).coerceIn(0.45, 1.32)
        val rightGain = (1.0 + panBias * 0.48).coerceIn(0.45, 1.32)
        // Closer to stage -> wider intimacy; farther back -> warmer roll-off + gentle crossfeed
        val povWidth = (width * (1.0 + povZ * 0.22 - absVal(povX) * 0.14)).coerceIn(0.65, 3.0)
        val crossfeed = ((0.10 + (1.0 - povZ) * 0.09) + kotlin.math.abs(kotlin.math.sin(yawRad)) * 0.06).coerceIn(0.06, 0.28)
        val distanceGain = (1.0 / (0.88 + frontDist * 0.18)).coerceIn(0.76, 1.08)
        val warmthBlend = ((1.0 - povZ) * 0.18).coerceIn(0.0, 0.34)
        val lpAlpha = (1.0 - kotlin.math.exp(-2.0 * Math.PI * 5200.0 / sampleRate.coerceAtLeast(8000)))

        for (i in 0 until sampleCount - 1 step 2) {
            var left = samples[i]
            var right = samples[i + 1]

            if (baseActive || povActive) {
                val mid = (left + right) * 0.5
                val wideSide = ((left - right) * 0.5) * povWidth
                left = mid + wideSide
                right = mid - wideSide
            }

            if (povActive) {
                val xfL = left * (1.0 - crossfeed) + right * crossfeed
                val xfR = right * (1.0 - crossfeed) + left * crossfeed
                lpLeft += lpAlpha * (xfL - lpLeft)
                lpRight += lpAlpha * (xfR - lpRight)
                val warmL = xfL * (1.0 - warmthBlend) + lpLeft * warmthBlend
                val warmR = xfR * (1.0 - warmthBlend) + lpRight * warmthBlend
                left = warmL * leftGain * distanceGain
                right = warmR * rightGain * distanceGain
            }

            samples[i] = softClip(left.toFloat()).toDouble()
            samples[i + 1] = softClip(right.toFloat()).toDouble()
        }
    }

    private fun absVal(v: Double): Double = kotlin.math.abs(v)
    
    /**
     * Soft clipping using saturating math (tanh-like approximation) to prevent harsh distortion.
     * Gracefully transitions from linear (|x| <= 1) to compression (|x| > 1).
     * Formula: sign(x) * (1.0 - 1.0/(1.0 + abs(x)))
     * 
     * At x=0: output=0. At x=1: output≈0.5. As x→∞: output→1.0 (saturates smoothly).
     * This is superior to hard clipping which creates audible aliasing at clipping boundary.
     * 
     * @param x Input signal (-∞ to +∞)
     * @return Soft-clipped signal (-1.0 to 1.0)
     */
    private fun softClip(x: Float): Float {
        if (x == 0f) return 0f
        val absValue = kotlin.math.abs(x)
        
        // Check if we're already in linear region
        val threshold = 0.8f
        if (absValue <= threshold) {
            return x
        }
        
        // In compression region: apply smooth saturation
        // Gracefully transitions from linear to an asymptote of 1.0
        val over = absValue - threshold
        val maxOver = 1.0f - threshold
        val limited = threshold + over / (1.0f + over / maxOver)
        
        return kotlin.math.sign(x) * limited
    }
}
