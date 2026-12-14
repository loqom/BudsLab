package com.budslab.data

import com.budslab.audioengine.dsp.DspPipeline
import com.budslab.data.presets.BuiltInPresets
import com.budslab.domain.model.SoundProfile
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.sqrt

class PresetAndProfileTest {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private fun multiToneStereo(sampleRate: Int = 48000, frames: Int = 4096): FloatArray {
        val buf = FloatArray(frames * 2)
        for (i in 0 until frames) {
            val t = i.toDouble() / sampleRate
            // Mix of sub-bass (60Hz), vocal presence (2.4kHz), and treble (9kHz)
            val s = (sin(2.0 * PI * 60.0 * t) * 0.25 +
                sin(2.0 * PI * 2400.0 * t) * 0.20 +
                sin(2.0 * PI * 9000.0 * t) * 0.15).toFloat()
            buf[i * 2] = s
            buf[i * 2 + 1] = s
        }
        return buf
    }

    private fun rms(buf: FloatArray, startFrame: Int = 512): Double {
        var sum = 0.0
        var count = 0
        for (i in (startFrame * 2) until buf.size) {
            sum += (buf[i] * buf[i]).toDouble()
            count++
        }
        return sqrt(sum / count.coerceAtLeast(1))
    }

    @Test
    fun `required built-in presets exist`() {
        val names = BuiltInPresets.all.map { it.name }.toSet()
        assertTrue(names.contains("Bass + Vocal"))
        assertTrue(names.contains("Bass Boost"))
        assertTrue(names.contains("Vocal Clarity"))
        assertTrue(names.contains("Balanced"))
        assertTrue(names.contains("Custom"))
    }

    @Test
    fun `profile json serialization round-trip preserves all DSP settings`() {
        val original = BuiltInPresets.all.first { it.id == "bass_crystal_vocals" }.profile
        val encoded = json.encodeToString(original)
        val decoded = json.decodeFromString<SoundProfile>(encoded)
        assertEquals(original, decoded)
    }

    @Test
    fun `different presets produce meaningfully different DSP output on same input`() {
        val bassBoost = BuiltInPresets.all.first { it.id == "bass_monster" }
        val vocalClarity = BuiltInPresets.all.first { it.id == "vocal_god" }
        val balanced = BuiltInPresets.all.first { it.id == "audiophile_balanced" }
        val bassVocal = BuiltInPresets.all.first { it.id == "bass_crystal_vocals" }

        val input = multiToneStereo()
        val pipeline = DspPipeline(48000)

        fun processWith(profile: SoundProfile): FloatArray {
            val copy = input.copyOf()
            pipeline.reset()
            pipeline.configure(profile, 48000, immediate = true)
            pipeline.processInterleavedStereo(copy)
            for (s in copy) {
                assertTrue("Sample not finite for ${profile.name}", s.isFinite())
                assertTrue("Sample clipped for ${profile.name}: $s", abs(s) <= 1.0f)
            }
            return copy
        }

        val outBass = processWith(bassBoost.profile)
        val outVocal = processWith(vocalClarity.profile)
        val outBalanced = processWith(balanced.profile)
        val outBassVocal = processWith(bassVocal.profile)

        // Verify pairwise sample differences are meaningful
        fun meanAbsDiff(a: FloatArray, b: FloatArray): Double {
            var sum = 0.0
            for (i in 1024 until a.size) {
                sum += abs(a[i] - b[i]).toDouble()
            }
            return sum / (a.size - 1024)
        }

        assertTrue("Bass Boost and Vocal Clarity outputs must differ", meanAbsDiff(outBass, outVocal) > 0.02)
        assertTrue("Bass Boost and Balanced outputs must differ", meanAbsDiff(outBass, outBalanced) > 0.02)
        assertTrue("Bass + Vocal and Balanced outputs must differ", meanAbsDiff(outBassVocal, outBalanced) > 0.015)

        // Also verify bass-only sine has higher RMS on Bass Boost than Vocal Clarity
        val bassOnly = FloatArray(4096 * 2) { idx ->
            (sin(2.0 * PI * 60.0 * (idx / 2) / 48000.0) * 0.25).toFloat()
        }
        val bassOnBassPreset = bassOnly.copyOf().also {
            pipeline.reset()
            pipeline.configure(bassBoost.profile, 48000, immediate = true)
            pipeline.processInterleavedStereo(it)
        }
        val bassOnVocalPreset = bassOnly.copyOf().also {
            pipeline.reset()
            pipeline.configure(vocalClarity.profile, 48000, immediate = true)
            pipeline.processInterleavedStereo(it)
        }
        assertNotNull(bassOnBassPreset)
        assertTrue(
            "60Hz energy should be higher on Bass Boost than Vocal Clarity",
            rms(bassOnBassPreset) > rms(bassOnVocalPreset) * 1.25
        )
    }
}
