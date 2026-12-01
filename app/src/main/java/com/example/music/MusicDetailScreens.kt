package com.example.music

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.data.AudioTrack
import com.example.data.PlaylistModel
import com.example.ui.components.AddToPlaylistSheet
import com.example.ui.components.AudioArtworkImage
import com.example.ui.components.AudioTrackRow
import com.example.ui.components.TrackDetailsDialog
import com.example.ui.components.TrackOptionsSheet
import com.example.ui.theme.LocalVmColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MusicGroupDetailScreen(
    title: String,
    subtitle: String,
    artworkMediaUri: String?,
    artworkAlbumUri: String?,
    tracks: List<AudioTrack>,
    playlists: List<PlaylistModel>,
    currentPlayingTrackId: Long?,
    onBack: () -> Unit,
    onPlayTracks: (List<AudioTrack>, Int, Boolean?) -> Unit,
    onPlayNext: (AudioTrack) -> Unit,
    onAddToQueue: (AudioTrack) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onAddTrackToPlaylist: (Long, List<Long>) -> Unit,
    onCreatePlaylist: (String, List<Long>) -> Unit
) {
    val vmColors = LocalVmColors.current
    var optionsTrack by remember { mutableStateOf<AudioTrack?>(null) }
    var playlistTargetTrack by remember { mutableStateOf<AudioTrack?>(null) }
    var detailsTargetTrack by remember { mutableStateOf<AudioTrack?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title, maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 120.dp)
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AudioArtworkImage(
                        mediaUri = artworkMediaUri,
                        albumArtUri = artworkAlbumUri,
                        contentDescription = title,
                        modifier = Modifier
                            .size(96.dp)
                            .clip(RoundedCornerShape(18.dp))
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(title, style = MaterialTheme.typography.headlineMedium)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (tracks.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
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
            }

            itemsIndexed(tracks, key = { _, t -> t.id }) { index, track ->
                AudioTrackRow(
                    track = track,
                    isPlayingNow = track.id == currentPlayingTrackId,
                    onClick = { onPlayTracks(tracks, index, null) },
                    onMoreClick = { optionsTrack = track },
                    onFavoriteClick = { onToggleFavorite(track.id) }
                )
            }
        }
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
            playlists = playlists,
            onDismiss = { playlistTargetTrack = null },
            onSelectPlaylist = { pid -> onAddTrackToPlaylist(pid, listOf(track.id)) },
            onCreatePlaylist = { name -> onCreatePlaylist(name, listOf(track.id)) }
        )
    }

    detailsTargetTrack?.let { track ->
        TrackDetailsDialog(track = track, onDismiss = { detailsTargetTrack = null })
    }
}
