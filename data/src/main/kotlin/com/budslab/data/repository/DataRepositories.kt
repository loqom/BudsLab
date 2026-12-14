package com.budslab.data.repository

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.budslab.core.audio.BudsDspAudioProcessor
import com.budslab.core.common.AppResult
import com.budslab.core.database.CalibrationDao
import com.budslab.core.database.CalibrationEntity
import com.budslab.core.database.PresetDao
import com.budslab.core.database.PresetEntity
import com.budslab.data.presets.BuiltInPresets
import com.budslab.domain.model.AudioPreset
import com.budslab.domain.model.CalibrationProfile
import com.budslab.domain.model.EqConfig
import com.budslab.domain.model.PresetCategory
import com.budslab.domain.model.PresetExportEnvelope
import com.budslab.domain.model.SoundProfile
import com.budslab.domain.repository.CalibrationRepository
import com.budslab.domain.repository.PresetRepository
import com.budslab.domain.repository.SettingsRepository
import com.budslab.domain.repository.SoundProfileRepository
import com.budslab.domain.repository.SystemAudioRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore by preferencesDataStore(name = "buds_lab_prefs")

@Singleton
class SoundProfileRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dspProcessor: BudsDspAudioProcessor,
    private val systemAudioRepository: SystemAudioRepository
) : SoundProfileRepository {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val keyA = stringPreferencesKey("profile_slot_a")
    private val keyB = stringPreferencesKey("profile_slot_b")
    private val keySlot = stringPreferencesKey("active_slot")

    private val defaultProfile = BuiltInPresets.all.first().profile
    private val _aProfile = MutableStateFlow(defaultProfile)
    private val _bProfile = MutableStateFlow(defaultProfile)
    private val _activeSlot = MutableStateFlow("A")
    private val _activeProfile = MutableStateFlow(defaultProfile)

    override val aProfile: StateFlow<SoundProfile> = _aProfile.asStateFlow()
    override val bProfile: StateFlow<SoundProfile> = _bProfile.asStateFlow()
    override val activeSlot: StateFlow<String> = _activeSlot.asStateFlow()
    override val activeProfile: StateFlow<SoundProfile> = _activeProfile.asStateFlow()

    init {
        dspProcessor.updateProfile(defaultProfile)
        scope.launch {
            val prefs = context.dataStore.data.first()
            val slot = prefs[keySlot] ?: "A"
            val profA = prefs[keyA]?.let { runCatching { json.decodeFromString<SoundProfile>(it) }.getOrNull() } ?: defaultProfile
            val profB = prefs[keyB]?.let { runCatching { json.decodeFromString<SoundProfile>(it) }.getOrNull() } ?: defaultProfile
            _aProfile.value = profA
            _bProfile.value = profB
            _activeSlot.value = slot
            val active = if (slot == "B") profB else profA
            _activeProfile.value = active
            dspProcessor.updateProfile(active)
            systemAudioRepository.attachSystemEffectToSession(0)
            systemAudioRepository.syncProfileToSystemEffect(active)
        }
    }

    override suspend fun updateProfile(transform: (SoundProfile) -> SoundProfile) {
        val updated = transform(_activeProfile.value)
        _activeProfile.value = updated
        if (_activeSlot.value == "B") {
            _bProfile.value = updated
        } else {
            _aProfile.value = updated
        }
        dspProcessor.updateProfile(updated)
        systemAudioRepository.syncProfileToSystemEffect(updated)
        persistSlots()
    }

    override suspend fun applyPreset(preset: AudioPreset) {
        updateProfile { preset.profile.copy(id = preset.id, name = preset.name) }
    }

    override suspend fun switchComparisonSlot(slot: String) {
        val normalized = if (slot == "B") "B" else "A"
        _activeSlot.value = normalized
        val next = if (normalized == "B") _bProfile.value else _aProfile.value
        _activeProfile.value = next
        dspProcessor.updateProfile(next)
        systemAudioRepository.syncProfileToSystemEffect(next)
        context.dataStore.edit { it[keySlot] = normalized }
    }

    override suspend fun copyActiveToOtherSlot() {
        val current = _activeProfile.value
        if (_activeSlot.value == "A") {
            _bProfile.value = current
        } else {
            _aProfile.value = current
        }
        persistSlots()
    }

    override suspend fun resetEqToFlat() {
        updateProfile {
            it.copy(
                eq = EqConfig(
                    enabled = true,
                    preampDb = 0f,
                    graphicBands = EqConfig.defaultGraphicBands(),
                    rightGraphicBands = EqConfig.defaultGraphicBands()
                )
            )
        }
    }

    private suspend fun persistSlots() {
        context.dataStore.edit { prefs ->
            prefs[keyA] = json.encodeToString(_aProfile.value)
            prefs[keyB] = json.encodeToString(_bProfile.value)
            prefs[keySlot] = _activeSlot.value
        }
    }
}

