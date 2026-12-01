package com.example.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.RepeatModeOption
import com.example.data.SortOption
import com.example.data.VideoOrientationPreference
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "vm_player_settings")

data class VmSettingsState(
    val themeMode: ThemeMode = ThemeMode.AMOLED_BLACK,
    val accentPreset: AccentPreset = AccentPreset.VIOLET_BLUE,
    val defaultShuffle: Boolean = false,
    val defaultRepeatMode: RepeatModeOption = RepeatModeOption.OFF,
    val resumeAudioOnStart: Boolean = true,
    val defaultSleepTimerMinutes: Int = 30,
    val defaultVideoSpeed: Float = 1.0f,
    val defaultVideoOrientation: VideoOrientationPreference = VideoOrientationPreference.AUTO,
    val subtitlesEnabledByDefault: Boolean = true,
    val subtitleFontSizeSp: Float = 18f,
    val resumeVideoPosition: Boolean = true,
    val musicSortOption: SortOption = SortOption.NAME,
    val musicSortAscending: Boolean = true,
    val videoSortOption: SortOption = SortOption.DATE_ADDED,
    val videoSortAscending: Boolean = false,
    val lastAudioMediaId: Long = -1L,
    val lastAudioPositionMs: Long = 0L,
    val lastAudioQueueIds: List<Long> = emptyList()
)

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_PRESET = stringPreferencesKey("accent_preset")
        val DEFAULT_SHUFFLE = booleanPreferencesKey("default_shuffle")
        val DEFAULT_REPEAT = stringPreferencesKey("default_repeat")
        val RESUME_AUDIO = booleanPreferencesKey("resume_audio")
        val SLEEP_TIMER_MINUTES = intPreferencesKey("sleep_timer_minutes")
        val DEFAULT_VIDEO_SPEED = floatPreferencesKey("default_video_speed")
        val DEFAULT_VIDEO_ORIENTATION = stringPreferencesKey("default_video_orientation")
        val SUBTITLES_ENABLED = booleanPreferencesKey("subtitles_enabled")
        val SUBTITLE_FONT_SIZE = floatPreferencesKey("subtitle_font_size")
        val RESUME_VIDEO_POS = booleanPreferencesKey("resume_video_pos")
        val MUSIC_SORT_OPTION = stringPreferencesKey("music_sort_option")
        val MUSIC_SORT_ASC = booleanPreferencesKey("music_sort_asc")
        val VIDEO_SORT_OPTION = stringPreferencesKey("video_sort_option")
        val VIDEO_SORT_ASC = booleanPreferencesKey("video_sort_asc")
        val LAST_AUDIO_MEDIA_ID = longPreferencesKey("last_audio_media_id")
        val LAST_AUDIO_POS_MS = longPreferencesKey("last_audio_pos_ms")
        val LAST_AUDIO_QUEUE_IDS = stringPreferencesKey("last_audio_queue_ids")
    }

    val settingsFlow: Flow<VmSettingsState> = context.dataStore.data.map { prefs ->
        VmSettingsState(
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.AMOLED_BLACK,
            accentPreset = prefs[Keys.ACCENT_PRESET]?.let { runCatching { AccentPreset.valueOf(it) }.getOrNull() }
                ?: AccentPreset.VIOLET_BLUE,
            defaultShuffle = prefs[Keys.DEFAULT_SHUFFLE] ?: false,
            defaultRepeatMode = prefs[Keys.DEFAULT_REPEAT]?.let { runCatching { RepeatModeOption.valueOf(it) }.getOrNull() }
                ?: RepeatModeOption.OFF,
            resumeAudioOnStart = prefs[Keys.RESUME_AUDIO] ?: true,
            defaultSleepTimerMinutes = prefs[Keys.SLEEP_TIMER_MINUTES] ?: 30,
            defaultVideoSpeed = prefs[Keys.DEFAULT_VIDEO_SPEED] ?: 1.0f,
            defaultVideoOrientation = prefs[Keys.DEFAULT_VIDEO_ORIENTATION]?.let {
                runCatching { VideoOrientationPreference.valueOf(it) }.getOrNull()
            } ?: VideoOrientationPreference.AUTO,
            subtitlesEnabledByDefault = prefs[Keys.SUBTITLES_ENABLED] ?: true,
            subtitleFontSizeSp = prefs[Keys.SUBTITLE_FONT_SIZE] ?: 18f,
            resumeVideoPosition = prefs[Keys.RESUME_VIDEO_POS] ?: true,
            musicSortOption = prefs[Keys.MUSIC_SORT_OPTION]?.let { runCatching { SortOption.valueOf(it) }.getOrNull() }
                ?: SortOption.NAME,
            musicSortAscending = prefs[Keys.MUSIC_SORT_ASC] ?: true,
            videoSortOption = prefs[Keys.VIDEO_SORT_OPTION]?.let { runCatching { SortOption.valueOf(it) }.getOrNull() }
                ?: SortOption.DATE_ADDED,
            videoSortAscending = prefs[Keys.VIDEO_SORT_ASC] ?: false,
            lastAudioMediaId = prefs[Keys.LAST_AUDIO_MEDIA_ID] ?: -1L,
            lastAudioPositionMs = prefs[Keys.LAST_AUDIO_POS_MS] ?: 0L,
            lastAudioQueueIds = prefs[Keys.LAST_AUDIO_QUEUE_IDS]
                ?.split(",")
                ?.mapNotNull { it.toLongOrNull() }
                ?: emptyList()
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAccentPreset(preset: AccentPreset) {
        context.dataStore.edit { it[Keys.ACCENT_PRESET] = preset.name }
    }

    suspend fun setDefaultShuffle(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DEFAULT_SHUFFLE] = enabled }
    }

    suspend fun setDefaultRepeatMode(mode: RepeatModeOption) {
        context.dataStore.edit { it[Keys.DEFAULT_REPEAT] = mode.name }
    }

    suspend fun setResumeAudioOnStart(enabled: Boolean) {
        context.dataStore.edit { it[Keys.RESUME_AUDIO] = enabled }
    }

    suspend fun setDefaultSleepTimerMinutes(minutes: Int) {
        context.dataStore.edit { it[Keys.SLEEP_TIMER_MINUTES] = minutes }
    }

    suspend fun setDefaultVideoSpeed(speed: Float) {
        context.dataStore.edit { it[Keys.DEFAULT_VIDEO_SPEED] = speed }
    }

    suspend fun setDefaultVideoOrientation(orientation: VideoOrientationPreference) {
        context.dataStore.edit { it[Keys.DEFAULT_VIDEO_ORIENTATION] = orientation.name }
    }

    suspend fun setSubtitlesEnabledByDefault(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SUBTITLES_ENABLED] = enabled }
    }

    suspend fun setSubtitleFontSizeSp(sizeSp: Float) {
        context.dataStore.edit { it[Keys.SUBTITLE_FONT_SIZE] = sizeSp }
    }

    suspend fun setResumeVideoPosition(enabled: Boolean) {
        context.dataStore.edit { it[Keys.RESUME_VIDEO_POS] = enabled }
    }

    suspend fun setMusicSort(option: SortOption, ascending: Boolean) {
        context.dataStore.edit {
            it[Keys.MUSIC_SORT_OPTION] = option.name
            it[Keys.MUSIC_SORT_ASC] = ascending
        }
    }

    suspend fun setVideoSort(option: SortOption, ascending: Boolean) {
        context.dataStore.edit {
            it[Keys.VIDEO_SORT_OPTION] = option.name
            it[Keys.VIDEO_SORT_ASC] = ascending
        }
    }

    suspend fun savePlaybackSession(mediaId: Long, positionMs: Long, queueIds: List<Long>) {
        context.dataStore.edit {
            it[Keys.LAST_AUDIO_MEDIA_ID] = mediaId
            it[Keys.LAST_AUDIO_POS_MS] = positionMs
            it[Keys.LAST_AUDIO_QUEUE_IDS] = queueIds.take(250).joinToString(",")
        }
    }

    suspend fun resetAllPreferences() {
        context.dataStore.edit { it.clear() }
    }
}
