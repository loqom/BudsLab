package com.budslab.domain.model

data class AudioTrackItem(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val contentUri: String,
    val mimeType: String = "audio/*",
    val bitrateKbps: Int = 0,
    val sampleRateHz: Int = 44100
)

enum class RepeatMode {
    OFF,
    ONE,
    ALL
}

data class PlayerState(
    val currentTrack: AudioTrackItem? = null,
    val queue: List<AudioTrackItem> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val dspBypassed: Boolean = false,
    val replayGainEnabled: Boolean = true,
    val audioSessionId: Int = 0
)

data class PlaylistItem(
    val id: String,
    val name: String,
    val trackIds: List<Long>
)

data class AudioMetricsSnapshot(
    val peakLeftDb: Float = -60f,
    val peakRightDb: Float = -60f,
    val rmsLeftDb: Float = -60f,
    val rmsRightDb: Float = -60f,
    val gainReductionDb: Float = 0f,
    val isClipping: Boolean = false,
    val stereoCorrelation: Float = 1f,
    val spectrumMagnitudes: FloatArray = FloatArray(64) { 0f },
    val bassEnergy: Float = 0f,
    val trebleEnergy: Float = 0f,
    val sampleRateHz: Int = 48000,
    val processingTimeMicros: Long = 0L
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is AudioMetricsSnapshot) return false
        return peakLeftDb == other.peakLeftDb &&
            peakRightDb == other.peakRightDb &&
            isClipping == other.isClipping &&
            sampleRateHz == other.sampleRateHz
    }

    override fun hashCode(): Int {
        var result = peakLeftDb.hashCode()
        result = 31 * result + peakRightDb.hashCode()
        result = 31 * result + isClipping.hashCode()
        result = 31 * result + sampleRateHz
        return result
    }
}
