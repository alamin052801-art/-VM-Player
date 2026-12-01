package com.example.navigation

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.data.AudioTrack
import com.example.data.MediaType
import com.example.data.VideoItem
import com.example.music.MusicGroupDetailScreen
import com.example.music.MusicLibraryScreen
import com.example.music.NowPlayingScreen
import com.example.permissions.MediaPermissions
import com.example.settings.SettingsScreen
import com.example.ui.MainViewModel
import com.example.ui.components.MiniMusicPlayer
import com.example.ui.home.HomeScreen
import com.example.ui.playlists.PlaylistDetailScreen
import com.example.ui.playlists.PlaylistsScreen
import com.example.ui.search.SearchScreen
import com.example.ui.theme.LocalVmColors
import com.example.video.VideoLibraryScreen
import com.example.video.VideoPlayerScreen
import kotlinx.serialization.Serializable

@Serializable data object HomeRoute
@Serializable data object MusicRoute
@Serializable data object VideoRoute
@Serializable data object PlaylistsRoute
@Serializable data object SettingsRoute
@Serializable data object SearchRoute
@Serializable data object NowPlayingRoute
@Serializable data class PlaylistDetailRoute(val playlistId: Long)
@Serializable data class AlbumDetailRoute(val albumId: Long, val albumName: String)
@Serializable data class ArtistDetailRoute(val artistName: String)
@Serializable data class MusicFolderDetailRoute(val folderPath: String, val folderName: String)
@Serializable data class VideoPlayerRoute(val videoId: Long)

