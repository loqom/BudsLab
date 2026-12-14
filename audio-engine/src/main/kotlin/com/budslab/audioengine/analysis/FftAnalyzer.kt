package com.budslab.audioengine.analysis

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Reusable holder for instantaneous frequency-band energies (0..1) without heap allocations.
 */
class BandEnergySnapshot(
    var bass: Float = 0f,
    var mid: Float = 0f,
    var treble: Float = 0f
)

/**
 * In-place Radix-2 Cooley-Tukey FFT analyzer (1024 points) producing:
 * - 64 log-spaced smoothed spectrum bars for UI visualization
 * - Sample-rate-aware instantaneous Bass (20-250 Hz), Mid (250-4000 Hz),
 *   and Treble (4000-16000 Hz) band energies.
 */
class FftAnalyzer(private val fftSize: Int = 1024) {
    private val re = FloatArray(fftSize)
    private val im = FloatArray(fftSize)
    private val window = FloatArray(fftSize) { i ->
        (0.5 * (1.0 - cos(2.0 * PI * i / (fftSize - 1)))).toFloat()
    }
    private val ring = FloatArray(fftSize)
    private var ringIdx = 0
    private val outputBars = FloatArray(64)

    fun pushSample(monoSample: Float) {
        ring[ringIdx] = monoSample
        ringIdx = (ringIdx + 1) % fftSize
    }

    fun analyze(sampleRateHz: Int, outBands: BandEnergySnapshot): FloatArray {
        for (i in 0 until fftSize) {
            val idx = (ringIdx + i) % fftSize
            re[i] = ring[idx] * window[i]
            im[i] = 0f
        }
        fft(re, im)

        val half = fftSize / 2
        val minBin = 1f
        val maxBin = (half - 1).toFloat()
        val logMin = ln(minBin.toDouble())
        val logMax = ln(maxBin.toDouble())

        for (b in 0 until 64) {
            val startF = kotlin.math.exp(logMin + (logMax - logMin) * b / 64.0).toInt().coerceIn(1, half - 1)
            val endF = kotlin.math.exp(logMin + (logMax - logMin) * (b + 1) / 64.0).toInt().coerceIn(startF, half - 1)
            var peak = 0f
            for (k in startF..endF) {
                val mag = sqrt(re[k] * re[k] + im[k] * im[k]) / (fftSize * 0.25f)
                if (mag > peak) peak = mag
            }
            val dbNorm = ((20.0 * log10((peak + 1e-6).toDouble()) + 60.0) / 60.0).toFloat().coerceIn(0f, 1f)
            outputBars[b] = outputBars[b] * 0.65f + dbNorm * 0.35f
        }

        // Compute unbiased, sample-rate-aware band energies directly from FFT bins
        val binHz = sampleRateHz.coerceAtLeast(8000).toFloat() / fftSize.toFloat()
        val normScale = fftSize * 0.25f
        var bassSq = 0.0
        var midSq = 0.0
        var trebleSq = 0.0

        for (k in 1 until half) {
            val freq = k * binHz
            val mag = (sqrt(re[k] * re[k] + im[k] * im[k]) / normScale).toDouble()
            val power = mag * mag
            when {
                freq in 20f..250f -> bassSq += power
                freq > 250f && freq <= 4000f -> midSq += power
                freq > 4000f && freq <= 16000f -> trebleSq += power
            }
        }

        outBands.bass = powerToNormalizedDb(bassSq)
        outBands.mid = powerToNormalizedDb(midSq)
        outBands.treble = powerToNormalizedDb(trebleSq)

        return outputBars.copyOf()
    }

    private fun powerToNormalizedDb(powerSum: Double): Float {
        val rms = sqrt(powerSum)
        return ((20.0 * log10(rms + 1e-6) + 60.0) / 60.0).toFloat().coerceIn(0f, 1f)
    }

    private fun fft(x: FloatArray, y: FloatArray) {
        val n = x.size
        var j = 0
        for (i in 1 until n) {
            var bit = n shr 1
            while (j and bit != 0) {
                j = j xor bit
                bit = bit shr 1
            }
            j = j xor bit
            if (i < j) {
                val tx = x[i]; x[i] = x[j]; x[j] = tx
                val ty = y[i]; y[i] = y[j]; y[j] = ty
            }
        }
        var len = 2
        while (len <= n) {
            val ang = -2.0 * PI / len
            val wlenRe = cos(ang).toFloat()
            val wlenIm = sin(ang).toFloat()
            var i = 0
            while (i < n) {
                var wRe = 1.0f
                var wIm = 0.0f
                for (k in 0 until len / 2) {
                    val uRe = x[i + k]
                    val uIm = y[i + k]
                    val vRe = x[i + k + len / 2] * wRe - y[i + k + len / 2] * wIm
                    val vIm = x[i + k + len / 2] * wIm + y[i + k + len / 2] * wRe
                    x[i + k] = uRe + vRe
                    y[i + k] = uIm + vIm
                    x[i + k + len / 2] = uRe - vRe
                    y[i + k + len / 2] = uIm - vIm
                    val nextWRe = wRe * wlenRe - wIm * wlenIm
                    wIm = wRe * wlenIm + wIm * wlenRe
                    wRe = nextWRe
                }
                i += len
            }
            len = len shl 1
        }
    }
}
