package com.example.utils

import java.util.Locale

object Formatters {
    fun formatDuration(durationMs: Long): String {
        if (durationMs <= 0L) return "0:00"
        val totalSeconds = durationMs / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%d:%02d", minutes, seconds)
        }
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        val gb = mb / 1024.0
        return when {
            gb >= 1.0 -> String.format(Locale.US, "%.2f GB", gb)
            mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
            kb >= 1.0 -> String.format(Locale.US, "%.0f KB", kb)
            else -> "$bytes B"
        }
    }

    fun formatResolution(width: Int, height: Int): String {
        if (width <= 0 || height <= 0) return "Unknown"
        val label = when {
            height >= 2160 || width >= 3840 -> "4K"
            height >= 1440 -> "1440p"
            height >= 1080 -> "1080p"
            height >= 720 -> "720p"
            height >= 480 -> "480p"
            else -> "${height}p"
        }
        return "${width}×${height} ($label)"
    }

    fun formatBitrate(bitrateBps: Int): String {
        if (bitrateBps <= 0) return "Variable"
        return "${bitrateBps / 1000} kbps"
    }

    fun extractFolderName(pathOrRelative: String): String {
        val cleaned = pathOrRelative.trimEnd('/', '\\')
        val lastSlash = cleaned.lastIndexOf('/')
        return if (lastSlash >= 0 && lastSlash < cleaned.length - 1) {
            cleaned.substring(lastSlash + 1)
        } else {
            cleaned.ifBlank { "Root Storage" }
        }
    }
}
