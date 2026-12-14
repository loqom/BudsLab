package com.budslab.data.presets

import com.budslab.domain.model.AudioPreset
import com.budslab.domain.model.BassConfig
import com.budslab.domain.model.DynamicsConfig
import com.budslab.domain.model.EqConfig
import com.budslab.domain.model.PresetCategory
import com.budslab.domain.model.SoundProfile
import com.budslab.domain.model.SpatialConfig
import com.budslab.domain.model.VocalConfig

object BuiltInPresets {
    private fun eqWithGains(vararg gains: Float, preamp: Float = -2.0f): EqConfig {
        val base = EqConfig.defaultGraphicBands()
        val updated = base.mapIndexed { idx, band ->
            band.copy(gainDb = gains.getOrElse(idx) { 0f })
        }
        return EqConfig(enabled = true, preampDb = preamp, graphicBands = updated, rightGraphicBands = updated)
    }

    val all: List<AudioPreset> = listOf(
        AudioPreset(
            id = "bass_crystal_vocals",
            name = "Bass + Vocal",
            category = PresetCategory.SIGNATURE,
            isBuiltIn = true,
            description = "Powerful controlled bass, crystal-clear vocals, and detailed instruments without clipping.",
            profile = SoundProfile(
                id = "bass_crystal_vocals",
                name = "Bass + Vocal",
                eq = eqWithGains(3.5f, 4.0f, 3.5f, 2.2f, 1.0f, 0f, -1.2f, -1.4f, -0.5f, 0f, 0.6f, 1.2f, 2.0f, 2.8f, 3.2f, 2.2f, 1.2f, -0.4f, 1.2f, 2.0f, preamp = -1.5f),
                bass = BassConfig(enabled = true, subBassIntensity = 0.65f, bassDepthDb = 4.5f, punch = 0.55f, warmth = 0.35f, midBassReductionDb = 2.0f, harmonicIntensity = 0.45f, dynamicResponse = 0.55f, crossoverHz = 110f),
                vocal = VocalConfig(enabled = true, maleVocalPresence = 0.50f, femaleVocalPresence = 0.65f, acousticClarity = 0.55f, dialogueClarity = 0.45f, trebleBrightness = 0.32f, airEnhancement = 0.48f, deEsserAmount = 0.45f, harshnessReduction = 0.35f),
                dynamics = DynamicsConfig(compressorEnabled = true, thresholdDb = -18f, ratio = 2.2f, makeupGainDb = 2.0f, limiterEnabled = true, limiterCeilingDb = -0.2f),
                spatial = SpatialConfig(enabled = true, stereoWidth = 1.15f, crossfeedAmount = 0.12f, virtualAmbience = 0.10f)
            )
        ),
        AudioPreset(
            id = "bass_monster",
            name = "Bass Boost",
            category = PresetCategory.ELECTRONIC,
            isBuiltIn = true,
            description = "Strong, punchy low frequencies and controlled sub-bass without muddy vocals.",
            profile = SoundProfile(
                id = "bass_monster",
                name = "Bass Boost",
                eq = eqWithGains(5.5f, 6.0f, 5.5f, 4.0f, 2.5f, 0.8f, -1.8f, -2.2f, -1.0f, 0f, 0.3f, 0.6f, 1.0f, 1.5f, 1.5f, 1.0f, 0.5f, 0f, 1.0f, 1.5f, preamp = -2.5f),
                bass = BassConfig(enabled = true, subBassIntensity = 0.90f, bassDepthDb = 7.5f, punch = 0.82f, warmth = 0.55f, midBassReductionDb = 2.8f, harmonicIntensity = 0.72f, dynamicResponse = 0.70f, crossoverHz = 120f),
                vocal = VocalConfig(enabled = true, maleVocalPresence = 0.35f, femaleVocalPresence = 0.45f, deEsserAmount = 0.50f),
                dynamics = DynamicsConfig(compressorEnabled = true, thresholdDb = -16f, ratio = 2.6f, makeupGainDb = 2.5f, limiterEnabled = true, limiterCeilingDb = -0.2f),
                spatial = SpatialConfig(enabled = true, stereoWidth = 1.10f, crossfeedAmount = 0.10f)
            )
        ),
        AudioPreset(
            id = "vocal_god",
            name = "Vocal Clarity",
            category = PresetCategory.VOCAL,
            isBuiltIn = true,
            description = "Clear and forward vocals with natural instruments and smooth upper frequencies.",
            profile = SoundProfile(
                id = "vocal_god",
                name = "Vocal Clarity",
                eq = eqWithGains(0.5f, 0.8f, 0.8f, 0.4f, 0f, -0.5f, -1.5f, -1.5f, -0.5f, 0.5f, 1.5f, 2.5f, 3.5f, 4.2f, 3.8f, 2.5f, 1.0f, -1.0f, 0.5f, 1.2f, preamp = -1.5f),
                bass = BassConfig(enabled = true, subBassIntensity = 0.25f, bassDepthDb = 1.2f, midBassReductionDb = 3.0f, harmonicIntensity = 0.15f),
                vocal = VocalConfig(enabled = true, maleVocalPresence = 0.78f, femaleVocalPresence = 0.88f, acousticClarity = 0.72f, dialogueClarity = 0.78f, deEsserAmount = 0.65f, harshnessReduction = 0.55f),
                dynamics = DynamicsConfig(compressorEnabled = true, thresholdDb = -20f, ratio = 2.2f, makeupGainDb = 2.0f, limiterEnabled = true),
                spatial = SpatialConfig(enabled = true, stereoWidth = 1.05f, midSideBalance = -0.15f)
            )
        ),
        AudioPreset(
            id = "audiophile_balanced",
            name = "Balanced",
            category = PresetCategory.AUDIOPHILE,
            isBuiltIn = true,
            description = "Neutral, natural sound with clean instrument separation.",
            profile = SoundProfile(
                id = "audiophile_balanced",
                name = "Balanced",
                eq = eqWithGains(1.0f, 1.2f, 1.0f, 0.6f, 0.3f, 0f, -0.4f, -0.4f, 0f, 0f, 0f, 0.4f, 0.8f, 1.0f, 1.0f, 0.8f, 0.4f, 0f, 0.6f, 0.8f, preamp = -0.8f),
                bass = BassConfig(enabled = true, subBassIntensity = 0.30f, bassDepthDb = 1.5f, punch = 0.25f, warmth = 0.10f, midBassReductionDb = 0.8f, harmonicIntensity = 0.10f),
                vocal = VocalConfig(enabled = true, maleVocalPresence = 0.20f, femaleVocalPresence = 0.25f, acousticClarity = 0.40f, airEnhancement = 0.30f, deEsserAmount = 0.30f),
                dynamics = DynamicsConfig(compressorEnabled = false, limiterEnabled = true, limiterCeilingDb = -0.2f),
                spatial = SpatialConfig(enabled = true, stereoWidth = 1.06f, crossfeedAmount = 0.14f, virtualAmbience = 0.04f)
            )
        ),
        AudioPreset(
            id = "custom",
            name = "Custom",
            category = PresetCategory.CUSTOM,
            isBuiltIn = true,
            description = "User-controlled equalizer and DSP parameters.",
            profile = SoundProfile(
                id = "custom",
                name = "Custom",
                eq = EqConfig(enabled = true, preampDb = 0f),
                bass = BassConfig(enabled = true, subBassIntensity = 0.40f, bassDepthDb = 2.5f, punch = 0.35f, warmth = 0.20f, midBassReductionDb = 1.0f, harmonicIntensity = 0.25f),
                vocal = VocalConfig(enabled = true, maleVocalPresence = 0.35f, femaleVocalPresence = 0.45f, acousticClarity = 0.40f, trebleBrightness = 0.25f, airEnhancement = 0.30f, deEsserAmount = 0.35f),
                dynamics = DynamicsConfig(compressorEnabled = true, thresholdDb = -18f, ratio = 2.0f, makeupGainDb = 1.0f, limiterEnabled = true, limiterCeilingDb = -0.2f),
                spatial = SpatialConfig(enabled = true, stereoWidth = 1.10f, crossfeedAmount = 0.10f)
            )
        ),
        AudioPreset(
            id = "studio_reference",
            name = "Studio Reference",
            category = PresetCategory.AUDIOPHILE,
            isBuiltIn = true,
            description = "Flat reference response with safety peak limiting only.",
            profile = SoundProfile(
                id = "studio_reference",
                name = "Studio Reference",
                eq = EqConfig(enabled = true, preampDb = 0f),
                bass = BassConfig(enabled = false),
                vocal = VocalConfig(enabled = false),
                dynamics = DynamicsConfig(compressorEnabled = false, multibandEnabled = false, softClipperEnabled = false, limiterEnabled = true, limiterCeilingDb = -0.1f),
                spatial = SpatialConfig(enabled = false)
            )
        ),
        AudioPreset(
            id = "edm",
            name = "EDM",
            category = PresetCategory.ELECTRONIC,
            isBuiltIn = true,
            description = "Tight kick punch, wide synth stereo image, and crisp hi-hats.",
            profile = SoundProfile(
                id = "edm",
                name = "EDM",
                eq = eqWithGains(4.5f, 5.0f, 4.0f, 2.5f, 1.0f, 0f, -1.5f, -1.5f, -0.5f, 0f, 0.5f, 1.0f, 1.5f, 2.0f, 2.5f, 2.5f, 2.0f, 1.5f, 2.5f, 3.0f, preamp = -3.5f),
                bass = BassConfig(enabled = true, subBassIntensity = 0.75f, bassDepthDb = 5.5f, punch = 0.75f, harmonicIntensity = 0.55f),
                vocal = VocalConfig(enabled = true, femaleVocalPresence = 0.50f, trebleBrightness = 0.45f, airEnhancement = 0.55f),
                dynamics = DynamicsConfig(compressorEnabled = true, thresholdDb = -16f, ratio = 3.0f, makeupGainDb = 2.0f),
                spatial = SpatialConfig(enabled = true, stereoWidth = 1.35f, virtualAmbience = 0.15f)
            )
        ),
        AudioPreset(
            id = "hip_hop",
            name = "Hip-Hop",
            category = PresetCategory.ELECTRONIC,
            isBuiltIn = true,
            description = "808 sub-bass extension with crisp snare snap and forward rap vocals.",
            profile = SoundProfile(
                id = "hip_hop",
                name = "Hip-Hop",
                eq = eqWithGains(5.0f, 5.5f, 4.5f, 3.0f, 1.5f, 0f, -1.0f, -1.5f, -0.5f, 0f, 0.5f, 1.5f, 2.0f, 2.5f, 2.0f, 1.5f, 1.0f, 0f, 1.0f, 1.5f, preamp = -4.0f),
                bass = BassConfig(enabled = true, subBassIntensity = 0.85f, bassDepthDb = 6.0f, punch = 0.65f, warmth = 0.45f, harmonicIntensity = 0.60f),
                vocal = VocalConfig(enabled = true, maleVocalPresence = 0.65f, dialogueClarity = 0.55f, deEsserAmount = 0.50f),
                dynamics = DynamicsConfig(compressorEnabled = true, thresholdDb = -17f, ratio = 2.8f, makeupGainDb = 2.0f),
                spatial = SpatialConfig(enabled = true, stereoWidth = 1.15f)
            )
        ),
        AudioPreset(
            id = "bollywood",
            name = "Bollywood",
            category = PresetCategory.VOCAL,
            isBuiltIn = true,
            description = "Lush dhol/sub-bass groove with expressive Hindi/playback vocals and shimmering strings.",
            profile = SoundProfile(
                id = "bollywood",
                name = "Bollywood",
                eq = eqWithGains(3.5f, 4.0f, 3.5f, 2.5f, 1.5f, 0.5f, -0.8f, -1.0f, 0f, 0.5f, 1.0f, 1.8f, 2.5f, 3.0f, 2.8f, 2.0f, 1.5f, 0.5f, 1.5f, 2.0f, preamp = -3.0f),
                bass = BassConfig(enabled = true, subBassIntensity = 0.65f, bassDepthDb = 4.5f, punch = 0.60f, warmth = 0.45f, midBassReductionDb = 1.5f),
                vocal = VocalConfig(enabled = true, maleVocalPresence = 0.60f, femaleVocalPresence = 0.70f, acousticClarity = 0.55f, airEnhancement = 0.45f),
                dynamics = DynamicsConfig(compressorEnabled = true, thresholdDb = -18f, ratio = 2.4f, makeupGainDb = 1.5f),
                spatial = SpatialConfig(enabled = true, stereoWidth = 1.25f, virtualAmbience = 0.18f)
            )
        ),
        AudioPreset(
            id = "acoustic",
            name = "Acoustic",
            category = PresetCategory.AUDIOPHILE,
            isBuiltIn = true,
            description = "Woody guitar resonance, natural breath, and zero synthetic harshness.",
            profile = SoundProfile(
                id = "acoustic",
                name = "Acoustic",
                eq = eqWithGains(1.0f, 1.5f, 1.5f, 1.0f, 0.5f, 0f, 0f, -0.5f, 0f, 0.5f, 1.0f, 1.5f, 2.0f, 2.5f, 2.0f, 1.5f, 1.0f, 0.5f, 1.5f, 2.0f, preamp = -1.5f),
                bass = BassConfig(enabled = true, subBassIntensity = 0.25f, bassDepthDb = 1.5f, warmth = 0.30f, harmonicIntensity = 0.10f),
                vocal = VocalConfig(enabled = true, acousticClarity = 0.75f, maleVocalPresence = 0.45f, femaleVocalPresence = 0.50f, airEnhancement = 0.50f),
                dynamics = DynamicsConfig(compressorEnabled = false, limiterEnabled = true),
                spatial = SpatialConfig(enabled = true, stereoWidth = 1.20f, crossfeedAmount = 0.18f, virtualAmbience = 0.12f)
            )
        ),
        AudioPreset(
            id = "classical",
            name = "Classical",
            category = PresetCategory.AUDIOPHILE,
            isBuiltIn = true,
            description = "Wide orchestral soundstage, uncolored dynamics, and delicate string air.",
            profile = SoundProfile(
                id = "classical",
                name = "Classical",
                eq = eqWithGains(1.0f, 1.2f, 1.0f, 0.5f, 0f, 0f, 0f, 0f, 0f, 0f, 0.5f, 0.8f, 1.0f, 1.2f, 1.2f, 1.0f, 1.0f, 0.8f, 1.5f, 2.0f, preamp = -1.0f),
                bass = BassConfig(enabled = false),
                vocal = VocalConfig(enabled = true, acousticClarity = 0.55f, airEnhancement = 0.55f, deEsserAmount = 0.20f),
                dynamics = DynamicsConfig(compressorEnabled = false, softClipperEnabled = false, limiterEnabled = true, limiterCeilingDb = -0.1f),
                spatial = SpatialConfig(enabled = true, stereoWidth = 1.30f, crossfeedAmount = 0.22f, virtualAmbience = 0.20f, reverbEnabled = true, reverbMix = 0.10f)
            )
        ),
        AudioPreset(
            id = "gaming",
            name = "Gaming",
            category = PresetCategory.CINEMA_GAMING,
            isBuiltIn = true,
            description = "Enhanced footstep transients, spatial separation, and controlled explosion peaks.",
            profile = SoundProfile(
                id = "gaming",
                name = "Gaming",
                eq = eqWithGains(2.0f, 2.5f, 2.0f, 1.0f, 0f, -1.0f, -1.5f, -1.0f, 0f, 0.5f, 1.5f, 2.5f, 3.0f, 3.5f, 3.5f, 3.0f, 2.0f, 1.0f, 1.5f, 2.0f, preamp = -2.5f),
                bass = BassConfig(enabled = true, subBassIntensity = 0.45f, punch = 0.70f, midBassReductionDb = 2.5f),
                vocal = VocalConfig(enabled = true, dialogueClarity = 0.70f, trebleBrightness = 0.45f),
                dynamics = DynamicsConfig(compressorEnabled = true, thresholdDb = -20f, ratio = 3.0f, limiterEnabled = true),
                spatial = SpatialConfig(enabled = true, stereoWidth = 1.45f, crossfeedAmount = 0.05f)
            )
        ),
        AudioPreset(
            id = "movie",
            name = "Movie",
            category = PresetCategory.CINEMA_GAMING,
            isBuiltIn = true,
            description = "Cinematic LFE rumble, crisp dialogue intelligibility, and enveloping ambience.",
            profile = SoundProfile(
                id = "movie",
                name = "Movie",
                eq = eqWithGains(4.0f, 4.5f, 3.5f, 2.0f, 0.5f, 0f, -1.0f, -1.0f, 0f, 0.5f, 1.5f, 2.5f, 3.0f, 3.0f, 2.5f, 1.5f, 1.0f, 0.5f, 1.0f, 1.5f, preamp = -3.0f),
                bass = BassConfig(enabled = true, subBassIntensity = 0.75f, bassDepthDb = 5.0f, punch = 0.60f),
                vocal = VocalConfig(enabled = true, dialogueClarity = 0.80f, maleVocalPresence = 0.55f, femaleVocalPresence = 0.55f),
                dynamics = DynamicsConfig(compressorEnabled = true, thresholdDb = -22f, ratio = 2.6f, makeupGainDb = 2.0f),
                spatial = SpatialConfig(enabled = true, stereoWidth = 1.35f, virtualAmbience = 0.22f, reverbEnabled = true, reverbMix = 0.08f)
            )
        ),
        AudioPreset(
            id = "podcast",
            name = "Podcast",
            category = PresetCategory.VOCAL,
            isBuiltIn = true,
            description = "Rumble-free speech clarity with gentle dynamic leveling and de-essing.",
            profile = SoundProfile(
                id = "podcast",
                name = "Podcast",
                eq = eqWithGains(-6.0f, -4.0f, -2.0f, -1.0f, 0f, 0f, -1.0f, -1.0f, 0f, 0.5f, 1.5f, 2.5f, 3.5f, 3.5f, 2.5f, 1.5f, 0f, -1.0f, 0f, 0f, preamp = -1.0f),
                bass = BassConfig(enabled = false),
                vocal = VocalConfig(enabled = true, dialogueClarity = 0.90f, maleVocalPresence = 0.65f, femaleVocalPresence = 0.65f, deEsserAmount = 0.60f),
                dynamics = DynamicsConfig(compressorEnabled = true, thresholdDb = -24f, ratio = 3.2f, makeupGainDb = 3.0f),
                spatial = SpatialConfig(enabled = true, stereoWidth = 0.85f, crossfeedAmount = 0.25f)
            )
        ),
        AudioPreset(
            id = "night_listening",
            name = "Night Listening",
            category = PresetCategory.SIGNATURE,
            isBuiltIn = true,
            description = "Low-volume loudness compensation, gentle bass warmth, and zero ear fatigue.",
            profile = SoundProfile(
                id = "night_listening",
                name = "Night Listening",
                eq = eqWithGains(3.0f, 3.5f, 3.0f, 2.0f, 1.0f, 0.5f, 0f, 0f, 0f, 0f, 0.5f, 1.0f, 1.5f, 1.5f, 1.0f, 0.5f, -0.5f, -1.5f, -1.0f, 0f, preamp = -2.0f),
                bass = BassConfig(enabled = true, subBassIntensity = 0.50f, bassDepthDb = 3.0f, warmth = 0.45f, dynamicResponse = 0.70f),
                vocal = VocalConfig(enabled = true, dialogueClarity = 0.55f, harshnessReduction = 0.65f, deEsserAmount = 0.55f, trebleBrightness = 0.15f),
                dynamics = DynamicsConfig(compressorEnabled = true, thresholdDb = -26f, ratio = 3.0f, makeupGainDb = 2.5f, loudnessCompensation = true),
                spatial = SpatialConfig(enabled = true, stereoWidth = 1.0f, crossfeedAmount = 0.25f)
            )
        )
    )
}
