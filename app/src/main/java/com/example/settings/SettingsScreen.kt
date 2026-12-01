package com.example.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.RepeatModeOption
import com.example.data.SortOption
import com.example.data.VideoOrientationPreference
import com.example.database.ExcludedFolderEntity
import com.example.media.EqualizerState
import com.example.ui.components.EqualizerBottomSheet
import com.example.ui.components.SortPickerSheet
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.LocalVmColors
import com.example.ui.theme.ThemeMode

@Composable
fun SettingsScreen(
    settings: VmSettingsState,
    excludedFolders: List<ExcludedFolderEntity>,
    equalizerState: EqualizerState,
    audioCount: Int,
    videoCount: Int,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetAccentPreset: (AccentPreset) -> Unit,
    onSetDefaultShuffle: (Boolean) -> Unit,
    onSetDefaultRepeat: (RepeatModeOption) -> Unit,
    onSetResumeAudio: (Boolean) -> Unit,
    onSetDefaultSleepMinutes: (Int) -> Unit,
    onSetDefaultVideoSpeed: (Float) -> Unit,
    onSetDefaultOrientation: (VideoOrientationPreference) -> Unit,
    onSetSubtitlesEnabled: (Boolean) -> Unit,
    onSetSubtitleFontSize: (Float) -> Unit,
    onSetResumeVideo: (Boolean) -> Unit,
    onRescanMusic: () -> Unit,
    onRescanVideos: () -> Unit,
    onRestoreExcludedFolder: (String) -> Unit,
    onChangeMusicSort: (SortOption, Boolean) -> Unit,
    onChangeVideoSort: (SortOption, Boolean) -> Unit,
    onToggleEqEnabled: (Boolean) -> Unit,
    onSelectEqPreset: (Int) -> Unit,
    onEqBandChange: (Int, Short) -> Unit,
    onResetPreferences: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vmColors = LocalVmColors.current
    var showEqSheet by remember { mutableStateOf(false) }
    var showVideoSpeedDialog by remember { mutableStateOf(false) }
    var showOrientationDialog by remember { mutableStateOf(false) }
    var showSleepDialog by remember { mutableStateOf(false) }
    var showExcludedDialog by remember { mutableStateOf(false) }
    var showMusicSortSheet by remember { mutableStateOf(false) }
    var showVideoSortSheet by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("settings_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("Settings", style = MaterialTheme.typography.headlineLarge)
            Text(
                "Customize appearance, audio, video, and local library",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // 1. Appearance
        item {
            SettingsSectionCard(title = "Appearance") {
                Text(
                    "Theme Mode",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThemeMode.entries.forEach { mode ->
                        val selected = settings.themeMode == mode
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) vmColors.primaryAccent.copy(alpha = 0.22f) else vmColors.elevatedCard,
                            modifier = Modifier
                                .weight(1f)
                                .border(
                                    width = if (selected) 1.5.dp else 0.dp,
                                    color = if (selected) vmColors.primaryAccent else Color.Transparent,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSetThemeMode(mode) }
                                .testTag("theme_${mode.name.lowercase()}")
                        ) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) vmColors.primaryAccent else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    "Accent Color",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    AccentPreset.entries.forEach { preset ->
                        val selected = settings.accentPreset == preset
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(preset.primary, preset.secondary)))
                                .border(
                                    width = if (selected) 2.5.dp else 0.dp,
                                    color = Color.White,
                                    shape = CircleShape
                                )
                                .clickable { onSetAccentPreset(preset) }
                                .testTag("accent_${preset.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(Icons.Rounded.Check, contentDescription = preset.label, tint = Color.White)
                            }
                        }
                    }
                }
            }
        }

        // 2. Music Settings
        item {
            SettingsSectionCard(title = "Music Settings") {
                SettingsValueRow(
                    title = "Audio Engine",
                    subtitle = "Media3 ExoPlayer • Native PCM / AAC / MP3 / FLAC / Opus",
                    icon = Icons.Rounded.Info,
                    onClick = {}
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                SettingsSwitchRow(
                    title = "Default Shuffle",
                    subtitle = "Enable shuffle when restoring playback sessions",
                    checked = settings.defaultShuffle,
                    onCheckedChange = onSetDefaultShuffle
                )
                SettingsValueRow(
                    title = "Default Repeat Mode",
                    subtitle = settings.defaultRepeatMode.label,
                    icon = Icons.Rounded.Palette,
                    onClick = {
                        val next = RepeatModeOption.entries[(settings.defaultRepeatMode.ordinal + 1) % RepeatModeOption.entries.size]
                        onSetDefaultRepeat(next)
                    }
                )
                SettingsSwitchRow(
                    title = "Resume Playback After Restart",
                    subtitle = "Restore last played song and queue on launch",
                    checked = settings.resumeAudioOnStart,
                    onCheckedChange = onSetResumeAudio
                )
                SettingsValueRow(
                    title = "Default Sleep Timer",
                    subtitle = "${settings.defaultSleepTimerMinutes} minutes",
                    icon = Icons.Rounded.Restore,
                    onClick = { showSleepDialog = true }
                )
                SettingsValueRow(
                    title = "Audio Equalizer",
                    subtitle = if (equalizerState.isSupported) "Device hardware EQ ready" else "Tap to open EQ controls",
                    icon = Icons.Rounded.Equalizer,
                    onClick = { showEqSheet = true }
                )
            }
        }

        // 3. Video Settings
        item {
            SettingsSectionCard(title = "Video Settings") {
                SettingsValueRow(
                    title = "Default Playback Speed",
                    subtitle = "${settings.defaultVideoSpeed}x",
                    icon = Icons.Rounded.Speed,
                    onClick = { showVideoSpeedDialog = true }
                )
                SettingsValueRow(
                    title = "Default Orientation",
                    subtitle = settings.defaultVideoOrientation.label,
                    icon = Icons.Rounded.Videocam,
                    onClick = { showOrientationDialog = true }
                )
                SettingsSwitchRow(
                    title = "Subtitles Enabled by Default",
                    subtitle = "Automatically display embedded or external subtitles",
                    checked = settings.subtitlesEnabledByDefault,
                    onCheckedChange = onSetSubtitlesEnabled
                )
                Column(modifier = Modifier.padding(vertical = 6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Subtitle Size", style = MaterialTheme.typography.titleSmall)
                        Text("${settings.subtitleFontSizeSp.toInt()} sp", style = MaterialTheme.typography.labelSmall, color = vmColors.primaryAccent)
                    }
                    Slider(
                        value = settings.subtitleFontSizeSp,
                        onValueChange = onSetSubtitleFontSize,
                        valueRange = 12f..30f
                    )
                }
                SettingsSwitchRow(
                    title = "Resume Video Position",
                    subtitle = "Continue watching from where you left off",
                    checked = settings.resumeVideoPosition,
                    onCheckedChange = onSetResumeVideo
                )
            }
        }

        // 4. Library Settings
        item {
            SettingsSectionCard(title = "Library Settings") {
                SettingsValueRow(
                    title = "Rescan Music",
                    subtitle = "$audioCount songs indexed in MediaStore",
                    icon = Icons.Rounded.Refresh,
                    onClick = onRescanMusic
                )
                SettingsValueRow(
                    title = "Rescan Videos",
                    subtitle = "$videoCount videos indexed in MediaStore",
                    icon = Icons.Rounded.Refresh,
                    onClick = onRescanVideos
                )
                SettingsValueRow(
                    title = "Excluded Folders",
                    subtitle = "${excludedFolders.size} folders hidden from library",
                    icon = Icons.Rounded.FolderOff,
                    onClick = { showExcludedDialog = true }
                )
                SettingsValueRow(
                    title = "Music Sort Preference",
                    subtitle = "${settings.musicSortOption.label} (${if (settings.musicSortAscending) "Asc" else "Desc"})",
                    icon = Icons.Rounded.Subtitles,
                    onClick = { showMusicSortSheet = true }
                )
                SettingsValueRow(
                    title = "Video Sort Preference",
                    subtitle = "${settings.videoSortOption.label} (${if (settings.videoSortAscending) "Asc" else "Desc"})",
                    icon = Icons.Rounded.Subtitles,
                    onClick = { showVideoSortSheet = true }
                )
            }
        }

        // 5. Other
        item {
            SettingsSectionCard(title = "Other") {
                SettingsValueRow(
                    title = "App Version",
                    subtitle = "VM Player v1.0.0",
                    icon = Icons.Rounded.Info,
                    onClick = { showAboutDialog = true }
                )
                SettingsValueRow(
                    title = "Privacy Information",
                    subtitle = "100% offline • No tracking • Media stays on device",
                    icon = Icons.Rounded.Lock,
                    onClick = { showPrivacyDialog = true }
                )
                SettingsValueRow(
                    title = "About VM Player",
                    subtitle = "Your Music. Your Videos. Your Player.",
                    icon = Icons.Rounded.Info,
                    onClick = { showAboutDialog = true }
                )
                SettingsValueRow(
                    title = "Reset App Preferences",
                    subtitle = "Restore default theme, playback, and sort settings",
                    icon = Icons.Rounded.DeleteSweep,
                    onClick = { showResetConfirm = true }
                )
            }
        }
    }

    if (showEqSheet) {
        EqualizerBottomSheet(
            eqState = equalizerState,
            onToggleEnabled = onToggleEqEnabled,
            onSelectPreset = onSelectEqPreset,
            onBandLevelChange = onEqBandChange,
            onDismiss = { showEqSheet = false }
        )
    }

    if (showVideoSpeedDialog) {
        val speeds = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
        AlertDialog(
            onDismissRequest = { showVideoSpeedDialog = false },
            title = { Text("Default Video Speed") },
            text = {
                Column {
                    speeds.forEach { spd ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    onSetDefaultVideoSpeed(spd)
                                    showVideoSpeedDialog = false
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${spd}x")
                            if (settings.defaultVideoSpeed == spd) Text("Selected", color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showVideoSpeedDialog = false }) { Text("Close") } }
        )
    }

    if (showOrientationDialog) {
        AlertDialog(
            onDismissRequest = { showOrientationDialog = false },
            title = { Text("Default Video Orientation") },
            text = {
                Column {
                    VideoOrientationPreference.entries.forEach { pref ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    onSetDefaultOrientation(pref)
                                    showOrientationDialog = false
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(pref.label)
                            if (settings.defaultVideoOrientation == pref) Text("Selected", color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showOrientationDialog = false }) { Text("Close") } }
        )
    }

    if (showSleepDialog) {
        val minsList = listOf(15, 30, 45, 60, 90)
        AlertDialog(
            onDismissRequest = { showSleepDialog = false },
            title = { Text("Default Sleep Timer") },
            text = {
                Column {
                    minsList.forEach { mins ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    onSetDefaultSleepMinutes(mins)
                                    showSleepDialog = false
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("$mins minutes")
                            if (settings.defaultSleepTimerMinutes == mins) Text("Selected", color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSleepDialog = false }) { Text("Close") } }
        )
    }

    if (showExcludedDialog) {
        AlertDialog(
            onDismissRequest = { showExcludedDialog = false },
            title = { Text("Excluded Folders") },
            text = {
                if (excludedFolders.isEmpty()) {
                    Text("No folders are currently excluded. You can exclude any folder from the Music or Video Folders tab.")
                } else {
                    Column {
                        excludedFolders.forEach { folder ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(folder.folderName, style = MaterialTheme.typography.titleSmall)
                                    Text(folder.folderPath, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                TextButton(onClick = { onRestoreExcludedFolder(folder.folderPath) }) {
                                    Text("Restore")
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showExcludedDialog = false }) { Text("Close") } }
        )
    }

    if (showMusicSortSheet) {
        SortPickerSheet(
            title = "Default Music Sort",
            options = SortOption.entries,
            selectedOption = settings.musicSortOption,
            ascending = settings.musicSortAscending,
            onSelect = onChangeMusicSort,
            onDismiss = { showMusicSortSheet = false }
        )
    }

    if (showVideoSortSheet) {
        SortPickerSheet(
            title = "Default Video Sort",
            options = listOf(SortOption.NAME, SortOption.DURATION, SortOption.DATE_ADDED),
            selectedOption = settings.videoSortOption,
            ascending = settings.videoSortAscending,
            onSelect = onChangeVideoSort,
            onDismiss = { showVideoSortSheet = false }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("Privacy Information") },
            text = {
                Text(
                    "VM Player operates 100% offline. No account is required, and no personal audio, video, or listening history is ever uploaded, copied, or shared outside your device. Media permissions are used solely to discover and play your local files."
                )
            },
            confirmButton = { TextButton(onClick = { showPrivacyDialog = false }) { Text("Got It") } }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text("About VM Player") },
            text = {
                Text(
                    "VM Player v1.0.0\nYour Music. Your Videos. Your Player.\n\nBuilt natively with Jetpack Compose, Material 3, Room, DataStore, and Android Media3 ExoPlayer."
                )
            },
            confirmButton = { TextButton(onClick = { showAboutDialog = false }) { Text("Close") } }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Reset Preferences?") },
            text = { Text("This restores default theme, accent color, playback, and sort preferences. Your playlists and favorites are kept safe.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onResetPreferences()
                        showResetConfirm = false
                    }
                ) { Text("Reset") }
            },
            dismissButton = { TextButton(onClick = { showResetConfirm = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    val vmColors = LocalVmColors.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = vmColors.cardSurface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = vmColors.primaryAccent
            )
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsValueRow(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
