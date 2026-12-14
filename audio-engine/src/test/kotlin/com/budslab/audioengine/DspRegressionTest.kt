package com.budslab.audioengine

import com.budslab.audioengine.dsp.DspPipeline
import com.budslab.domain.model.BassConfig
import com.budslab.domain.model.DynamicsConfig
import com.budslab.domain.model.EqConfig
import com.budslab.domain.model.FilterType
import com.budslab.domain.model.ParametricFilter
import com.budslab.domain.model.SoundProfile
import com.budslab.domain.model.SpatialConfig
import com.budslab.domain.model.VocalConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.sqrt

class DspRegressionTest {

    private fun generateSineStereo(freqHz: Double, sampleRate: Int, frames: Int, amplitude: Float = 0.25f): FloatArray {
        val buf = FloatArray(frames * 2)
        for (i in 0 until frames) {
            val s = (sin(2.0 * PI * freqHz * i / sampleRate) * amplitude).toFloat()
            buf[i * 2] = s
            buf[i * 2 + 1] = s
        }
        return buf
    }

    private fun rms(buf: FloatArray, startFrame: Int = 512): Double {
        val startIdx = (startFrame * 2).coerceAtMost(buf.size)
        var sum = 0.0
        var count = 0
        for (i in startIdx until buf.size) {
            sum += (buf[i] * buf[i]).toDouble()
            count++
        }
        return if (count == 0) 0.0 else sqrt(sum / count)
    }

    @Test
    fun `20-band graphic eq boost increases target band energy`() {
        val pipeline = DspPipeline(48000)
        val flatBands = EqConfig.defaultGraphicBands()
        val boostedBands = flatBands.map { if (it.frequencyHz == 80f) it.copy(gainDb = 8f) else it }

        val flatProfile = SoundProfile(
            eq = EqConfig(enabled = true, preampDb = 0f, autoHeadroom = false, graphicBands = flatBands, parametricFilters = emptyList()),
            bass = BassConfig(enabled = false),
            vocal = VocalConfig(enabled = false),
            dynamics = DynamicsConfig(compressorEnabled = false, multibandEnabled = false, softClipperEnabled = false, limiterEnabled = true),
            spatial = SpatialConfig(enabled = false)
        )
        val boostedProfile = flatProfile.copy(eq = flatProfile.eq.copy(graphicBands = boostedBands))

        val sigFlat = generateSineStereo(80.0, 48000, 4096)
        val sigBoost = sigFlat.copyOf()

        pipeline.configure(flatProfile, 48000, immediate = true)
        pipeline.processInterleavedStereo(sigFlat)

        pipeline.configure(boostedProfile, 48000, immediate = true)
        pipeline.processInterleavedStereo(sigBoost)

        assertTrue("80Hz EQ boost should increase RMS (${rms(sigBoost)} vs ${rms(sigFlat)})", rms(sigBoost) > rms(sigFlat) * 1.5)
    }

    @Test
    fun `8-band parametric eq modifies signal at configured frequency`() {
        val pipeline = DspPipeline(48000)
        val baseProfile = SoundProfile(
            eq = EqConfig(enabled = true, preampDb = 0f, autoHeadroom = false, parametricFilters = emptyList()),
            bass = BassConfig(enabled = false),
            vocal = VocalConfig(enabled = false),
            dynamics = DynamicsConfig(compressorEnabled = false, multibandEnabled = false, softClipperEnabled = false, limiterEnabled = true),
            spatial = SpatialConfig(enabled = false)
        )
        val paraProfile = baseProfile.copy(
            eq = baseProfile.eq.copy(
                parametricFilters = listOf(
                    ParametricFilter(0, 2500f, 6.0f, 1.2f, FilterType.PEAKING, enabled = true)
                )
            )
        )

        val sigBase = generateSineStereo(2500.0, 48000, 4096)
        val sigPara = sigBase.copyOf()

        pipeline.configure(baseProfile, 48000, immediate = true)
        pipeline.processInterleavedStereo(sigBase)

        pipeline.configure(paraProfile, 48000, immediate = true)
        pipeline.processInterleavedStereo(sigPara)

        assertTrue("Parametric 2.5kHz boost should increase RMS", rms(sigPara) > rms(sigBase) * 1.4)
    }

    @Test
    fun `individual effect bypass disables bass and vocal processing`() {
        val pipeline = DspPipeline(48000)
        val activeProfile = SoundProfile(
            eq = EqConfig(enabled = false, preampDb = 0f),
            bass = BassConfig(enabled = true, bassDepthDb = 8f, subBassIntensity = 0.9f),
            vocal = VocalConfig(enabled = true, femaleVocalPresence = 0.9f, trebleBrightness = 0.8f),
            dynamics = DynamicsConfig(compressorEnabled = false, multibandEnabled = false, softClipperEnabled = false, limiterEnabled = true),
            spatial = SpatialConfig(enabled = false)
        )
        val bypassedEffectsProfile = activeProfile.copy(
            bass = activeProfile.bass.copy(enabled = false),
            vocal = activeProfile.vocal.copy(enabled = false)
        )

        val sigActive = generateSineStereo(60.0, 48000, 4096)
        val sigBypassed = sigActive.copyOf()

        pipeline.configure(activeProfile, 48000, immediate = true)
        pipeline.processInterleavedStereo(sigActive)

        pipeline.configure(bypassedEffectsProfile, 48000, immediate = true)
        pipeline.processInterleavedStereo(sigBypassed)

        assertTrue("Active bass processor should boost 60Hz more than bypassed", rms(sigActive) > rms(sigBypassed) * 1.25)
    }

    @Test
    fun `sample rate changes are handled safely without NaN or clipping`() {
        val pipeline = DspPipeline(44100)
        val profile = SoundProfile(masterBypass = false)
        pipeline.configure(profile, 44100, immediate = true)

        for (sr in listOf(44100, 48000, 96000, 48000)) {
            pipeline.updateSampleRate(sr)
            val buf = generateSineStereo(1000.0, sr, 2048, amplitude = 0.6f)
            pipeline.processInterleavedStereo(buf)
            assertEquals(sr, pipeline.latestMetrics.sampleRateHz)
            for (s in buf) {
                assertTrue("Non-finite sample at $sr Hz", s.isFinite())
                assertTrue("Sample clipped at $sr Hz: $s", abs(s) <= 1.0f)
            }
            assertFalse("Unexpected clipping at $sr Hz", pipeline.latestMetrics.isClipping)
        }
    }

    @Test
    fun `clipping prevention holds hot boosted signal within safe bounds`() {
        val pipeline = DspPipeline(48000)
        val hotProfile = SoundProfile(
            masterBypass = false,
            eq = EqConfig(
                enabled = true,
                preampDb = 6f,
                autoHeadroom = false,
                graphicBands = EqConfig.defaultGraphicBands().map { it.copy(gainDb = 10f) }
            ),
            bass = BassConfig(enabled = true, bassDepthDb = 12f, subBassIntensity = 1.0f),
            dynamics = DynamicsConfig(compressorEnabled = true, limiterEnabled = true, limiterCeilingDb = -0.2f, softClipperEnabled = true)
        )
        pipeline.configure(hotProfile, 48000, immediate = true)
        val buf = generateSineStereo(80.0, 48000, 4096, amplitude = 0.9f)
        pipeline.processInterleavedStereo(buf)

        for (s in buf) {
            assertTrue("Non-finite sample", s.isFinite())
            assertTrue("Sample exceeded +/-1.0: $s", abs(s) <= 1.0f)
        }
    }
}
