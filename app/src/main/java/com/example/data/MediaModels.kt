package com.example.data

enum class MediaType {
    AUDIO,
    VIDEO
}

enum class SortOption(val label: String) {
    NAME("Name"),
    ARTIST("Artist"),
    ALBUM("Album"),
    DURATION("Duration"),
    DATE_ADDED("Date Added")
}

enum class RepeatModeOption(val label: String) {
    OFF("Repeat Off"),
    ALL("Repeat All"),
    ONE("Repeat One")
}

enum class VideoAspectMode(val label: String) {
    FIT("Fit"),
    FILL("Stretch"),
    ZOOM("Crop / Zoom"),
    RATIO_16_9("16:9"),
    RATIO_4_3("4:3")
}

enum class VideoOrientationPreference(val label: String) {
    AUTO("Auto (Sensor)"),
    LANDSCAPE("Landscape"),
    PORTRAIT("Portrait")
}

data class AudioTrack(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val durationMs: Long,
    val sizeBytes: Long,
    val dateAddedSec: Long,
    val contentUri: String,
    val artworkUri: String?,
    val folderPath: String,
    val folderName: String,
    val mimeType: String,
    val bitrate: Int = 0,
    val isFavorite: Boolean = false,
    val lastPlayedAt: Long = 0L
)

data class VideoItem(
    val id: Long,
    val title: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val dateAddedSec: Long,
    val width: Int,
    val height: Int,
    val contentUri: String,
    val folderPath: String,
    val folderName: String,
    val mimeType: String,
    val isFavorite: Boolean = false,
    val lastPlayedAt: Long = 0L,
    val lastPositionMs: Long = 0L
) {
    val progressFraction: Float
        get() = if (durationMs > 0L && lastPositionMs > 0L) {
            (lastPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        } else 0f

    val isContinueWatching: Boolean
        get() = durationMs > 0L && lastPositionMs > 3000L && lastPositionMs < (durationMs - 5000L)
}

data class AlbumGroup(
    val albumId: Long,
    val albumName: String,
    val artistName: String,
    val artworkUri: String?,
    val tracks: List<AudioTrack>
)

data class ArtistGroup(
    val artistName: String,
    val tracks: List<AudioTrack>,
    val albumCount: Int,
    val artworkUri: String?
)

data class FolderGroup<T>(
    val folderPath: String,
    val folderName: String,
    val items: List<T>
)

data class PlaylistModel(
    val id: Long,
    val name: String,
    val customArtworkUri: String?,
    val createdAt: Long,
    val updatedAt: Long,
    val tracks: List<AudioTrack>
) {
    val displayArtworkUri: String?
        get() = customArtworkUri ?: tracks.firstOrNull { it.artworkUri != null }?.artworkUri

    val totalDurationMs: Long
        get() = tracks.sumOf { it.durationMs }
}

data class PlaybackUiState(
    val currentTrack: AudioTrack? = null,
    val queue: List<AudioTrack> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatModeOption = RepeatModeOption.OFF,
    val playbackSpeed: Float = 1.0f,
    val sleepTimerRemainingMs: Long = 0L,
    val audioSessionId: Int = 0
)
