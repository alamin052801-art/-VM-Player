package com.example

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import com.example.data.MediaRepository
import com.example.database.VmPlayerDatabase
import com.example.media.EqualizerManager
import com.example.media.MediaStoreScanner
import com.example.media.VmImageLoaderFactory
import com.example.services.AudioPlayerController
import com.example.settings.SettingsDataStore

class AppContainer(application: Application) {
    val database: VmPlayerDatabase by lazy { VmPlayerDatabase.getInstance(application) }
    val settingsDataStore: SettingsDataStore by lazy { SettingsDataStore(application) }
    val mediaStoreScanner: MediaStoreScanner by lazy { MediaStoreScanner(application) }
    val equalizerManager: EqualizerManager by lazy { EqualizerManager() }

    val mediaRepository: MediaRepository by lazy {
        MediaRepository(
            scanner = mediaStoreScanner,
            playlistDao = database.playlistDao(),
            favoriteDao = database.favoriteDao(),
            historyDao = database.playbackHistoryDao(),
            excludedFolderDao = database.excludedFolderDao(),
            pickedMediaDao = database.pickedMediaDao()
        )
    }

    val audioPlayerController: AudioPlayerController by lazy {
        AudioPlayerController(
            context = application,
            repository = mediaRepository,
            settingsDataStore = settingsDataStore,
            equalizerManager = equalizerManager
        )
    }
}

class VmPlayerApplication : Application(), ImageLoaderFactory {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }

    override fun newImageLoader(): ImageLoader {
        return VmImageLoaderFactory.create(this)
    }
}
