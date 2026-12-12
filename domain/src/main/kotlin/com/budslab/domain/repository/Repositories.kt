package com.budslab.domain.repository

import com.budslab.core.common.AppResult
import com.budslab.domain.model.AncMode
import com.budslab.domain.model.AudioMetricsSnapshot
import com.budslab.domain.model.AudioPreset
import com.budslab.domain.model.AudioTrackItem
import com.budslab.domain.model.BudsDeviceState
import com.budslab.domain.model.CalibrationProfile
import com.budslab.domain.model.PlayerState
import com.budslab.domain.model.PlaylistItem
import com.budslab.domain.model.RepeatMode
import com.budslab.domain.model.SoundProfile
import com.budslab.domain.model.SystemAudioCapabilities
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface SoundProfileRepository {
    val activeProfile: StateFlow<SoundProfile>
    val aProfile: StateFlow<SoundProfile>
    val bProfile: StateFlow<SoundProfile>
    val activeSlot: StateFlow<String> // "A" or "B"

    suspend fun updateProfile(transform: (SoundProfile) -> SoundProfile)
    suspend fun applyPreset(preset: AudioPreset)
    suspend fun switchComparisonSlot(slot: String)
    suspend fun copyActiveToOtherSlot()
    suspend fun resetEqToFlat()
}

interface PresetRepository {
    fun observePresets(): Flow<List<AudioPreset>>
    suspend fun saveCustomPreset(preset: AudioPreset): AppResult<Unit>
    suspend fun deletePreset(id: String): AppResult<Unit>
    suspend fun exportPresetJson(preset: AudioPreset): String
    suspend fun importPresetJson(json: String): AppResult<AudioPreset>
}

interface CalibrationRepository {
    fun observeCalibrations(): Flow<List<CalibrationProfile>>
    suspend fun saveCalibration(profile: CalibrationProfile): AppResult<Unit>
    suspend fun deleteCalibration(id: String): AppResult<Unit>
}

interface SettingsRepository {
    val onboardingCompleted: Flow<Boolean>
    val systemWideIntegrationEnabled: Flow<Boolean>
    val autoApplyOnBudsConnect: Flow<Boolean>
    val safeTestVolumeLimit: Flow<Float>

    suspend fun setOnboardingCompleted(completed: Boolean)
    suspend fun setSystemWideIntegrationEnabled(enabled: Boolean)
    suspend fun setAutoApplyOnBudsConnect(enabled: Boolean)
    suspend fun setSafeTestVolumeLimit(limit: Float)
}

interface BudsDeviceRepository {
    val deviceState: StateFlow<BudsDeviceState>
    val pairedDevices: StateFlow<List<BudsDeviceState>>
    suspend fun refreshPairedDevices()
    suspend fun connectToDevice(macAddress: String): AppResult<Unit>
    suspend fun setAncMode(mode: AncMode): AppResult<Unit>
    suspend fun probeSppCapabilities(): AppResult<Unit>
}

interface SystemAudioRepository {
    val capabilities: StateFlow<SystemAudioCapabilities>
    suspend fun refreshCapabilities()
    suspend fun attachSystemEffectToSession(sessionId: Int): AppResult<Unit>
    suspend fun syncProfileToSystemEffect(profile: SoundProfile)
}

interface MusicPlayerRepository {
    val playerState: StateFlow<PlayerState>
    val libraryTracks: StateFlow<List<AudioTrackItem>>
    val playlists: StateFlow<List<PlaylistItem>>
    val liveMetrics: StateFlow<AudioMetricsSnapshot>

    suspend fun scanLocalLibrary()
    suspend fun playTrack(track: AudioTrackItem, queue: List<AudioTrackItem> = listOf(track))
    suspend fun togglePlayPause()
    suspend fun seekTo(positionMs: Long)
    suspend fun skipNext()
    suspend fun skipPrevious()
    suspend fun toggleShuffle()
    suspend fun cycleRepeatMode()
    suspend fun setDspBypassed(bypassed: Boolean)
    suspend fun setReplayGainEnabled(enabled: Boolean)
    suspend fun createPlaylist(name: String, trackIds: List<Long>)
    suspend fun addTrackToPlaylist(playlistId: String, trackId: Long)
}
