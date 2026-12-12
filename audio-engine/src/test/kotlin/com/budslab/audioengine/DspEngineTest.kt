package com.budslab.audioengine

import com.budslab.audioengine.analysis.SignalGenerator
import com.budslab.audioengine.analysis.TestSignalType
import com.budslab.audioengine.dsp.DspPipeline
import com.budslab.audioengine.dynamics.DynamicsProcessor
import com.budslab.audioengine.filters.BiquadFilter
import com.budslab.audioengine.spatial.SpatialProcessor
import com.budslab.domain.model.DynamicsConfig
import com.budslab.domain.model.FilterType
import com.budslab.domain.model.SoundProfile
import com.budslab.domain.model.SpatialConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

class DspEngineTest {

    @Test
    fun `biquad peaking filter boosts target frequency and leaves far frequencies near 0dB`() {
        val filter = BiquadFilter()
        filter.setParameters(FilterType.PEAKING, 1000f, 6.0f, 1.5f, 48000, isEnabled = true, immediate = true)
        val at1k = filter.magnitudeDbAt(1000f, 48000)
        val at50 = filter.magnitudeDbAt(50f, 48000)
        assertEquals(6.0f, at1k, 0.2f)
        assertEquals(0.0f, at50, 0.25f)
    }

    @Test
    fun `biquad notch filter attenuates target frequency`() {
        val filter = BiquadFilter()
        filter.setParameters(FilterType.NOTCH, 2000f, 0f, 4.0f, 48000, isEnabled = true, immediate = true)
        val at2k = filter.magnitudeDbAt(2000f, 48000)
        assertTrue("Expected deep notch attenuation, got $at2k", at2k < -30f)
    }

    @Test
    fun `limiter enforces ceiling on hot synthetic signal`() {
        val dynamics = DynamicsProcessor(48000)
        dynamics.configure(
            DynamicsConfig(
                compressorEnabled = false,
                multibandEnabled = false,
                softClipperEnabled = false,
                limiterEnabled = true,
                limiterCeilingDb = -1.0f,
                limiterReleaseMs = 30f
            ),
            48000
        )
        // Ceiling -1.0 dB ~ 0.89125 linear
        var maxPeak = 0f
        for (i in 0 until 4096) {
            val hot = sin(2.0 * PI * 440.0 * i / 48000.0).toFloat() * 2.5f
            val (l, r) = dynamics.processStereo(hot, hot)
            assertTrue(l.isFinite() && r.isFinite())
            if (abs(l) > maxPeak) maxPeak = abs(l)
        }
        assertTrue("Limiter exceeded ceiling: $maxPeak", maxPeak <= 0.90f)
    }

    @Test
    fun `spatial width zero collapses stereo to mono`() {
        val spatial = SpatialProcessor(48000)
        spatial.configure(
            SpatialConfig(
                enabled = true,
                stereoWidth = 0f,
                crossfeedAmount = 0f,
                virtualAmbience = 0f,
                reverbEnabled = false,
                lrBalance = 0f
            ),
            48000
        )
        val (l, r) = spatial.processStereo(0.8f, -0.2f)
        assertEquals(l, r, 1e-5f)
        assertEquals(0.3f, l, 1e-5f)
    }

    @Test
    fun `dsp pipeline bypass leaves input signal intact`() {
        val pipeline = DspPipeline(48000)
        pipeline.configure(SoundProfile(masterBypass = true), 48000, immediate = true)
        val input = FloatArray(1024) { idx -> sin(2.0 * PI * 1000.0 * (idx / 2) / 48000.0).toFloat() * 0.5f }
        val copy = input.copyOf()
        pipeline.processInterleavedStereo(copy)
        for (i in input.indices) {
            assertEquals(input[i], copy[i], 1e-5f)
        }
    }

    @Test
    fun `dsp pipeline produces finite non-clipping output on full mix`() {
        val pipeline = DspPipeline(48000)
        pipeline.configure(SoundProfile(masterBypass = false), 48000, immediate = true)
        val gen = SignalGenerator(48000)
        val buf = FloatArray(2048)
        gen.fillStereoBuffer(buf, TestSignalType.PINK_NOISE, 440f, 0.3f)
        pipeline.processInterleavedStereo(buf)

        for (sample in buf) {
            assertTrue("Non-finite sample detected", sample.isFinite())
            assertTrue("Sample exceeded +/-1.0: $sample", abs(sample) <= 1.0f)
        }
        assertFalse("Unexpected clipping on safe pink noise", pipeline.latestMetrics.isClipping)
    }
}
