package com.budslab.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.budslab.domain.model.ProcessingQualityMode
import com.budslab.domain.model.SoundProfile
import com.budslab.domain.repository.SettingsRepository
import com.budslab.domain.repository.SoundProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepo: SettingsRepository,
    private val soundProfileRepo: SoundProfileRepository
) : ViewModel() {

    val activeProfile: StateFlow<SoundProfile> = soundProfileRepo.activeProfile
    val systemWideEnabled: StateFlow<Boolean> = settingsRepo.systemWideIntegrationEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)
    val autoApplyOnConnect: StateFlow<Boolean> = settingsRepo.autoApplyOnBudsConnect
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)
    val safeTestLimit: StateFlow<Float> = settingsRepo.safeTestVolumeLimit
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.25f)

    fun setQualityMode(mode: ProcessingQualityMode) {
        viewModelScope.launch {
            soundProfileRepo.updateProfile { it.copy(qualityMode = mode) }
        }
    }

    fun setSystemWideEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setSystemWideIntegrationEnabled(enabled) }
    }

    fun setAutoApply(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setAutoApplyOnBudsConnect(enabled) }
    }

    fun setSafeLimit(limit: Float) {
        viewModelScope.launch { settingsRepo.setSafeTestVolumeLimit(limit) }
    }
}
