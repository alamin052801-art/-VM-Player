package com.example.music

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AlbumGroup
import com.example.data.ArtistGroup
import com.example.data.AudioTrack
import com.example.data.FolderGroup
import com.example.data.PlaylistModel
import com.example.data.SortOption
import com.example.settings.VmSettingsState
import com.example.ui.LibraryUiState
import com.example.ui.components.AddToPlaylistSheet
import com.example.ui.components.AudioArtworkImage
import com.example.ui.components.AudioTrackRow
import com.example.ui.components.EmptyMediaState
import com.example.ui.components.PermissionRationaleCard
import com.example.ui.components.SortPickerSheet
import com.example.ui.components.TrackDetailsDialog
import com.example.ui.components.TrackOptionsSheet
import com.example.ui.theme.LocalVmColors

enum class MusicTab(val label: String) {
    ALL_SONGS("All Songs"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    FOLDERS("Folders"),
    RECENT("Recently Played"),
    FAVORITES("Favorites"),
    PLAYLISTS("Playlists")
}

@Composable
fun MusicLibraryScreen(
    libraryState: LibraryUiState,
    settings: VmSettingsState,
    currentPlayingTrackId: Long?,
    onPlayTracks: (List<AudioTrack>, Int, Boolean?) -> Unit,
    onPlayNext: (AudioTrack) -> Unit,
    onAddToQueue: (AudioTrack) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onAddTrackToPlaylist: (Long, List<Long>) -> Unit,
    onCreatePlaylist: (String, List<Long>) -> Unit,
    onOpenAlbum: (AlbumGroup) -> Unit,
    onOpenArtist: (ArtistGroup) -> Unit,
    onOpenFolder: (FolderGroup<AudioTrack>) -> Unit,
    onOpenPlaylist: (PlaylistModel) -> Unit,
    onExcludeFolder: (String, String) -> Unit,
    onChangeSort: (SortOption, Boolean) -> Unit,
    onRescanMusic: () -> Unit,
    onOpenSearch: () -> Unit,
    onRequestAudioPermission: () -> Unit,
    onPickAudioFiles: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by rememberSaveable { mutableStateOf(MusicTab.ALL_SONGS) }
    var showSortSheet by rememberSaveable { mutableStateOf(false) }
    var optionsTrack by remember { mutableStateOf<AudioTrack?>(null) }
    var playlistTargetTrack by remember { mutableStateOf<AudioTrack?>(null) }
    var detailsTargetTrack by remember { mutableStateOf<AudioTrack?>(null) }

    val vmColors = LocalVmColors.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("music_library_screen")
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Music", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "${libraryState.allSongs.size} songs • ${libraryState.albums.size} albums",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onOpenSearch) {
                    Icon(Icons.Rounded.Search, contentDescription = "Search music")
                }
                IconButton(onClick = { showSortSheet = true }) {
                    Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = "Sort music")
                }
                IconButton(onClick = onPickAudioFiles) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = "Pick audio files")
                }
                if (libraryState.isScanningAudio) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                } else {
                    IconButton(onClick = onRescanMusic) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Rescan music")
                    }
                }
            }
        }

        // Category Tabs
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(MusicTab.entries) { tab ->
                val selected = selectedTab == tab
                FilterChip(
                    selected = selected,
                    onClick = { selectedTab = tab },
                    label = { Text(tab.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = vmColors.primaryAccent.copy(alpha = 0.22f),
                        selectedLabelColor = vmColors.primaryAccent
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (!libraryState.permissionSnapshot.hasAudioAccess && libraryState.allSongs.isEmpty()) {
            PermissionRationaleCard(
                title = "Audio Permission Needed",
                description = "Allow access to audio files to automatically organize your songs, albums, artists, and folders offline.",
                grantLabel = "Allow Audio",
                onGrantClick = onRequestAudioPermission,
                onPickFilesClick = onPickAudioFiles,
                modifier = Modifier.padding(16.dp)
            )
            return
        }

        when (selectedTab) {
            MusicTab.ALL_SONGS -> TrackListTabContent(
                tracks = libraryState.allSongs,
                emptyTitle = "No Songs Found",
                emptySubtitle = "Add audio files or tap Pick Files to open songs directly.",
                currentPlayingTrackId = currentPlayingTrackId,
                onPlayTracks = onPlayTracks,
                onTrackMore = { optionsTrack = it },
                onToggleFavorite = onToggleFavorite,
                onPickAudioFiles = onPickAudioFiles
            )

            MusicTab.ALBUMS -> {
                if (libraryState.albums.isEmpty()) {
                    EmptyMediaState(Icons.Rounded.Album, "No Albums", "Scan your music library to see albums.")
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(156.dp),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 120.dp, top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(libraryState.albums, key = { "${it.albumId}_${it.albumName}" }) { album ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = vmColors.cardSurface,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onOpenAlbum(album) }
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    AudioArtworkImage(
                                        mediaUri = album.tracks.firstOrNull()?.contentUri,
                                        albumArtUri = album.artworkUri,
                                        contentDescription = album.albumName,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(136.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(album.albumName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${album.artistName} • ${album.tracks.size} songs",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            MusicTab.ARTISTS -> {
                if (libraryState.artists.isEmpty()) {
                    EmptyMediaState(Icons.Rounded.Person, "No Artists", "Your artists will appear here after scanning.")
                } else {
                    LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 120.dp)) {
                        items(libraryState.artists, key = { it.artistName }) { artist ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onOpenArtist(artist) }
                                    .padding(vertical = 10.dp, horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AudioArtworkImage(
                                    mediaUri = artist.tracks.firstOrNull()?.contentUri,
                                    albumArtUri = artist.artworkUri,
                                    contentDescription = artist.artistName,
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(RoundedCornerShape(27.dp))
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(artist.artistName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${artist.albumCount} albums • ${artist.tracks.size} songs",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            MusicTab.FOLDERS -> {
                if (libraryState.musicFolders.isEmpty()) {
                    EmptyMediaState(Icons.Rounded.Folder, "No Music Folders", "Audio folders will appear here.")
                } else {
                    LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 120.dp)) {
                        items(libraryState.musicFolders, key = { it.folderPath }) { folder ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onOpenFolder(folder) }
                                    .padding(vertical = 10.dp, horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(vmColors.primaryAccent.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Folder, contentDescription = null, tint = vmColors.primaryAccent)
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(folder.folderName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${folder.items.size} songs • ${folder.folderPath}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(onClick = { onExcludeFolder(folder.folderPath, folder.folderName) }) {
                                    Icon(
                                        Icons.Rounded.FolderOff,
                                        contentDescription = "Exclude folder",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            MusicTab.RECENT -> TrackListTabContent(
                tracks = libraryState.recentlyPlayedMusic,
                emptyTitle = "No Recently Played Songs",
                emptySubtitle = "Songs you listen to will show up here.",
                currentPlayingTrackId = currentPlayingTrackId,
                onPlayTracks = onPlayTracks,
                onTrackMore = { optionsTrack = it },
                onToggleFavorite = onToggleFavorite,
                onPickAudioFiles = onPickAudioFiles
            )

            MusicTab.FAVORITES -> TrackListTabContent(
                tracks = libraryState.favoriteMusic,
                emptyTitle = "No Favorite Songs",
                emptySubtitle = "Tap the heart icon on any song to save it here.",
                currentPlayingTrackId = currentPlayingTrackId,
                onPlayTracks = onPlayTracks,
                onTrackMore = { optionsTrack = it },
                onToggleFavorite = onToggleFavorite,
                onPickAudioFiles = onPickAudioFiles
            )

            MusicTab.PLAYLISTS -> {
                if (libraryState.playlists.isEmpty()) {
                    EmptyMediaState(Icons.Rounded.MusicNote, "No Playlists Yet", "Create playlists from the Playlists tab or any track menu.")
                } else {
                    LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 120.dp)) {
                        items(libraryState.playlists, key = { it.id }) { playlist ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onOpenPlaylist(playlist) }
                                    .padding(vertical = 10.dp, horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AudioArtworkImage(
                                    mediaUri = playlist.tracks.firstOrNull()?.contentUri,
                                    albumArtUri = playlist.displayArtworkUri,
                                    contentDescription = playlist.name,
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(playlist.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "${playlist.tracks.size} songs",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSortSheet) {
        SortPickerSheet(
            title = "Sort Music By",
            options = SortOption.entries,
            selectedOption = settings.musicSortOption,
            ascending = settings.musicSortAscending,
            onSelect = onChangeSort,
            onDismiss = { showSortSheet = false }
        )
    }

    optionsTrack?.let { track ->
        TrackOptionsSheet(
            track = track,
            onDismiss = { optionsTrack = null },
            onPlayNext = { onPlayNext(track) },
            onAddToQueue = { onAddToQueue(track) },
            onAddToPlaylist = { playlistTargetTrack = track },
            onToggleFavorite = { onToggleFavorite(track.id) },
            onShowDetails = { detailsTargetTrack = track }
        )
    }

    playlistTargetTrack?.let { track ->
        AddToPlaylistSheet(
            playlists = libraryState.playlists,
            onDismiss = { playlistTargetTrack = null },
            onSelectPlaylist = { pid -> onAddTrackToPlaylist(pid, listOf(track.id)) },
            onCreatePlaylist = { name -> onCreatePlaylist(name, listOf(track.id)) }
        )
    }

    detailsTargetTrack?.let { track ->
        TrackDetailsDialog(track = track, onDismiss = { detailsTargetTrack = null })
    }
}

@Composable
private fun TrackListTabContent(
    tracks: List<AudioTrack>,
    emptyTitle: String,
    emptySubtitle: String,
    currentPlayingTrackId: Long?,
    onPlayTracks: (List<AudioTrack>, Int, Boolean?) -> Unit,
    onTrackMore: (AudioTrack) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onPickAudioFiles: () -> Unit
) {
    val vmColors = LocalVmColors.current
    if (tracks.isEmpty()) {
        EmptyMediaState(
            icon = Icons.Rounded.MusicNote,
            title = emptyTitle,
            subtitle = emptySubtitle,
            actionLabel = "Pick Audio Files",
            onAction = onPickAudioFiles
        )
    } else {
        LazyColumn(contentPadding = PaddingValues(start = 8.dp, end = 8.dp, bottom = 120.dp)) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { onPlayTracks(tracks, 0, false) },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = vmColors.primaryAccent)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Play All")
                    }
                    OutlinedButton(
                        onClick = { onPlayTracks(tracks, tracks.indices.random(), true) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Shuffle")
                    }
                }
            }
            itemsIndexed(tracks, key = { _, item -> item.id }) { index, track ->
                AudioTrackRow(
                    track = track,
                    isPlayingNow = track.id == currentPlayingTrackId,
                    onClick = { onPlayTracks(tracks, index, null) },
                    onMoreClick = { onTrackMore(track) },
                    onFavoriteClick = { onToggleFavorite(track.id) }
                )
            }
        }
    }
}
