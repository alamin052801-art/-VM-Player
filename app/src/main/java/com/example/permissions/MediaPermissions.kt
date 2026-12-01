package com.example.permissions

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

data class MediaPermissionSnapshot(
    val hasAudioAccess: Boolean,
    val hasFullVideoAccess: Boolean,
    val hasSelectedVisualAccess: Boolean,
    val hasNotificationPermission: Boolean
) {
    val hasAnyVideoAccess: Boolean
        get() = hasFullVideoAccess || hasSelectedVisualAccess

    val hasAnyMediaAccess: Boolean
        get() = hasAudioAccess || hasAnyVideoAccess
}

object MediaPermissions {

    fun checkSnapshot(context: Context): MediaPermissionSnapshot {
        val hasNotification = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            isGranted(context, Manifest.permission.POST_NOTIFICATIONS)
        } else {
            true
        }

        return when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> {
                val audio = isGranted(context, Manifest.permission.READ_MEDIA_AUDIO)
                val video = isGranted(context, Manifest.permission.READ_MEDIA_VIDEO)
                val selectedVisual = isGranted(context, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)
                MediaPermissionSnapshot(
                    hasAudioAccess = audio,
                    hasFullVideoAccess = video,
                    hasSelectedVisualAccess = !video && selectedVisual,
                    hasNotificationPermission = hasNotification
                )
            }

            Build.VERSION.SDK_INT == Build.VERSION_CODES.TIRAMISU -> {
                MediaPermissionSnapshot(
                    hasAudioAccess = isGranted(context, Manifest.permission.READ_MEDIA_AUDIO),
                    hasFullVideoAccess = isGranted(context, Manifest.permission.READ_MEDIA_VIDEO),
                    hasSelectedVisualAccess = false,
                    hasNotificationPermission = hasNotification
                )
            }

            else -> {
                val legacy = isGranted(context, Manifest.permission.READ_EXTERNAL_STORAGE)
                MediaPermissionSnapshot(
                    hasAudioAccess = legacy,
                    hasFullVideoAccess = legacy,
                    hasSelectedVisualAccess = false,
                    hasNotificationPermission = true
                )
            }
        }
    }

    fun requiredMediaPermissions(): Array<String> {
        return when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> arrayOf(
                Manifest.permission.READ_MEDIA_AUDIO,
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
            )

            Build.VERSION.SDK_INT == Build.VERSION_CODES.TIRAMISU -> arrayOf(
                Manifest.permission.READ_MEDIA_AUDIO,
                Manifest.permission.READ_MEDIA_VIDEO
            )

            else -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }

    fun requiredAudioPermissions(): Array<String> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(Manifest.permission.READ_MEDIA_AUDIO)
        } else {
            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }

    fun requiredVideoPermissions(): Array<String> {
        return when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> arrayOf(
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
            )

            Build.VERSION.SDK_INT == Build.VERSION_CODES.TIRAMISU -> arrayOf(
                Manifest.permission.READ_MEDIA_VIDEO
            )

            else -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }

    fun notificationPermissionOrNull(): String? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.POST_NOTIFICATIONS
        } else {
            null
        }
    }

    private fun isGranted(context: Context, permission: String): Boolean {
        return ContextCompat.checkSelfPermission(context, permission) ==
            PackageManager.PERMISSION_GRANTED
    }
}