private data class TopLevelNavItem(
    val label: String,
    val route: Any,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val TopLevelDestinations = listOf(
    TopLevelNavItem("Home", HomeRoute, Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    TopLevelNavItem("Music", MusicRoute, Icons.Filled.LibraryMusic, Icons.Outlined.LibraryMusic, "nav_music"),
    TopLevelNavItem("Video", VideoRoute, Icons.Filled.VideoLibrary, Icons.Outlined.VideoLibrary, "nav_video"),
    TopLevelNavItem("Playlists", PlaylistsRoute, Icons.AutoMirrored.Filled.QueueMusic, Icons.AutoMirrored.Outlined.QueueMusic, "nav_playlists"),
    TopLevelNavItem("Settings", SettingsRoute, Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings")
)

@Composable
fun VmPlayerRoot(
    viewModel: MainViewModel,
    isInPipMode: Boolean,
    openNowPlayingSignal: Boolean,
    onConsumedNowPlayingSignal: () -> Unit
) {
    val navController = rememberNavController()
    val libraryState by viewModel.libraryState.collectAsStateWithLifecycle()
    val settingsState by viewModel.settingsState.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val equalizerState by viewModel.equalizerState.collectAsStateWithLifecycle()
    val pendingExternalVideo by viewModel.pendingExternalVideo.collectAsStateWithLifecycle()

    var activeVideoPlaylist by remember { mutableStateOf<List<VideoItem>>(emptyList()) }
    var activeExternalVideo by remember { mutableStateOf<VideoItem?>(null) }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val isFullScreenOverlay = currentDestination?.hasRoute<NowPlayingRoute>() == true ||
        currentDestination?.hasRoute<VideoPlayerRoute>() == true

    // Permission Launchers
    val allMediaPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refreshPermissionsAndScan()
    }
    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refreshPermissionsAndScan()
    }
    val videoPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refreshPermissionsAndScan()
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshPermissionsAndScan()
    }

    // System File Pickers (Zero-permission SAF fallback / Android 14+ alternative)
    val anyMediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        viewModel.importPickedMedia(uris, forcedType = null, playImmediately = false)
    }
    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        viewModel.importPickedMedia(uris, forcedType = MediaType.AUDIO, playImmediately = false)
    }
    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        viewModel.importPickedMedia(uris, forcedType = MediaType.VIDEO, playImmediately = false)
    }

    fun playTracksWithNotificationCheck(tracks: List<AudioTrack>, index: Int, shuffle: Boolean? = null) {
        if (!libraryState.permissionSnapshot.hasNotificationPermission) {
            MediaPermissions.notificationPermissionOrNull()?.let { perm ->
                notificationPermissionLauncher.launch(perm)
            }
        }
        viewModel.audioController.playTracks(tracks, index, shuffle)
    }

    fun openVideoPlayer(video: VideoItem, list: List<VideoItem>) {
        activeVideoPlaylist = list
        activeExternalVideo = video
        navController.navigate(VideoPlayerRoute(video.id))
    }

    LaunchedEffect(openNowPlayingSignal) {
        if (openNowPlayingSignal) {
            onConsumedNowPlayingSignal()
            if (playbackState.currentTrack != null) {
                navController.navigate(NowPlayingRoute)
            }
        }
    }

    LaunchedEffect(pendingExternalVideo) {
        val ext = pendingExternalVideo
        if (ext != null) {
            viewModel.clearPendingExternalVideo()
            openVideoPlayer(ext, listOf(ext))
        }
    }

    val vmColors = LocalVmColors.current

    fun navigateTopLevel(route: Any) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp && !isFullScreenOverlay

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (!isFullScreenOverlay) {
                    Column(modifier = Modifier.navigationBarsPadding()) {
                        MiniMusicPlayer(
                            playbackState = playbackState,
                            onOpenNowPlaying = { navController.navigate(NowPlayingRoute) },
                            onTogglePlayPause = { viewModel.audioController.togglePlayPause() },
                            onNext = { viewModel.audioController.seekToNext() },
                            onPrevious = { viewModel.audioController.seekToPrevious() }
                        )
                        if (!useNavRail) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                tonalElevation = 0.dp
                            ) {
                                TopLevelDestinations.forEach { dest ->
                                    val selected = currentDestination?.hasRoute(dest.route::class) == true
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateTopLevel(dest.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = dest.label
                                            )
                                        },
                                        label = { Text(dest.label, maxLines = 1) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = vmColors.primaryAccent,
                                            selectedTextColor = vmColors.primaryAccent,
                                            indicatorColor = vmColors.primaryAccent.copy(alpha = 0.16f)
                                        ),
                                        modifier = Modifier.testTag(dest.testTag)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize()) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.statusBarsPadding()
                    ) {
                        TopLevelDestinations.forEach { dest ->
                            val selected = currentDestination?.hasRoute(dest.route::class) == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .then(
                            if (isFullScreenOverlay) Modifier else Modifier.statusBarsPadding()
                        )
                        .padding(bottom = if (isFullScreenOverlay) 0.dp else innerPadding.calculateBottomPadding())
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = HomeRoute,
                        enterTransition = { fadeIn(animationSpec = tween(220)) },
                        exitTransition = { fadeOut(animationSpec = tween(180)) }
                    ) {
                        composable<HomeRoute> {
                            HomeScreen(
                                libraryState = libraryState,
                                onOpenSearch = { navController.navigate(SearchRoute) },
                                onOpenSettings = { navigateTopLevel(SettingsRoute) },
                                onOpenMusicLibrary = { navigateTopLevel(MusicRoute) },
                                onOpenVideoLibrary = { navigateTopLevel(VideoRoute) },
                                onPlayAudioTrack = { tracks, idx -> playTracksWithNotificationCheck(tracks, idx) },
                                onShuffleAllAudio = {
                                    val songs = libraryState.allSongs
                                    if (songs.isNotEmpty()) {
                                        playTracksWithNotificationCheck(songs, songs.indices.random(), true)
                                    }
                                },
                                onOpenVideo = { video -> openVideoPlayer(video, libraryState.allVideos) },
                                onRequestMediaPermissions = {
                                    allMediaPermissionLauncher.launch(MediaPermissions.requiredMediaPermissions())
                                },
                                onPickMediaFiles = {
                                    anyMediaPicker.launch(arrayOf("audio/*", "video/*"))
                                }
                            )
                        }

                        composable<MusicRoute> {
                            MusicLibraryScreen(
                                libraryState = libraryState,
                                settings = settingsState,
                                currentPlayingTrackId = playbackState.currentTrack?.id,
                                onPlayTracks = { tracks, idx, shuf -> playTracksWithNotificationCheck(tracks, idx, shuf) },
                                onPlayNext = { viewModel.audioController.playNext(it) },
                                onAddToQueue = { viewModel.audioController.addToQueue(it) },
                                onToggleFavorite = { viewModel.toggleFavorite(it, MediaType.AUDIO) },
                                onAddTrackToPlaylist = { pid, ids -> viewModel.addTracksToPlaylist(pid, ids) },
                                onCreatePlaylist = { name, ids -> viewModel.createPlaylist(name, ids) },
                                onOpenAlbum = { album ->
                                    navController.navigate(AlbumDetailRoute(album.albumId, album.albumName))
                                },
                                onOpenArtist = { artist ->
                                    navController.navigate(ArtistDetailRoute(artist.artistName))
                                },
                                onOpenFolder = { folder ->
                                    navController.navigate(MusicFolderDetailRoute(folder.folderPath, folder.folderName))
                                },
                                onOpenPlaylist = { playlist ->
                                    navController.navigate(PlaylistDetailRoute(playlist.id))
                                },
                                onExcludeFolder = { path, name -> viewModel.excludeFolder(path, name) },
                                onChangeSort = { opt, asc -> viewModel.setMusicSort(opt, asc) },
                                onRescanMusic = { viewModel.rescanMusic() },
                                onOpenSearch = { navController.navigate(SearchRoute) },
                                onRequestAudioPermission = {
                                    audioPermissionLauncher.launch(MediaPermissions.requiredAudioPermissions())
                                },
                                onPickAudioFiles = {
                                    audioPicker.launch(arrayOf("audio/*"))
                                }
                            )
                        }

                        composable<VideoRoute> {
                            VideoLibraryScreen(
                                libraryState = libraryState,
                                settings = settingsState,
                                onOpenVideo = { video, list -> openVideoPlayer(video, list) },
                                onToggleFavorite = { viewModel.toggleFavorite(it, MediaType.VIDEO) },
                                onExcludeFolder = { path, name -> viewModel.excludeFolder(path, name) },
                                onChangeSort = { opt, asc -> viewModel.setVideoSort(opt, asc) },
                                onRescanVideos = { viewModel.rescanVideos() },
                                onOpenSearch = { navController.navigate(SearchRoute) },
                                onRequestVideoPermission = {
                                    videoPermissionLauncher.launch(MediaPermissions.requiredVideoPermissions())
                                },
                                onPickVideoFiles = {
                                    videoPicker.launch(arrayOf("video/*"))
                                }
                            )
                        }

                        composable<PlaylistsRoute> {
                            PlaylistsScreen(
                                playlists = libraryState.playlists,
                                onOpenPlaylist = { navController.navigate(PlaylistDetailRoute(it.id)) },
                                onCreatePlaylist = { viewModel.createPlaylist(it) },
                                onRenamePlaylist = { id, name -> viewModel.renamePlaylist(id, name) },
                                onDeletePlaylist = { viewModel.deletePlaylist(it) }
                            )
                        }

                        composable<SettingsRoute> {
                            SettingsScreen(
                                settings = settingsState,
                                excludedFolders = libraryState.excludedFolders,
                                equalizerState = equalizerState,
                                audioCount = libraryState.allSongs.size,
                                videoCount = libraryState.allVideos.size,
                                onSetThemeMode = { viewModel.setThemeMode(it) },
                                onSetAccentPreset = { viewModel.setAccentPreset(it) },
                                onSetDefaultShuffle = { viewModel.setDefaultShuffle(it) },
                                onSetDefaultRepeat = { viewModel.setDefaultRepeatMode(it) },
                                onSetResumeAudio = { viewModel.setResumeAudioOnStart(it) },
                                onSetDefaultSleepMinutes = { viewModel.setDefaultSleepTimerMinutes(it) },
                                onSetDefaultVideoSpeed = { viewModel.setDefaultVideoSpeed(it) },
                                onSetDefaultOrientation = { viewModel.setDefaultVideoOrientation(it) },
                                onSetSubtitlesEnabled = { viewModel.setSubtitlesEnabledByDefault(it) },
                                onSetSubtitleFontSize = { viewModel.setSubtitleFontSizeSp(it) },
                                onSetResumeVideo = { viewModel.setResumeVideoPosition(it) },
                                onRescanMusic = { viewModel.rescanMusic() },
                                onRescanVideos = { viewModel.rescanVideos() },
                                onRestoreExcludedFolder = { viewModel.restoreExcludedFolder(it) },
                                onChangeMusicSort = { opt, asc -> viewModel.setMusicSort(opt, asc) },
                                onChangeVideoSort = { opt, asc -> viewModel.setVideoSort(opt, asc) },
                                onToggleEqEnabled = { viewModel.equalizerManager.setEnabled(it) },
                                onSelectEqPreset = { viewModel.equalizerManager.selectPreset(it) },
                                onEqBandChange = { band, level -> viewModel.equalizerManager.setBandLevel(band, level) },
                                onResetPreferences = { viewModel.resetAllPreferences() }
                            )
                        }

                        composable<SearchRoute> {
                            SearchScreen(
                                libraryState = libraryState,
                                currentPlayingTrackId = playbackState.currentTrack?.id,
                                onBack = { navController.popBackStack() },
                                onPlaySongs = { tracks, idx -> playTracksWithNotificationCheck(tracks, idx) },
                                onToggleSongFavorite = { viewModel.toggleFavorite(it, MediaType.AUDIO) },
                                onOpenAlbum = { album ->
                                    navController.navigate(AlbumDetailRoute(album.albumId, album.albumName))
                                },
                                onOpenArtist = { artist ->
                                    navController.navigate(ArtistDetailRoute(artist.artistName))
                                },
                                onOpenVideo = { video -> openVideoPlayer(video, libraryState.allVideos) }
                            )
                        }

                        composable<NowPlayingRoute>(
                            enterTransition = {
                                slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Up, tween(280))
                            },
                            exitTransition = {
                                slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Down, tween(260))
                            }
                        ) {
                            NowPlayingScreen(
                                playbackState = playbackState,
                                playlists = libraryState.playlists,
                                equalizerState = equalizerState,
                                onCollapse = { navController.popBackStack() },
                                onTogglePlayPause = { viewModel.audioController.togglePlayPause() },
                                onSeekTo = { viewModel.audioController.seekTo(it) },
                                onNext = { viewModel.audioController.seekToNext() },
                                onPrevious = { viewModel.audioController.seekToPrevious() },
                                onToggleShuffle = { viewModel.audioController.toggleShuffle() },
                                onCycleRepeat = { viewModel.audioController.cycleRepeatMode() },
                                onChangeSpeed = { viewModel.audioController.setPlaybackSpeed(it) },
                                onToggleFavorite = { viewModel.toggleFavorite(it, MediaType.AUDIO) },
                                onStartSleepTimer = { viewModel.audioController.startSleepTimer(it) },
                                onCancelSleepTimer = { viewModel.audioController.cancelSleepTimer() },
                                onJumpToQueueIndex = { viewModel.audioController.jumpToQueueIndex(it) },
                                onMoveQueueItem = { from, to -> viewModel.audioController.moveQueueItem(from, to) },
                                onRemoveQueueItem = { viewModel.audioController.removeFromQueue(it) },
                                onAddToPlaylist = { pid, ids -> viewModel.addTracksToPlaylist(pid, ids) },
                                onCreatePlaylist = { name, ids -> viewModel.createPlaylist(name, ids) },
                                onToggleEqEnabled = { viewModel.equalizerManager.setEnabled(it) },
                                onSelectEqPreset = { viewModel.equalizerManager.selectPreset(it) },
                                onEqBandChange = { band, level -> viewModel.equalizerManager.setBandLevel(band, level) }
                            )
                        }

                        composable<PlaylistDetailRoute> { entry ->
                            val args = entry.toRoute<PlaylistDetailRoute>()
                            val playlist = libraryState.playlists.firstOrNull { it.id == args.playlistId }
                            PlaylistDetailScreen(
                                playlist = playlist,
                                allSongs = libraryState.allSongs,
                                currentPlayingTrackId = playbackState.currentTrack?.id,
                                onBack = { navController.popBackStack() },
                                onPlayTracks = { tracks, idx, shuf -> playTracksWithNotificationCheck(tracks, idx, shuf) },
                                onAddSongs = { pid, ids -> viewModel.addTracksToPlaylist(pid, ids) },
                                onRemoveSong = { pid, tid -> viewModel.removeTrackFromPlaylist(pid, tid) },
                                onReorderSong = { pid, tracks, from, to -> viewModel.moveTrackInPlaylist(pid, tracks, from, to) },
                                onRenamePlaylist = { pid, name -> viewModel.renamePlaylist(pid, name) },
                                onUpdateArtwork = { pid, uri -> viewModel.updatePlaylistArtwork(pid, uri) },
                                onDeletePlaylist = { pid -> viewModel.deletePlaylist(pid) }
                            )
                        }

                        composable<AlbumDetailRoute> { entry ->
                            val args = entry.toRoute<AlbumDetailRoute>()
                            val album = libraryState.albums.firstOrNull {
                                it.albumId == args.albumId && it.albumName == args.albumName
                            }
                            MusicGroupDetailScreen(
                                title = args.albumName,
                                subtitle = "${album?.artistName ?: ""} • ${album?.tracks?.size ?: 0} songs",
                                artworkMediaUri = album?.tracks?.firstOrNull()?.contentUri,
                                artworkAlbumUri = album?.artworkUri,
                                tracks = album?.tracks.orEmpty(),
                                playlists = libraryState.playlists,
                                currentPlayingTrackId = playbackState.currentTrack?.id,
                                onBack = { navController.popBackStack() },
                                onPlayTracks = { tracks, idx, shuf -> playTracksWithNotificationCheck(tracks, idx, shuf) },
                                onPlayNext = { viewModel.audioController.playNext(it) },
                                onAddToQueue = { viewModel.audioController.addToQueue(it) },
                                onToggleFavorite = { viewModel.toggleFavorite(it, MediaType.AUDIO) },
                                onAddTrackToPlaylist = { pid, ids -> viewModel.addTracksToPlaylist(pid, ids) },
                                onCreatePlaylist = { name, ids -> viewModel.createPlaylist(name, ids) }
                            )
                        }

                        composable<ArtistDetailRoute> { entry ->
                            val args = entry.toRoute<ArtistDetailRoute>()
                            val artist = libraryState.artists.firstOrNull { it.artistName == args.artistName }
                            MusicGroupDetailScreen(
                                title = args.artistName,
                                subtitle = "${artist?.albumCount ?: 0} albums • ${artist?.tracks?.size ?: 0} songs",
                                artworkMediaUri = artist?.tracks?.firstOrNull()?.contentUri,
                                artworkAlbumUri = artist?.artworkUri,
                                tracks = artist?.tracks.orEmpty(),
                                playlists = libraryState.playlists,
                                currentPlayingTrackId = playbackState.currentTrack?.id,
                                onBack = { navController.popBackStack() },
                                onPlayTracks = { tracks, idx, shuf -> playTracksWithNotificationCheck(tracks, idx, shuf) },
                                onPlayNext = { viewModel.audioController.playNext(it) },
                                onAddToQueue = { viewModel.audioController.addToQueue(it) },
                                onToggleFavorite = { viewModel.toggleFavorite(it, MediaType.AUDIO) },
                                onAddTrackToPlaylist = { pid, ids -> viewModel.addTracksToPlaylist(pid, ids) },
                                onCreatePlaylist = { name, ids -> viewModel.createPlaylist(name, ids) }
                            )
                        }

                        composable<MusicFolderDetailRoute> { entry ->
                            val args = entry.toRoute<MusicFolderDetailRoute>()
                            val folder = libraryState.musicFolders.firstOrNull { it.folderPath == args.folderPath }
                            MusicGroupDetailScreen(
                                title = args.folderName,
                                subtitle = "${folder?.items?.size ?: 0} songs • ${args.folderPath}",
                                artworkMediaUri = folder?.items?.firstOrNull()?.contentUri,
                                artworkAlbumUri = folder?.items?.firstOrNull()?.artworkUri,
                                tracks = folder?.items.orEmpty(),
                                playlists = libraryState.playlists,
                                currentPlayingTrackId = playbackState.currentTrack?.id,
                                onBack = { navController.popBackStack() },
                                onPlayTracks = { tracks, idx, shuf -> playTracksWithNotificationCheck(tracks, idx, shuf) },
                                onPlayNext = { viewModel.audioController.playNext(it) },
                                onAddToQueue = { viewModel.audioController.addToQueue(it) },
                                onToggleFavorite = { viewModel.toggleFavorite(it, MediaType.AUDIO) },
                                onAddTrackToPlaylist = { pid, ids -> viewModel.addTracksToPlaylist(pid, ids) },
                                onCreatePlaylist = { name, ids -> viewModel.createPlaylist(name, ids) }
                            )
                        }

                        composable<VideoPlayerRoute> { entry ->
                            val args = entry.toRoute<VideoPlayerRoute>()
                            val video = libraryState.allVideos.firstOrNull { it.id == args.videoId }
                                ?: activeExternalVideo?.takeIf { it.id == args.videoId }
                            if (video != null) {
                                VideoPlayerScreen(
                                    initialVideo = video,
                                    playlist = activeVideoPlaylist.ifEmpty { libraryState.allVideos },
                                    settings = settingsState,
                                    isInPipMode = isInPipMode,
                                    onPauseBackgroundAudio = { viewModel.audioController.pauseForVideoPlayback() },
                                    onSavePlaybackPosition = { id, pos, dur ->
                                        viewModel.recordVideoPlayback(id, pos, dur)
                                    },
                                    onToggleFavorite = { id -> viewModel.toggleFavorite(id, MediaType.VIDEO) },
                                    onBack = { navController.popBackStack() }
                                )
                            } else {
                                LaunchedEffect(Unit) { navController.popBackStack() }
                            }
                        }
                    }
                }
            }
        }
    }
}
