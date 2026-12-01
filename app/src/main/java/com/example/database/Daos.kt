package com.example.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.data.MediaType
import kotlinx.coroutines.flow.Flow

@Dao
interface PlaylistDao {
    @Query("SELECT * FROM playlists ORDER BY updatedAt DESC")
    fun observeAllPlaylists(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlist_tracks ORDER BY sortOrder ASC, addedAt ASC")
    fun observeAllPlaylistTracks(): Flow<List<PlaylistTrackCrossRef>>

    @Query("SELECT * FROM playlist_tracks WHERE playlistId = :playlistId ORDER BY sortOrder ASC, addedAt ASC")
    suspend fun getPlaylistTracksSync(playlistId: Long): List<PlaylistTrackCrossRef>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Query("UPDATE playlists SET name = :name, updatedAt = :updatedAt WHERE id = :playlistId")
    suspend fun renamePlaylist(playlistId: Long, name: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE playlists SET artworkUri = :artworkUri, updatedAt = :updatedAt WHERE id = :playlistId")
    suspend fun updatePlaylistArtwork(playlistId: Long, artworkUri: String?, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE playlists SET updatedAt = :updatedAt WHERE id = :playlistId")
    suspend fun touchPlaylist(playlistId: Long, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylist(playlistId: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPlaylistTrackRefs(refs: List<PlaylistTrackCrossRef>)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId AND mediaId = :mediaId")
    suspend fun removeTrackFromPlaylist(playlistId: Long, mediaId: Long)

    @Query("UPDATE playlist_tracks SET sortOrder = :sortOrder WHERE playlistId = :playlistId AND mediaId = :mediaId")
    suspend fun updateTrackSortOrder(playlistId: Long, mediaId: Long, sortOrder: Int)

    @Transaction
    suspend fun reorderPlaylistTracks(playlistId: Long, orderedMediaIds: List<Long>) {
        orderedMediaIds.forEachIndexed { index, mediaId ->
            updateTrackSortOrder(playlistId, mediaId, index)
        }
        touchPlaylist(playlistId)
    }

    @Transaction
    suspend fun addTracksToPlaylist(playlistId: Long, mediaIds: List<Long>) {
        val existing = getPlaylistTracksSync(playlistId)
        val existingIds = existing.map { it.mediaId }.toSet()
        var nextOrder = (existing.maxOfOrNull { it.sortOrder } ?: -1) + 1
        val refsToInsert = mediaIds
            .filterNot { it in existingIds }
            .map { mediaId ->
                PlaylistTrackCrossRef(
                    playlistId = playlistId,
                    mediaId = mediaId,
                    sortOrder = nextOrder++
                )
            }
        if (refsToInsert.isNotEmpty()) {
            insertPlaylistTrackRefs(refsToInsert)
            touchPlaylist(playlistId)
        }
    }
}

@Dao
interface FavoriteDao {
    @Query("SELECT * FROM favorites ORDER BY addedAt DESC")
    fun observeAllFavorites(): Flow<List<FavoriteMediaEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorite(entity: FavoriteMediaEntity)

    @Query("DELETE FROM favorites WHERE mediaId = :mediaId AND mediaType = :mediaType")
    suspend fun removeFavorite(mediaId: Long, mediaType: MediaType)

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE mediaId = :mediaId AND mediaType = :mediaType)")
    suspend fun isFavorite(mediaId: Long, mediaType: MediaType): Boolean
}

@Dao
interface PlaybackHistoryDao {
    @Query("SELECT * FROM playback_history ORDER BY lastPlayedAt DESC")
    fun observeAllHistory(): Flow<List<PlaybackHistoryEntity>>

    @Query("SELECT * FROM playback_history WHERE mediaId = :mediaId AND mediaType = :mediaType LIMIT 1")
    suspend fun getHistoryItem(mediaId: Long, mediaType: MediaType): PlaybackHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHistory(entity: PlaybackHistoryEntity)

    @Transaction
    suspend fun recordPlayback(
        mediaId: Long,
        mediaType: MediaType,
        positionMs: Long,
        durationMs: Long
    ) {
        val existing = getHistoryItem(mediaId, mediaType)
        upsertHistory(
            PlaybackHistoryEntity(
                mediaId = mediaId,
                mediaType = mediaType,
                lastPlayedAt = System.currentTimeMillis(),
                positionMs = positionMs,
                durationMs = durationMs,
                playCount = (existing?.playCount ?: 0) + if (existing == null) 1 else 0
            )
        )
    }

    @Query("DELETE FROM playback_history")
    suspend fun clearHistory()
}

@Dao
interface ExcludedFolderDao {
    @Query("SELECT * FROM excluded_folders ORDER BY folderName ASC")
    fun observeExcludedFolders(): Flow<List<ExcludedFolderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExcludedFolder(entity: ExcludedFolderEntity)

    @Query("DELETE FROM excluded_folders WHERE folderPath = :folderPath")
    suspend fun removeExcludedFolder(folderPath: String)
}

@Dao
interface PickedMediaDao {
    @Query("SELECT * FROM picked_external_media ORDER BY addedAt DESC")
    fun observePickedMedia(): Flow<List<PickedExternalMediaEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPickedMedia(entity: PickedExternalMediaEntity)

    @Query("DELETE FROM picked_external_media WHERE contentUri = :contentUri")
    suspend fun deletePickedMedia(contentUri: String)
}
