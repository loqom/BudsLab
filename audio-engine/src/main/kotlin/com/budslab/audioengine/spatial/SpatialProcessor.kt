package com.budslab.audioengine.spatial

import com.budslab.audioengine.filters.BiquadFilter
import com.budslab.domain.model.FilterType
import com.budslab.domain.model.SpatialConfig

/**
 * Stereo & Spatial Processing:
 * - Mid-Side width & balance
 * - Natural headphone crossfeed (low-passed cross-channel blend)
 * - Left/Right balance
 * - Optional subtle early-reflection ambience / reverb
 */
class SpatialProcessor(private var sampleRateHz: Int = 48000) {
    private var config = SpatialConfig()
    private val crossfeedLpL = BiquadFilter()
    private val crossfeedLpR = BiquadFilter()

    // Simple fixed-size circular delay line for optional ambience/reverb (zero allocations in callback)
    private val delaySize = 4096
    private val delayL = FloatArray(delaySize)
    private val delayR = FloatArray(delaySize)
    private var writeIdx = 0

    fun configure(newConfig: SpatialConfig, sr: Int) {
        config = newConfig
        sampleRateHz = sr
        crossfeedLpL.setParameters(FilterType.LOW_PASS, 750f, 0f, 0.707f, sr, newConfig.enabled && newConfig.crossfeedAmount > 0.01f)
        crossfeedLpR.setParameters(FilterType.LOW_PASS, 750f, 0f, 0.707f, sr, newConfig.enabled && newConfig.crossfeedAmount > 0.01f)
    }

    fun processStereo(left: Float, right: Float): Pair<Float, Float> {
        if (!config.enabled) return left to right

        // Mid-Side encoding
        var mid = 0.5f * (left + right)
        var side = 0.5f * (left - right)

        // Stereo width + Mid/Side balance
        val width = config.stereoWidth.coerceIn(0f, 2.0f)
        val msBal = config.midSideBalance.coerceIn(-1f, 1f)
        val midGain = if (msBal > 0f) 1f - msBal * 0.5f else 1f
        val sideGain = width * (if (msBal < 0f) 1f + msBal * 0.5f else 1f)

        mid *= midGain
        side *= sideGain

        var outL = mid + side
        var outR = mid - side

        // Crossfeed
        val cf = config.crossfeedAmount.coerceIn(0f, 0.6f) * 0.35f
        if (cf > 0.001f) {
            val crossR = crossfeedLpL.processSample(outR) * cf
            val crossL = crossfeedLpR.processSample(outL) * cf
            outL = outL * (1f - cf * 0.5f) + crossR
            outR = outR * (1f - cf * 0.5f) + crossL
        }

        // Optional Virtual Ambience / Reverb
        val ambMix = (if (config.reverbEnabled) config.reverbMix else 0f) + config.virtualAmbience * 0.15f
        if (ambMix > 0.005f) {
            val tap1 = (writeIdx - 720 + delaySize) % delaySize
            val tap2 = (writeIdx - 1480 + delaySize) % delaySize
            val tap3 = (writeIdx - 2310 + delaySize) % delaySize

            val wetL = (delayL[tap1] * 0.5f + delayR[tap2] * 0.3f + delayL[tap3] * 0.2f)
            val wetR = (delayR[tap1] * 0.5f + delayL[tap2] * 0.3f + delayR[tap3] * 0.2f)

            delayL[writeIdx] = outL + wetR * 0.25f
            delayR[writeIdx] = outR + wetL * 0.25f
            writeIdx = (writeIdx + 1) % delaySize

            outL += wetL * ambMix.coerceIn(0f, 0.45f)
            outR += wetR * ambMix.coerceIn(0f, 0.45f)
        }

        // L/R Balance
        val bal = config.lrBalance.coerceIn(-1f, 1f)
        if (bal > 0f) outL *= (1f - bal) else if (bal < 0f) outR *= (1f + bal)

        return outL to outR
    }

    fun reset() {
        crossfeedLpL.reset(); crossfeedLpR.reset()
        delayL.fill(0f); delayR.fill(0f)
        writeIdx = 0
    }
}
