package com.budslab.feature.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.budslab.domain.model.BudsDeviceState
import com.budslab.domain.model.PlayerState
import com.budslab.domain.model.SoundProfile
import com.budslab.domain.model.SystemAudioCapabilities
import com.budslab.domain.repository.BudsDeviceRepository
import com.budslab.domain.repository.MusicPlayerRepository
import com.budslab.domain.repository.SettingsRepository
import com.budslab.domain.repository.SoundProfileRepository
import com.budslab.domain.repository.SystemAudioRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val soundProfileRepository: SoundProfileRepository,
    private val budsDeviceRepository: BudsDeviceRepository,
    private val musicPlayerRepository: MusicPlayerRepository,
    private val systemAudioRepository: SystemAudioRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    val activeProfile: StateFlow<SoundProfile> = soundProfileRepository.activeProfile
    val budsState: StateFlow<BudsDeviceState> = budsDeviceRepository.deviceState
    val playerState: StateFlow<PlayerState> = musicPlayerRepository.playerState
    val systemAudio: StateFlow<SystemAudioCapabilities> = systemAudioRepository.capabilities
    val onboardingCompleted: StateFlow<Boolean> = settingsRepository.onboardingCompleted
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    fun refreshDevices() {
        viewModelScope.launch {
            budsDeviceRepository.refreshPairedDevices()
            systemAudioRepository.refreshCapabilities()
        }
    }

    fun toggleMasterBypass() {
        viewModelScope.launch {
            soundProfileRepository.updateProfile { it.copy(masterBypass = !it.masterBypass) }
        }
    }

    fun setQuickBassDepth(depthDb: Float) {
        viewModelScope.launch {
            soundProfileRepository.updateProfile {
                it.copy(bass = it.bass.copy(enabled = true, bassDepthDb = depthDb))
            }
        }
    }

    fun setQuickVocalClarity(clarity: Float) {
        viewModelScope.launch {
            soundProfileRepository.updateProfile {
                it.copy(vocal = it.vocal.copy(enabled = true, femaleVocalPresence = clarity, maleVocalPresence = clarity * 0.85f))
            }
        }
    }

    fun togglePlayPause() {
        viewModelScope.launch { musicPlayerRepository.togglePlayPause() }
    }

    fun skipNext() {
        viewModelScope.launch { musicPlayerRepository.skipNext() }
    }

    fun completeOnboarding() {
        viewModelScope.launch { settingsRepository.setOnboardingCompleted(true) }
    }
}
