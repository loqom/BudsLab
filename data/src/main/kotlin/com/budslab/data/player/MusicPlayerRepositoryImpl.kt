package com.budslab.data.player

import android.content.ContentUris
import android.content.Context
import android.provider.MediaStore
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.extractor.metadata.id3.TextInformationFrame
import androidx.media3.extractor.metadata.vorbis.VorbisComment
import com.budslab.core.audio.BudsDspAudioProcessor
import com.budslab.core.database.PlaylistDao
import com.budslab.core.database.PlaylistEntity
import com.budslab.core.database.RecentTrackDao
import com.budslab.core.database.RecentTrackEntity
import com.budslab.core.permissions.BudsPermissions
import com.budslab.domain.model.AudioMetricsSnapshot
import com.budslab.domain.model.AudioTrackItem
import com.budslab.domain.model.PlayerState
import com.budslab.domain.model.PlaylistItem
import com.budslab.domain.model.RepeatMode
import com.budslab.domain.repository.MusicPlayerRepository
import com.budslab.domain.repository.SystemAudioRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@OptIn(UnstableApi::class)
@Singleton
class MusicPlayerRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dspProcessor: BudsDspAudioProcessor,
    private val systemAudioRepository: SystemAudioRepository,
    private val playlistDao: PlaylistDao,
    private val recentTrackDao: RecentTrackDao
) : MusicPlayerRepository {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val json = Json { ignoreUnknownKeys = true }

    private val renderersFactory = object : DefaultRenderersFactory(context) {
        override fun buildAudioSink(
            context: Context,
            enableFloatOutput: Boolean,
            enableAudioTrackPlaybackParams: Boolean
        ): AudioSink {
            return DefaultAudioSink.Builder(context)
                .setAudioProcessors(arrayOf(dspProcessor))
                .setEnableFloatOutput(true)
                .build()
        }
    }

    val exoPlayer: ExoPlayer = ExoPlayer.Builder(context, renderersFactory)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                .build(),
            true // handleAudioFocus
        )
        .setHandleAudioBecomingNoisy(true)
        .build()

    private val _playerState = MutableStateFlow(PlayerState())
    override val playerState: StateFlow<PlayerState> = _playerState.asStateFlow()

    private val _libraryTracks = MutableStateFlow<List<AudioTrackItem>>(emptyList())
    override val libraryTracks: StateFlow<List<AudioTrackItem>> = _libraryTracks.asStateFlow()

    private val _playlists = MutableStateFlow<List<PlaylistItem>>(emptyList())
    override val playlists: StateFlow<List<PlaylistItem>> = _playlists.asStateFlow()

    override val liveMetrics: StateFlow<AudioMetricsSnapshot> = dspProcessor.metrics

    init {
        exoPlayer.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                syncState()
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                val idx = exoPlayer.currentMediaItemIndex
                val queue = _playerState.value.queue
                val track = queue.getOrNull(idx)
                if (track != null) {
                    scope.launch(Dispatchers.IO) {
                        recentTrackDao.upsert(RecentTrackEntity(track.id, System.currentTimeMillis()))
                    }
                }
                syncState()
            }

            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                // ExoPlayer audio is processed directly by BudsDspAudioProcessor in 32-bit float;
                // do not attach Android's Equalizer/DynamicsProcessing to ExoPlayer's own session
                // to avoid double-processing or OEM effect interference.
                syncState()
            }

            override fun onTracksChanged(tracks: Tracks) {
                applyReplayGainFromTracks(tracks)
            }
        })

        // Position polling loop while playing
        scope.launch {
            while (isActive) {
                if (exoPlayer.isPlaying) {
                    _playerState.value = _playerState.value.copy(
                        positionMs = exoPlayer.currentPosition.coerceAtLeast(0L),
                        durationMs = exoPlayer.duration.coerceAtLeast(0L)
                    )
                }
                delay(250L)
            }
        }

        // Observe Room playlists
        scope.launch(Dispatchers.IO) {
            playlistDao.observeAll().collectLatest { entities ->
                _playlists.value = entities.map { entity ->
                    val ids = runCatching { json.decodeFromString<List<Long>>(entity.trackIdsJson) }.getOrDefault(emptyList())
                    PlaylistItem(id = entity.id, name = entity.name, trackIds = ids)
                }
            }
        }
    }

    override suspend fun scanLocalLibrary() = withContext(Dispatchers.IO) {
        if (!BudsPermissions.hasMediaPermission(context)) {
            _libraryTracks.value = emptyList()
            return@withContext
        }
        val tracks = mutableListOf<AudioTrackItem>()
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.MIME_TYPE
        )
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
        val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"

        context.contentResolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            projection,
            selection,
            null,
            sortOrder
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
                val duration = cursor.getLong(durationCol)
                if (duration < 2000L) continue
                tracks += AudioTrackItem(
                    id = id,
                    title = cursor.getString(titleCol) ?: "Unknown Track",
                    artist = cursor.getString(artistCol) ?: "Unknown Artist",
                    album = cursor.getString(albumCol) ?: "Unknown Album",
                    durationMs = duration,
                    contentUri = uri.toString(),
                    mimeType = cursor.getString(mimeCol) ?: "audio/*"
                )
            }
        }
        _libraryTracks.value = tracks
    }

    override suspend fun playTrack(track: AudioTrackItem, queue: List<AudioTrackItem>) {
        withContext(Dispatchers.Main.immediate) {
            val effectiveQueue = if (queue.isEmpty()) listOf(track) else queue
            val startIndex = effectiveQueue.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
            val mediaItems = effectiveQueue.map { item ->
                MediaItem.Builder()
                    .setMediaId(item.id.toString())
                    .setUri(item.contentUri)
                    .setMediaMetadata(
                        MediaMetadata.Builder()
                            .setTitle(item.title)
                            .setArtist(item.artist)
                            .setAlbumTitle(item.album)
                            .build()
                    )
                    .build()
            }
            exoPlayer.setMediaItems(mediaItems, startIndex, 0L)
            exoPlayer.prepare()
            exoPlayer.play()
            _playerState.value = _playerState.value.copy(
                queue = effectiveQueue,
                currentTrack = track,
                currentIndex = startIndex,
                isPlaying = true
            )
        }
    }

    override suspend fun togglePlayPause() {
        withContext(Dispatchers.Main.immediate) {
            if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
            syncState()
        }
    }

    override suspend fun seekTo(positionMs: Long) {
        withContext(Dispatchers.Main.immediate) {
            exoPlayer.seekTo(positionMs.coerceAtLeast(0L))
            syncState()
        }
    }

    override suspend fun skipNext() {
        withContext(Dispatchers.Main.immediate) {
            if (exoPlayer.hasNextMediaItem()) exoPlayer.seekToNextMediaItem()
            syncState()
        }
    }

    override suspend fun skipPrevious() {
        withContext(Dispatchers.Main.immediate) {
            if (exoPlayer.hasPreviousMediaItem()) exoPlayer.seekToPreviousMediaItem()
            else exoPlayer.seekTo(0L)
            syncState()
        }
    }

    override suspend fun toggleShuffle() {
        withContext(Dispatchers.Main.immediate) {
            exoPlayer.shuffleModeEnabled = !exoPlayer.shuffleModeEnabled
            syncState()
        }
    }

    override suspend fun cycleRepeatMode() {
        withContext(Dispatchers.Main.immediate) {
            exoPlayer.repeatMode = when (exoPlayer.repeatMode) {
                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                else -> Player.REPEAT_MODE_OFF
            }
            syncState()
        }
    }

    override suspend fun setDspBypassed(bypassed: Boolean) {
        dspProcessor.playerBypass = bypassed
        _playerState.value = _playerState.value.copy(dspBypassed = bypassed)
    }

    override suspend fun setReplayGainEnabled(enabled: Boolean) {
        _playerState.value = _playerState.value.copy(replayGainEnabled = enabled)
        withContext(Dispatchers.Main.immediate) {
            if (enabled) {
                applyReplayGainFromTracks(exoPlayer.currentTracks)
            } else {
                dspProcessor.setReplayGainDb(0f)
            }
        }
    }

    private fun applyReplayGainFromTracks(tracks: Tracks) {
        if (!_playerState.value.replayGainEnabled) {
            dspProcessor.setReplayGainDb(0f)
            return
        }
        var trackGainDb: Float? = null
        var albumGainDb: Float? = null

        for (group in tracks.groups) {
            for (i in 0 until group.length) {
                val metadata = group.getTrackFormat(i).metadata ?: continue
                for (m in 0 until metadata.length()) {
                    when (val entry = metadata.get(m)) {
                        is VorbisComment -> {
                            if (entry.key.equals("REPLAYGAIN_TRACK_GAIN", ignoreCase = true)) {
                                trackGainDb = parseReplayGainDb(entry.value)
                            } else if (entry.key.equals("REPLAYGAIN_ALBUM_GAIN", ignoreCase = true)) {
                                albumGainDb = parseReplayGainDb(entry.value)
                            }
                        }
                        is TextInformationFrame -> {
                            if (entry.id == "TXXX" && entry.description.equals("REPLAYGAIN_TRACK_GAIN", ignoreCase = true)) {
                                trackGainDb = parseReplayGainDb(entry.values.firstOrNull())
                            } else if (entry.id == "TXXX" && entry.description.equals("REPLAYGAIN_ALBUM_GAIN", ignoreCase = true)) {
                                albumGainDb = parseReplayGainDb(entry.values.firstOrNull())
                            }
                        }
                    }
                }
            }
        }
        dspProcessor.setReplayGainDb(trackGainDb ?: albumGainDb ?: 0f)
    }

    private fun parseReplayGainDb(raw: String?): Float? {
        if (raw.isNullOrBlank()) return null
        val cleaned = raw.trim().replace("dB", "", ignoreCase = true).trim()
        return cleaned.toFloatOrNull()?.coerceIn(-15f, 12f)
    }

    fun release() {
        exoPlayer.release()
    }

    override suspend fun createPlaylist(name: String, trackIds: List<Long>) {
        withContext(Dispatchers.IO) {
            val id = "pl_${System.currentTimeMillis()}"
            playlistDao.upsert(
                PlaylistEntity(
                    id = id,
                    name = name,
                    trackIdsJson = json.encodeToString(trackIds)
                )
            )
        }
    }

    override suspend fun addTrackToPlaylist(playlistId: String, trackId: Long) {
        withContext(Dispatchers.IO) {
            val existing = _playlists.value.firstOrNull { it.id == playlistId } ?: return@withContext
            val updatedIds = (existing.trackIds + trackId).distinct()
            playlistDao.upsert(
                PlaylistEntity(
                    id = existing.id,
                    name = existing.name,
                    trackIdsJson = json.encodeToString(updatedIds)
                )
            )
        }
    }

    private fun syncState() {
        val idx = exoPlayer.currentMediaItemIndex
        val q = _playerState.value.queue
        val rep = when (exoPlayer.repeatMode) {
            Player.REPEAT_MODE_ONE -> RepeatMode.ONE
            Player.REPEAT_MODE_ALL -> RepeatMode.ALL
            else -> RepeatMode.OFF
        }
        _playerState.value = _playerState.value.copy(
            currentIndex = idx,
            currentTrack = q.getOrNull(idx) ?: _playerState.value.currentTrack,
            isPlaying = exoPlayer.isPlaying,
            positionMs = exoPlayer.currentPosition.coerceAtLeast(0L),
            durationMs = exoPlayer.duration.coerceAtLeast(0L),
            shuffleEnabled = exoPlayer.shuffleModeEnabled,
            repeatMode = rep,
            audioSessionId = exoPlayer.audioSessionId
        )
    }
}
