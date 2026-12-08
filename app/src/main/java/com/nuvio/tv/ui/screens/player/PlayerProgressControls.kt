@file:OptIn(
    ExperimentalTvMaterial3Api::class,
    androidx.compose.ui.ExperimentalComposeUiApi::class
)

package com.nuvio.tv.ui.screens.player

import com.nuvio.tv.mobile.mobileSeek
import com.nuvio.tv.mobile.mobileTap
import com.nuvio.tv.ui.theme.NuvioMotion
import com.nuvio.tv.ui.util.formatMediaTime
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.theme.accentBrush

import android.view.KeyEvent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.ui.layout.layout
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Speed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.IconButton
import androidx.tv.material3.IconButtonDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import androidx.compose.ui.res.stringResource
import com.nuvio.tv.R
import androidx.compose.runtime.CompositionLocalProvider
import kotlinx.coroutines.delay
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

/** Whether the experimental seek-bar thumbnails are turned on in Playback settings. */
@Composable
private fun rememberSeekPreviewEnabled(viewModel: PlayerViewModel): Boolean =
    remember(viewModel) {
        viewModel.uiState.map { it.seekPreviewEnabled }.distinctUntilChanged()
    }.collectAsState(initial = false).value

/** The preview picture controller for the stream being played, fed by the scrub position while you hold left or right. */
@Composable
private fun rememberScrubPreview(viewModel: PlayerViewModel, durationMs: Long, isLive: Boolean, warmPositionMs: Long? = null, enabled: Boolean = false): Pair<com.nuvio.tv.ui.screens.player.seekpreview.SeekPreviewController?, Long?> {
    val scrubPosition by remember(viewModel) {
        viewModel.uiState.map { it.pendingPreviewSeekPosition }.distinctUntilChanged()
    }.collectAsState(initial = null)
    val streamUrl = viewModel.getCurrentStreamUrl().takeIf { enabled && it.isNotBlank() && !isLive }
    val isYouTube = viewModel.isYouTubePlayback()
    val youtubeVideoId = if (isYouTube) viewModel.youtubeVideoId() else null
    // OneTube's storyboard is fetched a moment after playback starts (the playback client
    // doesn't always return it), so follow the store: without this the preview only worked
    // when the storyboard happened to be ready before the player first composed.
    val storyboardVersion by com.nuvio.tv.youtube.YouTubeStoryboards.version.collectAsState()
    val storyboard = remember(youtubeVideoId, storyboardVersion) {
        youtubeVideoId?.let(com.nuvio.tv.youtube.YouTubeStoryboards::get)
    }
    val controller = com.nuvio.tv.ui.screens.player.seekpreview.rememberSeekPreviewController(
        url = streamUrl,
        headers = remember(streamUrl) { viewModel.getCurrentHeaders() },
        // A storyboard source has no decoder and can stay warm for the whole player session.
        releaseAfterScrub = isYouTube && storyboard == null,
        storyboard = storyboard,
        storyboardVideoId = youtubeVideoId,
        keepAlive = storyboard != null
    )
    LaunchedEffect(controller, scrubPosition, durationMs) {
        val target = scrubPosition
        if (target != null) controller?.request(target, durationMs) else controller?.endScrub()
    }
    // Start the hidden player (or download the first storyboard sheet) as soon as the bar is on
    // screen, so the first picture is not a long wait.
    LaunchedEffect(controller, storyboard) {
        if (enabled && warmPositionMs != null && controller != null && (!isYouTube || storyboard != null)) {
            kotlinx.coroutines.delay(800)
            controller.warmUp(warmPositionMs, durationMs)
        }
    }
    return controller to scrubPosition
}

