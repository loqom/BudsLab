package com.budslab.audioengine

import com.budslab.audioengine.analysis.SignalGenerator
import com.budslab.audioengine.analysis.TestSignalType
import com.budslab.audioengine.dsp.DspPipeline
import com.budslab.audioengine.dsp.StereoFrame
import com.budslab.audioengine.dynamics.DynamicsProcessor
import com.budslab.audioengine.filters.BiquadFilter
import com.budslab.audioengine.spatial.SpatialProcessor
import com.budslab.domain.model.BassConfig
import com.budslab.domain.model.DynamicsConfig
import com.budslab.domain.model.EqConfig
import com.budslab.domain.model.FilterType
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
        val frame = StereoFrame()
        var maxPeak = 0f
        for (i in 0 until 4096) {
            val hot = sin(2.0 * PI * 440.0 * i / 48000.0).toFloat() * 2.5f
            frame.left = hot
            frame.right = hot
            dynamics.processFrame(frame)
            assertTrue(frame.left.isFinite() && frame.right.isFinite())
            if (abs(frame.left) > maxPeak) maxPeak = abs(frame.left)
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
        val frame = StereoFrame(0.8f, -0.2f)
        spatial.processFrame(frame)
        assertEquals(frame.left, frame.right, 1e-5f)
        assertEquals(0.3f, frame.left, 1e-5f)
    }

    @Test
    fun `dsp pipeline bypass leaves input signal intact and still updates metrics`() {
        val pipeline = DspPipeline(48000)
        pipeline.configure(SoundProfile(masterBypass = true), 48000, immediate = true)
        val input = FloatArray(1024) { idx -> sin(2.0 * PI * 1000.0 * (idx / 2) / 48000.0).toFloat() * 0.5f }
        val copy = input.copyOf()
        pipeline.processInterleavedStereo(copy)
        for (i in input.indices) {
            assertEquals(input[i], copy[i], 1e-5f)
        }
        assertTrue("Expected metrics peak > -10 dB during bypass", pipeline.latestMetrics.peakLeftDb > -10f)
    }

    @Test
    fun `dsp pipeline applies replaygain attenuation accurately`() {
        val pipeline = DspPipeline(48000)
        val neutralProfile = SoundProfile(
            masterBypass = false,
            eq = EqConfig(enabled = false, preampDb = 0f),
            bass = BassConfig(enabled = false),
            vocal = VocalConfig(enabled = false),
            dynamics = DynamicsConfig(compressorEnabled = false, multibandEnabled = false, softClipperEnabled = false, limiterEnabled = false),
            spatial = SpatialConfig(enabled = false)
        )
        pipeline.configure(neutralProfile, 48000, immediate = true)
        pipeline.setReplayGainDb(-6.0f)

        val buf = FloatArray(512) { idx -> sin(2.0 * PI * 1000.0 * (idx / 2) / 48000.0).toFloat() * 0.8f }
        pipeline.processInterleavedStereo(buf)
        val peak = buf.maxOf { abs(it) }
        // -6 dB is ~0.5012x of 0.8 = ~0.401
        assertEquals(0.401f, peak, 0.02f)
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

    @Test
    fun `dsp pipeline handles sample rate transitions safely`() {
        val pipeline = DspPipeline(44100)
        pipeline.configure(SoundProfile(), 44100, immediate = true)
        val buf44 = FloatArray(512) { idx -> sin(2.0 * PI * 440.0 * (idx / 2) / 44100.0).toFloat() * 0.4f }
        pipeline.processInterleavedStereo(buf44)
        assertEquals(44100, pipeline.latestMetrics.sampleRateHz)

        pipeline.updateSampleRate(96000)
        val buf96 = FloatArray(512) { idx -> sin(2.0 * PI * 440.0 * (idx / 2) / 96000.0).toFloat() * 0.4f }
        pipeline.processInterleavedStereo(buf96)
        assertEquals(96000, pipeline.latestMetrics.sampleRateHz)
        assertTrue(buf96.all { it.isFinite() && abs(it) <= 1.0f })
    }

    @Test
    fun `dsp metrics reflect bass midrange and treble energy accurately`() {
        val pipeline = DspPipeline(48000)
        pipeline.configure(SoundProfile(masterBypass = true), 48000, immediate = true)

        val bassBuf = FloatArray(2048) { idx -> sin(2.0 * PI * 70.0 * (idx / 2) / 48000.0).toFloat() * 0.5f }
        pipeline.processInterleavedStereo(bassBuf)
        val bassSnapshot = pipeline.latestMetrics
        assertTrue("Expected higher bassEnergy than trebleEnergy for 70 Hz tone", bassSnapshot.bassEnergy > bassSnapshot.trebleEnergy)
        assertTrue("Expected significant bassEnergy for 70 Hz tone, got ${bassSnapshot.bassEnergy}", bassSnapshot.bassEnergy > 0.6f)

        val midBuf = FloatArray(2048) { idx -> sin(2.0 * PI * 1000.0 * (idx / 2) / 48000.0).toFloat() * 0.5f }
        pipeline.processInterleavedStereo(midBuf)
        val midSnapshot = pipeline.latestMetrics
        assertTrue("Expected low bassEnergy for 1 kHz midrange tone, got ${midSnapshot.bassEnergy}", midSnapshot.bassEnergy < 0.25f)
        assertTrue("Expected low trebleEnergy for 1 kHz midrange tone, got ${midSnapshot.trebleEnergy}", midSnapshot.trebleEnergy < 0.25f)
        assertTrue("Expected mid-band spectrum peak for 1 kHz tone", midSnapshot.spectrumMagnitudes.max() > 0.1f)

        val trebleBuf = FloatArray(2048) { idx -> sin(2.0 * PI * 9000.0 * (idx / 2) / 48000.0).toFloat() * 0.5f }
        pipeline.processInterleavedStereo(trebleBuf)
        val trebleSnapshot = pipeline.latestMetrics
        assertTrue("Expected higher trebleEnergy than bassEnergy for 9 kHz tone", trebleSnapshot.trebleEnergy > trebleSnapshot.bassEnergy)
        assertTrue("Expected significant trebleEnergy for 9 kHz tone, got ${trebleSnapshot.trebleEnergy}", trebleSnapshot.trebleEnergy > 0.6f)
    }
}
