package com.budslab.feature.musicplayer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.budslab.domain.model.AudioMetricsSnapshot
import com.budslab.domain.model.AudioTrackItem
import com.budslab.domain.model.PlayerState
import com.budslab.domain.model.PlaylistItem
import com.budslab.domain.repository.MusicPlayerRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MusicPlayerViewModel @Inject constructor(
    private val repo: MusicPlayerRepository
) : ViewModel() {
    val playerState: StateFlow<PlayerState> = repo.playerState
    val tracks: StateFlow<List<AudioTrackItem>> = repo.libraryTracks
    val playlists: StateFlow<List<PlaylistItem>> = repo.playlists
    val liveMetrics: StateFlow<AudioMetricsSnapshot> = repo.liveMetrics

    fun scanLibrary() {
        viewModelScope.launch { repo.scanLocalLibrary() }
    }

    fun playTrack(track: AudioTrackItem) {
        viewModelScope.launch { repo.playTrack(track, tracks.value) }
    }

    fun togglePlayPause() {
        viewModelScope.launch { repo.togglePlayPause() }
    }

    fun seekTo(ms: Long) {
        viewModelScope.launch { repo.seekTo(ms) }
    }

    fun next() {
        viewModelScope.launch { repo.skipNext() }
    }

    fun previous() {
        viewModelScope.launch { repo.skipPrevious() }
    }

    fun toggleShuffle() {
        viewModelScope.launch { repo.toggleShuffle() }
    }

    fun cycleRepeat() {
        viewModelScope.launch { repo.cycleRepeatMode() }
    }

    fun toggleBypass() {
        viewModelScope.launch { repo.setDspBypassed(!playerState.value.dspBypassed) }
    }

    fun createPlaylist(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val currentId = playerState.value.currentTrack?.id
            repo.createPlaylist(name.trim(), if (currentId != null) listOf(currentId) else emptyList())
        }
    }
}