/** The picture above the seek bar, placed along the bar at [fraction]. Draws nothing until a frame is ready. */
@Composable
private fun BoxScope.SeekPreviewThumbnail(
    controller: com.nuvio.tv.ui.screens.player.seekpreview.SeekPreviewController?,
    scrubbing: Boolean,
    fraction: Float,
    liftDp: Int
) {
    val shown = controller?.frame ?: return
    if (!scrubbing) return
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .align(Alignment.TopStart)
            // Report no height, so the picture floats over the bar instead of pushing it up.
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints.copy(minHeight = 0, maxHeight = androidx.compose.ui.unit.Constraints.Infinity))
                layout(placeable.width, 0) { placeable.place(0, 0) }
            }
    ) {
        val thumbWidth = 240.dp
        val thumbHeight = 135.dp
        androidx.compose.foundation.Image(
            bitmap = shown.bitmap,
            contentDescription = null,
            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
            modifier = Modifier
                .offset(x = (maxWidth - thumbWidth).coerceAtLeast(0.dp) * fraction.coerceIn(0f, 1f), y = -(thumbHeight + liftDp.dp))
                .size(width = thumbWidth, height = thumbHeight)
                .clip(RoundedCornerShape(10.dp))
                .border(2.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(10.dp))
        )
    }
}

@Composable
internal fun PlayerControlsProgressBarHost(
    viewModel: PlayerViewModel,
    chapters: List<PlayerChapter>,
    focusRequester: FocusRequester,
    upFocusRequester: FocusRequester? = null,
    downFocusRequester: FocusRequester? = null,
    onUpKey: (() -> Unit)? = null,
    onFocused: (() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    /** YouTube live: show the live bar even when the player doesn't report the stream as live. */
    forceLive: Boolean = false,
    /** Speed and format text shown on the right, on the same line as the time. */
    infoText: String? = null
) {
    val playbackTimeline by viewModel.playbackTimeline.collectAsState()
    val seekPreviewEnabled = rememberSeekPreviewEnabled(viewModel)
    val (previewController, scrubPosition) = rememberScrubPreview(
        viewModel,
        playbackTimeline.duration,
        playbackTimeline.isLive,
        warmPositionMs = playbackTimeline.currentPosition,
        enabled = seekPreviewEnabled
    )

    Column(modifier = Modifier.fillMaxWidth()) {
    Box(modifier = Modifier.fillMaxWidth()) {
        Column {
            ChapterTitle(chapters = chapters, positionMs = playbackTimeline.currentPosition)
            ProgressBar(
                chapters = chapters,
                currentPosition = playbackTimeline.currentPosition,
                duration = playbackTimeline.duration,
                onSeekPreview = { delta ->
                    viewModel.onEvent(PlayerEvent.OnPreviewSeekBy(delta))
                },
                onSeekCommit = {
                    viewModel.onEvent(PlayerEvent.OnCommitPreviewSeek)
                },
                focusRequester = focusRequester,
                upFocusRequester = upFocusRequester,
                downFocusRequester = downFocusRequester,
                onUpKey = onUpKey,
                onFocused = onFocused,
                onClick = onClick,
                bufferedPosition = playbackTimeline.bufferedPosition,
                isLive = playbackTimeline.isLive || forceLive
            )
        }
        SeekPreviewThumbnail(
            controller = previewController,
            scrubbing = scrubPosition != null,
            fraction = if (playbackTimeline.duration > 0L) playbackTimeline.currentPosition.toFloat() / playbackTimeline.duration.toFloat() else 0f,
            liftDp = 36
        )
    }
    // The time, and the speed line, right-aligned under the bar.
    val live = playbackTimeline.isLive || forceLive
    val timeText = if (live) null else
        "${formatMediaTime(playbackTimeline.currentPosition)} / ${formatMediaTime(playbackTimeline.duration)}"
    val underBar = listOfNotNull(infoText?.takeIf { it.isNotBlank() }, timeText).joinToString("   ")
    if (underBar.isNotEmpty()) {
        Text(
            text = underBar,
            modifier = Modifier.fillMaxWidth().padding(top = NuvioTheme.spacing.xs),
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.9f),
            textAlign = TextAlign.End,
            maxLines = 1
        )
    }
    }
}

