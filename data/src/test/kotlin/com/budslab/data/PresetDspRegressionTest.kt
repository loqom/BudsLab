package com.budslab.data

import com.budslab.audioengine.dsp.DspPipeline
import com.budslab.data.presets.BuiltInPresets
import com.budslab.domain.model.PresetExportEnvelope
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

class PresetDspRegressionTest {

    private fun buildMultiToneInput(frames: Int = 2048, sr: Int = 48000): FloatArray {
        return FloatArray(frames * 2) { idx ->
            val n = idx / 2
            val sub = sin(2.0 * PI * 55.0 * n / sr) * 0.28
            val vocal = sin(2.0 * PI * 2200.0 * n / sr) * 0.22
            val air = sin(2.0 * PI * 10000.0 * n / sr) * 0.14
            (sub + vocal + air).toFloat()
        }
    }

    private fun rmsDifference(a: FloatArray, b: FloatArray): Float {
        var sumSq = 0.0
        for (i in a.indices) {
            val d = (a[i] - b[i]).toDouble()
            sumSq += d * d
        }
        return sqrt(sumSq / a.size).toFloat()
    }

    @Test
    fun `required presets exist and produce meaningfully different DSP outputs`() {
        val bassVocal = BuiltInPresets.all.firstOrNull { it.name == "Bass + Vocal" }
        val bassBoost = BuiltInPresets.all.firstOrNull { it.name == "Bass Boost" }
        val vocalClarity = BuiltInPresets.all.firstOrNull { it.name == "Vocal Clarity" }
        val balanced = BuiltInPresets.all.firstOrNull { it.name == "Balanced" }

        assertNotNull("Bass + Vocal preset missing", bassVocal)
        assertNotNull("Bass Boost preset missing", bassBoost)
        assertNotNull("Vocal Clarity preset missing", vocalClarity)
        assertNotNull("Balanced preset missing", balanced)

        val input = buildMultiToneInput()

        fun processWith(profile: SoundProfile): FloatArray {
            val pipeline = DspPipeline(48000)
            pipeline.configure(profile, 48000, immediate = true)
            val buf = input.copyOf()
            pipeline.processInterleavedStereo(buf)
            assertTrue("Output contains non-finite values", buf.all { it.isFinite() })
            assertTrue("Output clipped beyond +/-1.0", buf.all { abs(it) <= 1.0f })
            return buf
        }

        val outBassVocal = processWith(bassVocal!!.profile)
        val outBassBoost = processWith(bassBoost!!.profile)
        val outVocalClarity = processWith(vocalClarity!!.profile)
        val outBalanced = processWith(balanced!!.profile)

        val diffBassVsVocal = rmsDifference(outBassBoost, outVocalClarity)
        val diffBassVocalVsBalanced = rmsDifference(outBassVocal, outBalanced)

        assertTrue(
            "Expected meaningful DSP difference between Bass Boost and Vocal Clarity (diff=$diffBassVsVocal)",
            diffBassVsVocal > 0.02f
        )
        assertTrue(
            "Expected meaningful DSP difference between Bass + Vocal and Balanced (diff=$diffBassVocalVsBalanced)",
            diffBassVocalVsBalanced > 0.015f
        )
    }

    @Test
    fun `preset export JSON roundtrip preserves SoundProfile parameters`() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val preset = BuiltInPresets.all.first { it.name == "Bass + Vocal" }
        val envelope = PresetExportEnvelope(
            schemaVersion = 1,
            exportedAtEpochMs = 1700000000000L,
            preset = preset
        )
        val encoded = json.encodeToString(envelope)
        val decoded = json.decodeFromString<PresetExportEnvelope>(encoded)

        assertEquals(preset.id, decoded.preset.id)
        assertEquals(preset.name, decoded.preset.name)
        assertEquals(preset.profile.bass.bassDepthDb, decoded.preset.profile.bass.bassDepthDb, 1e-4f)
        assertEquals(preset.profile.vocal.femaleVocalPresence, decoded.preset.profile.vocal.femaleVocalPresence, 1e-4f)
        assertEquals(preset.profile.eq.graphicBands.size, decoded.preset.profile.eq.graphicBands.size)
    }
}
