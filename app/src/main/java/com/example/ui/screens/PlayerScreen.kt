package com.example.ui.screens

import android.app.Activity
import android.content.pm.ActivityInfo
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.ClosedCaptionOff
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem as Media3Item
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.data.local.SubtitleParser
import com.example.data.model.Episode
import com.example.data.model.MediaItem
import com.example.data.model.SubtitleTrack
import com.example.data.model.formatTimecode
import com.example.ui.theme.CinemaBorder
import com.example.ui.theme.CinemaElevated
import com.example.ui.theme.CinemaOnyx
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MarqueeGold
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PlayerScreen(
    media: MediaItem,
    episode: Episode?,
    nextEpisode: Episode?,
    subtitles: List<SubtitleTrack>,
    startPositionMs: Long,
    defaultSpeed: Float,
    preferredSubtitleLang: String,
    onSaveProgress: (positionMs: Long, durationMs: Long) -> Unit,
    onSelectNextEpisode: (Episode) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val streamUrl = episode?.localFileUri ?: episode?.videoUrl ?: media.localFileUri ?: media.videoUrl
    val fallbackDurationMs = remember(media, episode) {
        ((episode?.runtimeMinutes ?: media.runtimeMinutes).coerceAtLeast(1) * 60_000L).coerceAtMost(12 * 60_000L)
    }

    var isPlaying by remember { mutableStateOf(true) }
    var useFallbackStage by remember { mutableStateOf(false) }
    var positionMs by remember { mutableLongStateOf(startPositionMs) }
    var durationMs by remember { mutableLongStateOf(fallbackDurationMs) }
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubPositionMs by remember { mutableLongStateOf(startPositionMs) }

    var controlsVisible by remember { mutableStateOf(true) }
    var isFullscreen by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(false) }
    var volumeLevel by remember { mutableFloatStateOf(1f) }
    var playbackSpeed by remember { mutableFloatStateOf(defaultSpeed) }

    var selectedSubtitle by remember(subtitles, preferredSubtitleLang) {
        mutableStateOf(
            subtitles.firstOrNull { it.langCode.equals(preferredSubtitleLang, ignoreCase = true) }
                ?: subtitles.firstOrNull()
        )
    }
    var selectedAudio by remember(media) { mutableStateOf(media.audioTracks.firstOrNull() ?: "Default") }
    var selectedQuality by remember(media) { mutableStateOf(media.qualityOptions.firstOrNull() ?: "Auto") }
    var showSettingsSheet by remember { mutableStateOf(false) }

    val parsedCues = remember(selectedSubtitle) {
        selectedSubtitle?.let { SubtitleParser.parseCues(it.rawContent, it.format) }.orEmpty()
    }
    val activeCue = remember(parsedCues, positionMs) {
        SubtitleParser.findActiveCue(parsedCues, positionMs)
    }

    val exoPlayer = remember(streamUrl) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(Media3Item.fromUri(streamUrl))
            if (startPositionMs > 0L) seekTo(startPositionMs)
            playbackParameters = PlaybackParameters(playbackSpeed)
            volume = if (isMuted) 0f else volumeLevel
            prepare()
            playWhenReady = true
        }
    }

    // Track player errors / readiness / completion
    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_READY) {
                    val realDur = exoPlayer.duration
                    if (realDur > 0L) durationMs = realDur
                    useFallbackStage = false
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                // Graceful fallback so offline/emulator environments can still interact with full controls & subtitles
                useFallbackStage = true
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                if (!useFallbackStage) isPlaying = playing
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            onSaveProgress(positionMs, durationMs)
            exoPlayer.removeListener(listener)
            exoPlayer.release()
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    BackHandler {
        onSaveProgress(positionMs, durationMs)
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        onClose()
    }

    // Sync position ticker & periodic resume auto-save
    LaunchedEffect(exoPlayer, useFallbackStage, isPlaying, playbackSpeed) {
        var ticks = 0
        while (true) {
            delay(350L)
            if (!isScrubbing) {
                if (useFallbackStage) {
                    if (isPlaying) {
                        positionMs = (positionMs + (350L * playbackSpeed).toLong()).coerceAtMost(durationMs)
                    }
                } else {
                    val cur = exoPlayer.currentPosition
                    if (cur >= 0L) positionMs = cur
                    val dur = exoPlayer.duration
                    if (dur > 0L) durationMs = dur
                }
            }
            ticks++
            if (ticks % 9 == 0 && positionMs > 1_000L) {
                onSaveProgress(positionMs, durationMs)
            }
        }
    }

    // Auto-hide controls after 4 seconds when playing
    LaunchedEffect(controlsVisible, isPlaying, showSettingsSheet) {
        if (controlsVisible && isPlaying && !showSettingsSheet) {
            delay(4_200L)
            controlsVisible = false
        }
    }

    fun applySeek(targetMs: Long) {
        val clamped = targetMs.coerceIn(0L, durationMs)
        positionMs = clamped
        if (!useFallbackStage) {
            exoPlayer.seekTo(clamped)
        }
        onSaveProgress(clamped, durationMs)
    }

    fun togglePlayPause() {
        val next = !isPlaying
        isPlaying = next
        if (!useFallbackStage) {
            exoPlayer.playWhenReady = next
        }
    }

    fun toggleFullscreen() {
        val next = !isFullscreen
        isFullscreen = next
        activity?.requestedOrientation = if (next) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) { controlsVisible = !controlsVisible }
            .testTag("player_screen")
    ) {
        // Video Surface or Cinema Fallback Stage
        if (useFallbackStage) {
            CinemaFallbackStage(media = media, isPlaying = isPlaying)
        } else {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        player = exoPlayer
                        useController = false
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        // Timed Subtitle Overlay (rendered from parsed VTT or SRT-to-VTT cues)
        if (activeCue != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 24.dp, vertical = if (controlsVisible) 168.dp else 46.dp)
                    .background(Color.Black.copy(alpha = 0.72f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    text = activeCue.text,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, lineHeight = 21.sp),
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Custom Controls Overlay
        AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.85f),
                            0.35f to Color.Black.copy(alpha = 0.2f),
                            0.65f to Color.Black.copy(alpha = 0.25f),
                            1f to Color.Black.copy(alpha = 0.92f)
                        )
                    )
            ) {
                // Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = {
                            onSaveProgress(positionMs, durationMs)
                            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                            onClose()
                        },
                        modifier = Modifier.testTag("player_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Exit player",
                            tint = Color.White
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = media.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val sub = buildString {
                            if (episode != null) append("S${episode.seasonNumber} E${episode.episodeNumber} · ${episode.title} · ")
                            append(selectedQuality)
                            if (useFallbackStage) append(" · PREVIEW MODE")
                        }
                        Text(
                            text = sub,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (useFallbackStage) MarqueeGold else InkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = {
                            selectedSubtitle = if (selectedSubtitle != null) null else subtitles.firstOrNull()
                        },
                        modifier = Modifier.testTag("player_subtitle_quick_toggle")
                    ) {
                        Icon(
                            imageVector = if (selectedSubtitle != null) Icons.Rounded.ClosedCaption else Icons.Rounded.ClosedCaptionOff,
                            contentDescription = "Toggle subtitles",
                            tint = if (selectedSubtitle != null) CrimsonPrimary else Color.White
                        )
                    }
                    IconButton(
                        onClick = { showSettingsSheet = true },
                        modifier = Modifier.testTag("player_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Playback tracks and settings",
                            tint = Color.White
                        )
                    }
                }

                // Center Transport Controls (±10s + Play/Pause)
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(28.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
                    ) {
                        IconButton(
                            onClick = { applySeek(positionMs - 10_000L) },
                            modifier = Modifier.testTag("player_rewind_10")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Replay10,
                                contentDescription = "Back 10 seconds",
                                tint = Color.White,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = CrimsonPrimary,
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .clickable { togglePlayPause() }
                            .testTag("player_play_pause_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = Color.White,
                                modifier = Modifier.size(40.dp)
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
                    ) {
                        IconButton(
                            onClick = { applySeek(positionMs + 10_000L) },
                            modifier = Modifier.testTag("player_forward_10")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Forward10,
                                contentDescription = "Forward 10 seconds",
                                tint = Color.White,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                }

                // Bottom Timeline & Secondary Controls
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    val displayedPos = if (isScrubbing) scrubPositionMs else positionMs
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = formatTimecode(displayedPos),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White
                        )
                        Slider(
                            value = if (durationMs > 0L) (displayedPos.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f,
                            onValueChange = { frac ->
                                isScrubbing = true
                                scrubPositionMs = (frac * durationMs).toLong()
                            },
                            onValueChangeFinished = {
                                isScrubbing = false
                                applySeek(scrubPositionMs)
                            },
                            colors = SliderDefaults.colors(
                                thumbColor = CrimsonPrimary,
                                activeTrackColor = CrimsonPrimary,
                                inactiveTrackColor = Color.White.copy(alpha = 0.28f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("player_seek_slider")
                        )
                        Text(
                            text = formatTimecode(durationMs),
                            style = MaterialTheme.typography.labelMedium,
                            color = InkSecondary
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    isMuted = !isMuted
                                    if (!useFallbackStage) {
                                        exoPlayer.volume = if (isMuted) 0f else volumeLevel
                                    }
                                },
                                modifier = Modifier.testTag("player_mute_button")
                            ) {
                                Icon(
                                    imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = if (isMuted) "Unmute" else "Mute",
                                    tint = Color.White
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color.White.copy(alpha = 0.14f),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { showSettingsSheet = true }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "${playbackSpeed}x",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MarqueeGold
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            if (selectedSubtitle != null) {
                                Text(
                                    text = "CC: ${selectedSubtitle?.langCode?.uppercase()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkSecondary
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (nextEpisode != null) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = CrimsonPrimary.copy(alpha = 0.88f),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            onSaveProgress(positionMs, durationMs)
                                            onSelectNextEpisode(nextEpisode)
                                        }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                        .testTag("player_next_episode")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Rounded.SkipNext, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                        Text("Next Ep", style = MaterialTheme.typography.labelSmall, color = Color.White)
                                    }
                                }
                            }
                            IconButton(
                                onClick = { toggleFullscreen() },
                                modifier = Modifier.testTag("player_fullscreen_button")
                            ) {
                                Icon(
                                    imageVector = if (isFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                                    contentDescription = "Toggle fullscreen",
                                    tint = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Track Switcher, Speed & Quality Modal Bottom Sheet
    if (showSettingsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSettingsSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = CinemaElevated,
            contentColor = InkPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .windowInsetsPadding(WindowInsets.navigationBars),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Text("PLAYER CONTROLS", style = MaterialTheme.typography.headlineLarge, color = InkPrimary)

                // Playback Speed
                SettingGroupHeader(Icons.Rounded.Speed, "Playback Speed")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { speed ->
                        OptionPill(
                            label = "${speed}x",
                            selected = playbackSpeed == speed,
                            onClick = {
                                playbackSpeed = speed
                                if (!useFallbackStage) exoPlayer.playbackParameters = PlaybackParameters(speed)
                            }
                        )
                    }
                }

                // Subtitle Tracks
                SettingGroupHeader(Icons.Rounded.ClosedCaption, "Subtitles (SRT / VTT)")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OptionPill("Off", selectedSubtitle == null, { selectedSubtitle = null })
                    subtitles.forEach { track ->
                        OptionPill(
                            label = track.label,
                            selected = selectedSubtitle?.id == track.id,
                            onClick = { selectedSubtitle = track }
                        )
                    }
                }

                // Audio Tracks
                SettingGroupHeader(Icons.Rounded.GraphicEq, "Audio Track")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    media.audioTracks.forEach { track ->
                        OptionPill(track, selectedAudio == track, { selectedAudio = track })
                    }
                }

                // Quality / Bitrate
                SettingGroupHeader(Icons.Rounded.HighQuality, "Stream Quality")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    media.qualityOptions.forEach { q ->
                        OptionPill(q, selectedQuality == q, { selectedQuality = q })
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun CinemaFallbackStage(media: MediaItem, isPlaying: Boolean) {
    val transition = rememberInfiniteTransition(label = "ken_burns")
    val scale by transition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (isPlaying) 1.12f else 1.02f,
        animationSpec = infiniteRepeatable(
            animation = tween(14_000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )
    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = media.backdropDrawableRes()),
            contentDescription = media.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.28f))
        )
    }
}

@Composable
private fun SettingGroupHeader(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(icon, null, tint = MarqueeGold, modifier = Modifier.size(18.dp))
        Text(label, style = MaterialTheme.typography.titleSmall, color = InkSecondary)
    }
}

@Composable
private fun OptionPill(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) CrimsonPrimary else CinemaOnyx,
        border = BorderStroke(1.dp, if (selected) CrimsonPrimary else CinemaBorder)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
            color = if (selected) Color.White else InkSecondary,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        )
    }
}