@Composable
internal fun ReportControlButton(
    reportId: String?,
    showReportId: Boolean,
    onClick: () -> Unit,
    enabled: Boolean,
    upFocusRequester: FocusRequester,
    onDownKey: () -> Unit,
    onFocused: () -> Unit
) {
    Box(contentAlignment = Alignment.Center) {
        ControlButton(
            icon = Icons.Default.BugReport,
            contentDescription = stringResource(R.string.player_report_issue),
            onClick = onClick,
            enabled = enabled,
            upFocusRequester = upFocusRequester,
            onDownKey = onDownKey,
            onFocused = onFocused
        )
        AnimatedVisibility(
            visible = showReportId && !reportId.isNullOrBlank(),
            enter = fadeIn(animationSpec = tween(NuvioMotion.tokens.durations.fast)),
            exit = fadeOut(animationSpec = tween(NuvioMotion.tokens.durations.fast)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-30).dp)
        ) {
            Text(
                text = reportId.orEmpty(),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                maxLines = 1,
                modifier = Modifier
                    .background(Color.Black.copy(alpha = 0.78f), RoundedCornerShape(5.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
    }
}

@Composable
internal fun ControlButton(
    icon: ImageVector,
    iconPainter: Painter? = null,
    contentDescription: String,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    focusRequester: FocusRequester? = null,
    upFocusRequester: FocusRequester? = null,
    downFocusRequester: FocusRequester? = null,
    /** Where Left and Right go from this button, for wrapping around the control row. */
    leftFocusRequester: FocusRequester? = null,
    rightFocusRequester: FocusRequester? = null,
    enabled: Boolean = true,
    onDownKey: (() -> Unit)? = null,
    onFocused: (() -> Unit)? = null,
    contentColor: Color = Color.White,
    /** A picture to show in place of the icon, drawn as a circle and not tinted. */
    avatarUrl: String? = null
) {
    var isFocused by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var longPressJob by remember { mutableStateOf<Job?>(null) }
    var longPressFired by remember { mutableStateOf(false) }

    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .size(NuvioTheme.spacing.xxxl)
            .mobileTap(onClick = { if (enabled) onClick() }, onLongPress = onLongClick) // A finger tap in the mobile view
            .then(
                if (focusRequester != null) Modifier.focusRequester(focusRequester)
                else Modifier
            )
            .then(
                if (upFocusRequester != null) {
                    Modifier.focusProperties { up = upFocusRequester }
                } else {
                    Modifier
                }
            )
            .then(
                if (downFocusRequester != null) {
                    Modifier.focusProperties { down = downFocusRequester }
                } else {
                    Modifier
                }
            )
            .then(
                if (leftFocusRequester != null || rightFocusRequester != null) {
                    Modifier.focusProperties {
                        if (leftFocusRequester != null) left = leftFocusRequester
                        if (rightFocusRequester != null) right = rightFocusRequester
                    }
                } else {
                    Modifier
                }
            )
            .onPreviewKeyEvent { keyEvent ->
                if (enabled && onLongClick != null) {
                    val confirm = keyEvent.key == Key.DirectionCenter ||
                        keyEvent.key == Key.Enter ||
                        keyEvent.key == Key.Spacebar
                    if (confirm) {
                        when (keyEvent.type) {
                            KeyEventType.KeyDown -> {
                                if (keyEvent.nativeKeyEvent.flags and KeyEvent.FLAG_LONG_PRESS != 0) {
                                    longPressFired = true
                                    onLongClick.invoke()
                                    return@onPreviewKeyEvent true
                                }
                                if (keyEvent.nativeKeyEvent.repeatCount == 0) {
                                    longPressFired = false
                                    longPressJob?.cancel()
                                    longPressJob = scope.launch {
                                        delay(550)
                                        longPressFired = true
                                        onLongClick.invoke()
                                    }
                                }
                                return@onPreviewKeyEvent false
                            }
                            KeyEventType.KeyUp -> {
                                longPressJob?.cancel()
                                longPressJob = null
                                if (longPressFired) {
                                    longPressFired = false
                                    return@onPreviewKeyEvent true
                                }
                                return@onPreviewKeyEvent false
                            }
                            else -> {}
                        }
                    }
                }
                if (
                    upFocusRequester != null &&
                    keyEvent.nativeKeyEvent.action == KeyEvent.ACTION_DOWN &&
                    keyEvent.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_UP
                ) {
                    try {
                        upFocusRequester.requestFocus()
                    } catch (_: Exception) {}
                    true
                } else if (
                    downFocusRequester != null &&
                    keyEvent.nativeKeyEvent.action == KeyEvent.ACTION_DOWN &&
                    keyEvent.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_DOWN
                ) {
                    runCatching { downFocusRequester.requestFocus() }
                    true
                } else if (
                    onDownKey != null &&
                    keyEvent.nativeKeyEvent.action == KeyEvent.ACTION_DOWN &&
                    keyEvent.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_DOWN
                ) {
                    onDownKey.invoke()
                    true
                } else {
                    false
                }
            }
            .onFocusChanged {
                isFocused = it.isFocused
                if (it.isFocused) onFocused?.invoke()
            },
        colors = IconButtonDefaults.colors(
            containerColor = Color.Transparent,
            // Focus reads as a lighter glass pill with a white icon, not a solid white disc.
            focusedContainerColor = Color(0x40FFFFFF),
            contentColor = contentColor,
            focusedContentColor = Color.White
        ),
        shape = IconButtonDefaults.shape(shape = CircleShape)
    ) {
        if (avatarUrl != null) {
            coil3.compose.AsyncImage(
                model = avatarUrl,
                contentDescription = contentDescription,
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = Modifier.size(32.dp).clip(CircleShape)
            )
        } else if (iconPainter != null) {
            Icon(
                painter = iconPainter,
                contentDescription = contentDescription,
                modifier = Modifier.size(NuvioTheme.spacing.xl)
            )
        } else {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

@Composable
private fun ProgressBar(
    currentPosition: Long,
    duration: Long,
    onSeekPreview: (Long) -> Unit,
    onSeekCommit: () -> Unit,
    focusRequester: FocusRequester? = null,
    upFocusRequester: FocusRequester? = null,
    downFocusRequester: FocusRequester? = null,
    onUpKey: (() -> Unit)? = null,
    onFocused: (() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    /** Position (ms) up to which content is buffered. Pass 0 to skip the overlay. */
    bufferedPosition: Long = 0L,
    /** A live window: red rail with a round knob, no chapter marks. */
    isLive: Boolean = false,
    /** Each chapter after the first gets a mark where it starts. */
    chapters: List<PlayerChapter> = emptyList()
) {
    val accentBrush = NuvioTheme.palette.accentBrush()
    val seekBarLabel = stringResource(R.string.cd_seek_bar)
    val progress = if (duration > 0) {
        (currentPosition.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val bufferedProgress = if (duration > 0 && bufferedPosition > currentPosition) {
        (bufferedPosition.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(100),
        label = "progress"
    )
    val animatedBufferedProgress by animateFloatAsState(
        targetValue = bufferedProgress,
        animationSpec = tween(200),
        label = "bufferedProgress"
    )
    var isFocused by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (com.nuvio.tv.mobile.rememberIsPhoneDevice()) 36.dp else NuvioTheme.spacing.md) // Taller touch area in the mobile view
            .mobileSeek(currentPosition, duration, onSeekPreview, onSeekCommit) // Tap or drag to seek in the mobile view
            .then(
                if (focusRequester != null) Modifier.focusRequester(focusRequester)
                else Modifier
            )
            .then(
                if (upFocusRequester != null || downFocusRequester != null) {
                    Modifier.focusProperties {
                        upFocusRequester?.let { up = it }
                        downFocusRequester?.let { down = it }
                    }
                } else {
                    Modifier
                }
            )
            .onFocusChanged {
                isFocused = it.isFocused
                if (it.isFocused) onFocused?.invoke()
            }
            .focusable()
            .semantics {
                contentDescription = seekBarLabel
                progressBarRangeInfo = ProgressBarRangeInfo(progress, 0f..1f)
            }
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.nativeKeyEvent.action == KeyEvent.ACTION_UP) {
                    when (keyEvent.nativeKeyEvent.keyCode) {
                        KeyEvent.KEYCODE_DPAD_LEFT,
                        KeyEvent.KEYCODE_DPAD_RIGHT -> {
                            onSeekCommit()
                            return@onPreviewKeyEvent true
                        }
                        KeyEvent.KEYCODE_DPAD_CENTER,
                        KeyEvent.KEYCODE_ENTER,
                        KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                            if (onClick != null) return@onPreviewKeyEvent true
                        }
                    }
                    return@onPreviewKeyEvent false
                }

                // testing additional key handling for DPAD_LEFT and DPAD_RIGHT to allow seek in focus (check)
                if (keyEvent.nativeKeyEvent.action == KeyEvent.ACTION_DOWN) {
                    when (keyEvent.nativeKeyEvent.keyCode) {
                        KeyEvent.KEYCODE_DPAD_CENTER,
                        KeyEvent.KEYCODE_ENTER,
                        KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                            if (onClick != null) {
                                // Ignore key-repeat so holding OK doesn't toggle repeatedly.
                                if (keyEvent.nativeKeyEvent.repeatCount == 0) onClick()
                                true
                            } else {
                                false
                            }
                        }
                        KeyEvent.KEYCODE_DPAD_DOWN -> {
                            if (downFocusRequester != null) {
                                try {
                                    downFocusRequester.requestFocus()
                                } catch (_: Exception) {
                                }
                                true
                            } else {
                                false
                            }
                        }
                        KeyEvent.KEYCODE_DPAD_UP -> {
                            if (upFocusRequester != null) {
                                try {
                                    upFocusRequester.requestFocus()
                                } catch (_: Exception) {
                                }
                                true
                            } else if (onUpKey != null) {
                                onUpKey.invoke()
                                true
                            } else {
                                false
                            }
                        }
                        KeyEvent.KEYCODE_DPAD_LEFT -> {
                            onSeekPreview(
                                PlayerScrubRates.deltaMsForKeyRepeat(
                                    repeatCount = keyEvent.nativeKeyEvent.repeatCount,
                                    forward = false
                                )
                            )
                            true
                        }
                        KeyEvent.KEYCODE_DPAD_RIGHT -> {
                            onSeekPreview(
                                PlayerScrubRates.deltaMsForKeyRepeat(
                                    repeatCount = keyEvent.nativeKeyEvent.repeatCount,
                                    forward = true
                                )
                            )
                            true
                        }
                        else -> false
                    }
                } else {
                    false
                }
            },
        contentAlignment = Alignment.Center
    ) {
        val barHeight = if (isFocused) NuvioTheme.spacing.md else NuvioTheme.spacing.sm
        if (isLive) {
            // YouTube's live bar: a red rail with a round knob at the live edge (or where you are
            // in the window when you've rewound).
            Box(Modifier.fillMaxWidth().height(barHeight)) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color.White.copy(alpha = 0.28f))
                )
                Box(
                    Modifier
                        .fillMaxWidth(if (duration > 0) animatedProgress else 1f)
                        .fillMaxHeight()
                ) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color(0xFFE53935))
                    )
                    Box(
                        Modifier
                            .align(Alignment.CenterEnd)
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                    )
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(barHeight)
                    .clip(RoundedCornerShape(3.dp))
                    .background(
                        if (isFocused) Color.White.copy(alpha = 0.45f)
                        else Color.White.copy(alpha = 0.3f)
                    )
                    .playerProgressFill(
                        progress = { animatedProgress },
                        bufferedProgress = { animatedBufferedProgress },
                        bufferedColor = NuvioTheme.colors.Secondary,
                        playedBrush = accentBrush
                    )
                    // Chapter marks, drawn over the fill.
                    .drawBehind {
                        if (chapters.isNotEmpty() && duration > 0) {
                            val markWidth = 2.dp.toPx()
                            chapters.forEach { chapter ->
                                val fraction = chapter.startMs.toFloat() / duration.toFloat()
                                if (fraction <= 0f || fraction >= 1f) return@forEach
                                drawRect(
                                    color = Color.Black.copy(alpha = 0.6f),
                                    topLeft = Offset(size.width * fraction - markWidth / 2f, 0f),
                                    size = Size(markWidth, size.height)
                                )
                            }
                        }
                    }
            )
        }
    }
}

