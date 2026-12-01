package com.example.services

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.AudioTrack
import com.example.data.MediaRepository
import com.example.data.MediaType
import com.example.data.PlaybackUiState
import com.example.data.RepeatModeOption
import com.example.media.EqualizerManager
import com.example.settings.SettingsDataStore
import com.example.settings.VmSettingsState
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AudioPlayerController(
    private val context: Context,
    private val repository: MediaRepository,
    private val settingsDataStore: SettingsDataStore,
    private val equalizerManager: EqualizerManager
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null

    private var activeQueue: List<AudioTrack> = emptyList()
    private var hasAttemptedRestore = false
    private var sleepTimerJob: Job? = null
    private var positionTickerJob: Job? = null

    private val _uiState = MutableStateFlow(PlaybackUiState())
    val uiState: StateFlow<PlaybackUiState> = _uiState.asStateFlow()

    init {
        scope.launch {
            PlaybackService.audioSessionIdFlow.collect { sessionId ->
                _uiState.update { it.copy(audioSessionId = sessionId) }
                if (sessionId > 0) {
                    equalizerManager.attachToAudioSession(sessionId)
                }
            }
        }
    }

    fun connect() {
        if (controllerFuture != null) return
        val sessionToken = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                runCatching {
                    val mediaController = future.get()
                    controller = mediaController
                    attachPlayerListener(mediaController)
                    syncStateFromPlayer(mediaController)
                }
            },
            MoreExecutors.directExecutor()
        )
    }

    private fun attachPlayerListener(player: Player) {
        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                syncStateFromPlayer(player)
                if (isPlaying) {
                    startPositionTicker()
                } else {
                    stopPositionTicker()
                    persistCurrentSession()
                }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                syncStateFromPlayer(player)
                val trackId = mediaItem?.mediaId?.toLongOrNull()
                if (trackId != null) {
                    val track = activeQueue.firstOrNull { it.id == trackId }
                    scope.launch {
                        repository.recordPlayback(
                            mediaId = trackId,
                            mediaType = MediaType.AUDIO,
                            positionMs = player.currentPosition.coerceAtLeast(0L),
                            durationMs = track?.durationMs ?: player.duration.coerceAtLeast(0L)
                        )
                    }
                }
                persistCurrentSession()
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                syncStateFromPlayer(player)
            }

            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                syncStateFromPlayer(player)
            }

            override fun onRepeatModeChanged(repeatMode: Int) {
                syncStateFromPlayer(player)
            }
        })
    }

    fun restoreLastSessionIfNeeded(availableTracks: List<AudioTrack>, settings: VmSettingsState) {
        if (hasAttemptedRestore || availableTracks.isEmpty()) return
        val player = controller ?: return
        if (player.mediaItemCount > 0) {
            hasAttemptedRestore = true
            return
        }
        hasAttemptedRestore = true
        if (!settings.resumeAudioOnStart || settings.lastAudioMediaId <= 0L) return

        val trackMap = availableTracks.associateBy { it.id }
        val restoredQueue = settings.lastAudioQueueIds.mapNotNull { trackMap[it] }
        if (restoredQueue.isEmpty()) return

        val startIndex = restoredQueue.indexOfFirst { it.id == settings.lastAudioMediaId }
            .takeIf { it >= 0 } ?: 0

        activeQueue = restoredQueue
        player.setMediaItems(restoredQueue.map { it.toMediaItem() }, startIndex, settings.lastAudioPositionMs.coerceAtLeast(0L))
        player.shuffleModeEnabled = settings.defaultShuffle
        player.repeatMode = settings.defaultRepeatMode.toPlayerRepeatMode()
        player.prepare()
        player.pause()
        syncStateFromPlayer(player)
    }

    fun playTracks(tracks: List<AudioTrack>, startIndex: Int = 0, shuffle: Boolean? = null) {
        if (tracks.isEmpty()) return
        connect()
        val safeIndex = startIndex.coerceIn(0, tracks.lastIndex)
        activeQueue = tracks

        val player = controller
        if (player != null) {
            if (shuffle != null) {
                player.shuffleModeEnabled = shuffle
            }
            player.setMediaItems(tracks.map { it.toMediaItem() }, safeIndex, 0L)
            player.prepare()
            player.play()
            syncStateFromPlayer(player)
            val chosen = tracks[safeIndex]
            scope.launch {
                repository.recordPlayback(chosen.id, MediaType.AUDIO, 0L, chosen.durationMs)
            }
            persistCurrentSession()
        } else {
            // Queue action right after controller finishes connecting
            scope.launch {
                delay(250)
                controller?.let {
                    if (shuffle != null) it.shuffleModeEnabled = shuffle
                    it.setMediaItems(tracks.map { t -> t.toMediaItem() }, safeIndex, 0L)
                    it.prepare()
                    it.play()
                    syncStateFromPlayer(it)
                }
            }
        }
    }

    fun togglePlayPause() {
        val player = controller ?: return
        if (player.isPlaying) {
            player.pause()
        } else {
            if (player.playbackState == Player.STATE_IDLE && player.mediaItemCount > 0) {
                player.prepare()
            }
            player.play()
        }
    }

    fun pauseForVideoPlayback() {
        controller?.let {
            if (it.isPlaying) {
                it.pause()
                persistCurrentSession()
            }
        }
    }

    fun seekTo(positionMs: Long) {
        val player = controller ?: return
        val clamped = positionMs.coerceAtLeast(0L)
        player.seekTo(clamped)
        _uiState.update { it.copy(positionMs = clamped) }
        persistCurrentSession()
    }

    fun seekToNext() {
        val player = controller ?: return
        if (player.hasNextMediaItem()) {
            player.seekToNextMediaItem()
        } else if (player.mediaItemCount > 0) {
            player.seekTo(0, 0L)
        }
    }

    fun seekToPrevious() {
        val player = controller ?: return
        if (player.currentPosition > 3000L) {
            player.seekTo(0L)
        } else if (player.hasPreviousMediaItem()) {
            player.seekToPreviousMediaItem()
        } else {
            player.seekTo(0L)
        }
    }

    fun toggleShuffle() {
        val player = controller ?: return
        player.shuffleModeEnabled = !player.shuffleModeEnabled
        syncStateFromPlayer(player)
    }

    fun cycleRepeatMode() {
        val player = controller ?: return
        val next = when (player.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        player.repeatMode = next
        syncStateFromPlayer(player)
    }

    fun setPlaybackSpeed(speed: Float) {
        val player = controller ?: return
        val clamped = speed.coerceIn(0.5f, 2.0f)
        player.setPlaybackSpeed(clamped)
        _uiState.update { it.copy(playbackSpeed = clamped) }
    }

    fun playNext(track: AudioTrack) {
        val player = controller ?: run {
            playTracks(listOf(track), 0)
            return
        }
        if (activeQueue.isEmpty()) {
            playTracks(listOf(track), 0)
            return
        }
        val insertIndex = (player.currentMediaItemIndex + 1).coerceAtMost(activeQueue.size)
        val mutable = activeQueue.toMutableList()
        mutable.add(insertIndex, track)
        activeQueue = mutable
        player.addMediaItem(insertIndex, track.toMediaItem())
        syncStateFromPlayer(player)
        persistCurrentSession()
    }

    fun addToQueue(track: AudioTrack) {
        val player = controller ?: run {
            playTracks(listOf(track), 0)
            return
        }
        if (activeQueue.isEmpty()) {
            playTracks(listOf(track), 0)
            return
        }
        activeQueue = activeQueue + track
        player.addMediaItem(track.toMediaItem())
        syncStateFromPlayer(player)
        persistCurrentSession()
    }

    fun removeFromQueue(index: Int) {
        val player = controller ?: return
        if (index !in activeQueue.indices) return
        val mutable = activeQueue.toMutableList()
        mutable.removeAt(index)
        activeQueue = mutable
        player.removeMediaItem(index)
        syncStateFromPlayer(player)
        persistCurrentSession()
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        val player = controller ?: return
        if (fromIndex !in activeQueue.indices || toIndex !in activeQueue.indices || fromIndex == toIndex) return
        val mutable = activeQueue.toMutableList()
        val moved = mutable.removeAt(fromIndex)
        mutable.add(toIndex, moved)
        activeQueue = mutable
        player.moveMediaItem(fromIndex, toIndex)
        syncStateFromPlayer(player)
        persistCurrentSession()
    }

    fun jumpToQueueIndex(index: Int) {
        val player = controller ?: return
        if (index !in activeQueue.indices) return
        player.seekTo(index, 0L)
        if (!player.isPlaying) {
            player.play()
        }
    }

    fun startSleepTimer(minutes: Int) {
        sleepTimerJob?.cancel()
        if (minutes <= 0) {
            _uiState.update { it.copy(sleepTimerRemainingMs = 0L) }
            return
        }
        val totalMs = minutes * 60_000L
        _uiState.update { it.copy(sleepTimerRemainingMs = totalMs) }
        sleepTimerJob = scope.launch {
            var remaining = totalMs
            while (remaining > 0L) {
                delay(1000L)
                remaining = (remaining - 1000L).coerceAtLeast(0L)
                _uiState.update { it.copy(sleepTimerRemainingMs = remaining) }
            }
            controller?.pause()
            persistCurrentSession()
        }
    }

    fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        _uiState.update { it.copy(sleepTimerRemainingMs = 0L) }
    }

    fun refreshTrackMetadata(updatedTracks: List<AudioTrack>) {
        if (activeQueue.isEmpty()) return
        val map = updatedTracks.associateBy { it.id }
        activeQueue = activeQueue.map { map[it.id] ?: it }
        controller?.let { syncStateFromPlayer(it) }
    }

    private fun startPositionTicker() {
        positionTickerJob?.cancel()
        positionTickerJob = scope.launch {
            var tickCount = 0
            while (true) {
                val player = controller
                if (player != null) {
                    val pos = player.currentPosition.coerceAtLeast(0L)
                    val dur = player.duration.takeIf { it > 0L }
                        ?: _uiState.value.currentTrack?.durationMs
                        ?: 0L
                    _uiState.update { it.copy(positionMs = pos, durationMs = dur) }
                    tickCount++
                    if (tickCount % 15 == 0) {
                        persistCurrentSession()
                    }
                }
                delay(300L)
            }
        }
    }

    private fun stopPositionTicker() {
        positionTickerJob?.cancel()
        positionTickerJob = null
    }

    private fun syncStateFromPlayer(player: Player) {
        val index = player.currentMediaItemIndex
        val mediaId = player.currentMediaItem?.mediaId?.toLongOrNull()
        val current = activeQueue.getOrNull(index)
            ?: mediaId?.let { id -> activeQueue.firstOrNull { it.id == id } }
        val duration = player.duration.takeIf { it > 0L } ?: current?.durationMs ?: 0L
        _uiState.update {
            it.copy(
                currentTrack = current,
                queue = activeQueue,
                currentIndex = index,
                isPlaying = player.isPlaying,
                positionMs = player.currentPosition.coerceAtLeast(0L),
                durationMs = duration,
                shuffleEnabled = player.shuffleModeEnabled,
                repeatMode = player.repeatMode.toRepeatOption(),
                playbackSpeed = player.playbackParameters.speed
            )
        }
    }

    private fun persistCurrentSession() {
        val current = _uiState.value.currentTrack ?: return
        val pos = controller?.currentPosition?.coerceAtLeast(0L) ?: _uiState.value.positionMs
        val queueIds = activeQueue.map { it.id }
        scope.launch(Dispatchers.IO) {
            settingsDataStore.savePlaybackSession(current.id, pos, queueIds)
        }
    }

    fun release() {
        persistCurrentSession()
        stopPositionTicker()
        sleepTimerJob?.cancel()
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        controller = null
    }

    private fun AudioTrack.toMediaItem(): MediaItem {
        val metadataBuilder = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(album)
        artworkUri?.let { metadataBuilder.setArtworkUri(Uri.parse(it)) }
        return MediaItem.Builder()
            .setMediaId(id.toString())
            .setUri(contentUri)
            .setMediaMetadata(metadataBuilder.build())
            .build()
    }

    private fun RepeatModeOption.toPlayerRepeatMode(): Int = when (this) {
        RepeatModeOption.OFF -> Player.REPEAT_MODE_OFF
        RepeatModeOption.ALL -> Player.REPEAT_MODE_ALL
        RepeatModeOption.ONE -> Player.REPEAT_MODE_ONE
    }

    private fun Int.toRepeatOption(): RepeatModeOption = when (this) {
        Player.REPEAT_MODE_ALL -> RepeatModeOption.ALL
        Player.REPEAT_MODE_ONE -> RepeatModeOption.ONE
        else -> RepeatModeOption.OFF
    }
}
