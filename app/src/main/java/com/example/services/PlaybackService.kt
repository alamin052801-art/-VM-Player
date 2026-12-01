package com.example.services

import android.app.PendingIntent
import android.content.Intent
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.example.MainActivity
import com.example.R
import com.example.VmPlayerApplication
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService() {

    companion object {
        const val EXTRA_OPEN_NOW_PLAYING = "extra_open_now_playing"

        private val _audioSessionIdFlow = MutableStateFlow(0)
        val audioSessionIdFlow: StateFlow<Int> = _audioSessionIdFlow.asStateFlow()
    }

    private var mediaSession: MediaSession? = null
    private lateinit var player: ExoPlayer
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    override fun onCreate() {
        super.onCreate()

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        player = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()

        _audioSessionIdFlow.value = player.audioSessionId

        player.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                _audioSessionIdFlow.value = audioSessionId
            }

            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                // Skip gracefully to next playable item if a local file is corrupted/unsupported
                if (player.hasNextMediaItem()) {
                    player.seekToNextMediaItem()
                    player.prepare()
                }
            }
        })

        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_NOW_PLAYING, true)
        }
        val sessionActivityPendingIntent = PendingIntent.getActivity(
            this,
            1001,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        setMediaNotificationProvider(
            DefaultMediaNotificationProvider.Builder(this)
                .setNotificationId(2026)
                .setChannelId("vm_player_playback")
                .setChannelName(R.string.playback_notification_channel_name)
                .build()
        )

        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(sessionActivityPendingIntent)
            .setCallback(PlaybackSessionCallback())
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val currentPlayer = mediaSession?.player
        if (currentPlayer == null || !currentPlayer.playWhenReady || currentPlayer.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        _audioSessionIdFlow.value = 0
        super.onDestroy()
    }

    private inner class PlaybackSessionCallback : MediaSession.Callback {
        override fun onPlaybackResumption(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo
        ): ListenableFuture<MediaSession.MediaItemsWithStartPosition> {
            val future = SettableFuture.create<MediaSession.MediaItemsWithStartPosition>()
            serviceScope.launch {
                try {
                    val app = applicationContext as VmPlayerApplication
                    val settings = app.container.settingsDataStore.settingsFlow.first()
                    val tracks = app.container.mediaRepository.getAudioSnapshot()
                    if (tracks.isEmpty()) {
                        future.set(MediaSession.MediaItemsWithStartPosition(emptyList(), 0, 0L))
                        return@launch
                    }
                    val trackMap = tracks.associateBy { it.id }
                    val restoredQueue = settings.lastAudioQueueIds.mapNotNull { trackMap[it] }
                        .ifEmpty { tracks }
                    val startIndex = restoredQueue.indexOfFirst { it.id == settings.lastAudioMediaId }
                        .takeIf { it >= 0 } ?: 0
                    val items = restoredQueue.map { track ->
                        MediaItem.Builder()
                            .setMediaId(track.id.toString())
                            .setUri(track.contentUri)
                            .setMediaMetadata(
                                MediaMetadata.Builder()
                                    .setTitle(track.title)
                                    .setArtist(track.artist)
                                    .setAlbumTitle(track.album)
                                    .build()
                            )
                            .build()
                    }
                    future.set(
                        MediaSession.MediaItemsWithStartPosition(
                            items,
                            startIndex,
                            settings.lastAudioPositionMs.coerceAtLeast(0L)
                        )
                    )
                } catch (t: Throwable) {
                    future.setException(t)
                }
            }
            return future
        }
    }
}
