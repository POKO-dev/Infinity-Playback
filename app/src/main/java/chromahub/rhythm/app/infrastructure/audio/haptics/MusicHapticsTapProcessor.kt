/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.infrastructure.audio.haptics

import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import chromahub.rhythm.app.infrastructure.audio.RhythmAudioProcessor
import chromahub.rhythm.app.infrastructure.audio.dsp.RhythmDoubleDspPipeline
import java.nio.ByteBuffer

import chromahub.rhythm.app.infrastructure.audio.OxytocinAudioTelemetry

/**
 * Non-mutating analysis tap passing decoded PCM through unchanged via [RhythmAudioProcessor]'s
 * zero-math bypass copy while feeding [MusicHapticsController.analyzer] and
 * [OxytocinAudioTelemetry] whenever either haptics or UI beat/stage observers are active.
 */
@OptIn(UnstableApi::class)
class MusicHapticsTapProcessor(
    private val controller: MusicHapticsController?
) : RhythmAudioProcessor() {

    // Always keep the tap attached in ExoPlayer's AudioProcessorChain; parent bypasses cleanly when idle.
    override fun isEnabled(): Boolean = true

    /** Always bypass DSP output path in parent so audio bytes pass through bit-identical. */
    override fun isBypassed(): Boolean = true

    override fun processSamples(samples: ShortArray, sampleCount: Int) {
        // Read-only tap: never modifies PCM samples
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val activeController = controller
        val wantHaptics = activeController != null && activeController.shouldAnalyze()
        val wantTelemetry = OxytocinAudioTelemetry.hasObservers()
        if ((wantHaptics || wantTelemetry) && inputBuffer.hasRemaining()) {
            val dup = inputBuffer.duplicate().order(inputBuffer.order())
            val bps = RhythmDoubleDspPipeline.bytesPerSample(encoding)
            val count = dup.remaining() / bps
            if (count > 0) {
                val scratch = acquireDoubleArray(count)
                try {
                    val read = RhythmDoubleDspPipeline.readToDoubles(dup, encoding, scratch)
                    if (wantHaptics) {
                        activeController.analyzer.analyzeInterleaved(scratch, read, channelCount, sampleRate)
                    }
                    if (wantTelemetry) {
                        OxytocinAudioTelemetry.analyzeInterleaved(scratch, read, channelCount, sampleRate)
                    }
                } finally {
                    releaseDoubleArray(scratch)
                }
            }
        }
        super.queueInput(inputBuffer)
    }

    override fun flush() {
        super.flush()
        controller?.analyzer?.reset()
        OxytocinAudioTelemetry.resetAnalysis()
    }
}
