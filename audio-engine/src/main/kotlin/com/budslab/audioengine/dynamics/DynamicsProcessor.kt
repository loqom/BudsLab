package com.budslab.audioengine.dynamics

import com.budslab.audioengine.filters.BiquadFilter
import com.budslab.core.common.AudioFormatters
import com.budslab.domain.model.DynamicsConfig
import com.budslab.domain.model.FilterType
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.tanh

/**
 * Broadband & 3-Band Multiband Compressor + Peak Limiter + Soft Clipper.
 */
class DynamicsProcessor(private var sampleRateHz: Int = 48000) {
    private var config = DynamicsConfig()

    // Broadband envelope
    private var compEnvDb = -60f
    private var limiterGain = 1.0f
    var lastGainReductionDb: Float = 0f
        private set

    // Multiband crossover filters
    private val lowLpL = BiquadFilter()
    private val lowLpR = BiquadFilter()
    private val highHpL = BiquadFilter()
    private val highHpR = BiquadFilter()
    private var lowEnvDb = -60f
    private var midEnvDb = -60f
    private var highEnvDb = -60f

    fun configure(newConfig: DynamicsConfig, sr: Int) {
        config = newConfig
        sampleRateHz = sr
        lowLpL.setParameters(FilterType.LOW_PASS, 180f, 0f, 0.707f, sr, newConfig.multibandEnabled)
        lowLpR.setParameters(FilterType.LOW_PASS, 180f, 0f, 0.707f, sr, newConfig.multibandEnabled)
        highHpL.setParameters(FilterType.HIGH_PASS, 3500f, 0f, 0.707f, sr, newConfig.multibandEnabled)
        highHpR.setParameters(FilterType.HIGH_PASS, 3500f, 0f, 0.707f, sr, newConfig.multibandEnabled)
    }

    fun processStereo(left: Float, right: Float): Pair<Float, Float> {
        var l = left
        var r = right
        var totalGrDb = 0f

        if (config.multibandEnabled) {
            val lowL = lowLpL.processSample(l)
            val lowR = lowLpR.processSample(r)
            val highL = highHpL.processSample(l)
            val highR = highHpR.processSample(r)
            val midL = l - lowL - highL
            val midR = r - lowR - highR

            val (gLow, envL) = computeBandGain(maxOf(abs(lowL), abs(lowR)), lowEnvDb, config.lowBandThresholdDb, config.lowBandRatio, 15f, 140f)
            lowEnvDb = envL
            val (gMid, envM) = computeBandGain(maxOf(abs(midL), abs(midR)), midEnvDb, config.midBandThresholdDb, config.midBandRatio, 10f, 100f)
            midEnvDb = envM
            val (gHigh, envH) = computeBandGain(maxOf(abs(highL), abs(highR)), highEnvDb, config.highBandThresholdDb, config.highBandRatio, 6f, 80f)
            highEnvDb = envH

            l = lowL * gLow + midL * gMid + highL * gHigh
            r = lowR * gLow + midR * gMid + highR * gHigh
        }

        if (config.compressorEnabled) {
            val peak = maxOf(abs(l), abs(r))
            val (gain, nextEnv, grDb) = computeCompressorGain(
                peak = peak,
                prevEnvDb = compEnvDb,
                thresholdDb = config.thresholdDb,
                ratio = config.ratio,
                kneeDb = config.kneeDb,
                attackMs = config.attackMs,
                releaseMs = config.releaseMs
            )
            compEnvDb = nextEnv
            totalGrDb += grDb
            val makeup = AudioFormatters.dbToLinear(config.makeupGainDb)
            l *= gain * makeup
            r *= gain * makeup
        }

        if (config.softClipperEnabled) {
            l = softClip(l)
            r = softClip(r)
        }

        if (config.limiterEnabled) {
            val ceiling = AudioFormatters.dbToLinear(config.limiterCeilingDb.coerceIn(-6f, -0.05f))
            val peak = maxOf(abs(l), abs(r))
            val targetGain = if (peak > ceiling && peak > 1e-7f) ceiling / peak else 1.0f
            val releaseCoeff = exp(-1.0 / ((config.limiterReleaseMs / 1000.0) * sampleRateHz)).toFloat()
            limiterGain = if (targetGain < limiterGain) {
                targetGain
            } else {
                limiterGain * releaseCoeff + targetGain * (1f - releaseCoeff)
            }
            if (limiterGain < 0.999f) {
                totalGrDb += AudioFormatters.linearToDb(limiterGain)
            }
            l = (l * limiterGain).coerceIn(-ceiling, ceiling)
            r = (r * limiterGain).coerceIn(-ceiling, ceiling)
        }

        lastGainReductionDb = totalGrDb
        return l to r
    }

    private fun computeBandGain(
        peak: Float,
        prevEnvDb: Float,
        thresholdDb: Float,
        ratio: Float,
        attackMs: Float,
        releaseMs: Float
    ): Pair<Float, Float> {
        val (g, env, _) = computeCompressorGain(peak, prevEnvDb, thresholdDb, ratio, 3f, attackMs, releaseMs)
        return g to env
    }

    private fun computeCompressorGain(
        peak: Float,
        prevEnvDb: Float,
        thresholdDb: Float,
        ratio: Float,
        kneeDb: Float,
        attackMs: Float,
        releaseMs: Float
    ): Triple<Float, Float, Float> {
        val inputDb = AudioFormatters.linearToDb(peak)
        val attackCoeff = exp(-1.0 / ((attackMs.coerceAtLeast(0.5f) / 1000.0) * sampleRateHz)).toFloat()
        val releaseCoeff = exp(-1.0 / ((releaseMs.coerceAtLeast(5f) / 1000.0) * sampleRateHz)).toFloat()
        val envDb = if (inputDb > prevEnvDb) {
            prevEnvDb * attackCoeff + inputDb * (1f - attackCoeff)
        } else {
            prevEnvDb * releaseCoeff + inputDb * (1f - releaseCoeff)
        }

        val safeRatio = ratio.coerceAtLeast(1.0f)
        val halfKnee = kneeDb.coerceAtLeast(0f) / 2f
        val overDb = envDb - thresholdDb

        val grDb = when {
            overDb <= -halfKnee -> 0f
            halfKnee > 0f && overDb < halfKnee -> {
                val x = overDb + halfKnee
                -((1f - 1f / safeRatio) * x * x) / (2f * kneeDb)
            }
            else -> -overDb * (1f - 1f / safeRatio)
        }

        return Triple(AudioFormatters.dbToLinear(grDb), envDb, grDb)
    }

    private fun softClip(x: Float): Float {
        return if (abs(x) <= 0.85f) x else tanh(x.toDouble()).toFloat()
    }

    fun reset() {
        compEnvDb = -60f
        lowEnvDb = -60f
        midEnvDb = -60f
        highEnvDb = -60f
        limiterGain = 1.0f
        lastGainReductionDb = 0f
        lowLpL.reset(); lowLpR.reset()
        highHpL.reset(); highHpR.reset()
    }
}
