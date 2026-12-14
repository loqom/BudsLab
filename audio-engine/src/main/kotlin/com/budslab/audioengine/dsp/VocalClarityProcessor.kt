package com.budslab.audioengine.dsp

import com.budslab.audioengine.filters.BiquadFilter
import com.budslab.domain.model.FilterType
import com.budslab.domain.model.VocalConfig
import kotlin.math.abs
import kotlin.math.exp

/**
 * Vocal & Clarity Laboratory DSP:
 * - Male/Female vocal presence shaping
 * - Acoustic instrument & dialogue clarity
 * - Treble brightness & air enhancement
 * - Dynamic De-esser (5.5 - 8.5 kHz sidechain)
 * - Harshness reduction & high-frequency protection
 */
class VocalClarityProcessor(private var sampleRateHz: Int = 48000) {
    private val maleBandL = BiquadFilter()
    private val maleBandR = BiquadFilter()
    private val femaleBandL = BiquadFilter()
    private val femaleBandR = BiquadFilter()
    private val acousticBandL = BiquadFilter()
    private val acousticBandR = BiquadFilter()
    private val harshCutL = BiquadFilter()
    private val harshCutR = BiquadFilter()
    private val trebleShelfL = BiquadFilter()
    private val trebleShelfR = BiquadFilter()
    private val airShelfL = BiquadFilter()
    private val airShelfR = BiquadFilter()

    private val deEssSidechainL = BiquadFilter()
    private val deEssSidechainR = BiquadFilter()
    private val deEssCutL = BiquadFilter()
    private val deEssCutR = BiquadFilter()

    private var config = VocalConfig()
    private var sibilanceEnv = 0f
    private var sibilanceCoeff = 0.998f
    private var lastDeEssCutDb = 0f
    private var deEssUpdateCounter = 0

    fun configure(newConfig: VocalConfig, sr: Int) {
        config = newConfig
        sampleRateHz = sr.coerceAtLeast(8000)
        val active = newConfig.enabled
        sibilanceCoeff = exp(-1.0 / (0.015 * sampleRateHz)).toFloat()

        val maleDb = (newConfig.maleVocalPresence * 4.5f).coerceIn(0f, 5f)
        val femaleDb = (newConfig.femaleVocalPresence * 4.5f + newConfig.dialogueClarity * 1.5f).coerceIn(0f, 6f)
        val acousticDb = (newConfig.acousticClarity * 3.5f).coerceIn(0f, 4f)
        val harshDb = -(newConfig.harshnessReduction * 4.0f).coerceIn(0f, 5f)
        val trebleDb = (newConfig.trebleBrightness * 4.0f).coerceIn(0f, 5f)
        val airDb = (newConfig.airEnhancement * 4.5f).coerceIn(0f, 5f)

        maleBandL.setParameters(FilterType.PEAKING, 1600f, maleDb, 1.2f, sr, active)
        maleBandR.setParameters(FilterType.PEAKING, 1600f, maleDb, 1.2f, sr, active)

        femaleBandL.setParameters(FilterType.PEAKING, 3200f, femaleDb, 1.1f, sr, active)
        femaleBandR.setParameters(FilterType.PEAKING, 3200f, femaleDb, 1.1f, sr, active)

        acousticBandL.setParameters(FilterType.PEAKING, 2200f, acousticDb, 1.3f, sr, active)
        acousticBandR.setParameters(FilterType.PEAKING, 2200f, acousticDb, 1.3f, sr, active)

        harshCutL.setParameters(FilterType.PEAKING, 4300f, harshDb, 2.2f, sr, active)
        harshCutR.setParameters(FilterType.PEAKING, 4300f, harshDb, 2.2f, sr, active)

        trebleShelfL.setParameters(FilterType.HIGH_SHELF, 7500f, trebleDb, 0.7f, sr, active)
        trebleShelfR.setParameters(FilterType.HIGH_SHELF, 7500f, trebleDb, 0.7f, sr, active)

        airShelfL.setParameters(FilterType.HIGH_SHELF, 12500f, airDb, 0.7f, sr, active)
        airShelfR.setParameters(FilterType.HIGH_SHELF, 12500f, airDb, 0.7f, sr, active)

        deEssSidechainL.setParameters(FilterType.BAND_PASS, 6800f, 0f, 2.0f, sr, active)
        deEssSidechainR.setParameters(FilterType.BAND_PASS, 6800f, 0f, 2.0f, sr, active)
    }

    fun processFrame(frame: StereoFrame) {
        if (!config.enabled) return

        var l = maleBandL.processSample(frame.left)
        var r = maleBandR.processSample(frame.right)

        l = femaleBandL.processSample(l)
        r = femaleBandR.processSample(r)

        l = acousticBandL.processSample(l)
        r = acousticBandR.processSample(r)

        l = harshCutL.processSample(l)
        r = harshCutR.processSample(r)

        l = trebleShelfL.processSample(l)
        r = trebleShelfR.processSample(r)

        l = airShelfL.processSample(l)
        r = airShelfR.processSample(r)

        // Dynamic De-Esser (throttled coefficient updates to avoid per-sample trig overhead)
        if (config.deEsserAmount > 0.01f) {
            val sibL = abs(deEssSidechainL.processSample(l))
            val sibR = abs(deEssSidechainR.processSample(r))
            val peakSib = maxOf(sibL, sibR)
            sibilanceEnv = sibilanceEnv * sibilanceCoeff + peakSib * (1f - sibilanceCoeff)

            if (++deEssUpdateCounter >= 32) {
                deEssUpdateCounter = 0
                val excess = (sibilanceEnv - 0.08f).coerceAtLeast(0f)
                val cutDb = -(excess * 24f * config.deEsserAmount).coerceIn(0f, 8f)
                if (abs(cutDb - lastDeEssCutDb) > 0.15f) {
                    lastDeEssCutDb = cutDb
                    deEssCutL.setParameters(FilterType.PEAKING, 6800f, cutDb, 2.2f, sampleRateHz, true)
                    deEssCutR.setParameters(FilterType.PEAKING, 6800f, cutDb, 2.2f, sampleRateHz, true)
                }
            }
            l = deEssCutL.processSample(l)
            r = deEssCutR.processSample(r)
        }

        frame.left = l
        frame.right = r
    }

    fun reset() {
        maleBandL.reset(); maleBandR.reset()
        femaleBandL.reset(); femaleBandR.reset()
        acousticBandL.reset(); acousticBandR.reset()
        harshCutL.reset(); harshCutR.reset()
        trebleShelfL.reset(); trebleShelfR.reset()
        airShelfL.reset(); airShelfR.reset()
        deEssSidechainL.reset(); deEssSidechainR.reset()
        deEssCutL.reset(); deEssCutR.reset()
        sibilanceEnv = 0f
    }
}
