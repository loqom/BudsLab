package com.budslab.domain.model

import kotlinx.serialization.Serializable

/**
 * Supported biquad filter topologies for the parametric equaliser.
 */
@Serializable
enum class FilterType {
    PEAKING,
    LOW_SHELF,
    HIGH_SHELF,
    HIGH_PASS,
    LOW_PASS,
    NOTCH,
    BAND_PASS
}

/**
 * Single band in the 20-band logarithmic graphic equaliser.
 */
@Serializable
data class GraphicEqBand(
    val index: Int,
    val frequencyHz: Float,
    val gainDb: Float = 0f,
    val q: Float = 1.41f
)

/**
 * Single parametric filter node.
 */
@Serializable
data class ParametricFilter(
    val id: Int,
    val frequencyHz: Float,
    val gainDb: Float = 0f,
    val q: Float = 1.0f,
    val type: FilterType = FilterType.PEAKING,
    val enabled: Boolean = true
)

/**
 * Complete equaliser configuration including independent L/R channel support.
 */
@Serializable
data class EqConfig(
    val enabled: Boolean = true,
    val preampDb: Float = -2.0f,
    val autoHeadroom: Boolean = true,
    val independentChannels: Boolean = false,
    val graphicBands: List<GraphicEqBand> = defaultGraphicBands(),
    val rightGraphicBands: List<GraphicEqBand> = defaultGraphicBands(),
    val parametricFilters: List<ParametricFilter> = defaultParametricFilters()
) {
    companion object {
        val LOG_FREQUENCIES_20 = listOf(
            20f, 28f, 40f, 56f, 80f,
            112f, 160f, 224f, 315f, 450f,
            630f, 900f, 1250f, 1800f, 2500f,
            3550f, 5000f, 7100f, 10000f, 16000f
        )

        fun defaultGraphicBands(): List<GraphicEqBand> =
            LOG_FREQUENCIES_20.mapIndexed { idx, freq ->
                GraphicEqBand(index = idx, frequencyHz = freq, gainDb = 0f, q = 1.41f)
            }

        fun defaultParametricFilters(): List<ParametricFilter> = listOf(
            ParametricFilter(0, 35f, 2.5f, 0.8f, FilterType.LOW_SHELF, true),
            ParametricFilter(1, 220f, -1.5f, 1.2f, FilterType.PEAKING, true),
            ParametricFilter(2, 2400f, 2.2f, 1.1f, FilterType.PEAKING, true),
            ParametricFilter(3, 6500f, -1.2f, 2.4f, FilterType.PEAKING, true),
            ParametricFilter(4, 12500f, 1.8f, 0.7f, FilterType.HIGH_SHELF, true),
            ParametricFilter(5, 1000f, 0f, 1.0f, FilterType.PEAKING, false),
            ParametricFilter(6, 4000f, 0f, 1.0f, FilterType.PEAKING, false),
            ParametricFilter(7, 8000f, 0f, 1.0f, FilterType.PEAKING, false)
        )
    }
}

/**
 * Bass Laboratory configuration: sub-bass, harmonic synthesis, dynamic bass, punch, mid-bass cleanup.
 */
@Serializable
data class BassConfig(
    val enabled: Boolean = true,
    val subBassIntensity: Float = 0.55f,      // 0..1
    val bassDepthDb: Float = 3.5f,            // 0..12 dB
    val punch: Float = 0.45f,                 // 0..1 transient low-end punch
    val warmth: Float = 0.35f,                // 0..1 even-order saturation
    val midBassReductionDb: Float = 1.8f,     // 0..8 dB cut around 180-250 Hz to prevent mud
    val harmonicIntensity: Float = 0.40f,     // 0..1 psychoacoustic harmonic synthesis
    val dynamicResponse: Float = 0.50f,       // 0..1 level-dependent bass boost
    val crossoverHz: Float = 110f,            // 60..200 Hz
    val bassSafetyLimiter: Boolean = true
)

/**
 * Vocal & Clarity Laboratory configuration.
 */
@Serializable
data class VocalConfig(
    val enabled: Boolean = true,
    val maleVocalPresence: Float = 0.40f,     // 0..1 (~1.2-2.2 kHz)
    val femaleVocalPresence: Float = 0.55f,   // 0..1 (~2.5-4.5 kHz)
    val acousticClarity: Float = 0.45f,       // 0..1 (~1.5-3 kHz)
    val dialogueClarity: Float = 0.35f,       // 0..1 (~1-4 kHz)
    val trebleBrightness: Float = 0.30f,      // 0..1 (~6-9 kHz)
    val airEnhancement: Float = 0.40f,        // 0..1 (~11-16 kHz)
    val deEsserAmount: Float = 0.45f,         // 0..1 (5.5-8.5 kHz dynamic reduction)
    val harshnessReduction: Float = 0.35f,    // 0..1 (3.5-5.5 kHz notch/dynamic)
    val highFreqProtection: Boolean = true
)

/**
 * Compressor, Multiband Compressor, and Limiter configuration.
 */
@Serializable
data class DynamicsConfig(
    val compressorEnabled: Boolean = true,
    val thresholdDb: Float = -18f,
    val ratio: Float = 2.5f,
    val attackMs: Float = 12f,
    val releaseMs: Float = 120f,
    val kneeDb: Float = 4f,
    val makeupGainDb: Float = 1.5f,
    val multibandEnabled: Boolean = false,
    val lowBandThresholdDb: Float = -16f,
    val lowBandRatio: Float = 2.2f,
    val midBandThresholdDb: Float = -18f,
    val midBandRatio: Float = 2.0f,
    val highBandThresholdDb: Float = -20f,
    val highBandRatio: Float = 2.5f,
    val limiterEnabled: Boolean = true,
    val limiterCeilingDb: Float = -0.3f,
    val limiterReleaseMs: Float = 50f,
    val softClipperEnabled: Boolean = true,
    val loudnessCompensation: Boolean = false,
    val autoGainCompensation: Boolean = true
)

/**
 * Spatial & Stereo processing configuration. All effects optional.
 */
@Serializable
data class SpatialConfig(
    val enabled: Boolean = true,
    val stereoWidth: Float = 1.15f,           // 0.0 (mono) .. 2.0 (wide)
    val midSideBalance: Float = 0f,           // -1 (more mid) .. +1 (more side)
    val crossfeedAmount: Float = 0.12f,       // 0..1 natural headphone crossfeed
    val lrBalance: Float = 0f,                // -1 (left) .. +1 (right)
    val virtualAmbience: Float = 0.10f,       // 0..1 subtle early reflections
    val reverbEnabled: Boolean = false,
    val reverbMix: Float = 0.08f
)

/**
 * Processing quality vs efficiency mode. Maximum quality is the default.
 */
@Serializable
enum class ProcessingQualityMode {
    MAXIMUM_QUALITY,
    BALANCED,
    EFFICIENCY
}

/**
 * Master DSP profile combining all laboratory modules.
 */
@Serializable
data class SoundProfile(
    val id: String = "bass_crystal_vocals",
    val name: String = "Bass + Crystal Vocals",
    val description: String = "Deep, controlled sub-bass with clear vocals and non-fatiguing treble.",
    val masterBypass: Boolean = false,
    val qualityMode: ProcessingQualityMode = ProcessingQualityMode.MAXIMUM_QUALITY,
    val eq: EqConfig = EqConfig(),
    val bass: BassConfig = BassConfig(),
    val vocal: VocalConfig = VocalConfig(),
    val dynamics: DynamicsConfig = DynamicsConfig(),
    val spatial: SpatialConfig = SpatialConfig()
)
