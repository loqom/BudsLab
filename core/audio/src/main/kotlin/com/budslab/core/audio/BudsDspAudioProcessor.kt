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
 *
 * Preserves 32-bit PCM_FLOAT output when input is PCM_FLOAT (for float-capable AudioSinks)
 * and safely handles PCM_16BIT fallback.
 */
@UnstableApi
@Singleton
class BudsDspAudioProcessor @Inject constructor() : BaseAudioProcessor() {

    val pipeline = DspPipeline(48000)

    private val _metrics = MutableStateFlow(AudioMetricsSnapshot())
    val metrics: StateFlow<AudioMetricsSnapshot> = _metrics.asStateFlow()

    @Volatile
    private var lastProfile: SoundProfile = SoundProfile()

    @Volatile
    var playerBypass: Boolean = false
        set(value) {
            field = value
            pipeline.configure(lastProfile.copy(masterBypass = lastProfile.masterBypass || value))
        }

    private var floatScratch = FloatArray(4096)

    fun updateProfile(profile: SoundProfile) {
        lastProfile = profile
        pipeline.configure(profile.copy(masterBypass = profile.masterBypass || playerBypass))
    }

    fun setReplayGainDb(gainDb: Float) {
        pipeline.setReplayGainDb(gainDb)
    }

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT &&
            inputAudioFormat.encoding != C.ENCODING_PCM_FLOAT
        ) {
            throw UnhandledAudioFormatException(inputAudioFormat)
        }
        if (inputAudioFormat.channelCount != 1 && inputAudioFormat.channelCount != 2) {
            throw UnhandledAudioFormatException(inputAudioFormat)
        }
        pipeline.updateSampleRate(inputAudioFormat.sampleRate)
        // Preserve PCM_FLOAT when input is float; otherwise output PCM_16BIT.
        // Output channel count matches input channel count (1 or 2).
        val outEncoding = if (inputAudioFormat.encoding == C.ENCODING_PCM_FLOAT) {
            C.ENCODING_PCM_FLOAT
        } else {
            C.ENCODING_PCM_16BIT
        }
        return AudioFormat(
            inputAudioFormat.sampleRate,
            inputAudioFormat.channelCount,
            outEncoding
        )
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val isFloatInput = inputAudioFormat.encoding == C.ENCODING_PCM_FLOAT
        val isMono = inputAudioFormat.channelCount == 1
        val inputSamples = if (isFloatInput) remaining / 4 else remaining / 2
        val stereoSamples = if (isMono) inputSamples * 2 else inputSamples

        if (floatScratch.size < stereoSamples) {
            floatScratch = FloatArray(stereoSamples)
        }

        if (isMono) {
            if (isFloatInput) {
                for (i in 0 until inputSamples) {
                    val s = inputBuffer.float
                    floatScratch[i * 2] = s
                    floatScratch[i * 2 + 1] = s
                }
            } else {
                for (i in 0 until inputSamples) {
                    val s = inputBuffer.short / 32768.0f
                    floatScratch[i * 2] = s
                    floatScratch[i * 2 + 1] = s
                }
            }
        } else {
            if (isFloatInput) {
                for (i in 0 until inputSamples) {
                    floatScratch[i] = inputBuffer.float
                }
            } else {
                for (i in 0 until inputSamples) {
                    floatScratch[i] = inputBuffer.short / 32768.0f
                }
            }
        }

        // Always run pipeline so metrics/FFT update even when masterBypass / playerBypass is active
        pipeline.processInterleavedStereo(floatScratch, stereoSamples)
        _metrics.value = pipeline.latestMetrics

        val isFloatOutput = outputAudioFormat.encoding == C.ENCODING_PCM_FLOAT
        val outSampleCount = inputSamples
        val outBytes = if (isFloatOutput) outSampleCount * 4 else outSampleCount * 2
        val outBuffer = replaceOutputBuffer(outBytes).order(ByteOrder.nativeOrder())

        if (isMono) {
            if (isFloatOutput) {
                for (i in 0 until inputSamples) {
                    outBuffer.putFloat(floatScratch[i * 2].coerceIn(-1.0f, 1.0f))
                }
            } else {
                for (i in 0 until inputSamples) {
                    val s = (floatScratch[i * 2].coerceIn(-1.0f, 1.0f) * 32767.0f).toInt().toShort()
                    outBuffer.putShort(s)
                }
            }
        } else {
            if (isFloatOutput) {
                for (i in 0 until outSampleCount) {
                    outBuffer.putFloat(floatScratch[i].coerceIn(-1.0f, 1.0f))
                }
            } else {
                for (i in 0 until outSampleCount) {
                    val s = (floatScratch[i].coerceIn(-1.0f, 1.0f) * 32767.0f).toInt().toShort()
                    outBuffer.putShort(s)
                }
            }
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
