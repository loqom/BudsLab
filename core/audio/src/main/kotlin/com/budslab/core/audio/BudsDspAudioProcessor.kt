package com.budslab.core.audio

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.AudioProcessor.UnhandledAudioFormatException
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import com.budslab.audioengine.dsp.DspPipeline
import com.budslab.domain.model.AudioMetricsSnapshot
import com.budslab.domain.model.SoundProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Media3 AudioProcessor bridging ExoPlayer decoded PCM directly through
 * Buds Lab's 32-bit float DspPipeline.
 */
@UnstableApi
@Singleton
class BudsDspAudioProcessor @Inject constructor() : BaseAudioProcessor() {

    val pipeline = DspPipeline(48000)

    private val _metrics = MutableStateFlow(AudioMetricsSnapshot())
    val metrics: StateFlow<AudioMetricsSnapshot> = _metrics.asStateFlow()

    @Volatile
    var playerBypass: Boolean = false

    private var floatScratch = FloatArray(4096)

    fun updateProfile(profile: SoundProfile) {
        pipeline.configure(profile.copy(masterBypass = profile.masterBypass || playerBypass))
    }

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT &&
            inputAudioFormat.encoding != C.ENCODING_PCM_FLOAT
        ) {
            throw UnhandledAudioFormatException(inputAudioFormat)
        }
        if (inputAudioFormat.channelCount != 2) {
            throw UnhandledAudioFormatException(inputAudioFormat)
        }
        pipeline.updateSampleRate(inputAudioFormat.sampleRate)
        return AudioFormat(
            inputAudioFormat.sampleRate,
            inputAudioFormat.channelCount,
            C.ENCODING_PCM_16BIT
        )
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val isFloatInput = inputAudioFormat.encoding == C.ENCODING_PCM_FLOAT
        val sampleCount = if (isFloatInput) remaining / 4 else remaining / 2
        if (floatScratch.size < sampleCount) {
            floatScratch = FloatArray(sampleCount)
        }

        if (isFloatInput) {
            for (i in 0 until sampleCount) {
                floatScratch[i] = inputBuffer.float
            }
        } else {
            for (i in 0 until sampleCount) {
                floatScratch[i] = inputBuffer.short / 32768.0f
            }
        }

        if (!playerBypass) {
            pipeline.processInterleavedStereo(floatScratch, sampleCount)
            _metrics.value = pipeline.latestMetrics
        }

        val outBuffer = replaceOutputBuffer(sampleCount * 2).order(ByteOrder.nativeOrder())
        for (i in 0 until sampleCount) {
            val s = (floatScratch[i].coerceIn(-1.0f, 1.0f) * 32767.0f).toInt().toShort()
            outBuffer.putShort(s)
        }
        outBuffer.flip()
    }

    override fun onFlush() {
        pipeline.reset()
    }

    override fun onReset() {
        pipeline.reset()
    }
}
