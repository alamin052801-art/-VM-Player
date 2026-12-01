package com.example

import com.example.data.AudioTrack
import com.example.data.PlaylistModel
import com.example.data.RepeatModeOption
import com.example.data.SortOption
import com.example.data.VideoItem
import com.example.utils.Formatters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VmPlayerUnitTest {

    @Test
    fun formattersHandleDurationsSizesResolutionsAndBitrates() {
        assertEquals("0:00", Formatters.formatDuration(0L))
        assertEquals("0:45", Formatters.formatDuration(45_000L))
        assertEquals("3:05", Formatters.formatDuration(185_000L))
        assertEquals("1:01:05", Formatters.formatDuration(3_665_000L))

        assertEquals("0 B", Formatters.formatFileSize(0L))
        assertEquals("512 KB", Formatters.formatFileSize(512L * 1024L))
        assertEquals("2.0 MB", Formatters.formatFileSize(2L * 1024L * 1024L))
        assertEquals("1.50 GB", Formatters.formatFileSize((1.5 * 1024 * 1024 * 1024).toLong()))

        assertEquals("1920×1080 (1080p)", Formatters.formatResolution(1920, 1080))
        assertEquals("3840×2160 (4K)", Formatters.formatResolution(3840, 2160))
        assertEquals("Unknown", Formatters.formatResolution(0, 0))

        assertEquals("320 kbps", Formatters.formatBitrate(320_000))
        assertEquals("Variable", Formatters.formatBitrate(0))
        assertEquals("Music", Formatters.extractFolderName("/storage/emulated/0/Music/"))
    }

    @Test
    fun videoContinueWatchingAndProgressCalculations() {
        val early = VideoItem(1, "V1", 100_000L, 1000, 0, 1920, 1080, "uri", "p", "f", "video/mp4", lastPositionMs = 1500L)
        val middle = VideoItem(2, "V2", 100_000L, 1000, 0, 1920, 1080, "uri", "p", "f", "video/mp4", lastPositionMs = 40_000L)
        val finished = VideoItem(3, "V3", 100_000L, 1000, 0, 1920, 1080, "uri", "p", "f", "video/mp4", lastPositionMs = 97_000L)

        assertFalse(early.isContinueWatching)
        assertTrue(middle.isContinueWatching)
        assertFalse(finished.isContinueWatching)
        assertEquals(0.4f, middle.progressFraction, 0.001f)
    }

    @Test
    fun playlistModelComputesTotalDurationAndArtworkFallback() {
        val t1 = AudioTrack(1, "Track 1", "Artist A", "Album 1", 10, 180_000L, 1000, 100, "u1", null, "Music", "Music", "audio/mpeg")
        val t2 = AudioTrack(2, "Track 2", "Artist B", "Album 2", 20, 240_000L, 2000, 200, "u2", "art://2", "Music", "Music", "audio/flac")

        val playlist = PlaylistModel(
            id = 1L,
            name = "Favorites Mix",
            customArtworkUri = null,
            createdAt = 1L,
            updatedAt = 2L,
            tracks = listOf(t1, t2)
        )

        assertEquals(420_000L, playlist.totalDurationMs)
        assertEquals("art://2", playlist.displayArtworkUri)

        val customPlaylist = playlist.copy(customArtworkUri = "content://custom/cover")
        assertEquals("content://custom/cover", customPlaylist.displayArtworkUri)

        val emptyPlaylist = playlist.copy(tracks = emptyList())
        assertEquals(0L, emptyPlaylist.totalDurationMs)
        assertNull(emptyPlaylist.displayArtworkUri)
    }

    @Test
    fun enumLabelsAreWellDefined() {
        assertEquals("Date Added", SortOption.DATE_ADDED.label)
        assertEquals("Repeat One", RepeatModeOption.ONE.label)
    }
}
