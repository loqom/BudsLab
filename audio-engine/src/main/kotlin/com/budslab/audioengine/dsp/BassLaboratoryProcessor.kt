package com.budslab.audioengine.dsp

import com.budslab.audioengine.filters.BiquadFilter
import com.budslab.core.common.AudioFormatters
import com.budslab.domain.model.BassConfig
import com.budslab.domain.model.FilterType
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.tanh

/**
 * Bass Laboratory DSP:
 * 1. Crossover low-pass separation
 * 2. Sub-bass shelf boost
 * 3. Psychoacoustic harmonic bass synthesis (2nd & 3rd harmonics for small earbud drivers)
 * 4. Dynamic bass envelope follower
 * 5. Bass punch transient emphasis & warmth saturation
 * 6. Mid-bass mud reduction (~210 Hz cut)
 */
class BassLaboratoryProcessor(private var sampleRateHz: Int = 48000) {
    private val subShelfL = BiquadFilter()
    private val subShelfR = BiquadFilter()
    private val midMudCutL = BiquadFilter()
    private val midMudCutR = BiquadFilter()
    private val crossoverLpL = BiquadFilter()
    private val crossoverLpR = BiquadFilter()
    private val harmonicBpL = BiquadFilter()
    private val harmonicBpR = BiquadFilter()

    private var config = BassConfig()
    private var env = 0f
    private var envCoeff = 0.999f
    private var fastTransientEnv = 0f
    private var slowTransientEnv = 0f
    private var fastCoeff = 0.9f
    private var slowCoeff = 0.995f

    fun configure(newConfig: BassConfig, sr: Int) {
        config = newConfig
        sampleRateHz = sr.coerceAtLeast(8000)
        val active = newConfig.enabled

        envCoeff = exp(-1.0 / (0.04 * sampleRateHz)).toFloat()
        fastCoeff = exp(-1.0 / (0.004 * sampleRateHz)).toFloat()
        slowCoeff = exp(-1.0 / (0.045 * sampleRateHz)).toFloat()

        val subBoostDb = (newConfig.subBassIntensity * 6.0f + newConfig.bassDepthDb * 0.55f).coerceIn(0f, 11f)
        subShelfL.setParameters(FilterType.LOW_SHELF, newConfig.crossoverHz * 0.7f, subBoostDb, 0.75f, sampleRateHz, active)
        subShelfR.setParameters(FilterType.LOW_SHELF, newConfig.crossoverHz * 0.7f, subBoostDb, 0.75f, sampleRateHz, active)

        midMudCutL.setParameters(FilterType.PEAKING, 215f, -newConfig.midBassReductionDb.coerceIn(0f, 8f), 1.3f, sampleRateHz, active)
        midMudCutR.setParameters(FilterType.PEAKING, 215f, -newConfig.midBassReductionDb.coerceIn(0f, 8f), 1.3f, sampleRateHz, active)

        crossoverLpL.setParameters(FilterType.LOW_PASS, newConfig.crossoverHz, 0f, 0.707f, sampleRateHz, active)
        crossoverLpR.setParameters(FilterType.LOW_PASS, newConfig.crossoverHz, 0f, 0.707f, sampleRateHz, active)

        harmonicBpL.setParameters(FilterType.BAND_PASS, newConfig.crossoverHz * 2.0f, 0f, 1.0f, sampleRateHz, active)
        harmonicBpR.setParameters(FilterType.BAND_PASS, newConfig.crossoverHz * 2.0f, 0f, 1.0f, sampleRateHz, active)
    }

    fun processFrame(frame: StereoFrame) {
        if (!config.enabled) return

        var l = subShelfL.processSample(frame.left)
        var r = subShelfR.processSample(frame.right)

        l = midMudCutL.processSample(l)
        r = midMudCutR.processSample(r)

        val lowL = crossoverLpL.processSample(l)
        val lowR = crossoverLpR.processSample(r)

        // Dynamic bass envelope (boosts quieter bass, backs off on loud peaks)
        val level = maxOf(abs(lowL), abs(lowR))
        env = env * envCoeff + level * (1f - envCoeff)
        val dynamicGain = if (config.dynamicResponse > 0f) {
            1f + config.dynamicResponse * 0.45f * (1f - env.coerceIn(0f, 1f))
        } else 1f

        // Harmonic bass synthesis (controlled 2nd/3rd order harmonics of sub-bass)
        val harmAmount = config.harmonicIntensity * 0.35f
        val harmL = if (harmAmount > 0.001f) {
            val shaped = tanh((lowL * 2.2f).toDouble()).toFloat() - lowL * 0.8f
            harmonicBpL.processSample(shaped) * harmAmount
        } else 0f
        val harmR = if (harmAmount > 0.001f) {
            val shaped = tanh((lowR * 2.2f).toDouble()).toFloat() - lowR * 0.8f
            harmonicBpR.processSample(shaped) * harmAmount
        } else 0f

        // Bass punch (transient detector: fast envelope minus slow envelope on low band)
        fastTransientEnv = fastTransientEnv * fastCoeff + level * (1f - fastCoeff)
        slowTransientEnv = slowTransientEnv * slowCoeff + level * (1f - slowCoeff)
        val transient = (fastTransientEnv - slowTransientEnv).coerceIn(0f, 0.5f)
        val punchBoost = transient * config.punch * 2.2f
        val punchL = lowL * punchBoost
        val punchR = lowR * punchBoost

        // Warmth (gentle saturation on low band)
        val warmthMix = config.warmth * 0.25f
        val warmL = if (warmthMix > 0.001f) tanh((lowL * 1.5f).toDouble()).toFloat() * warmthMix else 0f
        val warmR = if (warmthMix > 0.001f) tanh((lowR * 1.5f).toDouble()).toFloat() * warmthMix else 0f

        var outL = l + (lowL * (dynamicGain - 1f)) + harmL + punchL + warmL
        var outR = r + (lowR * (dynamicGain - 1f)) + harmR + punchR + warmR

        if (config.bassSafetyLimiter) {
            outL = outL.coerceIn(-1.5f, 1.5f)
            outR = outR.coerceIn(-1.5f, 1.5f)
        }

        frame.left = outL
        frame.right = outR
    }

    fun reset() {
        subShelfL.reset(); subShelfR.reset()
        midMudCutL.reset(); midMudCutR.reset()
        crossoverLpL.reset(); crossoverLpR.reset()
        harmonicBpL.reset(); harmonicBpR.reset()
        env = 0f; fastTransientEnv = 0f; slowTransientEnv = 0f
    }
}
