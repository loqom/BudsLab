package com.budslab.audioengine.analysis

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.sin
import kotlin.random.Random

enum class TestSignalType {
    SINE,
    LOG_SWEEP,
    WHITE_NOISE,
    PINK_NOISE,
    LEFT_CHANNEL_ID,
    RIGHT_CHANNEL_ID,
    POLARITY_IN_PHASE,
    POLARITY_OUT_OF_PHASE
}

/**
 * Generates safe, amplitude-capped test signals for Audio Lab and Calibration.
 */
class SignalGenerator(private val sampleRateHz: Int = 48000) {
    private var phase = 0.0
    private var sweepElapsedSec = 0.0
    private var b0 = 0f; private var b1 = 0f; private var b2 = 0f
    private var b3 = 0f; private var b4 = 0f; private var b5 = 0f; private var b6 = 0f

    fun fillStereoBuffer(
        outInterleaved: FloatArray,
        type: TestSignalType,
        frequencyHz: Float,
        amplitude: Float
    ) {
        // Hard safety cap at 0.35 linear (-9 dBFS) so test tones are never dangerously loud
        val safeAmp = amplitude.coerceIn(0f, 0.35f)
        val sr = sampleRateHz.coerceAtLeast(8000).toDouble()

        var i = 0
        while (i + 1 < outInterleaved.size) {
            var left = 0f
            var right = 0f

            when (type) {
                TestSignalType.SINE -> {
                    val sample = sin(phase).toFloat() * safeAmp
                    phase += 2.0 * PI * frequencyHz.coerceIn(20f, 18000f) / sr
                    if (phase >= 2.0 * PI) phase -= 2.0 * PI
                    left = sample; right = sample
                }
                TestSignalType.LOG_SWEEP -> {
                    val durationSec = 6.0
                    val fStart = 20.0
                    val fEnd = 18000.0
                    val t = sweepElapsedSec / durationSec
                    val instFreq = fStart * exp(t * ln(fEnd / fStart))
                    val sample = sin(phase).toFloat() * safeAmp
                    phase += 2.0 * PI * instFreq / sr
                    if (phase >= 2.0 * PI) phase -= 2.0 * PI
                    sweepElapsedSec += 1.0 / sr
                    if (sweepElapsedSec >= durationSec) sweepElapsedSec = 0.0
                    left = sample; right = sample
                }
                TestSignalType.WHITE_NOISE -> {
                    val sample = (Random.nextFloat() * 2f - 1f) * safeAmp * 0.5f
                    left = sample; right = sample
                }
                TestSignalType.PINK_NOISE -> {
                    val white = Random.nextFloat() * 2f - 1f
                    b0 = 0.99886f * b0 + white * 0.0555179f
                    b1 = 0.99332f * b1 + white * 0.0750759f
                    b2 = 0.96900f * b2 + white * 0.1538520f
                    b3 = 0.86650f * b3 + white * 0.3104856f
                    b4 = 0.55000f * b4 + white * 0.5329522f
                    b5 = -0.7616f * b5 - white * 0.0168980f
                    val pink = (b0 + b1 + b2 + b3 + b4 + b5 + b6 + white * 0.5362f) * 0.11f
                    b6 = white * 0.115926f
                    val sample = (pink * safeAmp).coerceIn(-safeAmp, safeAmp)
                    left = sample; right = sample
                }
                TestSignalType.LEFT_CHANNEL_ID -> {
                    val sample = sin(phase).toFloat() * safeAmp
                    phase += 2.0 * PI * 440.0 / sr
                    if (phase >= 2.0 * PI) phase -= 2.0 * PI
                    left = sample; right = 0f
                }
                TestSignalType.RIGHT_CHANNEL_ID -> {
                    val sample = sin(phase).toFloat() * safeAmp
                    phase += 2.0 * PI * 440.0 / sr
                    if (phase >= 2.0 * PI) phase -= 2.0 * PI
                    left = 0f; right = sample
                }
                TestSignalType.POLARITY_IN_PHASE -> {
                    val sample = sin(phase).toFloat() * safeAmp
                    phase += 2.0 * PI * 180.0 / sr
                    if (phase >= 2.0 * PI) phase -= 2.0 * PI
                    left = sample; right = sample
                }
                TestSignalType.POLARITY_OUT_OF_PHASE -> {
                    val sample = sin(phase).toFloat() * safeAmp
                    phase += 2.0 * PI * 180.0 / sr
                    if (phase >= 2.0 * PI) phase -= 2.0 * PI
                    left = sample; right = -sample
                }
            }

            outInterleaved[i] = left
            outInterleaved[i + 1] = right
            i += 2
        }
    }

    fun reset() {
        phase = 0.0
        sweepElapsedSec = 0.0
    }
}
