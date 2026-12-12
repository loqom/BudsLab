package com.budslab.feature.presets

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.budslab.core.common.AppResult
import com.budslab.domain.model.AudioPreset
import com.budslab.domain.model.PresetCategory
import com.budslab.domain.model.SoundProfile
import com.budslab.domain.repository.PresetRepository
import com.budslab.domain.repository.SoundProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PresetsViewModel @Inject constructor(
    private val presetRepo: PresetRepository,
    private val soundProfileRepo: SoundProfileRepository
) : ViewModel() {

    val presets: StateFlow<List<AudioPreset>> = presetRepo.observePresets()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeProfile: StateFlow<SoundProfile> = soundProfileRepo.activeProfile

    private val _exportedJson = MutableStateFlow<String?>(null)
    val exportedJson: StateFlow<String?> = _exportedJson.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun applyPreset(preset: AudioPreset) {
        viewModelScope.launch {
            soundProfileRepo.applyPreset(preset)
            _message.value = "Applied \"${preset.name}\""
        }
    }

    fun saveCurrentAsCustom(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val current = activeProfile.value
            val custom = AudioPreset(
                id = "custom_${System.currentTimeMillis()}",
                name = name.trim(),
                category = PresetCategory.CUSTOM,
                isBuiltIn = false,
                description = "User custom preset",
                profile = current.copy(name = name.trim())
            )
            when (val res = presetRepo.saveCustomPreset(custom)) {
                is AppResult.Success -> _message.value = "Saved custom preset \"${custom.name}\""
                is AppResult.Error -> _message.value = res.message
            }
        }
    }

    fun deletePreset(id: String) {
        viewModelScope.launch { presetRepo.deletePreset(id) }
    }

    fun exportPreset(preset: AudioPreset) {
        viewModelScope.launch {
            _exportedJson.value = presetRepo.exportPresetJson(preset)
        }
    }

    fun clearExport() {
        _exportedJson.value = null
    }

    fun importJson(raw: String) {
        viewModelScope.launch {
            when (val res = presetRepo.importPresetJson(raw)) {
                is AppResult.Success -> _message.value = "Imported \"${res.data.name}\""
                is AppResult.Error -> _message.value = res.message
            }
        }
    }
}
