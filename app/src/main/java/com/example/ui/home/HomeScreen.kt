package com.example.ui.home

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AudioTrack
import com.example.data.VideoItem
import com.example.ui.LibraryUiState
import com.example.ui.components.AudioArtworkImage
import com.example.ui.components.EmptyMediaState
import com.example.ui.components.PermissionRationaleCard
import com.example.ui.components.VideoThumbnailImage
import com.example.ui.components.VmLogoMark
import com.example.ui.theme.LocalVmColors
import com.example.utils.Formatters

@Composable
fun HomeScreen(
    libraryState: LibraryUiState,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenMusicLibrary: () -> Unit,
    onOpenVideoLibrary: () -> Unit,
    onPlayAudioTrack: (List<AudioTrack>, Int) -> Unit,
    onShuffleAllAudio: () -> Unit,
    onOpenVideo: (VideoItem) -> Unit,
    onRequestMediaPermissions: () -> Unit,
    onPickMediaFiles: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vmColors = LocalVmColors.current
    val perms = libraryState.permissionSnapshot

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("home_screen"),
        contentPadding = PaddingValues(bottom = 120.dp)
    ) {
        // Top Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                VmLogoMark()
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = onOpenSearch,
                        modifier = Modifier.testTag("home_search_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search media",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("home_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Open settings",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }
        }

        // Hero Showcase Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(172.dp)
                    .clip(RoundedCornerShape(24.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_banner),
                    contentDescription = "VM Player Studio Banner",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.25f),
                                    Color.Black.copy(alpha = 0.85f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "LOCAL STUDIO PLAYBACK",
                        style = MaterialTheme.typography.labelSmall,
                        color = vmColors.primaryAccent
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Your Music. Your Videos.",
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White
                            )
                            Text(
                                text = "${libraryState.allSongs.size} songs • ${libraryState.allVideos.size} videos ready offline",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.78f)
                            )
                        }
                        if (libraryState.allSongs.isNotEmpty()) {
                            Button(
                                onClick = onShuffleAllAudio,
                                colors = ButtonDefaults.buttonColors(containerColor = vmColors.primaryAccent),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Shuffle")
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }

        // Permission banner if missing
        if (!perms.hasAudioAccess || !perms.hasAnyVideoAccess) {
            item {
                PermissionRationaleCard(
                    title = "Access Your Local Media",
                    description = "VM Player reads local audio and video directly on your device—100% offline, never uploaded. Grant access or pick individual files.",
                    grantLabel = "Grant Access",
                    onGrantClick = onRequestMediaPermissions,
                    onPickFilesClick = onPickMediaFiles,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
        }

        // Quick Access Library Cards
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                QuickAccessCard(
                    icon = Icons.Rounded.LibraryMusic,
                    title = "Music Library",
                    subtitle = "${libraryState.allSongs.size} tracks • ${libraryState.albums.size} albums",
                    gradient = listOf(vmColors.primaryAccent.copy(alpha = 0.25f), vmColors.cardSurface),
                    onClick = onOpenMusicLibrary,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_quick_music")
                )
                QuickAccessCard(
                    icon = Icons.Rounded.VideoLibrary,
                    title = "Video Library",
                    subtitle = "${libraryState.allVideos.size} videos • ${libraryState.videoFolders.size} folders",
                    gradient = listOf(vmColors.secondaryAccent.copy(alpha = 0.25f), vmColors.cardSurface),
                    onClick = onOpenVideoLibrary,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_quick_video")
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
        }

        // Continue Watching
        if (libraryState.continueWatchingVideos.isNotEmpty()) {
            item {
                HomeSectionHeader("Continue Watching", onSeeAll = onOpenVideoLibrary)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(libraryState.continueWatchingVideos.take(10), key = { "cw_${it.id}" }) { video ->
                        HomeVideoCard(
                            video = video,
                            showProgress = true,
                            onClick = { onOpenVideo(video) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(22.dp))
            }
        }

        // Recently Played Music
        if (libraryState.recentlyPlayedMusic.isNotEmpty()) {
            item {
                HomeSectionHeader("Recently Played", onSeeAll = onOpenMusicLibrary)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(libraryState.recentlyPlayedMusic.take(12), key = { "rp_${it.id}" }) { track ->
                        HomeMusicCard(
                            track = track,
                            onClick = {
                                val list = libraryState.recentlyPlayedMusic
                                onPlayAudioTrack(list, list.indexOf(track).coerceAtLeast(0))
                            }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(22.dp))
            }
        }

        // Recently Added Music
        if (libraryState.recentlyAddedMusic.isNotEmpty()) {
            item {
                HomeSectionHeader("Recently Added Music", onSeeAll = onOpenMusicLibrary)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(libraryState.recentlyAddedMusic.take(12), key = { "ram_${it.id}" }) { track ->
                        HomeMusicCard(
                            track = track,
                            onClick = {
                                val list = libraryState.recentlyAddedMusic
                                onPlayAudioTrack(list, list.indexOf(track).coerceAtLeast(0))
                            }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(22.dp))
            }
        }

        // Recently Added Videos
        if (libraryState.recentlyAddedVideos.isNotEmpty()) {
            item {
                HomeSectionHeader("Recently Added Videos", onSeeAll = onOpenVideoLibrary)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(libraryState.recentlyAddedVideos.take(10), key = { "rav_${it.id}" }) { video ->
                        HomeVideoCard(
                            video = video,
                            showProgress = false,
                            onClick = { onOpenVideo(video) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(22.dp))
            }
        }

        // Favorite Music
        if (libraryState.favoriteMusic.isNotEmpty()) {
            item {
                HomeSectionHeader("Favorite Music", onSeeAll = onOpenMusicLibrary)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(libraryState.favoriteMusic.take(12), key = { "fm_${it.id}" }) { track ->
                        HomeMusicCard(
                            track = track,
                            showFavoriteBadge = true,
                            onClick = {
                                val list = libraryState.favoriteMusic
                                onPlayAudioTrack(list, list.indexOf(track).coerceAtLeast(0))
                            }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(22.dp))
            }
        }

        // Favorite Videos
        if (libraryState.favoriteVideos.isNotEmpty()) {
            item {
                HomeSectionHeader("Favorite Videos", onSeeAll = onOpenVideoLibrary)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(libraryState.favoriteVideos.take(10), key = { "fv_${it.id}" }) { video ->
                        HomeVideoCard(
                            video = video,
                            showProgress = false,
                            onClick = { onOpenVideo(video) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(22.dp))
            }
        }

        // Empty Dashboard State when permission is granted but library has no files yet
        if (perms.hasAnyMediaAccess && libraryState.allSongs.isEmpty() && libraryState.allVideos.isEmpty()) {
            item {
                EmptyMediaState(
                    icon = Icons.Rounded.LibraryMusic,
                    title = "No Local Media Found",
                    subtitle = "Add MP3, FLAC, MP4, or MKV files to your device or pick files directly from storage.",
                    actionLabel = "Pick Media Files",
                    onAction = onPickMediaFiles
                )
            }
        }
    }
}

@Composable
private fun QuickAccessCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    gradient: List<Color>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent,
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.linearGradient(gradient))
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HomeSectionHeader(
    title: String,
    onSeeAll: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = "See all",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onSeeAll)
                .padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun HomeMusicCard(
    track: AudioTrack,
    showFavoriteBadge: Boolean = false,
    onClick: () -> Unit
) {
    val vmColors = LocalVmColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = vmColors.cardSurface,
        modifier = Modifier
            .width(142.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(122.dp)
                    .clip(RoundedCornerShape(12.dp))
            ) {
                AudioArtworkImage(
                    mediaUri = track.contentUri,
                    albumArtUri = track.artworkUri,
                    contentDescription = track.title,
                    modifier = Modifier.fillMaxSize()
                )
                if (showFavoriteBadge) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.65f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = null,
                            tint = vmColors.primaryAccent,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = track.artist,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HomeVideoCard(
    video: VideoItem,
    showProgress: Boolean,
    onClick: () -> Unit
) {
    val vmColors = LocalVmColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = vmColors.cardSurface,
        modifier = Modifier
            .width(210.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(118.dp)
            ) {
                VideoThumbnailImage(
                    videoUri = video.contentUri,
                    contentDescription = video.title,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.6f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Play video",
                        tint = Color.White
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.72f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = Formatters.formatDuration(video.durationMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White
                    )
                }
            }
            if (showProgress) {
                LinearProgressIndicator(
                    progress = { video.progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp),
                    color = vmColors.secondaryAccent,
                    trackColor = Color.White.copy(alpha = 0.1f)
                )
            }
            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (showProgress) {
                        "Resume at ${Formatters.formatDuration(video.lastPositionMs)}"
                    } else {
                        video.folderName
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
