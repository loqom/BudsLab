package com.budslab.domain.model

import kotlinx.serialization.Serializable

/**
 * Versioned JSON schema for portable preset import/export.
 */
@Serializable
data class PresetExportEnvelope(
    val schemaVersion: Int = 1,
    val app: String = "BudsLab",
    val exportedAtEpochMs: Long,
    val preset: AudioPreset
)

@Serializable
data class AudioPreset(
    val id: String,
    val name: String,
    val category: PresetCategory,
    val isBuiltIn: Boolean,
    val description: String,
    val profile: SoundProfile,
    val createdAtEpochMs: Long = 0L,
    val updatedAtEpochMs: Long = 0L
)

@Serializable
enum class PresetCategory {
    SIGNATURE,
    AUDIOPHILE,
    ELECTRONIC,
    VOCAL,
    CINEMA_GAMING,
    CUSTOM,
    CALIBRATED
}

@Serializable
data class CalibrationStepResponse(
    val frequencyHz: Float,
    val rating: CalibrationRating
)

@Serializable
enum class CalibrationRating {
    TOO_WEAK,
    COMFORTABLE,
    TOO_STRONG
}

@Serializable
data class CalibrationProfile(
    val id: String,
    val name: String,
    val createdAtEpochMs: Long,
    val lrBalanceOffset: Float,
    val sealQualityNote: String,
    val responses: List<CalibrationStepResponse>,
    val generatedEqBands: List<GraphicEqBand>
)
