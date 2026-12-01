package com.example.video

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.util.Rational
import android.util.TypedValue
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toAndroidRectF
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.graphics.toRect
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import com.example.data.VideoAspectMode
import com.example.data.VideoItem
import com.example.data.VideoOrientationPreference
import com.example.settings.VmSettingsState
import com.example.ui.components.DetailLine
import com.example.ui.theme.LocalVmColors
import com.example.utils.Formatters
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private data class TrackOption(
    val label: String,
    val groupIndex: Int,
    val trackIndex: Int,
    val isSelected: Boolean
)

@OptIn(UnstableApi::class)
@Composable
fun VideoPlayerScreen(
    initialVideo: VideoItem,
    playlist: List<VideoItem>,
    settings: VmSettingsState,
    isInPipMode: Boolean,
    onPauseBackgroundAudio: () -> Unit,
    onSavePlaybackPosition: (Long, Long, Long) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findComponentActivity() }
    val vmColors = LocalVmColors.current

    val orderedList = remember(playlist, initialVideo) {
        if (playlist.any { it.id == initialVideo.id }) playlist else listOf(initialVideo)
    }
    var currentIndex by remember(initialVideo.id) {
        mutableIntStateOf(orderedList.indexOfFirst { it.id == initialVideo.id }.coerceAtLeast(0))
    }
    val currentVideo = orderedList.getOrNull(currentIndex) ?: initialVideo

    var isPlaying by remember { mutableStateOf(true) }
    var currentPositionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(currentVideo.durationMs.coerceAtLeast(0L)) }
    var playbackSpeed by remember { mutableFloatStateOf(settings.defaultVideoSpeed) }
    var aspectMode by remember { mutableStateOf(VideoAspectMode.FIT) }
    var isLandscape by remember {
        mutableStateOf(settings.defaultVideoOrientation == VideoOrientationPreference.LANDSCAPE)
    }
    var isScreenLocked by remember { mutableStateOf(false) }
    var controlsVisible by remember { mutableStateOf(true) }
    var playerErrorMsg by remember { mutableStateOf<String?>(null) }
    var externalSubtitleUri by remember { mutableStateOf<Uri?>(null) }

    var showSpeedDialog by remember { mutableStateOf(false) }
    var showAudioTrackDialog by remember { mutableStateOf(false) }
    var showSubtitleDialog by remember { mutableStateOf(false) }
    var showDetailsDialog by remember { mutableStateOf(false) }

    var audioTrackOptions by remember { mutableStateOf<List<TrackOption>>(emptyList()) }
    var subtitleTrackOptions by remember { mutableStateOf<List<TrackOption>>(emptyList()) }
    var currentTracksSnapshot by remember { mutableStateOf(Tracks.EMPTY) }

    // Gesture HUD overlay states
    var hudText by remember { mutableStateOf<String?>(null) }
    var hudIconType by remember { mutableStateOf<String?>(null) }
    var doubleTapHint by remember { mutableStateOf<String?>(null) }

    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }
    var currentBrightness by remember {
        mutableFloatStateOf(
            activity?.window?.attributes?.screenBrightness?.takeIf { it in 0f..1f } ?: 0.6f
        )
    }
    var currentVolumeRatio by remember {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val cur = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        mutableFloatStateOf(cur.toFloat() / max.toFloat())
    }

    val exoPlayer = remember {
        val attrs = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()
        ExoPlayer.Builder(context)
            .setAudioAttributes(attrs, true)
            .setHandleAudioBecomingNoisy(true)
            .build()
    }

    val subtitlePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            externalSubtitleUri = uri
        }
    }

    // Pause background music when entering video player
    LaunchedEffect(Unit) {
        onPauseBackgroundAudio()
    }

    // System bars immersive mode & orientation management
    DisposableEffect(activity, isLandscape) {
        val window = activity?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }
        if (activity != null) {
            activity.requestedOrientation = when {
                isLandscape -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                settings.defaultVideoOrientation == VideoOrientationPreference.PORTRAIT ->
                    ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                else -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
        onDispose {
            if (window != null) {
                WindowCompat.getInsetsController(window, window.decorView)
                    .show(WindowInsetsCompat.Type.systemBars())
            }
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    // Load video into ExoPlayer when track or external subtitle changes
    LaunchedEffect(currentVideo.id, currentVideo.contentUri, externalSubtitleUri) {
        playerErrorMsg = null
        val itemBuilder = MediaItem.Builder()
            .setMediaId(currentVideo.id.toString())
            .setUri(currentVideo.contentUri)

        externalSubtitleUri?.let { subUri ->
            val subMime = when {
                subUri.toString().endsWith(".vtt", ignoreCase = true) -> MimeTypes.TEXT_VTT
                subUri.toString().endsWith(".ass", ignoreCase = true) -> MimeTypes.TEXT_SSA
                else -> MimeTypes.APPLICATION_SUBRIP
            }
            itemBuilder.setSubtitleConfigurations(
                listOf(
                    MediaItem.SubtitleConfiguration.Builder(subUri)
                        .setMimeType(subMime)
                        .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                        .build()
                )
            )
        }

        val startPos = if (settings.resumeVideoPosition && currentVideo.isContinueWatching) {
            currentVideo.lastPositionMs
        } else 0L

        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
            .buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !settings.subtitlesEnabledByDefault)
            .build()
        exoPlayer.setMediaItem(itemBuilder.build())
        exoPlayer.setPlaybackSpeed(playbackSpeed)
        exoPlayer.prepare()
        if (startPos > 0L) {
            exoPlayer.seekTo(startPos)
        }
        exoPlayer.playWhenReady = true
    }

    // Listen to ExoPlayer events & save playback position
    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
                if (!playing) {
                    val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
                    val dur = exoPlayer.duration.takeIf { it > 0L } ?: currentVideo.durationMs
                    onSavePlaybackPosition(currentVideo.id, pos, dur)
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    durationMs = exoPlayer.duration.takeIf { it > 0L } ?: currentVideo.durationMs
                }
                if (playbackState == Player.STATE_ENDED) {
                    onSavePlaybackPosition(currentVideo.id, durationMs, durationMs)
                    if (currentIndex < orderedList.lastIndex) {
                        currentIndex += 1
                    }
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                currentTracksSnapshot = tracks
                val audioOpts = mutableListOf<TrackOption>()
                val subOpts = mutableListOf<TrackOption>()
                tracks.groups.forEachIndexed { gIdx, group ->
                    when (group.type) {
                        C.TRACK_TYPE_AUDIO -> {
                            for (tIdx in 0 until group.length) {
                                val fmt = group.getTrackFormat(tIdx)
                                val lang = fmt.language?.uppercase() ?: "UND"
                                val label = listOfNotNull(fmt.label, lang, fmt.sampleMimeType?.substringAfter('/'))
                                    .distinct()
                                    .joinToString(" • ")
                                audioOpts.add(TrackOption(label, gIdx, tIdx, group.isTrackSelected(tIdx)))
                            }
                        }
                        C.TRACK_TYPE_TEXT -> {
                            for (tIdx in 0 until group.length) {
                                val fmt = group.getTrackFormat(tIdx)
                                val lang = fmt.language?.uppercase() ?: "Subtitle"
                                val label = fmt.label ?: lang
                                subOpts.add(TrackOption(label, gIdx, tIdx, group.isTrackSelected(tIdx)))
                            }
                        }
                    }
                }
                audioTrackOptions = audioOpts
                subtitleTrackOptions = subOpts
            }

            override fun onPlayerError(error: PlaybackException) {
                playerErrorMsg = "Cannot play this video format on this device (${error.errorCodeName})."
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
            val dur = exoPlayer.duration.takeIf { it > 0L } ?: currentVideo.durationMs
            onSavePlaybackPosition(currentVideo.id, pos, dur)
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    // Periodic position update & persistence
    LaunchedEffect(isPlaying, currentVideo.id) {
        var count = 0
        while (true) {
            currentPositionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            val dur = exoPlayer.duration.takeIf { it > 0L } ?: currentVideo.durationMs
            if (dur > 0L) durationMs = dur
            count++
            if (isPlaying && count % 10 == 0) {
                onSavePlaybackPosition(currentVideo.id, currentPositionMs, durationMs)
            }
            delay(400L)
        }
    }

    // Auto-hide playback controls after 3.5 seconds
    LaunchedEffect(controlsVisible, isPlaying, isScreenLocked) {
        if (controlsVisible && isPlaying && !isScreenLocked) {
            delay(3500L)
            controlsVisible = false
        }
    }

    // Auto-hide gesture HUDs
    LaunchedEffect(hudText) {
        if (hudText != null) {
            delay(1000L)
            hudText = null
            hudIconType = null
        }
    }

    LaunchedEffect(doubleTapHint) {
        if (doubleTapHint != null) {
            delay(800L)
            doubleTapHint = null
        }
    }

    // Picture-in-Picture support for Android O..R onUserLeaveHint
    val pipSupported = remember(context) {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            context.packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)
    }

    if (pipSupported && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && Build.VERSION.SDK_INT < Build.VERSION_CODES.S && activity != null) {
        DisposableEffect(activity, exoPlayer) {
            val leaveListener = Runnable {
                val params = buildSafePipParams(exoPlayer.videoSize, null, false)
                runCatching { activity.enterPictureInPictureMode(params) }
            }
            activity.addOnUserLeaveHintListener(leaveListener)
            onDispose { activity.removeOnUserLeaveHintListener(leaveListener) }
        }
    }

    BackHandler {
        onBack()
    }

    val pipModifier = if (pipSupported && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && activity != null) {
        Modifier.onGloballyPositioned { coords ->
            val rect = coords.boundsInWindow().toAndroidRectF().toRect()
            val params = buildSafePipParams(exoPlayer.videoSize, rect, isPlaying)
            runCatching { activity.setPictureInPictureParams(params) }
        }
    } else {
        Modifier
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .then(pipModifier)
            .testTag("video_player_screen")
    ) {
        // Video Surface container supporting explicit aspect ratio modes
        val aspectContainerModifier = when (aspectMode) {
            VideoAspectMode.RATIO_16_9 -> Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
            VideoAspectMode.RATIO_4_3 -> Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .aspectRatio(4f / 3f)
            else -> Modifier.fillMaxSize()
        }

        Box(modifier = aspectContainerModifier) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        setBackgroundColor(AndroidColor.BLACK)
                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        subtitleView?.apply {
                            setFixedTextSize(TypedValue.COMPLEX_UNIT_SP, settings.subtitleFontSizeSp)
                            setStyle(
                                CaptionStyleCompat(
                                    AndroidColor.WHITE,
                                    AndroidColor.argb(145, 0, 0, 0),
                                    AndroidColor.TRANSPARENT,
                                    CaptionStyleCompat.EDGE_TYPE_DROP_SHADOW,
                                    AndroidColor.BLACK,
                                    null
                                )
                            )
                        }
                        player = exoPlayer
                    }
                },
                update = { view ->
                    view.resizeMode = when (aspectMode) {
                        VideoAspectMode.FIT, VideoAspectMode.RATIO_16_9, VideoAspectMode.RATIO_4_3 ->
                            AspectRatioFrameLayout.RESIZE_MODE_FIT
                        VideoAspectMode.FILL -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                        VideoAspectMode.ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    }
                    view.subtitleView?.setFixedTextSize(TypedValue.COMPLEX_UNIT_SP, settings.subtitleFontSizeSp)
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        // Gesture Layer (Tap, Double Tap Seek, Brightness & Volume Drag)
        if (!isInPipMode) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(isScreenLocked) {
                        detectTapGestures(
                            onTap = {
                                controlsVisible = !controlsVisible
                            },
                            onDoubleTap = { offset ->
                                if (isScreenLocked) return@detectTapGestures
                                val width = size.width.toFloat().coerceAtLeast(1f)
                                if (offset.x < width * 0.42f) {
                                    val target = (exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L)
                                    exoPlayer.seekTo(target)
                                    doubleTapHint = "-10s"
                                } else if (offset.x > width * 0.58f) {
                                    val dur = exoPlayer.duration.takeIf { it > 0L } ?: Long.MAX_VALUE
                                    val target = (exoPlayer.currentPosition + 10_000L).coerceAtMost(dur)
                                    exoPlayer.seekTo(target)
                                    doubleTapHint = "+10s"
                                } else {
                                    if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                                }
                            }
                        )
                    }
                    .pointerInput(isScreenLocked, activity) {
                        detectVerticalDragGestures { change, dragAmount ->
                            if (isScreenLocked) return@detectVerticalDragGestures
                            val width = size.width.toFloat().coerceAtLeast(1f)
                            val height = size.height.toFloat().coerceAtLeast(1f)
                            val delta = -dragAmount / (height * 0.7f)

                            if (change.position.x < width * 0.5f) {
                                // Left side: Screen Brightness
                                val next = (currentBrightness + delta).coerceIn(0.05f, 1.0f)
                                currentBrightness = next
                                activity?.window?.let { win ->
                                    val lp = win.attributes
                                    lp.screenBrightness = next
                                    win.attributes = lp
                                }
                                hudIconType = "brightness"
                                hudText = "Brightness ${(next * 100).roundToInt()}%"
                            } else {
                                // Right side: Media Volume
                                val next = (currentVolumeRatio + delta).coerceIn(0f, 1.0f)
                                currentVolumeRatio = next
                                val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                                val targetVol = (next * maxVol).roundToInt().coerceIn(0, maxVol)
                                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, targetVol, 0)
                                hudIconType = "volume"
                                hudText = "Volume ${(next * 100).roundToInt()}%"
                            }
                        }
                    }
            )
        }

        // Error overlay if file/codec unsupported
        playerErrorMsg?.let { msg ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.Black.copy(alpha = 0.85f),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(msg, color = Color.White, style = MaterialTheme.typography.bodyLarge)
                    Spacer(modifier = Modifier.height(12.dp))
                    TextButton(onClick = onBack) { Text("Back to Videos") }
                }
            }
        }

        // Gesture HUD Pill
        hudText?.let { text ->
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.Black.copy(alpha = 0.75f),
                modifier = Modifier.align(Alignment.Center)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (hudIconType == "brightness") Icons.Rounded.Brightness6 else Icons.Rounded.VolumeUp,
                        contentDescription = null,
                        tint = vmColors.secondaryAccent
                    )
                    Text(text, color = Color.White, style = MaterialTheme.typography.titleMedium)
                }
            }
        }

        // Double-tap seek indicator
        doubleTapHint?.let { hint ->
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = vmColors.secondaryAccent.copy(alpha = 0.85f),
                modifier = Modifier
                    .align(if (hint.startsWith("-")) Alignment.CenterStart else Alignment.CenterEnd)
                    .padding(horizontal = 36.dp)
            ) {
                Text(
                    text = hint,
                    color = Color.White,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                )
            }
        }

        // Player Controls Overlay
        AnimatedVisibility(
            visible = controlsVisible && !isInPipMode,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            if (isScreenLocked) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .safeDrawingPadding()
                        .padding(16.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.Black.copy(alpha = 0.72f),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { isScreenLocked = false }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = "Unlock", tint = Color.White)
                            Text("Locked • Tap to unlock", color = Color.White, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.7f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.82f)
                                )
                            )
                        )
                        .safeDrawingPadding()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Top Controls Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("video_player_back")) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = currentVideo.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${Formatters.formatResolution(currentVideo.width, currentVideo.height)} • ${aspectMode.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.72f)
                            )
                        }
                        IconButton(onClick = { onToggleFavorite(currentVideo.id) }) {
                            Icon(
                                imageVector = if (currentVideo.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = "Favorite video",
                                tint = if (currentVideo.isFavorite) vmColors.primaryAccent else Color.White
                            )
                        }
                        if (pipSupported && activity != null) {
                            IconButton(
                                onClick = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                        val params = buildSafePipParams(exoPlayer.videoSize, null, isPlaying)
                                        runCatching { activity.enterPictureInPictureMode(params) }
                                    }
                                }
                            ) {
                                Icon(Icons.Rounded.PictureInPictureAlt, contentDescription = "Picture in Picture", tint = Color.White)
                            }
                        }
                        IconButton(onClick = { showDetailsDialog = true }) {
                            Icon(Icons.Rounded.Info, contentDescription = "Video details", tint = Color.White)
                        }
                    }

                    // Center Transport Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                if (currentIndex > 0) currentIndex -= 1 else exoPlayer.seekTo(0L)
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous video", tint = Color.White, modifier = Modifier.size(32.dp))
                        }
                        IconButton(
                            onClick = { exoPlayer.seekTo((exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L)) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Rounded.Replay10, contentDescription = "Back 10s", tint = Color.White, modifier = Modifier.size(32.dp))
                        }
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(vmColors.accentBrush)
                                .clickable {
                                    if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                                }
                                .testTag("video_play_pause_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = Color.White,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                val dur = exoPlayer.duration.takeIf { it > 0L } ?: Long.MAX_VALUE
                                exoPlayer.seekTo((exoPlayer.currentPosition + 10_000L).coerceAtMost(dur))
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Rounded.Forward10, contentDescription = "Forward 10s", tint = Color.White, modifier = Modifier.size(32.dp))
                        }
                        IconButton(
                            onClick = {
                                if (currentIndex < orderedList.lastIndex) currentIndex += 1
                            },
                            enabled = currentIndex < orderedList.lastIndex,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                Icons.Rounded.SkipNext,
                                contentDescription = "Next video",
                                tint = if (currentIndex < orderedList.lastIndex) Color.White else Color.White.copy(alpha = 0.35f),
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }

                    // Bottom Seek & Quick Tools Row
                    Column {
                        val safeDur = durationMs.coerceAtLeast(1L)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = Formatters.formatDuration(currentPositionMs),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                            Slider(
                                value = currentPositionMs.toFloat().coerceIn(0f, safeDur.toFloat()),
                                onValueChange = { pos ->
                                    currentPositionMs = pos.toLong()
                                    exoPlayer.seekTo(pos.toLong())
                                },
                                valueRange = 0f..safeDur.toFloat(),
                                colors = SliderDefaults.colors(
                                    thumbColor = vmColors.secondaryAccent,
                                    activeTrackColor = vmColors.secondaryAccent,
                                    inactiveTrackColor = Color.White.copy(alpha = 0.25f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 8.dp)
                            )
                            Text(
                                text = Formatters.formatDuration(durationMs),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { isScreenLocked = true }) {
                                Icon(Icons.Rounded.LockOpen, contentDescription = "Lock controls", tint = Color.White)
                            }
                            IconButton(onClick = { isLandscape = !isLandscape }) {
                                Icon(Icons.Rounded.ScreenRotation, contentDescription = "Rotate screen", tint = Color.White)
                            }
                            IconButton(onClick = {
                                val nextOrd = (aspectMode.ordinal + 1) % VideoAspectMode.entries.size
                                aspectMode = VideoAspectMode.entries[nextOrd]
                            }) {
                                Icon(Icons.Rounded.AspectRatio, contentDescription = "Aspect ratio", tint = Color.White)
                            }
                            IconButton(onClick = { showSpeedDialog = true }) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Speed, contentDescription = "Playback speed", tint = Color.White, modifier = Modifier.size(20.dp))
                                }
                            }
                            IconButton(onClick = { showAudioTrackDialog = true }) {
                                Icon(Icons.Rounded.Audiotrack, contentDescription = "Audio tracks", tint = Color.White)
                            }
                            IconButton(onClick = { showSubtitleDialog = true }) {
                                Icon(Icons.Rounded.Subtitles, contentDescription = "Subtitles", tint = Color.White)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSpeedDialog) {
        val speeds = listOf(0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)
        AlertDialog(
            onDismissRequest = { showSpeedDialog = false },
            title = { Text("Playback Speed") },
            text = {
                Column {
                    speeds.forEach { spd ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    playbackSpeed = spd
                                    exoPlayer.setPlaybackSpeed(spd)
                                    showSpeedDialog = false
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${spd}x")
                            if (playbackSpeed == spd) {
                                Text("Active", color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSpeedDialog = false }) { Text("Close") } }
        )
    }

    if (showAudioTrackDialog) {
        AlertDialog(
            onDismissRequest = { showAudioTrackDialog = false },
            title = { Text("Audio Track") },
            text = {
                if (audioTrackOptions.isEmpty()) {
                    Text("Default stereo audio track active.")
                } else {
                    Column {
                        audioTrackOptions.forEach { opt ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        val group = currentTracksSnapshot.groups.getOrNull(opt.groupIndex)
                                        if (group != null) {
                                            exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                                .buildUpon()
                                                .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, opt.trackIndex))
                                                .build()
                                        }
                                        showAudioTrackDialog = false
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(opt.label)
                                if (opt.isSelected) Text("Active", color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showAudioTrackDialog = false }) { Text("Close") } }
        )
    }

    if (showSubtitleDialog) {
        AlertDialog(
            onDismissRequest = { showSubtitleDialog = false },
            title = { Text("Subtitles") },
            text = {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                    .buildUpon()
                                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                                    .build()
                                showSubtitleDialog = false
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text("Off (Disable Subtitles)")
                    }
                    subtitleTrackOptions.forEach { opt ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    val group = currentTracksSnapshot.groups.getOrNull(opt.groupIndex)
                                    if (group != null) {
                                        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                            .buildUpon()
                                            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                            .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, opt.trackIndex))
                                            .build()
                                    }
                                    showSubtitleDialog = false
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(opt.label)
                            if (opt.isSelected) Text("Active", color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(
                        onClick = {
                            showSubtitleDialog = false
                            subtitlePickerLauncher.launch(arrayOf("application/x-subrip", "text/vtt", "text/*"))
                        }
                    ) {
                        Text("Load External Subtitle (.srt / .vtt)")
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSubtitleDialog = false }) { Text("Close") } }
        )
    }

    if (showDetailsDialog) {
        AlertDialog(
            onDismissRequest = { showDetailsDialog = false },
            title = { Text("Video Info") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    DetailLine("Title", currentVideo.title)
                    DetailLine("Duration", Formatters.formatDuration(durationMs))
                    DetailLine("Resolution", Formatters.formatResolution(currentVideo.width, currentVideo.height))
                    DetailLine("Format", currentVideo.mimeType)
                    DetailLine("File Size", Formatters.formatFileSize(currentVideo.sizeBytes))
                    DetailLine("Folder", currentVideo.folderPath)
                }
            },
            confirmButton = { TextButton(onClick = { showDetailsDialog = false }) { Text("Close") } }
        )
    }
}

private fun buildSafePipParams(
    videoSize: VideoSize,
    sourceRect: android.graphics.Rect?,
    autoEnter: Boolean
): PictureInPictureParams {
    val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        PictureInPictureParams.Builder()
    } else {
        throw IllegalStateException("PiP requires API 26+")
    }
    if (videoSize != VideoSize.UNKNOWN && videoSize.width > 0 && videoSize.height > 0) {
        val rawRatio = videoSize.width.toFloat() / videoSize.height.toFloat()
        val safeRatio = rawRatio.coerceIn(1f / 2.39f, 2.39f)
        builder.setAspectRatio(Rational((safeRatio * 1000f).toInt(), 1000))
    } else {
        builder.setAspectRatio(Rational(16, 9))
    }
    if (sourceRect != null) {
        builder.setSourceRectHint(sourceRect)
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        builder.setAutoEnterEnabled(autoEnter)
    }
    return builder.build()
}

private tailrec fun Context.findComponentActivity(): ComponentActivity? = when (this) {
    is ComponentActivity -> this
    is ContextWrapper -> baseContext.findComponentActivity()
    else -> null
}
