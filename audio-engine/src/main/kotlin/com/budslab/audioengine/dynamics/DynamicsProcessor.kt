package com.budslab.audioengine.dynamics

import com.budslab.audioengine.dsp.StereoFrame
import com.budslab.audioengine.filters.BiquadFilter
import com.budslab.core.common.AudioFormatters
import com.budslab.domain.model.DynamicsConfig
import com.budslab.domain.model.FilterType
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.tanh

/**
 * Broadband & 3-Band Multiband Compressor + Peak Limiter + Soft Clipper.
 * Uses primitive fields and [StereoFrame] to avoid per-frame allocations.
 */
class DynamicsProcessor(private var sampleRateHz: Int = 48000) {
    private var config = DynamicsConfig()

    private var compEnvDb = -60f
    private var limiterGain = 1.0f
    var lastGainReductionDb: Float = 0f
        private set

    private val lowLpL = BiquadFilter()
    private val lowLpR = BiquadFilter()
    private val highHpL = BiquadFilter()
    private val highHpR = BiquadFilter()
    private var lowEnvDb = -60f
    private var midEnvDb = -60f
    private var highEnvDb = -60f

    // Reusable scalar state for envelope computation (zero allocation)
    private var scratchEnvDb = -60f
    private var scratchGrDb = 0f

    // Precomputed coefficients (updated in configure)
    private var compAttackCoeff = 0.99f
    private var compReleaseCoeff = 0.999f
    private var limiterReleaseCoeff = 0.999f
    private var lowAttackCoeff = 0.99f
    private var lowReleaseCoeff = 0.999f
    private var midAttackCoeff = 0.99f
    private var midReleaseCoeff = 0.999f
    private var highAttackCoeff = 0.99f
    private var highReleaseCoeff = 0.999f
    private var makeupLinear = 1.0f
    private var limiterCeilingLinear = 0.966f

    fun configure(newConfig: DynamicsConfig, sr: Int) {
        config = newConfig
        sampleRateHz = sr.coerceAtLeast(8000)
        lowLpL.setParameters(FilterType.LOW_PASS, 180f, 0f, 0.707f, sampleRateHz, newConfig.multibandEnabled)
        lowLpR.setParameters(FilterType.LOW_PASS, 180f, 0f, 0.707f, sampleRateHz, newConfig.multibandEnabled)
        highHpL.setParameters(FilterType.HIGH_PASS, 3500f, 0f, 0.707f, sampleRateHz, newConfig.multibandEnabled)
        highHpR.setParameters(FilterType.HIGH_PASS, 3500f, 0f, 0.707f, sampleRateHz, newConfig.multibandEnabled)

        compAttackCoeff = timeToCoeff(newConfig.attackMs.coerceAtLeast(0.5f))
        compReleaseCoeff = timeToCoeff(newConfig.releaseMs.coerceAtLeast(5f))
        limiterReleaseCoeff = timeToCoeff(newConfig.limiterReleaseMs.coerceAtLeast(5f))
        lowAttackCoeff = timeToCoeff(15f)
        lowReleaseCoeff = timeToCoeff(140f)
        midAttackCoeff = timeToCoeff(10f)
        midReleaseCoeff = timeToCoeff(100f)
        highAttackCoeff = timeToCoeff(6f)
        highReleaseCoeff = timeToCoeff(80f)
        makeupLinear = AudioFormatters.dbToLinear(newConfig.makeupGainDb)
        limiterCeilingLinear = AudioFormatters.dbToLinear(newConfig.limiterCeilingDb.coerceIn(-6f, -0.05f))
    }

    private fun timeToCoeff(ms: Float): Float =
        exp(-1.0 / ((ms / 1000.0) * sampleRateHz)).toFloat()

    fun processFrame(frame: StereoFrame) {
        var l = frame.left
        var r = frame.right
        var totalGrDb = 0f

        if (config.multibandEnabled) {
            val lowL = lowLpL.processSample(l)
            val lowR = lowLpR.processSample(r)
            val highL = highHpL.processSample(l)
            val highR = highHpR.processSample(r)
            val midL = l - lowL - highL
            val midR = r - lowR - highR

            val gLow = computeCompressorGainScalar(maxOf(abs(lowL), abs(lowR)), lowEnvDb, config.lowBandThresholdDb, config.lowBandRatio, 3f, lowAttackCoeff, lowReleaseCoeff)
            lowEnvDb = scratchEnvDb
            val gMid = computeCompressorGainScalar(maxOf(abs(midL), abs(midR)), midEnvDb, config.midBandThresholdDb, config.midBandRatio, 3f, midAttackCoeff, midReleaseCoeff)
            midEnvDb = scratchEnvDb
            val gHigh = computeCompressorGainScalar(maxOf(abs(highL), abs(highR)), highEnvDb, config.highBandThresholdDb, config.highBandRatio, 3f, highAttackCoeff, highReleaseCoeff)
            highEnvDb = scratchEnvDb

            l = lowL * gLow + midL * gMid + highL * gHigh
            r = lowR * gLow + midR * gMid + highR * gHigh
        }

        if (config.compressorEnabled) {
            val peak = maxOf(abs(l), abs(r))
            val gain = computeCompressorGainScalar(
                peak = peak,
                prevEnvDb = compEnvDb,
                thresholdDb = config.thresholdDb,
                ratio = config.ratio,
                kneeDb = config.kneeDb,
                attackCoeff = compAttackCoeff,
                releaseCoeff = compReleaseCoeff
            )
            compEnvDb = scratchEnvDb
            totalGrDb += scratchGrDb
            l *= gain * makeupLinear
            r *= gain * makeupLinear
        }

        if (config.softClipperEnabled) {
            l = softClip(l)
            r = softClip(r)
        }

        if (config.limiterEnabled) {
            val ceiling = limiterCeilingLinear
            val peak = maxOf(abs(l), abs(r))
            val targetGain = if (peak > ceiling && peak > 1e-7f) ceiling / peak else 1.0f
            limiterGain = if (targetGain < limiterGain) {
                targetGain
            } else {
                limiterGain * limiterReleaseCoeff + targetGain * (1f - limiterReleaseCoeff)
            }
            if (limiterGain < 0.999f) {
                totalGrDb += AudioFormatters.linearToDb(limiterGain)
            }
            l = (l * limiterGain).coerceIn(-ceiling, ceiling)
            r = (r * limiterGain).coerceIn(-ceiling, ceiling)
        }

        lastGainReductionDb = totalGrDb
        frame.left = l
        frame.right = r
    }

    private fun computeCompressorGainScalar(
        peak: Float,
        prevEnvDb: Float,
        thresholdDb: Float,
        ratio: Float,
        kneeDb: Float,
        attackCoeff: Float,
        releaseCoeff: Float
    ): Float {
        val inputDb = AudioFormatters.linearToDb(peak)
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

        scratchEnvDb = envDb
        scratchGrDb = grDb
        return AudioFormatters.dbToLinear(grDb)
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
