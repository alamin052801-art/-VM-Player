package com.example.video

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
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.FolderGroup
import com.example.data.SortOption
import com.example.data.VideoItem
import com.example.settings.VmSettingsState
import com.example.ui.LibraryUiState
import com.example.ui.components.DetailLine
import com.example.ui.components.EmptyMediaState
import com.example.ui.components.PermissionRationaleCard
import com.example.ui.components.SheetActionRow
import com.example.ui.components.SortPickerSheet
import com.example.ui.components.VideoThumbnailImage
import com.example.ui.theme.LocalVmColors
import com.example.utils.Formatters

enum class VideoTab(val label: String) {
    ALL_VIDEOS("All Videos"),
    FOLDERS("Folders"),
    CONTINUE_WATCHING("Continue Watching"),
    RECENT("Recently Played"),
    FAVORITES("Favorites")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoLibraryScreen(
    libraryState: LibraryUiState,
    settings: VmSettingsState,
    onOpenVideo: (VideoItem, List<VideoItem>) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onExcludeFolder: (String, String) -> Unit,
    onChangeSort: (SortOption, Boolean) -> Unit,
    onRescanVideos: () -> Unit,
    onOpenSearch: () -> Unit,
    onRequestVideoPermission: () -> Unit,
    onPickVideoFiles: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by rememberSaveable { mutableStateOf(VideoTab.ALL_VIDEOS) }
    var selectedFolder by remember { mutableStateOf<FolderGroup<VideoItem>?>(null) }
    var showSortSheet by rememberSaveable { mutableStateOf(false) }
    var optionsVideo by remember { mutableStateOf<VideoItem?>(null) }
    var detailsVideo by remember { mutableStateOf<VideoItem?>(null) }

    val vmColors = LocalVmColors.current
    val perms = libraryState.permissionSnapshot

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("video_library_screen")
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
                Text(
                    text = selectedFolder?.folderName ?: "Video",
                    style = MaterialTheme.typography.headlineLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (selectedFolder != null) {
                        "${selectedFolder!!.items.size} videos in folder"
                    } else {
                        "${libraryState.allVideos.size} videos • ${libraryState.videoFolders.size} folders"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (selectedFolder != null) {
                    TextButton(onClick = { selectedFolder = null }) {
                        Text("All Folders")
                    }
                }
                IconButton(onClick = onOpenSearch) {
                    Icon(Icons.Rounded.Search, contentDescription = "Search videos")
                }
                IconButton(onClick = { showSortSheet = true }) {
                    Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = "Sort videos")
                }
                IconButton(onClick = onPickVideoFiles) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = "Pick video files")
                }
                if (libraryState.isScanningVideos) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                } else {
                    IconButton(onClick = onRescanVideos) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Rescan videos")
                    }
                }
            }
        }

        if (selectedFolder == null) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(VideoTab.entries) { tab ->
                    val selected = selectedTab == tab
                    FilterChip(
                        selected = selected,
                        onClick = { selectedTab = tab },
                        label = { Text(tab.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = vmColors.secondaryAccent.copy(alpha = 0.22f),
                            selectedLabelColor = vmColors.secondaryAccent
                        )
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        if (!perms.hasAnyVideoAccess && libraryState.allVideos.isEmpty()) {
            PermissionRationaleCard(
                title = "Video Permission Needed",
                description = "Allow access to videos to browse MP4, MKV, and WebM files on your device offline, or pick specific videos anytime.",
                grantLabel = "Allow Video",
                onGrantClick = onRequestVideoPermission,
                onPickFilesClick = onPickVideoFiles,
                modifier = Modifier.padding(16.dp)
            )
            return
        }

        if (perms.hasSelectedVisualAccess) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = vmColors.cardSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Showing selected videos only.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onRequestVideoPermission) {
                        Text("Select More")
                    }
                }
            }
        }

        if (selectedFolder != null) {
            val folderVideos = selectedFolder!!.items
            VideoListContent(
                videos = folderVideos,
                emptyTitle = "Folder Empty",
                emptySubtitle = "No videos in this folder.",
                onOpenVideo = { onOpenVideo(it, folderVideos) },
                onToggleFavorite = onToggleFavorite,
                onMoreClick = { optionsVideo = it },
                onPickVideos = onPickVideoFiles
            )
        } else {
            when (selectedTab) {
                VideoTab.ALL_VIDEOS -> VideoListContent(
                    videos = libraryState.allVideos,
                    emptyTitle = "No Videos Found",
                    emptySubtitle = "Add MP4, MKV, or WebM videos to your device or pick files directly.",
                    onOpenVideo = { onOpenVideo(it, libraryState.allVideos) },
                    onToggleFavorite = onToggleFavorite,
                    onMoreClick = { optionsVideo = it },
                    onPickVideos = onPickVideoFiles
                )

                VideoTab.FOLDERS -> {
                    if (libraryState.videoFolders.isEmpty()) {
                        EmptyMediaState(Icons.Rounded.Folder, "No Video Folders", "Video folders appear after scanning.")
                    } else {
                        LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 120.dp)) {
                            items(libraryState.videoFolders, key = { it.folderPath }) { folder ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { selectedFolder = folder }
                                        .padding(vertical = 10.dp, horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(50.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(vmColors.secondaryAccent.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.Folder, contentDescription = null, tint = vmColors.secondaryAccent)
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(folder.folderName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            "${folder.items.size} videos • ${folder.folderPath}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(onClick = { onExcludeFolder(folder.folderPath, folder.folderName) }) {
                                        Icon(Icons.Rounded.FolderOff, contentDescription = "Exclude folder", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }

                VideoTab.CONTINUE_WATCHING -> VideoListContent(
                    videos = libraryState.continueWatchingVideos,
                    emptyTitle = "Nothing in Progress",
                    emptySubtitle = "Videos you pause midway can be resumed right from here.",
                    onOpenVideo = { onOpenVideo(it, libraryState.continueWatchingVideos) },
                    onToggleFavorite = onToggleFavorite,
                    onMoreClick = { optionsVideo = it },
                    onPickVideos = onPickVideoFiles
                )

                VideoTab.RECENT -> VideoListContent(
                    videos = libraryState.recentlyPlayedVideos,
                    emptyTitle = "No Recently Played Videos",
                    emptySubtitle = "Videos you watch will appear here.",
                    onOpenVideo = { onOpenVideo(it, libraryState.recentlyPlayedVideos) },
                    onToggleFavorite = onToggleFavorite,
                    onMoreClick = { optionsVideo = it },
                    onPickVideos = onPickVideoFiles
                )

                VideoTab.FAVORITES -> VideoListContent(
                    videos = libraryState.favoriteVideos,
                    emptyTitle = "No Favorite Videos",
                    emptySubtitle = "Tap the heart icon on any video to bookmark it.",
                    onOpenVideo = { onOpenVideo(it, libraryState.favoriteVideos) },
                    onToggleFavorite = onToggleFavorite,
                    onMoreClick = { optionsVideo = it },
                    onPickVideos = onPickVideoFiles
                )
            }
        }
    }

    if (showSortSheet) {
        SortPickerSheet(
            title = "Sort Videos By",
            options = listOf(SortOption.NAME, SortOption.DURATION, SortOption.DATE_ADDED),
            selectedOption = settings.videoSortOption,
            ascending = settings.videoSortAscending,
            onSelect = onChangeSort,
            onDismiss = { showSortSheet = false }
        )
    }

    optionsVideo?.let { video ->
        ModalBottomSheet(onDismissRequest = { optionsVideo = null }) {
            Column(modifier = Modifier.padding(bottom = 24.dp)) {
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                )
                SheetActionRow(Icons.Rounded.PlayArrow, "Play Video") {
                    optionsVideo = null
                    onOpenVideo(video, libraryState.allVideos)
                }
                SheetActionRow(
                    if (video.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    if (video.isFavorite) "Remove from Favorites" else "Add to Favorites"
                ) {
                    onToggleFavorite(video.id)
                    optionsVideo = null
                }
                SheetActionRow(Icons.Rounded.Info, "Video Details") {
                    detailsVideo = video
                    optionsVideo = null
                }
            }
        }
    }

    detailsVideo?.let { video ->
        AlertDialog(
            onDismissRequest = { detailsVideo = null },
            title = { Text("Video Details") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    DetailLine("Title", video.title)
                    DetailLine("Duration", Formatters.formatDuration(video.durationMs))
                    DetailLine("Resolution", Formatters.formatResolution(video.width, video.height))
                    DetailLine("Format", video.mimeType)
                    DetailLine("File Size", Formatters.formatFileSize(video.sizeBytes))
                    DetailLine("Folder", video.folderPath)
                }
            },
            confirmButton = {
                TextButton(onClick = { detailsVideo = null }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun VideoListContent(
    videos: List<VideoItem>,
    emptyTitle: String,
    emptySubtitle: String,
    onOpenVideo: (VideoItem) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onMoreClick: (VideoItem) -> Unit,
    onPickVideos: () -> Unit
) {
    val vmColors = LocalVmColors.current
    if (videos.isEmpty()) {
        EmptyMediaState(
            icon = Icons.Rounded.Videocam,
            title = emptyTitle,
            subtitle = emptySubtitle,
            actionLabel = "Pick Video Files",
            onAction = onPickVideos
        )
    } else {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 120.dp, top = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(videos, key = { it.id }) { video ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = vmColors.cardSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onOpenVideo(video) }
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(136.dp)
                                .height(84.dp)
                                .clip(RoundedCornerShape(12.dp))
                        ) {
                            VideoThumbnailImage(
                                videoUri = video.contentUri,
                                contentDescription = video.title,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.58f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(6.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color.Black.copy(alpha = 0.75f))
                                    .padding(horizontal = 5.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = Formatters.formatDuration(video.durationMs),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                            }
                            if (video.progressFraction > 0.02f) {
                                LinearProgressIndicator(
                                    progress = { video.progressFraction },
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .height(3.dp),
                                    color = vmColors.secondaryAccent,
                                    trackColor = Color.Black.copy(alpha = 0.4f)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = video.title,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${Formatters.formatFileSize(video.sizeBytes)} • ${Formatters.formatResolution(video.width, video.height)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = video.folderName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            IconButton(
                                onClick = { onToggleFavorite(video.id) },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = if (video.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    contentDescription = "Favorite",
                                    tint = if (video.isFavorite) vmColors.primaryAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = { onMoreClick(video) },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreVert,
                                    contentDescription = "Video options",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
