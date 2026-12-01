package com.example.ui.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import com.example.data.VideoItem
import com.example.ui.LibraryUiState
import com.example.ui.components.AudioArtworkImage
import com.example.ui.components.AudioTrackRow
import com.example.ui.components.EmptyMediaState
import com.example.ui.components.VideoThumbnailImage
import com.example.utils.Formatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    libraryState: LibraryUiState,
    currentPlayingTrackId: Long?,
    onBack: () -> Unit,
    onPlaySongs: (List<AudioTrack>, Int) -> Unit,
    onToggleSongFavorite: (Long) -> Unit,
    onOpenAlbum: (AlbumGroup) -> Unit,
    onOpenArtist: (ArtistGroup) -> Unit,
    onOpenVideo: (VideoItem) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }

    val matchedSongs = remember(query, libraryState.allSongs) {
        if (query.isBlank()) emptyList() else libraryState.allSongs.filter {
            it.title.contains(query, ignoreCase = true) ||
                it.artist.contains(query, ignoreCase = true) ||
                it.album.contains(query, ignoreCase = true)
        }
    }
    val matchedAlbums = remember(query, libraryState.albums) {
        if (query.isBlank()) emptyList() else libraryState.albums.filter {
            it.albumName.contains(query, ignoreCase = true) ||
                it.artistName.contains(query, ignoreCase = true)
        }
    }
    val matchedArtists = remember(query, libraryState.artists) {
        if (query.isBlank()) emptyList() else libraryState.artists.filter {
            it.artistName.contains(query, ignoreCase = true)
        }
    }
    val matchedVideos = remember(query, libraryState.allVideos) {
        if (query.isBlank()) emptyList() else libraryState.allVideos.filter {
            it.title.contains(query, ignoreCase = true) ||
                it.folderName.contains(query, ignoreCase = true)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Search Library") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .testTag("search_screen")
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search songs, albums, artists, videos...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .testTag("search_input")
            )

            if (query.isBlank()) {
                EmptyMediaState(
                    icon = Icons.Rounded.Search,
                    title = "Search Your Media",
                    subtitle = "Find any song, album, artist, or local video instantly."
                )
            } else if (matchedSongs.isEmpty() && matchedAlbums.isEmpty() && matchedArtists.isEmpty() && matchedVideos.isEmpty()) {
                EmptyMediaState(
                    icon = Icons.Rounded.Search,
                    title = "No Matches Found",
                    subtitle = "No songs, albums, artists, or videos match \"$query\"."
                )
            } else {
                LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 120.dp)) {
                    if (matchedSongs.isNotEmpty()) {
                        item {
                            Text("Songs (${matchedSongs.size})", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(vertical = 8.dp))
                        }
                        items(matchedSongs, key = { "s_${it.id}" }) { track ->
                            AudioTrackRow(
                                track = track,
                                isPlayingNow = track.id == currentPlayingTrackId,
                                onClick = { onPlaySongs(matchedSongs, matchedSongs.indexOf(track).coerceAtLeast(0)) },
                                onMoreClick = {},
                                onFavoriteClick = { onToggleSongFavorite(track.id) }
                            )
                        }
                    }

                    if (matchedAlbums.isNotEmpty()) {
                        item {
                            Text("Albums (${matchedAlbums.size})", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(vertical = 8.dp))
                        }
                        items(matchedAlbums, key = { "al_${it.albumId}_${it.albumName}" }) { album ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onOpenAlbum(album) }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AudioArtworkImage(
                                    mediaUri = album.tracks.firstOrNull()?.contentUri,
                                    albumArtUri = album.artworkUri,
                                    contentDescription = album.albumName,
                                    modifier = Modifier.size(48.dp).clip(RoundedCornerShape(10.dp))
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(album.albumName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${album.artistName} • ${album.tracks.size} songs", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }

                    if (matchedArtists.isNotEmpty()) {
                        item {
                            Text("Artists (${matchedArtists.size})", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(vertical = 8.dp))
                        }
                        items(matchedArtists, key = { "ar_${it.artistName}" }) { artist ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onOpenArtist(artist) }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AudioArtworkImage(
                                    mediaUri = artist.tracks.firstOrNull()?.contentUri,
                                    albumArtUri = artist.artworkUri,
                                    contentDescription = artist.artistName,
                                    modifier = Modifier.size(48.dp).clip(RoundedCornerShape(24.dp))
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(artist.artistName, style = MaterialTheme.typography.titleSmall)
                                    Text("${artist.tracks.size} songs", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }

                    if (matchedVideos.isNotEmpty()) {
                        item {
                            Text("Videos (${matchedVideos.size})", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(vertical = 8.dp))
                        }
                        items(matchedVideos, key = { "v_${it.id}" }) { video ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onOpenVideo(video) }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                VideoThumbnailImage(
                                    videoUri = video.contentUri,
                                    contentDescription = video.title,
                                    modifier = Modifier.width(88.dp).height(54.dp).clip(RoundedCornerShape(10.dp))
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(video.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${Formatters.formatDuration(video.durationMs)} • ${video.folderName}",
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
}
