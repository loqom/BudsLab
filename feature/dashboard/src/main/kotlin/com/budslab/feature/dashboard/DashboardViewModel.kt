package com.budslab.feature.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.budslab.domain.model.AudioMetricsSnapshot
import com.budslab.domain.model.AudioPreset
import com.budslab.domain.model.BudsDeviceState
import com.budslab.domain.model.PlayerState
import com.budslab.domain.model.SoundProfile
import com.budslab.domain.model.SystemAudioCapabilities
import com.budslab.domain.repository.BudsDeviceRepository
import com.budslab.domain.repository.MusicPlayerRepository
import com.budslab.domain.repository.PresetRepository
import com.budslab.domain.repository.SettingsRepository
import com.budslab.domain.repository.SoundProfileRepository
import com.budslab.domain.repository.SystemAudioRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val soundProfileRepository: SoundProfileRepository,
    private val presetRepository: PresetRepository,
    private val budsDeviceRepository: BudsDeviceRepository,
    private val musicPlayerRepository: MusicPlayerRepository,
    private val systemAudioRepository: SystemAudioRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    val activeProfile: StateFlow<SoundProfile> = soundProfileRepository.activeProfile
    val budsState: StateFlow<BudsDeviceState> = budsDeviceRepository.deviceState
    val playerState: StateFlow<PlayerState> = musicPlayerRepository.playerState
    val liveMetrics: StateFlow<AudioMetricsSnapshot> = musicPlayerRepository.liveMetrics
    val systemAudio: StateFlow<SystemAudioCapabilities> = systemAudioRepository.capabilities
    val onboardingCompleted: StateFlow<Boolean> = settingsRepository.onboardingCompleted
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val quickPresets: StateFlow<List<AudioPreset>> = presetRepository.observePresets()
        .map { list ->
            val preferredIds = listOf("bass_crystal_vocals", "bass_monster", "vocal_god", "audiophile_balanced")
            preferredIds.mapNotNull { id -> list.firstOrNull { it.id == id } }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun refreshDevices() {
        viewModelScope.launch {
            budsDeviceRepository.refreshPairedDevices()
            systemAudioRepository.refreshCapabilities()
        }
    }

    fun selectPreset(preset: AudioPreset) {
        viewModelScope.launch {
            soundProfileRepository.applyPreset(preset)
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
                it.copy(
                    id = "custom",
                    name = "Custom",
                    bass = it.bass.copy(enabled = true, bassDepthDb = depthDb)
                )
            }
        }
    }

    fun setQuickVocalClarity(clarity: Float) {
        viewModelScope.launch {
            soundProfileRepository.updateProfile {
                it.copy(
                    id = "custom",
                    name = "Custom",
                    vocal = it.vocal.copy(
                        enabled = true,
                        femaleVocalPresence = clarity,
                        maleVocalPresence = (clarity * 0.85f).coerceIn(0f, 1f)
                    )
                )
            }
        }
    }

    fun setQuickTrebleBrightness(treble: Float) {
        viewModelScope.launch {
            soundProfileRepository.updateProfile {
                it.copy(
                    id = "custom",
                    name = "Custom",
                    vocal = it.vocal.copy(
                        enabled = true,
                        trebleBrightness = treble,
                        airEnhancement = (treble * 0.9f).coerceIn(0f, 1f)
                    )
                )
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