/** The name of the chapter at [positionMs], or "Chapter N" when the file gives it none. */
@Composable
private fun ChapterTitle(chapters: List<PlayerChapter>, positionMs: Long) {
    val index = PlayerChapters.indexAt(chapters, positionMs)
    if (index < 0) return
    Text(
        text = chapters[index].title ?: stringResource(R.string.player_chapter_number, index + 1),
        style = MaterialTheme.typography.bodyMedium,
        color = Color.White.copy(alpha = 0.9f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(bottom = NuvioTheme.spacing.xs)
    )
}

@Composable
private fun SeekOverlay(
    currentPosition: Long,
    duration: Long,
    bufferedPosition: Long = 0L,
    isLive: Boolean = false,
    chapters: List<PlayerChapter> = emptyList(),
    previewController: com.nuvio.tv.ui.screens.player.seekpreview.SeekPreviewController? = null,
    scrubbing: Boolean = false
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = NuvioTheme.spacing.xxl, vertical = NuvioTheme.spacing.xl)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Column {
                    ChapterTitle(chapters = chapters, positionMs = currentPosition)
                    ProgressBar(
                        currentPosition = currentPosition,
                        duration = duration,
                        onSeekPreview = {},
                        onSeekCommit = {},
                        bufferedPosition = bufferedPosition,
                        isLive = isLive,
                        chapters = chapters
                    )
                }
                SeekPreviewThumbnail(
                    controller = previewController,
                    scrubbing = scrubbing,
                    fraction = if (duration > 0L) currentPosition.toFloat() / duration.toFloat() else 0f,
                    liftDp = 36
                )
            }

            Spacer(modifier = Modifier.height(NuvioTheme.spacing.md))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isLive) {
                        "LIVE"
                    } else {
                        "${formatMediaTime(currentPosition)} / ${formatMediaTime(duration)}"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.9f)
                )
            }
        }
    }
}

@Composable
internal fun SeekOverlayHost(viewModel: PlayerViewModel, chapters: List<PlayerChapter>, forceLive: Boolean = false) {
    val playbackTimeline by viewModel.playbackTimeline.collectAsState()
    val live = playbackTimeline.isLive || forceLive
    val seekPreviewEnabled = rememberSeekPreviewEnabled(viewModel)
    val (previewController, scrubPosition) = rememberScrubPreview(
        viewModel,
        playbackTimeline.duration,
        live,
        enabled = seekPreviewEnabled
    )

    SeekOverlay(
        currentPosition = playbackTimeline.currentPosition,
        duration = playbackTimeline.duration,
        bufferedPosition = playbackTimeline.bufferedPosition,
        isLive = live,
        chapters = chapters,
        previewController = previewController,
        scrubbing = scrubPosition != null
    )
}
