package com.budslab.core.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.budslab.audioengine.analysis.SignalGenerator
import com.budslab.audioengine.analysis.TestSignalType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Safe AudioTrack-based test signal player for Audio Lab & Personal Sound Calibration.
 * Starts conservatively and stops immediately when requested.
 */
@Singleton
class AudioTestTonePlayer @Inject constructor() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var playJob: Job? = null
    private var audioTrack: AudioTrack? = null

    @Volatile
    private var currentType: TestSignalType = TestSignalType.SINE
    @Volatile
    private var currentFreqHz: Float = 440f
    @Volatile
    private var currentAmplitude: Float = 0.12f // Safe conservative default

    fun start(type: TestSignalType, frequencyHz: Float, amplitude: Float) {
        stop()
        currentType = type
        currentFreqHz = frequencyHz
        currentAmplitude = amplitude.coerceIn(0.02f, 0.35f)

        val sampleRate = 48000
        val minBufBytes = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_STEREO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(4096)

        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                    .build()
            )
            .setBufferSizeInBytes(minBufBytes)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        audioTrack = track
        track.play()

        val generator = SignalGenerator(sampleRate)
        val floatBuf = FloatArray(1024)
        val shortBuf = ShortArray(1024)

        playJob = scope.launch {
            while (isActive) {
                generator.fillStereoBuffer(floatBuf, currentType, currentFreqHz, currentAmplitude)
                for (i in floatBuf.indices) {
                    shortBuf[i] = (floatBuf[i].coerceIn(-1f, 1f) * 32767f).toInt().toShort()
                }
                val written = track.write(shortBuf, 0, shortBuf.size)
                if (written < 0) break
            }
        }
    }

    fun updateParameters(frequencyHz: Float, amplitude: Float) {
        currentFreqHz = frequencyHz
        currentAmplitude = amplitude.coerceIn(0.02f, 0.35f)
    }

    fun stop() {
        playJob?.cancel()
        playJob = null
        try {
            audioTrack?.pause()
            audioTrack?.flush()
            audioTrack?.stop()
            audioTrack?.release()
        } catch (_: Exception) {
        }
        audioTrack = null
    }
}
