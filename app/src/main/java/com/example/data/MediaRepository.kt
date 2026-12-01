package com.example.data

import android.net.Uri
import com.example.database.ExcludedFolderDao
import com.example.database.ExcludedFolderEntity
import com.example.database.FavoriteDao
import com.example.database.FavoriteMediaEntity
import com.example.database.PickedExternalMediaEntity
import com.example.database.PickedMediaDao
import com.example.database.PlaybackHistoryDao
import com.example.database.PlaybackHistoryEntity
import com.example.database.PlaylistDao
import com.example.database.PlaylistEntity
import com.example.media.MediaStoreScanner
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first

class MediaRepository(
    private val scanner: MediaStoreScanner,
    private val playlistDao: PlaylistDao,
    private val favoriteDao: FavoriteDao,
    private val historyDao: PlaybackHistoryDao,
    private val excludedFolderDao: ExcludedFolderDao,
    private val pickedMediaDao: PickedMediaDao
) {
    private val rawAudioFlow = MutableStateFlow<List<AudioTrack>>(emptyList())
    private val rawVideoFlow = MutableStateFlow<List<VideoItem>>(emptyList())

    private val _isScanningAudio = MutableStateFlow(false)
    val isScanningAudio: StateFlow<Boolean> = _isScanningAudio.asStateFlow()

    private val _isScanningVideos = MutableStateFlow(false)
    val isScanningVideos: StateFlow<Boolean> = _isScanningVideos.asStateFlow()

    val excludedFoldersFlow: Flow<List<ExcludedFolderEntity>> = excludedFolderDao.observeExcludedFolders()
    val favoritesFlow: Flow<List<FavoriteMediaEntity>> = favoriteDao.observeAllFavorites()
    val historyFlow: Flow<List<PlaybackHistoryEntity>> = historyDao.observeAllHistory()

    val audioTracksFlow: Flow<List<AudioTrack>> = combine(
        rawAudioFlow,
        pickedMediaDao.observePickedMedia(),
        favoritesFlow,
        historyFlow,
        excludedFoldersFlow
    ) { scanned, picked, favs, history, excluded ->
        val excludedPaths = excluded.map { it.folderPath }.toSet()
        val favSet = favs.filter { it.mediaType == MediaType.AUDIO }.map { it.mediaId }.toSet()
        val historyMap = history.filter { it.mediaType == MediaType.AUDIO }.associateBy { it.mediaId }

        val pickedAudio = picked.filter { it.mediaType == MediaType.AUDIO }.map { it.toAudioTrack() }
        val combined = (scanned + pickedAudio)
            .distinctBy { it.id }
            .filterNot { it.folderPath in excludedPaths }

        combined.map { track ->
            track.copy(
                isFavorite = track.id in favSet,
                lastPlayedAt = historyMap[track.id]?.lastPlayedAt ?: 0L
            )
        }
    }

    val videoItemsFlow: Flow<List<VideoItem>> = combine(
        rawVideoFlow,
        pickedMediaDao.observePickedMedia(),
        favoritesFlow,
        historyFlow,
        excludedFoldersFlow
    ) { scanned, picked, favs, history, excluded ->
        val excludedPaths = excluded.map { it.folderPath }.toSet()
        val favSet = favs.filter { it.mediaType == MediaType.VIDEO }.map { it.mediaId }.toSet()
        val historyMap = history.filter { it.mediaType == MediaType.VIDEO }.associateBy { it.mediaId }

        val pickedVideos = picked.filter { it.mediaType == MediaType.VIDEO }.map { it.toVideoItem() }
        val combined = (scanned + pickedVideos)
            .distinctBy { it.id }
            .filterNot { it.folderPath in excludedPaths }

        combined.map { video ->
            val hist = historyMap[video.id]
            video.copy(
                isFavorite = video.id in favSet,
                lastPlayedAt = hist?.lastPlayedAt ?: 0L,
                lastPositionMs = hist?.positionMs ?: 0L
            )
        }
    }

    val playlistsFlow: Flow<List<PlaylistModel>> = combine(
        playlistDao.observeAllPlaylists(),
        playlistDao.observeAllPlaylistTracks(),
        audioTracksFlow
    ) { playlists, crossRefs, allTracks ->
        val trackMap = allTracks.associateBy { it.id }
        val refsByPlaylist = crossRefs.groupBy { it.playlistId }
        playlists.map { entity ->
            val tracks = refsByPlaylist[entity.id]
                .orEmpty()
                .sortedBy { it.sortOrder }
                .mapNotNull { trackMap[it.mediaId] }
            PlaylistModel(
                id = entity.id,
                name = entity.name,
                customArtworkUri = entity.artworkUri,
                createdAt = entity.createdAt,
                updatedAt = entity.updatedAt,
                tracks = tracks
            )
        }
    }

    suspend fun rescanAudio() {
        _isScanningAudio.value = true
        try {
            rawAudioFlow.value = scanner.scanAudio()
        } finally {
            _isScanningAudio.value = false
        }
    }

    suspend fun rescanVideos() {
        _isScanningVideos.value = true
        try {
            rawVideoFlow.value = scanner.scanVideos()
        } finally {
            _isScanningVideos.value = false
        }
    }

    suspend fun addExternalPickedMedia(uris: List<Uri>, forcedType: MediaType? = null): List<PickedExternalMediaEntity> {
        val added = mutableListOf<PickedExternalMediaEntity>()
        for (uri in uris) {
            val entity = scanner.extractPickedMediaMetadata(uri, forcedType)
            if (entity != null) {
                pickedMediaDao.upsertPickedMedia(entity)
                added.add(entity)
            }
        }
        return added
    }

    suspend fun toggleFavorite(mediaId: Long, mediaType: MediaType) {
        if (favoriteDao.isFavorite(mediaId, mediaType)) {
            favoriteDao.removeFavorite(mediaId, mediaType)
        } else {
            favoriteDao.insertFavorite(FavoriteMediaEntity(mediaId = mediaId, mediaType = mediaType))
        }
    }

    suspend fun recordPlayback(mediaId: Long, mediaType: MediaType, positionMs: Long, durationMs: Long) {
        historyDao.recordPlayback(mediaId, mediaType, positionMs, durationMs)
    }

    suspend fun getSavedVideoPosition(videoId: Long): Long {
        return historyDao.getHistoryItem(videoId, MediaType.VIDEO)?.positionMs ?: 0L
    }

    suspend fun createPlaylist(name: String, initialTrackIds: List<Long> = emptyList()): Long {
        val id = playlistDao.insertPlaylist(PlaylistEntity(name = name.trim()))
        if (initialTrackIds.isNotEmpty()) {
            playlistDao.addTracksToPlaylist(id, initialTrackIds)
        }
        return id
    }

    suspend fun renamePlaylist(playlistId: Long, newName: String) {
        if (newName.isNotBlank()) {
            playlistDao.renamePlaylist(playlistId, newName.trim())
        }
    }

    suspend fun updatePlaylistArtwork(playlistId: Long, artworkUri: String?) {
        playlistDao.updatePlaylistArtwork(playlistId, artworkUri)
    }

    suspend fun deletePlaylist(playlistId: Long) {
        playlistDao.deletePlaylist(playlistId)
    }

    suspend fun addTracksToPlaylist(playlistId: Long, trackIds: List<Long>) {
        playlistDao.addTracksToPlaylist(playlistId, trackIds)
    }

    suspend fun removeTrackFromPlaylist(playlistId: Long, trackId: Long) {
        playlistDao.removeTrackFromPlaylist(playlistId, trackId)
    }

    suspend fun reorderPlaylistTracks(playlistId: Long, orderedTrackIds: List<Long>) {
        playlistDao.reorderPlaylistTracks(playlistId, orderedTrackIds)
    }

    suspend fun excludeFolder(folderPath: String, folderName: String) {
        excludedFolderDao.insertExcludedFolder(
            ExcludedFolderEntity(folderPath = folderPath, folderName = folderName)
        )
    }

    suspend fun restoreExcludedFolder(folderPath: String) {
        excludedFolderDao.removeExcludedFolder(folderPath)
    }

    suspend fun getAudioSnapshot(): List<AudioTrack> = audioTracksFlow.first()

    private fun PickedExternalMediaEntity.toAudioTrack() = AudioTrack(
        id = mediaId,
        title = title,
        artist = artist,
        album = album,
        albumId = 0L,
        durationMs = durationMs,
        sizeBytes = sizeBytes,
        dateAddedSec = addedAt / 1000L,
        contentUri = contentUri,
        artworkUri = null,
        folderPath = "Picked Files",
        folderName = "Picked Files",
        mimeType = mimeType
    )

    private fun PickedExternalMediaEntity.toVideoItem() = VideoItem(
        id = mediaId,
        title = title,
        durationMs = durationMs,
        sizeBytes = sizeBytes,
        dateAddedSec = addedAt / 1000L,
        width = width,
        height = height,
        contentUri = contentUri,
        folderPath = "Picked Files",
        folderName = "Picked Files",
        mimeType = mimeType
    )
}
