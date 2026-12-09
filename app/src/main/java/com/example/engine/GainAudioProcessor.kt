package com.example.engine

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import kotlin.math.tanh

/**
 * Custom PCM 16-bit AudioProcessor for real-time audio mixing, gain staging,
 * soft-clipper bass punch, and smooth fade-in in both ExoPlayer preview and Transformer export.
 */
@OptIn(UnstableApi::class)
class GainAudioProcessor(
    @Volatile var gain: Float = 1.0f,
    @Volatile var bassPunch: Boolean = false,
    private val fadeInMs: Long = 0L,
) : BaseAudioProcessor() {

    private var processedSamples: Long = 0L

    override fun onConfigure(
        inputAudioFormat: AudioProcessor.AudioFormat,
    ): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        return inputAudioFormat
    }

    override fun onFlush() {
        processedSamples = 0L
    }

    override fun onReset() {
        processedSamples = 0L
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val outputBuffer = replaceOutputBuffer(remaining)
        val channelCount = inputAudioFormat.channelCount.coerceAtLeast(1)
        val sampleRate = inputAudioFormat.sampleRate.coerceAtLeast(44100)
        val fadeSamplesTotal = (fadeInMs * sampleRate) / 1000L

        val currentGain = gain.coerceIn(0f, 2.5f)
        val punch = bassPunch

        var sampleIndexInFrame = 0
        while (inputBuffer.hasRemaining()) {
            val rawSample = inputBuffer.short.toFloat() / 32768f

            val fadeFactor = if (fadeSamplesTotal > 0L && processedSamples < fadeSamplesTotal) {
                (processedSamples.toFloat() / fadeSamplesTotal.toFloat()).coerceIn(0f, 1f)
            } else {
                1f
            }

            var scaled = rawSample * currentGain * fadeFactor
            if (punch) {
                // Warm harmonic soft-clipper for punchier Blood Strike gunshots and phonk bass
                scaled = tanh((scaled * 1.28f).toDouble()).toFloat() * 0.94f
            }

            val clamped = (scaled * 32767f).coerceIn(-32768f, 32767f).toInt().toShort()
            outputBuffer.putShort(clamped)

            sampleIndexInFrame++
            if (sampleIndexInFrame >= channelCount) {
                sampleIndexInFrame = 0
                processedSamples++
            }
        }
        outputBuffer.flip()
    }
}
