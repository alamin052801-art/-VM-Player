package com.example.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.example.data.MediaType

class VmConverters {
    @TypeConverter
    fun fromMediaType(value: MediaType): String = value.name

    @TypeConverter
    fun toMediaType(value: String): MediaType = MediaType.valueOf(value)
}

@Database(
    entities = [
        PlaylistEntity::class,
        PlaylistTrackCrossRef::class,
        FavoriteMediaEntity::class,
        PlaybackHistoryEntity::class,
        ExcludedFolderEntity::class,
        PickedExternalMediaEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(VmConverters::class)
abstract class VmPlayerDatabase : RoomDatabase() {
    abstract fun playlistDao(): PlaylistDao
    abstract fun favoriteDao(): FavoriteDao
    abstract fun playbackHistoryDao(): PlaybackHistoryDao
    abstract fun excludedFolderDao(): ExcludedFolderDao
    abstract fun pickedMediaDao(): PickedMediaDao

    companion object {
        @Volatile
        private var INSTANCE: VmPlayerDatabase? = null

        fun getInstance(context: Context): VmPlayerDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    VmPlayerDatabase::class.java,
                    "vm_player_database.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
