package com.budslab.audioengine.dsp

import com.budslab.audioengine.filters.BiquadFilter
import com.budslab.core.common.AudioFormatters
import com.budslab.domain.model.EqConfig
import com.budslab.domain.model.FilterType
import kotlin.math.ln
import kotlin.math.exp

/**
 * Combines Preamp/Auto-Headroom, Parametric EQ, and 20-Band Graphic EQ
 * with independent Left/Right channel processing.
 */
class EqualizerBank(private var sampleRateHz: Int = 48000) {
    private val leftGraphic = Array(20) { BiquadFilter() }
    private val rightGraphic = Array(20) { BiquadFilter() }
    private val leftParametric = Array(8) { BiquadFilter() }
    private val rightParametric = Array(8) { BiquadFilter() }

    private var preampLinear = 1.0f
    private var targetPreampLinear = 1.0f
    private var enabled = true

    fun configure(config: EqConfig, sr: Int, immediate: Boolean = false) {
        sampleRateHz = sr
        enabled = config.enabled

        var maxPositiveBoost = 0f
        config.graphicBands.take(20).forEachIndexed { idx, band ->
            if (band.gainDb > maxPositiveBoost) maxPositiveBoost = band.gainDb
            leftGraphic[idx].setParameters(
                FilterType.PEAKING, band.frequencyHz, band.gainDb, band.q, sr, config.enabled, immediate
            )
            val rightBand = if (config.independentChannels && idx < config.rightGraphicBands.size) {
                config.rightGraphicBands[idx]
            } else {
                band
            }
            rightGraphic[idx].setParameters(
                FilterType.PEAKING, rightBand.frequencyHz, rightBand.gainDb, rightBand.q, sr, config.enabled, immediate
            )
        }

        for (i in 0 until 8) {
            val f = config.parametricFilters.getOrNull(i)
            if (f != null && config.enabled) {
                if (f.enabled && f.gainDb > 0f) maxPositiveBoost += f.gainDb * 0.5f
                leftParametric[i].setParameters(f.type, f.frequencyHz, f.gainDb, f.q, sr, f.enabled, immediate)
                rightParametric[i].setParameters(f.type, f.frequencyHz, f.gainDb, f.q, sr, f.enabled, immediate)
            } else {
                leftParametric[i].setParameters(FilterType.PEAKING, 1000f, 0f, 1f, sr, false, immediate)
                rightParametric[i].setParameters(FilterType.PEAKING, 1000f, 0f, 1f, sr, false, immediate)
            }
        }

        val autoHeadroomDb = if (config.autoHeadroom && config.enabled) {
            -maxPositiveBoost.coerceIn(0f, 12f) * 0.5f
        } else {
            0f
        }
        // Avoid double-attenuation when preset already specifies negative preamp alongside autoHeadroom
        val effectivePreampDb = if (config.autoHeadroom && config.enabled) {
            minOf(config.preampDb, autoHeadroomDb).coerceIn(-18f, 12f)
        } else {
            config.preampDb.coerceIn(-18f, 12f)
        }
        targetPreampLinear = AudioFormatters.dbToLinear(effectivePreampDb)
        if (immediate) preampLinear = targetPreampLinear
    }

    fun processLeft(sample: Float): Float {
        preampLinear += (targetPreampLinear - preampLinear) * 0.05f
        if (!enabled) return sample
        var s = sample * preampLinear
        for (f in leftParametric) s = f.processSample(s)
        for (f in leftGraphic) s = f.processSample(s)
        return s
    }

    fun processRight(sample: Float): Float {
        if (!enabled) return sample
        var s = sample * preampLinear
        for (f in rightParametric) s = f.processSample(s)
        for (f in rightGraphic) s = f.processSample(s)
        return s
    }

    fun reset() {
        leftGraphic.forEach { it.reset() }
        rightGraphic.forEach { it.reset() }
        leftParametric.forEach { it.reset() }
        rightParametric.forEach { it.reset() }
    }

    /**
     * Computes 96-point logarithmic frequency response curve (20 Hz to 20 kHz) for UI visualization.
     */
    fun computeResponseCurve(config: EqConfig, sr: Int = sampleRateHz, points: Int = 96): List<Pair<Float, Float>> {
        if (!config.enabled) {
            return List(points) { i ->
                val t = i.toFloat() / (points - 1)
                val f = 20f * exp(t * ln(1000.0)).toFloat()
                f to 0f
            }
        }
        val tempGraphic = config.graphicBands.map { band ->
            BiquadFilter().apply {
                setParameters(FilterType.PEAKING, band.frequencyHz, band.gainDb, band.q, sr, true, immediate = true)
            }
        }
        val tempParametric = config.parametricFilters.filter { it.enabled }.map { pf ->
            BiquadFilter().apply {
                setParameters(pf.type, pf.frequencyHz, pf.gainDb, pf.q, sr, true, immediate = true)
            }
        }
        val minLog = ln(20.0)
        val maxLog = ln(20000.0)
        return List(points) { i ->
            val f = exp(minLog + (maxLog - minLog) * i / (points - 1)).toFloat()
            var totalDb = config.preampDb
            tempGraphic.forEach { totalDb += it.magnitudeDbAt(f, sr) }
            tempParametric.forEach { totalDb += it.magnitudeDbAt(f, sr) }
            f to totalDb.coerceIn(-20f, 20f)
        }
    }
}
