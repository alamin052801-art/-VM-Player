package com.example.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.VmPlayerApplication
import com.example.data.AlbumGroup
import com.example.data.AudioTrack
import com.example.data.FolderGroup
import com.example.data.ArtistGroup
import com.example.data.MediaType
import com.example.data.PlaybackUiState
import com.example.data.PlaylistModel
import com.example.data.RepeatModeOption
import com.example.data.SortOption
import com.example.data.VideoItem
import com.example.data.VideoOrientationPreference
import com.example.database.ExcludedFolderEntity
import com.example.media.EqualizerState
import com.example.permissions.MediaPermissionSnapshot
import com.example.permissions.MediaPermissions
import com.example.settings.VmSettingsState
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class LibraryUiState(
    val permissionSnapshot: MediaPermissionSnapshot = MediaPermissionSnapshot(
        hasAudioAccess = false,
        hasFullVideoAccess = false,
        hasSelectedVisualAccess = false,
        hasNotificationPermission = true
    ),
    val allSongs: List<AudioTrack> = emptyList(),
    val albums: List<AlbumGroup> = emptyList(),
    val artists: List<ArtistGroup> = emptyList(),
    val musicFolders: List<FolderGroup<AudioTrack>> = emptyList(),
    val recentlyPlayedMusic: List<AudioTrack> = emptyList(),
    val favoriteMusic: List<AudioTrack> = emptyList(),
    val recentlyAddedMusic: List<AudioTrack> = emptyList(),
    val allVideos: List<VideoItem> = emptyList(),
    val videoFolders: List<FolderGroup<VideoItem>> = emptyList(),
    val recentlyPlayedVideos: List<VideoItem> = emptyList(),
    val continueWatchingVideos: List<VideoItem> = emptyList(),
    val favoriteVideos: List<VideoItem> = emptyList(),
    val recentlyAddedVideos: List<VideoItem> = emptyList(),
    val playlists: List<PlaylistModel> = emptyList(),
    val excludedFolders: List<ExcludedFolderEntity> = emptyList(),
    val isScanningAudio: Boolean = false,
    val isScanningVideos: Boolean = false
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as VmPlayerApplication
    private val repository = app.container.mediaRepository
    private val settingsStore = app.container.settingsDataStore
    val audioController = app.container.audioPlayerController
    val equalizerManager = app.container.equalizerManager

    private val _permissionSnapshot = MutableStateFlow(MediaPermissions.checkSnapshot(application))
    val permissionSnapshot: StateFlow<MediaPermissionSnapshot> = _permissionSnapshot.asStateFlow()

    val settingsState: StateFlow<VmSettingsState> = settingsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, VmSettingsState())

    val playbackState: StateFlow<PlaybackUiState> = audioController.uiState
    val equalizerState: StateFlow<EqualizerState> = equalizerManager.state

    private val _pendingExternalVideo = MutableStateFlow<VideoItem?>(null)
    val pendingExternalVideo: StateFlow<VideoItem?> = _pendingExternalVideo.asStateFlow()

    val libraryState: StateFlow<LibraryUiState> = combine(
        _permissionSnapshot,
        repository.audioTracksFlow,
        repository.videoItemsFlow,
        repository.playlistsFlow,
        repository.excludedFoldersFlow,
        settingsState,
        repository.isScanningAudio,
        repository.isScanningVideos
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val perms = values[0] as MediaPermissionSnapshot
        @Suppress("UNCHECKED_CAST")
        val rawSongs = values[1] as List<AudioTrack>
        @Suppress("UNCHECKED_CAST")
        val rawVideos = values[2] as List<VideoItem>
        @Suppress("UNCHECKED_CAST")
        val playlists = values[3] as List<PlaylistModel>
        @Suppress("UNCHECKED_CAST")
        val excluded = values[4] as List<ExcludedFolderEntity>
        val settings = values[5] as VmSettingsState
        val scanningAudio = values[6] as Boolean
        val scanningVideos = values[7] as Boolean

        val sortedSongs = sortSongs(rawSongs, settings.musicSortOption, settings.musicSortAscending)
        val sortedVideos = sortVideos(rawVideos, settings.videoSortOption, settings.videoSortAscending)

        val albums = sortedSongs.groupBy { it.albumId to it.album }
            .map { (key, tracks) ->
                AlbumGroup(
                    albumId = key.first,
                    albumName = key.second,
                    artistName = tracks.firstOrNull()?.artist ?: "Unknown Artist",
                    artworkUri = tracks.firstOrNull { it.artworkUri != null }?.artworkUri,
                    tracks = tracks
                )
            }
            .sortedBy { it.albumName.lowercase() }

        val artists = sortedSongs.groupBy { it.artist }
            .map { (artistName, tracks) ->
                ArtistGroup(
                    artistName = artistName,
                    tracks = tracks,
                    albumCount = tracks.map { it.album }.distinct().size,
                    artworkUri = tracks.firstOrNull { it.artworkUri != null }?.artworkUri
                )
            }
            .sortedBy { it.artistName.lowercase() }

        val musicFolders = sortedSongs.groupBy { it.folderPath }
            .map { (path, tracks) ->
                FolderGroup(
                    folderPath = path,
                    folderName = tracks.firstOrNull()?.folderName ?: "Storage",
                    items = tracks
                )
            }
            .sortedBy { it.folderName.lowercase() }

        val videoFolders = sortedVideos.groupBy { it.folderPath }
            .map { (path, videos) ->
                FolderGroup(
                    folderPath = path,
                    folderName = videos.firstOrNull()?.folderName ?: "Storage",
                    items = videos
                )
            }
            .sortedBy { it.folderName.lowercase() }

        LibraryUiState(
            permissionSnapshot = perms,
            allSongs = sortedSongs,
            albums = albums,
            artists = artists,
            musicFolders = musicFolders,
            recentlyPlayedMusic = rawSongs.filter { it.lastPlayedAt > 0L }.sortedByDescending { it.lastPlayedAt },
            favoriteMusic = sortedSongs.filter { it.isFavorite },
            recentlyAddedMusic = rawSongs.sortedByDescending { it.dateAddedSec },
            allVideos = sortedVideos,
            videoFolders = videoFolders,
            recentlyPlayedVideos = rawVideos.filter { it.lastPlayedAt > 0L }.sortedByDescending { it.lastPlayedAt },
            continueWatchingVideos = rawVideos.filter { it.isContinueWatching }.sortedByDescending { it.lastPlayedAt },
            favoriteVideos = sortedVideos.filter { it.isFavorite },
            recentlyAddedVideos = rawVideos.sortedByDescending { it.dateAddedSec },
            playlists = playlists,
            excludedFolders = excluded,
            isScanningAudio = scanningAudio,
            isScanningVideos = scanningVideos
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, LibraryUiState())

    init {
        audioController.connect()
        refreshPermissionsAndScan()

        viewModelScope.launch {
            combine(repository.audioTracksFlow, settingsState) { tracks, settings ->
                tracks to settings
            }.collect { (tracks, settings) ->
                if (tracks.isNotEmpty()) {
                    audioController.refreshTrackMetadata(tracks)
                    audioController.restoreLastSessionIfNeeded(tracks, settings)
                }
            }
        }
    }

    fun refreshPermissionsAndScan() {
        val snapshot = MediaPermissions.checkSnapshot(app)
        _permissionSnapshot.value = snapshot
        viewModelScope.launch {
            if (snapshot.hasAudioAccess) {
                repository.rescanAudio()
            }
            if (snapshot.hasAnyVideoAccess) {
                repository.rescanVideos()
            }
        }
    }

    fun rescanMusic() {
        val snapshot = MediaPermissions.checkSnapshot(app)
        _permissionSnapshot.value = snapshot
        if (snapshot.hasAudioAccess) {
            viewModelScope.launch { repository.rescanAudio() }
        }
    }

    fun rescanVideos() {
        val snapshot = MediaPermissions.checkSnapshot(app)
        _permissionSnapshot.value = snapshot
        if (snapshot.hasAnyVideoAccess) {
            viewModelScope.launch { repository.rescanVideos() }
        }
    }

    fun importPickedMedia(uris: List<Uri>, forcedType: MediaType? = null, playImmediately: Boolean = false) {
        if (uris.isEmpty()) return
        uris.forEach { uri ->
            runCatching {
                app.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
        }
        viewModelScope.launch {
            val added = repository.addExternalPickedMedia(uris, forcedType)
            if (playImmediately && added.isNotEmpty()) {
                val first = added.first()
                if (first.mediaType == MediaType.AUDIO) {
                    val tracks = repository.getAudioSnapshot()
                    val idx = tracks.indexOfFirst { it.id == first.mediaId }.coerceAtLeast(0)
                    if (tracks.isNotEmpty()) {
                        audioController.playTracks(tracks, idx)
                    }
                } else {
                    _pendingExternalVideo.value = VideoItem(
                        id = first.mediaId,
                        title = first.title,
                        durationMs = first.durationMs,
                        sizeBytes = first.sizeBytes,
                        dateAddedSec = first.addedAt / 1000L,
                        width = first.width,
                        height = first.height,
                        contentUri = first.contentUri,
                        folderPath = "Picked Files",
                        folderName = "Picked Files",
                        mimeType = first.mimeType
                    )
                }
            }
        }
    }

    fun handleIncomingViewIntent(uri: Uri, mimeType: String?) {
        val forced = when {
            mimeType?.startsWith("video/") == true -> MediaType.VIDEO
            mimeType?.startsWith("audio/") == true -> MediaType.AUDIO
            else -> null
        }
        importPickedMedia(listOf(uri), forcedType = forced, playImmediately = true)
    }

    fun clearPendingExternalVideo() {
        _pendingExternalVideo.value = null
    }

    fun toggleFavorite(mediaId: Long, mediaType: MediaType) {
        viewModelScope.launch {
            repository.toggleFavorite(mediaId, mediaType)
        }
    }

    fun recordVideoPlayback(videoId: Long, positionMs: Long, durationMs: Long) {
        viewModelScope.launch {
            repository.recordPlayback(videoId, MediaType.VIDEO, positionMs, durationMs)
        }
    }

    fun createPlaylist(name: String, initialTrackIds: List<Long> = emptyList()) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.createPlaylist(name, initialTrackIds)
        }
    }

    fun renamePlaylist(playlistId: Long, newName: String) {
        viewModelScope.launch {
            repository.renamePlaylist(playlistId, newName)
        }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch {
            repository.deletePlaylist(playlistId)
        }
    }

    fun addTracksToPlaylist(playlistId: Long, trackIds: List<Long>) {
        viewModelScope.launch {
            repository.addTracksToPlaylist(playlistId, trackIds)
        }
    }

    fun removeTrackFromPlaylist(playlistId: Long, trackId: Long) {
        viewModelScope.launch {
            repository.removeTrackFromPlaylist(playlistId, trackId)
        }
    }

    fun moveTrackInPlaylist(playlistId: Long, tracks: List<AudioTrack>, fromIndex: Int, toIndex: Int) {
        if (fromIndex !in tracks.indices || toIndex !in tracks.indices || fromIndex == toIndex) return
        val mutable = tracks.map { it.id }.toMutableList()
        val moved = mutable.removeAt(fromIndex)
        mutable.add(toIndex, moved)
        viewModelScope.launch {
            repository.reorderPlaylistTracks(playlistId, mutable)
        }
    }

    fun updatePlaylistArtwork(playlistId: Long, artworkUri: String?) {
        viewModelScope.launch {
            repository.updatePlaylistArtwork(playlistId, artworkUri)
        }
    }

    fun excludeFolder(folderPath: String, folderName: String) {
        viewModelScope.launch { repository.excludeFolder(folderPath, folderName) }
    }

    fun restoreExcludedFolder(folderPath: String) {
        viewModelScope.launch { repository.restoreExcludedFolder(folderPath) }
    }

    // Settings updates
    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { settingsStore.setThemeMode(mode) }
    fun setAccentPreset(preset: AccentPreset) = viewModelScope.launch { settingsStore.setAccentPreset(preset) }
    fun setDefaultShuffle(enabled: Boolean) = viewModelScope.launch { settingsStore.setDefaultShuffle(enabled) }
    fun setDefaultRepeatMode(mode: RepeatModeOption) = viewModelScope.launch { settingsStore.setDefaultRepeatMode(mode) }
    fun setResumeAudioOnStart(enabled: Boolean) = viewModelScope.launch { settingsStore.setResumeAudioOnStart(enabled) }
    fun setDefaultSleepTimerMinutes(minutes: Int) = viewModelScope.launch { settingsStore.setDefaultSleepTimerMinutes(minutes) }
    fun setDefaultVideoSpeed(speed: Float) = viewModelScope.launch { settingsStore.setDefaultVideoSpeed(speed) }
    fun setDefaultVideoOrientation(orientation: VideoOrientationPreference) = viewModelScope.launch { settingsStore.setDefaultVideoOrientation(orientation) }
    fun setSubtitlesEnabledByDefault(enabled: Boolean) = viewModelScope.launch { settingsStore.setSubtitlesEnabledByDefault(enabled) }
    fun setSubtitleFontSizeSp(sizeSp: Float) = viewModelScope.launch { settingsStore.setSubtitleFontSizeSp(sizeSp) }
    fun setResumeVideoPosition(enabled: Boolean) = viewModelScope.launch { settingsStore.setResumeVideoPosition(enabled) }
    fun setMusicSort(option: SortOption, ascending: Boolean) = viewModelScope.launch { settingsStore.setMusicSort(option, ascending) }
    fun setVideoSort(option: SortOption, ascending: Boolean) = viewModelScope.launch { settingsStore.setVideoSort(option, ascending) }
    fun resetAllPreferences() = viewModelScope.launch { settingsStore.resetAllPreferences() }

    private fun sortSongs(songs: List<AudioTrack>, option: SortOption, ascending: Boolean): List<AudioTrack> {
        val comparator: Comparator<AudioTrack> = when (option) {
            SortOption.NAME -> compareBy { it.title.lowercase() }
            SortOption.ARTIST -> compareBy<AudioTrack> { it.artist.lowercase() }.thenBy { it.title.lowercase() }
            SortOption.ALBUM -> compareBy<AudioTrack> { it.album.lowercase() }.thenBy { it.title.lowercase() }
            SortOption.DURATION -> compareBy { it.durationMs }
            SortOption.DATE_ADDED -> compareBy { it.dateAddedSec }
        }
        return if (ascending) songs.sortedWith(comparator) else songs.sortedWith(comparator.reversed())
    }

    private fun sortVideos(videos: List<VideoItem>, option: SortOption, ascending: Boolean): List<VideoItem> {
        val comparator: Comparator<VideoItem> = when (option) {
            SortOption.NAME, SortOption.ARTIST, SortOption.ALBUM -> compareBy { it.title.lowercase() }
            SortOption.DURATION -> compareBy { it.durationMs }
            SortOption.DATE_ADDED -> compareBy { it.dateAddedSec }
        }
        return if (ascending) videos.sortedWith(comparator) else videos.sortedWith(comparator.reversed())
    }
}
