package com.example.ui.player

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.ClosedCaptionDisabled
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.data.local.PlayerPreferences
import com.example.data.model.PlaybackRequest
import com.example.data.model.StreamFormat
import com.example.data.model.StreamSource
import com.example.data.model.SubtitleTrack
import com.example.ui.components.formatDurationMs
import com.example.ui.components.openInExternalPlayer
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ObsidianVoid
import kotlinx.coroutines.delay

@OptIn(UnstableApi::class)
@Composable
fun VideoPlayerScreen(
    request: PlaybackRequest,
    preferences: PlayerPreferences,
    hasNextEpisode: Boolean,
    onPlayNextEpisode: () -> Unit,
    onSaveProgress: (StreamSource, Long, Long) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }

    var selectedSourceIndex by remember(request.mediaId, request.episodeId) { mutableIntStateOf(0) }
    val activeSource = request.streams.getOrElse(selectedSourceIndex) { request.streams.first() }

    var customSubtitles by remember(request.mediaId, request.episodeId) { mutableStateOf(request.subtitles) }
    var selectedSubtitleIndex by remember(request.mediaId, request.episodeId) {
        mutableIntStateOf(if (preferences.subtitlesEnabled && request.subtitles.isNotEmpty()) 0 else -1)
    }

    var isPlaying by remember { mutableStateOf(true) }
    var isBuffering by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var currentPositionMs by remember { mutableLongStateOf(request.startPositionMs) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var playbackSpeed by remember { mutableFloatStateOf(preferences.defaultSpeed) }
    var resizeModeIndex by remember { mutableIntStateOf(preferences.defaultResizeMode) }
    var isLandscape by remember { mutableStateOf(false) }
    var controlsVisible by remember { mutableStateOf(true) }
    var isLocked by remember { mutableStateOf(false) }
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubPositionMs by remember { mutableLongStateOf(0L) }

    var showSourceDialog by remember { mutableStateOf(false) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var showSubtitleDialog by remember { mutableStateOf(false) }

    val exoPlayer = remember(context) {
        ExoPlayer.Builder(context).build().apply {
            playWhenReady = true
        }
    }

    // Build and load MediaItem whenever activeSource, request, or selected subtitle changes
    LaunchedEffect(request.mediaId, request.episodeId, activeSource.url, selectedSubtitleIndex, customSubtitles) {
        errorMessage = null
        isBuffering = true
        val resumeAt = if (currentPositionMs > 0L) currentPositionMs else request.startPositionMs
        val mediaItemBuilder = MediaItem.Builder()
            .setUri(Uri.parse(activeSource.url))
            .setMimeType(
                when (activeSource.format) {
                    StreamFormat.HLS -> MimeTypes.APPLICATION_M3U8
                    StreamFormat.DASH -> MimeTypes.APPLICATION_MPD
                    StreamFormat.MP4 -> MimeTypes.VIDEO_MP4
                }
            )

        val activeSubtitle = customSubtitles.getOrNull(selectedSubtitleIndex)
        if (activeSubtitle != null) {
            val subMime = if (activeSubtitle.url.lowercase().endsWith(".srt")) {
                MimeTypes.APPLICATION_SUBRIP
            } else {
                MimeTypes.TEXT_VTT
            }
            mediaItemBuilder.setSubtitleConfigurations(
                listOf(
                    MediaItem.SubtitleConfiguration.Builder(Uri.parse(activeSubtitle.url))
                        .setMimeType(subMime)
                        .setLanguage(activeSubtitle.language)
                        .setLabel(activeSubtitle.label)
                        .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                        .build()
                )
            )
        }

        exoPlayer.setMediaItem(mediaItemBuilder.build(), resumeAt)
        exoPlayer.playbackParameters = PlaybackParameters(playbackSpeed)
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
    }

    // Listen to ExoPlayer events
    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    durationMs = exoPlayer.duration.coerceAtLeast(0L)
                    errorMessage = null
                } else if (playbackState == Player.STATE_ENDED && hasNextEpisode && preferences.autoPlayNext) {
                    onPlayNextEpisode()
                }
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlayerError(error: PlaybackException) {
                isBuffering = false
                errorMessage = error.localizedMessage ?: "Unable to decode or reach stream URL."
            }
        }
        exoPlayer.addListener(listener)

        onDispose {
            val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
            val dur = exoPlayer.duration.coerceAtLeast(0L)
            onSaveProgress(activeSource, pos, dur)
            exoPlayer.removeListener(listener)
            exoPlayer.release()
            activity?.let { act ->
                act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                val controller = WindowCompat.getInsetsController(act.window, act.window.decorView)
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    // Fullscreen system bars & orientation management
    LaunchedEffect(isLandscape) {
        activity?.let { act ->
            act.requestedOrientation = if (isLandscape) {
                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            } else {
                ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
            val controller = WindowCompat.getInsetsController(act.window, act.window.decorView)
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            if (isLandscape) {
                controller.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    // Poll playback position and periodically persist watch history
    LaunchedEffect(exoPlayer, activeSource.url) {
        var ticks = 0
        while (true) {
            if (!isScrubbing) {
                currentPositionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            }
            val dur = exoPlayer.duration
            if (dur > 0L) durationMs = dur
            ticks++
            if (ticks % 10 == 0 && currentPositionMs > 1500L) {
                onSaveProgress(activeSource, currentPositionMs, durationMs)
            }
            delay(500)
        }
    }

    // Auto-hide controls while playing
    LaunchedEffect(controlsVisible, isPlaying, isLocked, showSourceDialog, showSpeedDialog, showSubtitleDialog) {
        if (controlsVisible && isPlaying && !isLocked && !showSourceDialog && !showSpeedDialog && !showSubtitleDialog) {
            delay(4000)
            controlsVisible = false
        }
    }

    BackHandler {
        if (isLandscape) {
            isLandscape = false
        } else {
            onBack()
        }
    }

    val resizeMode = when (resizeModeIndex % 3) {
        1 -> AspectRatioFrameLayout.RESIZE_MODE_FILL
        2 -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
        else -> AspectRatioFrameLayout.RESIZE_MODE_FIT
    }
    val resizeLabel = when (resizeModeIndex % 3) {
        1 -> "Fill"
        2 -> "Zoom"
        else -> "Fit"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                controlsVisible = !controlsVisible
            }
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    player = exoPlayer
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    keepScreenOn = true
                }
            },
            update = { playerView ->
                playerView.player = exoPlayer
                playerView.resizeMode = resizeMode
            },
            modifier = Modifier.fillMaxSize()
        )

        // Buffering indicator
        if (isBuffering && errorMessage == null) {
            CircularProgressIndicator(
                color = ElectricCyan,
                strokeWidth = 3.dp,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(48.dp)
            )
        }

        // Error overlay with retry & source switch
        if (errorMessage != null) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = ObsidianVoid.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, CoralAlert.copy(alpha = 0.5f)),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(20.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = CoralAlert,
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Stream Playback Error",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = errorMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                errorMessage = null
                                isBuffering = true
                                exoPlayer.prepare()
                                exoPlayer.playWhenReady = true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianVoid)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Retry")
                        }
                        if (request.streams.size > 1) {
                            TextButton(onClick = { showSourceDialog = true }) {
                                Text("Switch Source", color = AmberGold)
                            }
                        }
                    }
                }
            }
        }

        // Locked Screen Overlay
        AnimatedVisibility(
            visible = isLocked && controlsVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .safeDrawingPadding()
                .padding(bottom = 28.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = ObsidianVoid.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.6f)),
                modifier = Modifier
                    .clickable { isLocked = false }
                    .testTag("player_unlock_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Rounded.LockOpen, contentDescription = "Unlock controls", tint = ElectricCyan)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Controls Locked • Tap to Unlock", style = MaterialTheme.typography.labelLarge, color = Color.White)
                }
            }
        }

        // Full Custom Media3 Controls Overlay
        AnimatedVisibility(
            visible = controlsVisible && !isLocked,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                ObsidianVoid.copy(alpha = 0.82f),
                                Color.Black.copy(alpha = 0.22f),
                                ObsidianVoid.copy(alpha = 0.9f)
                            )
                        )
                    )
                    .safeDrawingPadding()
            ) {
                // Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("player_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = Color.White
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = request.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = ElectricCyan.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = activeSource.format.badge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ElectricCyan,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = "${activeSource.quality} • ${activeSource.serverName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = { openInExternalPlayer(context, activeSource.url, request.title) },
                        modifier = Modifier.testTag("player_external_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.OpenInNew,
                            contentDescription = stringResource(R.string.cd_external_player),
                            tint = Color.White
                        )
                    }
                    IconButton(
                        onClick = { isLocked = true },
                        modifier = Modifier.testTag("player_lock_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = stringResource(R.string.cd_lock),
                            tint = Color.White
                        )
                    }
                }

                // Center Playback Controls
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalArrangement = Arrangement.spacedBy(28.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            val target = (exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L)
                            exoPlayer.seekTo(target)
                            currentPositionMs = target
                        },
                        modifier = Modifier
                            .size(52.dp)
                            .testTag("player_rewind_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Replay10,
                            contentDescription = stringResource(R.string.cd_rewind),
                            tint = Color.White,
                            modifier = Modifier.size(34.dp)
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = ElectricCyan,
                        modifier = Modifier
                            .size(64.dp)
                            .clickable {
                                if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                            }
                            .testTag("player_play_pause_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = stringResource(R.string.cd_play_pause),
                                tint = ObsidianVoid,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            val maxDur = exoPlayer.duration.takeIf { it > 0L } ?: Long.MAX_VALUE
                            val target = (exoPlayer.currentPosition + 10_000L).coerceAtMost(maxDur)
                            exoPlayer.seekTo(target)
                            currentPositionMs = target
                        },
                        modifier = Modifier
                            .size(52.dp)
                            .testTag("player_forward_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Forward10,
                            contentDescription = stringResource(R.string.cd_forward),
                            tint = Color.White,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }

                // Bottom Timeline & Control Strip
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    val sliderMax = durationMs.coerceAtLeast(1L).toFloat()
                    val sliderVal = (if (isScrubbing) scrubPositionMs else currentPositionMs)
                        .coerceIn(0L, durationMs.coerceAtLeast(1L)).toFloat()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = formatDurationMs(if (isScrubbing) scrubPositionMs else currentPositionMs),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White
                        )
                        Slider(
                            value = sliderVal,
                            onValueChange = {
                                isScrubbing = true
                                scrubPositionMs = it.toLong()
                            },
                            onValueChangeFinished = {
                                exoPlayer.seekTo(scrubPositionMs)
                                currentPositionMs = scrubPositionMs
                                isScrubbing = false
                            },
                            valueRange = 0f..sliderMax,
                            colors = SliderDefaults.colors(
                                thumbColor = ElectricCyan,
                                activeTrackColor = ElectricCyan,
                                inactiveTrackColor = Color.White.copy(alpha = 0.25f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 10.dp)
                        )
                        Text(
                            text = formatDurationMs(durationMs),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            PlayerChipAction(
                                icon = Icons.Rounded.HighQuality,
                                label = activeSource.quality,
                                onClick = { showSourceDialog = true },
                                tag = "player_source_button"
                            )
                            PlayerChipAction(
                                icon = Icons.Rounded.Speed,
                                label = "${playbackSpeed}x",
                                onClick = { showSpeedDialog = true },
                                tag = "player_speed_button"
                            )
                            PlayerChipAction(
                                icon = if (selectedSubtitleIndex >= 0) Icons.Rounded.ClosedCaption else Icons.Rounded.ClosedCaptionDisabled,
                                label = "CC",
                                active = selectedSubtitleIndex >= 0,
                                onClick = { showSubtitleDialog = true },
                                tag = "player_subtitles_button"
                            )
                            PlayerChipAction(
                                icon = Icons.Rounded.AspectRatio,
                                label = resizeLabel,
                                onClick = { resizeModeIndex = (resizeModeIndex + 1) % 3 },
                                tag = "player_resize_button"
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (hasNextEpisode) {
                                IconButton(
                                    onClick = onPlayNextEpisode,
                                    modifier = Modifier.testTag("player_next_episode_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SkipNext,
                                        contentDescription = "Next episode",
                                        tint = AmberGold
                                    )
                                }
                            }
                            IconButton(
                                onClick = { isLandscape = !isLandscape },
                                modifier = Modifier.testTag("player_fullscreen_button")
                            ) {
                                Icon(
                                    imageVector = if (isLandscape) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                                    contentDescription = stringResource(R.string.cd_fullscreen),
                                    tint = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Stream Source / Mirror Switcher Dialog
    if (showSourceDialog) {
        AlertDialog(
            onDismissRequest = { showSourceDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Stream Sources & Formats") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    request.streams.forEachIndexed { idx, source ->
                        val selected = idx == selectedSourceIndex
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) ElectricCyan.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, if (selected) ElectricCyan else MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedSourceIndex = idx
                                    showSourceDialog = false
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(source.label, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${source.format.badge} • ${source.quality} • ${source.serverName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (selected) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, tint = ElectricCyan)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSourceDialog = false }) { Text("Close") }
            }
        )
    }

    // Playback Speed Dialog
    if (showSpeedDialog) {
        val speeds = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
        AlertDialog(
            onDismissRequest = { showSpeedDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Playback Speed") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    speeds.forEach { speed ->
                        val selected = speed == playbackSpeed
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) ElectricCyan.copy(alpha = 0.16f) else Color.Transparent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    playbackSpeed = speed
                                    exoPlayer.playbackParameters = PlaybackParameters(speed)
                                    showSpeedDialog = false
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (speed == 1.0f) "1.0x (Normal)" else "${speed}x",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = if (selected) ElectricCyan else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                if (selected) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, tint = ElectricCyan)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSpeedDialog = false }) { Text("Close") }
            }
        )
    }

    // Subtitle / CC Track & Custom URL Loader Dialog
    if (showSubtitleDialog) {
        var newSubUrl by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSubtitleDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Subtitles & Captions") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selectedSubtitleIndex == -1) ElectricCyan.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedSubtitleIndex = -1
                                showSubtitleDialog = false
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Off", modifier = Modifier.weight(1f))
                            if (selectedSubtitleIndex == -1) {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = ElectricCyan)
                            }
                        }
                    }

                    customSubtitles.forEachIndexed { idx, track ->
                        val selected = idx == selectedSubtitleIndex
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) ElectricCyan.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedSubtitleIndex = idx
                                    showSubtitleDialog = false
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(track.label, modifier = Modifier.weight(1f))
                                if (selected) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, tint = ElectricCyan)
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = newSubUrl,
                        onValueChange = { newSubUrl = it },
                        label = { Text("Load external .vtt or .srt URL") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newSubUrl.trim().startsWith("http")) {
                            val added = SubtitleTrack(
                                id = "custom_${customSubtitles.size}",
                                label = "Custom Subtitle #${customSubtitles.size + 1}",
                                language = "en",
                                url = newSubUrl.trim()
                            )
                            customSubtitles = customSubtitles + added
                            selectedSubtitleIndex = customSubtitles.lastIndex
                            showSubtitleDialog = false
                        } else {
                            showSubtitleDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianVoid)
                ) {
                    Text(if (newSubUrl.trim().startsWith("http")) "Load & Apply" else "Done")
                }
            }
        )
    }
}

@Composable
private fun PlayerChipAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean = false,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (active) ElectricCyan.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, if (active) ElectricCyan else Color.White.copy(alpha = 0.18f)),
        modifier = Modifier
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) ElectricCyan else Color.White,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (active) ElectricCyan else Color.White,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