@Singleton
class PresetRepositoryImpl @Inject constructor(
    private val presetDao: PresetDao
) : PresetRepository {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val json = Json { ignoreUnknownKeys = true; prettyPrint = true; encodeDefaults = true }

    init {
        scope.launch {
            val entities = BuiltInPresets.all.map { preset ->
                PresetEntity(
                    id = preset.id,
                    name = preset.name,
                    category = preset.category.name,
                    isBuiltIn = true,
                    description = preset.description,
                    profileJson = json.encodeToString(preset.profile),
                    createdAtEpochMs = 0L,
                    updatedAtEpochMs = 0L
                )
            }
            presetDao.upsertAll(entities)
        }
    }

    override fun observePresets(): Flow<List<AudioPreset>> =
        presetDao.observeAll().map { list ->
            list.mapNotNull { entity ->
                runCatching {
                    AudioPreset(
                        id = entity.id,
                        name = entity.name,
                        category = runCatching { PresetCategory.valueOf(entity.category) }.getOrDefault(PresetCategory.CUSTOM),
                        isBuiltIn = entity.isBuiltIn,
                        description = entity.description,
                        profile = json.decodeFromString<SoundProfile>(entity.profileJson),
                        createdAtEpochMs = entity.createdAtEpochMs,
                        updatedAtEpochMs = entity.updatedAtEpochMs
                    )
                }.getOrNull()
            }
        }

    override suspend fun saveCustomPreset(preset: AudioPreset): AppResult<Unit> = runCatching {
        val now = System.currentTimeMillis()
        presetDao.upsert(
            PresetEntity(
                id = preset.id,
                name = preset.name,
                category = preset.category.name,
                isBuiltIn = false,
                description = preset.description,
                profileJson = json.encodeToString(preset.profile),
                createdAtEpochMs = if (preset.createdAtEpochMs == 0L) now else preset.createdAtEpochMs,
                updatedAtEpochMs = now
            )
        )
    }.fold(
        onSuccess = { AppResult.Success(Unit) },
        onFailure = { AppResult.Error("Failed to save preset: ${it.message}", it) }
    )

    override suspend fun deletePreset(id: String): AppResult<Unit> = runCatching {
        presetDao.deleteCustom(id)
    }.fold(
        onSuccess = { AppResult.Success(Unit) },
        onFailure = { AppResult.Error("Failed to delete preset: ${it.message}", it) }
    )

    override suspend fun exportPresetJson(preset: AudioPreset): String {
        val envelope = PresetExportEnvelope(
            schemaVersion = 1,
            exportedAtEpochMs = System.currentTimeMillis(),
            preset = preset
        )
        return json.encodeToString(envelope)
    }

    override suspend fun importPresetJson(rawJson: String): AppResult<AudioPreset> = runCatching {
        val envelope = json.decodeFromString<PresetExportEnvelope>(rawJson)
        val imported = envelope.preset.copy(
            id = "custom_${System.currentTimeMillis()}",
            isBuiltIn = false,
            category = PresetCategory.CUSTOM,
            updatedAtEpochMs = System.currentTimeMillis()
        )
        saveCustomPreset(imported)
        imported
    }.fold(
        onSuccess = { AppResult.Success(it) },
        onFailure = { AppResult.Error("Invalid preset JSON: ${it.message}", it) }
    )
}

@Singleton
class CalibrationRepositoryImpl @Inject constructor(
    private val dao: CalibrationDao
) : CalibrationRepository {
    private val json = Json { ignoreUnknownKeys = true }

    override fun observeCalibrations(): Flow<List<CalibrationProfile>> =
        dao.observeAll().map { entities ->
            entities.mapNotNull {
                runCatching { json.decodeFromString<CalibrationProfile>(it.payloadJson) }.getOrNull()
            }
        }

    override suspend fun saveCalibration(profile: CalibrationProfile): AppResult<Unit> = runCatching {
        dao.upsert(
            CalibrationEntity(
                id = profile.id,
                name = profile.name,
                createdAtEpochMs = profile.createdAtEpochMs,
                payloadJson = json.encodeToString(profile)
            )
        )
    }.fold(
        onSuccess = { AppResult.Success(Unit) },
        onFailure = { AppResult.Error("Failed to save calibration: ${it.message}", it) }
    )

    override suspend fun deleteCalibration(id: String): AppResult<Unit> = runCatching {
        dao.delete(id)
    }.fold(
        onSuccess = { AppResult.Success(Unit) },
        onFailure = { AppResult.Error("Failed to delete calibration: ${it.message}", it) }
    )
}

@Singleton
class SettingsRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : SettingsRepository {
    private val keyOnboarding = booleanPreferencesKey("onboarding_completed")
    private val keySystemWide = booleanPreferencesKey("system_wide_enabled")
    private val keyAutoApply = booleanPreferencesKey("auto_apply_buds")
    private val keySafeLimit = floatPreferencesKey("safe_test_volume_limit")

    override val onboardingCompleted: Flow<Boolean> = context.dataStore.data.map { it[keyOnboarding] ?: false }
    override val systemWideIntegrationEnabled: Flow<Boolean> = context.dataStore.data.map { it[keySystemWide] ?: true }
    override val autoApplyOnBudsConnect: Flow<Boolean> = context.dataStore.data.map { it[keyAutoApply] ?: true }
    override val safeTestVolumeLimit: Flow<Float> = context.dataStore.data.map { it[keySafeLimit] ?: 0.25f }

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { it[keyOnboarding] = completed }
    }

    override suspend fun setSystemWideIntegrationEnabled(enabled: Boolean) {
        context.dataStore.edit { it[keySystemWide] = enabled }
    }

    override suspend fun setAutoApplyOnBudsConnect(enabled: Boolean) {
        context.dataStore.edit { it[keyAutoApply] = enabled }
    }

    override suspend fun setSafeTestVolumeLimit(limit: Float) {
        context.dataStore.edit { it[keySafeLimit] = limit.coerceIn(0.05f, 0.35f) }
    }
}
