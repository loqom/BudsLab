package com.budslab.audioengine.filters

import com.budslab.domain.model.FilterType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Numerically stable biquad filter (Transposed Direct Form II) with
 * double-precision Audio EQ Cookbook coefficient calculation.
 */
class BiquadFilter {
    private var b0 = 1.0f
    private var b1 = 0.0f
    private var b2 = 0.0f
    private var a1 = 0.0f
    private var a2 = 0.0f

    // Target coefficients for smooth interpolation
    private var tb0 = 1.0f
    private var tb1 = 0.0f
    private var tb2 = 0.0f
    private var ta1 = 0.0f
    private var ta2 = 0.0f

    private var z1 = 0.0f
    private var z2 = 0.0f

    private var enabled = true

    fun setParameters(
        type: FilterType,
        frequencyHz: Float,
        gainDb: Float,
        q: Float,
        sampleRateHz: Int,
        isEnabled: Boolean = true,
        immediate: Boolean = false
    ) {
        enabled = isEnabled
        if (!isEnabled) {
            setIdentity(immediate)
            return
        }

        val sr = sampleRateHz.coerceAtLeast(8000).toDouble()
        val freq = frequencyHz.toDouble().coerceIn(10.0, sr * 0.45)
        val safeQ = q.toDouble().coerceIn(0.1, 18.0)
        val a = 10.0.pow(gainDb.toDouble().coerceIn(-24.0, 24.0) / 40.0)
        val omega = 2.0 * PI * freq / sr
        val sn = sin(omega)
        val cs = cos(omega)
        val alpha = sn / (2.0 * safeQ)

        var nb0 = 1.0
        var nb1 = 0.0
        var nb2 = 0.0
        var na0 = 1.0
        var na1 = 0.0
        var na2 = 0.0

        when (type) {
            FilterType.PEAKING -> {
                nb0 = 1.0 + alpha * a
                nb1 = -2.0 * cs
                nb2 = 1.0 - alpha * a
                na0 = 1.0 + alpha / a
                na1 = -2.0 * cs
                na2 = 1.0 - alpha / a
            }
            FilterType.LOW_SHELF -> {
                val beta = sqrt(a) / safeQ
                nb0 = a * ((a + 1.0) - (a - 1.0) * cs + beta * sn)
                nb1 = 2.0 * a * ((a - 1.0) - (a + 1.0) * cs)
                nb2 = a * ((a + 1.0) - (a - 1.0) * cs - beta * sn)
                na0 = (a + 1.0) + (a - 1.0) * cs + beta * sn
                na1 = -2.0 * ((a - 1.0) + (a + 1.0) * cs)
                na2 = (a + 1.0) + (a - 1.0) * cs - beta * sn
            }
            FilterType.HIGH_SHELF -> {
                val beta = sqrt(a) / safeQ
                nb0 = a * ((a + 1.0) + (a - 1.0) * cs + beta * sn)
                nb1 = -2.0 * a * ((a - 1.0) + (a + 1.0) * cs)
                nb2 = a * ((a + 1.0) + (a - 1.0) * cs - beta * sn)
                na0 = (a + 1.0) - (a - 1.0) * cs + beta * sn
                na1 = 2.0 * ((a - 1.0) - (a + 1.0) * cs)
                na2 = (a + 1.0) - (a - 1.0) * cs - beta * sn
            }
            FilterType.LOW_PASS -> {
                nb0 = (1.0 - cs) / 2.0
                nb1 = 1.0 - cs
                nb2 = (1.0 - cs) / 2.0
                na0 = 1.0 + alpha
                na1 = -2.0 * cs
                na2 = 1.0 - alpha
            }
            FilterType.HIGH_PASS -> {
                nb0 = (1.0 + cs) / 2.0
                nb1 = -(1.0 + cs)
                nb2 = (1.0 + cs) / 2.0
                na0 = 1.0 + alpha
                na1 = -2.0 * cs
                na2 = 1.0 - alpha
            }
            FilterType.NOTCH -> {
                nb0 = 1.0
                nb1 = -2.0 * cs
                nb2 = 1.0
                na0 = 1.0 + alpha
                na1 = -2.0 * cs
                na2 = 1.0 - alpha
            }
            FilterType.BAND_PASS -> {
                nb0 = alpha
                nb1 = 0.0
                nb2 = -alpha
                na0 = 1.0 + alpha
                na1 = -2.0 * cs
                na2 = 1.0 - alpha
            }
        }

        if (na0 == 0.0) na0 = 1.0
        tb0 = (nb0 / na0).toFloat()
        tb1 = (nb1 / na0).toFloat()
        tb2 = (nb2 / na0).toFloat()
        ta1 = (na1 / na0).toFloat()
        ta2 = (na2 / na0).toFloat()

        if (immediate) {
            b0 = tb0; b1 = tb1; b2 = tb2; a1 = ta1; a2 = ta2
        }
    }

    private fun setIdentity(immediate: Boolean) {
        tb0 = 1.0f; tb1 = 0.0f; tb2 = 0.0f; ta1 = 0.0f; ta2 = 0.0f
        if (immediate) {
            b0 = 1.0f; b1 = 0.0f; b2 = 0.0f; a1 = 0.0f; a2 = 0.0f
        }
    }

    fun processSample(input: Float): Float {
        // Smooth coefficient interpolation to prevent zipper noise
        val slew = 0.08f
        b0 += (tb0 - b0) * slew
        b1 += (tb1 - b1) * slew
        b2 += (tb2 - b2) * slew
        a1 += (ta1 - a1) * slew
        a2 += (ta2 - a2) * slew

        val x = if (input.isFinite()) input else 0.0f
        val y = b0 * x + z1
        z1 = b1 * x - a1 * y + z2
        z2 = b2 * x - a2 * y

        // Denormal protection
        if (kotlin.math.abs(z1) < 1e-18f) z1 = 0f
        if (kotlin.math.abs(z2) < 1e-18f) z2 = 0f

        return if (y.isFinite()) y else 0.0f
    }

    fun reset() {
        z1 = 0.0f
        z2 = 0.0f
    }

    /**
     * Exact analytical magnitude response in dB at [freqHz].
     */
    fun magnitudeDbAt(freqHz: Float, sampleRateHz: Int): Float {
        if (!enabled) return 0f
        val omega = 2.0 * PI * freqHz / sampleRateHz.coerceAtLeast(8000)
        val cos1 = cos(omega)
        val sin1 = sin(omega)
        val cos2 = cos(2.0 * omega)
        val sin2 = sin(2.0 * omega)

        val numRe = tb0 + tb1 * cos1 + tb2 * cos2
        val numIm = -(tb1 * sin1 + tb2 * sin2)
        val denRe = 1.0 + ta1 * cos1 + ta2 * cos2
        val denIm = -(ta1 * sin1 + ta2 * sin2)

        val numMagSq = numRe * numRe + numIm * numIm
        val denMagSq = (denRe * denRe + denIm * denIm).coerceAtLeast(1e-24)
        val mag = sqrt(numMagSq / denMagSq).coerceAtLeast(1e-8)
        return (20.0 * log10(mag)).toFloat()
    }
}
