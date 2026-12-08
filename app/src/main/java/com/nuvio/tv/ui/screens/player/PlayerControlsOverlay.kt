@file:OptIn(
    ExperimentalTvMaterial3Api::class,
    androidx.compose.ui.ExperimentalComposeUiApi::class
)

package com.nuvio.tv.ui.screens.player

import androidx.compose.runtime.mutableStateMapOf
import com.nuvio.tv.ui.screens.settings.DebugReportDialog
import com.nuvio.tv.ui.theme.NuvioMotion

import com.nuvio.tv.ui.theme.NuvioTheme

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.automirrored.filled.Toc
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import androidx.compose.ui.res.stringResource
import com.nuvio.tv.R
import com.nuvio.tv.ui.screens.party.ConfirmDialog
import com.nuvio.tv.ui.util.localizeEpisodeTitle
import com.nuvio.tv.data.local.InternalPlayerEngine
import com.nuvio.tv.data.local.PlayerControlButton
import com.nuvio.tv.domain.model.StreamBadge
import com.nuvio.tv.ui.util.rememberRawSvgPainter
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.abs

@Composable
internal fun PlayerControlsOverlay(
    uiState: PlayerUiState,
    playerBadges: List<StreamBadge>,
    viewModel: PlayerViewModel,
    playPauseFocusRequester: FocusRequester,
    rightmostControlFocusRequester: FocusRequester,
    progressBarFocusRequester: FocusRequester,
    youtubeActionsFocusRequester: FocusRequester,
    streamInfoFocusRequester: FocusRequester,
    progressBarUpFocusRequester: FocusRequester? = null,
    onPlayPause: () -> Unit,
    onPlayNextEpisode: () -> Unit,
    onShowChaptersPanel: () -> Unit,
    onShowEpisodesPanel: () -> Unit,
    onShowSourcesPanel: () -> Unit,
    onShowPartyPanel: (() -> Unit)?,
    partyActive: Boolean,
    onShowAudioDialog: () -> Unit,
    onShowQualityDialog: () -> Unit,
    onShowYouTubeRecommendations: () -> Unit,
    showYouTubeButton: Boolean,
    youtubeLive: Boolean,
    youtubeSubscribed: Boolean,
    onYouTubeSubscribe: (() -> Unit)?,
    youtubeLiked: Boolean,
    youtubeDisliked: Boolean,
    onYouTubeLike: (() -> Unit)?,
    onYouTubeDislike: (() -> Unit)?,
    onYouTubeComments: (() -> Unit)?,
    onYouTubeSavePlaylist: (() -> Unit)?,
    onYouTubeChannel: (() -> Unit)?,
    onYouTubeHideChannel: (() -> Unit)?,
    youtubeChannelHidden: Boolean = false,
    youtubeChannelImage: String?,
    youtubeChannelName: String?,
    youtubeSubscribers: String? = null,
    youtubeViewCount: String? = null,
    youtubePublishedDate: String? = null,
    youtubeLikeCount: String? = null,
    youtubeDislikeCount: String? = null,
    onYouTubeChat: (() -> Unit)?,
    youtubeChatOn: Boolean,
    onYouTubeLoop: (() -> Unit)?,
    youtubeLoopOn: Boolean,
    onYouTubePrevious: (() -> Unit)?,
    onYouTubeNext: (() -> Unit)?,
    onShowSubtitleDialog: () -> Unit,
    onDownloadClick: () -> Unit,
    onShowSpeedDialog: () -> Unit,
    onToggleAspectRatio: () -> Unit,
    onShowZoomDialog: () -> Unit,
    onSwitchPlayerEngine: () -> Unit,
    onReportPlaybackIssue: () -> Unit,
    onToggleMoreActions: () -> Unit,
    onOpenInExternalPlayer: (() -> Unit)?,
    onShowStreamInfo: () -> Unit,
    onMarkCurrentLinkNotWorking: () -> Unit = {},
    onResetHideTimer: () -> Unit,
    onHideControls: () -> Unit,
    reportCodeVisible: Boolean,
    subtitleReportingActive: Boolean = true,
    onSubtitleClearanceChanged: (Float) -> Unit = {},
    onSubtitleTitleBoundsChanged: (Float, Float) -> Unit = { _, _ -> }
) {
    val density = LocalDensity.current
    val clearanceOffsetPx = with(density) { (NuvioTheme.spacing.xl - SUBTITLE_CONTROLS_GAP).toPx() }
    val subtitleGapPx = with(density) { SUBTITLE_CONTROLS_GAP.toPx() }
    val latestClearanceCallback by rememberUpdatedState(onSubtitleClearanceChanged)
    val latestTitleBoundsCallback by rememberUpdatedState(onSubtitleTitleBoundsChanged)
    val titleRights = remember { mutableStateMapOf<String, Float>() }
    var progressBarClearancePx by remember { mutableFloatStateOf(0f) }
    val titleRightPx = titleRights.values.maxOrNull() ?: 0f
    var controlsClearancePx by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(subtitleReportingActive, controlsClearancePx) {
        if (subtitleReportingActive && controlsClearancePx > 0f) latestClearanceCallback(controlsClearancePx)
    }
    LaunchedEffect(subtitleReportingActive, progressBarClearancePx, titleRightPx) {
        if (subtitleReportingActive) latestTitleBoundsCallback(progressBarClearancePx, titleRightPx)
    }
    val customPlayPainter = rememberRawSvgPainter(R.raw.ic_player_play)
    val customPausePainter = rememberRawSvgPainter(R.raw.ic_player_pause)
    val customSubtitlePainter = rememberRawSvgPainter(R.raw.ic_player_subtitles)
    val customAudioPainter = rememberRawSvgPainter(R.raw.ic_player_audio_filled)
    val customSourcePainter = rememberRawSvgPainter(R.raw.ic_player_source)
    val customAspectPainter = rememberRawSvgPainter(R.raw.ic_player_aspect_ratio)
    val customEpisodesPainter = rememberRawSvgPainter(R.raw.ic_player_episodes)
    var showEngineSwitchConfirm by remember { mutableStateOf(false) }
    var showMarkDeadLinkConfirm by remember { mutableStateOf(false) }
    // OneTube: the bottom row's debug button opens the report dialog (Cancel / Send, ID stays up after).
    var showYouTubeDebugReport by remember { mutableStateOf(false) }
    // Long-press Speed snaps back to 1x; long-pressing again restores the last chosen speed.
    var lastNonNormalSpeed by remember { mutableFloatStateOf(1.25f) }
    LaunchedEffect(uiState.playbackSpeed) {
        val speed = uiState.playbackSpeed
        if (speed > 0f && abs(speed - 1f) > 0.01f) lastNonNormalSpeed = speed
    }
    val playbackTimeline by viewModel.playbackTimeline.collectAsState()
    val isLivePlayback = playbackTimeline.isLive || youtubeLive
    val hiddenControls = uiState.hiddenPlayerControls
    LaunchedEffect(PlayerControlButton.MORE in hiddenControls) {
        if (PlayerControlButton.MORE in hiddenControls && uiState.showMoreDialog) onToggleMoreActions()
    }
    val progressUpTarget = when {
        // YouTube's action row sits above the seek bar; Up should always reach it, including
        // on live streams where the seek bar itself is not a focus stop.
        showYouTubeButton -> youtubeActionsFocusRequester
        isLivePlayback -> progressBarUpFocusRequester ?: playPauseFocusRequester
        else -> progressBarFocusRequester
    }
    // Down past the play-bar buttons opens the YouTube recommendations overlay.
    val onMainDown: () -> Unit = if (YouTubePageScrollUi.ENABLED && showYouTubeButton) {
        onShowYouTubeRecommendations
    } else {
        onHideControls
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Top gradient
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.7f),
                            Color.Transparent
                        )
                    )
                )
        )

        // Bottom gradient
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.8f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .onGloballyPositioned { coordinates ->
                    val rootHeight = coordinates.findRootCoordinates().size.height
                    val top = coordinates.boundsInRoot().top
                    if (rootHeight > 0) {
                        controlsClearancePx = (rootHeight - top - clearanceOffsetPx).coerceAtLeast(0f)
                    }
                }
                .padding(horizontal = NuvioTheme.spacing.xxl, vertical = NuvioTheme.spacing.xl)
        ) {
            val skipIntroVisible = uiState.activeSkipInterval != null

            AnimatedVisibility(
                visible = !skipIntroVisible,
                enter = fadeIn(animationSpec = tween(NuvioMotion.tokens.durations.fast)),
                exit = fadeOut(animationSpec = tween(NuvioMotion.tokens.durations.fast))
            ) {
                // Lifted above the progress bar so the format badges fit under the title.
                Column(modifier = Modifier.fillMaxWidth().padding(bottom = NuvioTheme.spacing.md)) {

                    val displayName = if (uiState.currentSeason != null && uiState.currentEpisode != null) {
                        uiState.contentName ?: uiState.title
                    } else {
                        uiState.title
                    }

                    // OneTube overlay text: white with a soft dark shadow behind it, for legibility over video.
                    val overlayShadow = Shadow(color = Color.Black.copy(alpha = 0.85f), offset = Offset(0f, 2f), blurRadius = 8f)
                    youtubeChannelName?.takeIf { it.isNotBlank() }?.let { channelName ->
                        Text(
                            text = youtubeSubscribers?.takeIf { it.isNotBlank() }?.let { "$channelName · $it subscribers" } ?: channelName,
                            style = MaterialTheme.typography.titleSmall.copy(shadow = overlayShadow),
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }

                    // A movie shows its title logo (the same art as the loading screen) when there is one.
                    val titleLogo = uiState.logo?.takeIf { it.isNotBlank() && uiState.currentSeason == null }
                    var titleLogoFailed by remember(titleLogo) { mutableStateOf(false) }
                    if (titleLogo != null && !titleLogoFailed) {
                        AsyncImage(
                            model = ImageRequest.Builder(LocalContext.current)
                                .data(titleLogo)
                                .memoryCacheKey(titleLogo)
                                .crossfade(true)
                                .build(),
                            contentDescription = displayName,
                            contentScale = ContentScale.Fit,
                            alignment = Alignment.BottomStart,
                            modifier = Modifier.reportRightEdge("name", titleRights).height(60.dp),
                            onError = { titleLogoFailed = true }
                        )
                    } else {
                        Text(
                            text = displayName,
                            modifier = Modifier.reportRightEdge("name", titleRights),
                            style = if (showYouTubeButton) {
                                MaterialTheme.typography.titleLarge.copy(shadow = overlayShadow)
                            } else {
                                MaterialTheme.typography.headlineMedium
                            },
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (showYouTubeButton) {
                        val videoMeta = buildList {
                            youtubeViewCount?.takeIf { it.isNotBlank() }?.let(::add)
                            youtubePublishedDate?.takeIf { it.isNotBlank() }?.let(::add)
                            youtubeLikeCount?.takeIf { it.isNotBlank() }?.let { add("$it likes") }
                            youtubeDislikeCount?.takeIf { it.isNotBlank() }?.let { add("$it dislikes") }
                        }
                        if (videoMeta.isNotEmpty()) {
                            Text(
                                text = videoMeta.joinToString("  •  "),
                                modifier = Modifier.reportRightEdge("videoMeta", titleRights),
                                style = MaterialTheme.typography.bodySmall.copy(shadow = overlayShadow),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (uiState.currentSeason != null && uiState.currentEpisode != null) {
                        val seasonEpisodeCode = stringResource(
                            R.string.season_episode_format,
                            uiState.currentSeason,
                            uiState.currentEpisode
                        )
                        val appContext = LocalContext.current
                        val localizedEpisodeTitle = uiState.currentEpisodeTitle
                            ?.takeIf { it.isNotBlank() }
                            ?.localizeEpisodeTitle(appContext)
                        val episodeInfo = if (localizedEpisodeTitle != null) {
                            "$seasonEpisodeCode • $localizedEpisodeTitle"
                        } else {
                            seasonEpisodeCode
                        }
                        Text(
                            text = episodeInfo,
                            modifier = Modifier.reportRightEdge("episode", titleRights),
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White.copy(alpha = 0.9f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Format badges (HDR, 4K, audio, etc.) show for OneTube too (item 12).
                    if (playerBadges.isNotEmpty()) {
                        PlayerBadges(
                            badges = playerBadges,
                            modifier = Modifier
                                .padding(vertical = NuvioTheme.spacing.xs)
                                .reportRightEdge("badges", titleRights)
                        )
                    }

                    if (!uiState.releaseYear.isNullOrBlank()) {
                        Text(
                            text = uiState.releaseYear.orEmpty(),
                            modifier = Modifier.reportRightEdge("year", titleRights),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.68f)
                        )
                    }
                }
            }

            // Live playback keeps the speed line above the controls; otherwise it sits on the bar's time line.
            val infoUnderBar = !isLivePlayback || youtubeLive
            if (!infoUnderBar) Spacer(modifier = Modifier.height(NuvioTheme.spacing.md))

            // Resolution, codec and speed: just above the controls, in bright white (item 12).
            // OneTube shows resolution and codec as badges instead, so this line keeps only speed there.
            val playbackInfo = rememberPlaybackInfoText(
                viewModel,
                uiState,
                // OneTube always shows its speed line (item 12); other playback follows the setting.
                enabled = uiState.showPlaybackInfo || showYouTubeButton,
                includeFormat = !showYouTubeButton
            )
            playbackInfo?.takeIf { !infoUnderBar }?.let { info ->
                Text(
                    text = info,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = NuvioTheme.spacing.xs)
                )
            }

            // YouTube actions, above the seek bar.
            if (showYouTubeButton) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.xs),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (YouTubePageScrollUi.ENABLED) {
                            ControlButton(
                                Icons.Default.Explore, contentDescription = "Chapters and recommendations",
                                onClick = onShowYouTubeRecommendations,
                                downFocusRequester = progressBarFocusRequester,
                                onFocused = onResetHideTimer
                            )
                        }
                        onYouTubePrevious?.let { previous ->
                            ControlButton(Icons.Default.SkipPrevious, contentDescription = "Previous video", onClick = previous, downFocusRequester = progressBarFocusRequester, onFocused = onResetHideTimer)
                        }
                        onYouTubeNext?.let { next ->
                            ControlButton(Icons.Default.SkipNext, contentDescription = "Next video", onClick = next, downFocusRequester = progressBarFocusRequester, onFocused = onResetHideTimer)
                        }
                        onYouTubeSubscribe?.let { subscribe ->
                            ControlButton(
                                icon = if (youtubeSubscribed) Icons.Default.NotificationsActive else Icons.Default.PersonAdd,
                                contentDescription = if (youtubeSubscribed) "Subscribed" else "Subscribe",
                                onClick = subscribe, downFocusRequester = progressBarFocusRequester, onFocused = onResetHideTimer
                            )
                        }
                        onYouTubeLike?.let { like ->
                            ControlButton(
                                icon = Icons.Default.ThumbUp,
                                contentDescription = if (youtubeLiked) "Remove like" else "Like",
                                onClick = like,
                                focusRequester = youtubeActionsFocusRequester,
                                downFocusRequester = progressBarFocusRequester,
                                onFocused = onResetHideTimer,
                                contentColor = if (youtubeLiked) Color(0xFFFF4D6A) else Color.White
                            )
                        }
                        onYouTubeDislike?.let { dislike ->
                            ControlButton(
                                icon = Icons.Default.ThumbDown,
                                contentDescription = if (youtubeDisliked) "Remove dislike" else "Dislike",
                                onClick = dislike,
                                downFocusRequester = progressBarFocusRequester,
                                onFocused = onResetHideTimer,
                                contentColor = if (youtubeDisliked) Color(0xFFFF4D6A) else Color.White
                            )
                        }
                        onYouTubeComments?.let { comments ->
                            ControlButton(
                                icon = Icons.Default.Forum,
                                contentDescription = "Comments",
                                onClick = comments,
                                downFocusRequester = progressBarFocusRequester,
                                onFocused = onResetHideTimer
                            )
                        }
                        onYouTubeLoop?.let { loop ->
                            ControlButton(
                                icon = if (youtubeLoopOn) Icons.Default.RepeatOne else Icons.Default.Repeat,
                                contentDescription = if (youtubeLoopOn) "Stop looping" else "Loop this video",
                                onClick = loop, downFocusRequester = progressBarFocusRequester, onFocused = onResetHideTimer,
                                contentColor = if (youtubeLoopOn) Color(0xFFFF4D6A) else Color.White
                            )
                        }
                        onYouTubeChat?.let { chat ->
                            ControlButton(
                                icon = Icons.Default.Forum,
                                contentDescription = if (youtubeChatOn) "Hide live chat" else "Show live chat",
                                onClick = chat, downFocusRequester = progressBarFocusRequester, onFocused = onResetHideTimer,
                                contentColor = if (youtubeChatOn) Color(0xFFFF4D6A) else Color.White
                            )
                        }
                        onYouTubeChannel?.let { channel ->
                            ControlButton(
                                icon = Icons.Default.AccountCircle,
                                avatarUrl = youtubeChannelImage,
                                contentDescription = "Open channel",
                                onClick = channel,
                                // Hold OK hides the channel from the OneTube page (it moved here from the side menu).
                                onLongClick = onYouTubeHideChannel,
                                downFocusRequester = progressBarFocusRequester, onFocused = onResetHideTimer
                            )
                        }
                        // Hide this channel was hold-OK only; now a visible control too.
                        onYouTubeHideChannel?.let { hide ->
                            ControlButton(
                                // Crossed-out eye while hidden; open eye when shown. Press again to toggle.
                                icon = if (youtubeChannelHidden) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (youtubeChannelHidden) "Show this channel" else "Hide this channel",
                                onClick = hide,
                                downFocusRequester = progressBarFocusRequester,
                                onFocused = onResetHideTimer
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(NuvioTheme.spacing.sm))
            }

            if (!isLivePlayback || youtubeLive) {
                // Progress bar — always LTR regardless of locale
                DisposableEffect(Unit) {
                    onDispose { progressBarClearancePx = 0f }
                }
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    // Column: the host stacks the chapter title above the bar.
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onGloballyPositioned { coordinates ->
                                val rootHeight = coordinates.findRootCoordinates().size.height
                                if (rootHeight > 0) {
                                    progressBarClearancePx =
                                        (rootHeight - coordinates.boundsInRoot().top + subtitleGapPx).coerceAtLeast(0f)
                                }
                            }
                    ) {
                        PlayerControlsProgressBarHost(
                            viewModel = viewModel,
                            chapters = uiState.chapters,
                            focusRequester = progressBarFocusRequester,
                            upFocusRequester = if (showYouTubeButton) {
                                youtubeActionsFocusRequester
                            } else {
                                progressBarUpFocusRequester
                            },
                            downFocusRequester = playPauseFocusRequester,
                            onUpKey = if (showYouTubeButton) null else onHideControls,
                            onFocused = onResetHideTimer,
                            onClick = onPlayPause,
                            forceLive = youtubeLive,
                            infoText = playbackInfo
                        )
                    }
                }

                Spacer(modifier = Modifier.height(NuvioTheme.spacing.lg))
            } else {
                Spacer(modifier = Modifier.height(NuvioTheme.spacing.lg))
            }

            // Left from Play wraps to the rightmost control, and Right from the rightmost control wraps back to Play.
            val subtitleButtonShown = (uiState.subtitleTracks.isNotEmpty() || uiState.addonSubtitles.isNotEmpty()) &&
                PlayerControlButton.SUBTITLES !in hiddenControls
            val audioButtonShown = uiState.audioTracks.isNotEmpty() && PlayerControlButton.AUDIO !in hiddenControls
            val moreButtonShown = PlayerControlButton.MORE !in hiddenControls && !showYouTubeButton
            val rightmostControl: PlayerControlButton? = when {
                audioButtonShown -> PlayerControlButton.AUDIO
                subtitleButtonShown -> PlayerControlButton.SUBTITLES
                moreButtonShown -> PlayerControlButton.MORE
                else -> null
            }

            // Control buttons row — always LTR regardless of locale
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.xs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val hasEpisodeContext = uiState.currentSeason != null && uiState.currentEpisode != null
                    val showNextEpisodeButton = uiState.nextEpisode?.hasAired == true &&
                        (uiState.postPlayMode as? PostPlayMode.AutoPlay)?.let {
                            !it.searching && it.countdownSec == null
                        } != false

                    ControlButton(
                        icon = if (uiState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        iconPainter = if (uiState.isPlaying) customPausePainter else customPlayPainter,
                        contentDescription = if (uiState.isPlaying) stringResource(R.string.cd_pause) else stringResource(R.string.cd_play),
                        onClick = onPlayPause,
                        focusRequester = playPauseFocusRequester,
                        leftFocusRequester = if (rightmostControl != null) rightmostControlFocusRequester else null,
                        upFocusRequester = progressUpTarget,
                        onDownKey = onMainDown,
                        onFocused = onResetHideTimer
                    )

                    val vodType = uiState.contentType?.lowercase()

                    // Fixed order: the press-and-hold / Up-Down button reorder was removed.
                    val controlOrder = PlayerControlButton.defaultOrder
                    controlOrder.forEach { control ->
                        when (control) {
                            PlayerControlButton.DOWNLOAD -> {
                                if (!isLivePlayback && !viewModel.isYouTubePlayback() && vodType in setOf("movie", "tv", "series", "episode", "cloud") &&
                                    PlayerControlButton.DOWNLOAD !in hiddenControls
                                ) {
                                    ControlButton(
                                        icon = Icons.Default.Download,
                                        contentDescription = stringResource(R.string.vod_download_title),
                                        onClick = onDownloadClick,
                                        upFocusRequester = progressUpTarget,
                                        onDownKey = onMainDown,
                                        onFocused = onResetHideTimer
                                    )
                                }
                            }

                            // Loop the current movie or episode. Hidden for live streams and
                            // for OneTube, which has its own loop button in its action row.
                            PlayerControlButton.REPEAT -> {
                                if (!showYouTubeButton && !isLivePlayback && PlayerControlButton.REPEAT !in hiddenControls) {
                                    ControlButton(
                                        icon = if (uiState.repeatOne) Icons.Default.RepeatOne else Icons.Default.Repeat,
                                        contentDescription = stringResource(
                                            if (uiState.repeatOne) R.string.cd_repeat_video_stop else R.string.cd_repeat_video
                                        ),
                                        onClick = { viewModel.controller.toggleRepeatOne() },
                                        upFocusRequester = progressUpTarget,
                                        onDownKey = onMainDown,
                                        onFocused = onResetHideTimer,
                                        contentColor = if (uiState.repeatOne) Color(0xFFFF4D6A) else Color.White
                                    )
                                }
                            }

                            PlayerControlButton.NEXT_EPISODE -> {
                                if (showNextEpisodeButton && PlayerControlButton.NEXT_EPISODE !in hiddenControls) {
                                    ControlButton(
                                        icon = Icons.Default.SkipNext,
                                        contentDescription = stringResource(R.string.next_episode_label),
                                        onClick = onPlayNextEpisode,
                                        upFocusRequester = progressUpTarget,
                                        onDownKey = onMainDown,
                                        onFocused = onResetHideTimer
                                    )
                                }
                            }

                            // Playback speed sits up front, next to the subtitles, instead of behind "More".
                            PlayerControlButton.SPEED -> {
                                if (PlayerControlButton.SPEED !in hiddenControls) {
                                    ControlButton(
                                        icon = Icons.Default.Speed,
                                        contentDescription = stringResource(R.string.cd_playback_speed),
                                        onClick = {
                                            onShowSpeedDialog()
                                        },
                                        onLongClick = {
                                            val current = uiState.playbackSpeed
                                            val target = if (abs(current - 1f) < 0.01f) lastNonNormalSpeed else 1f
                                            viewModel.onEvent(PlayerEvent.OnSetPlaybackSpeed(target))
                                        },
                                        upFocusRequester = progressUpTarget,
                                        onDownKey = onMainDown,
                                        onFocused = onResetHideTimer
                                    )
                                }
                            }

                            PlayerControlButton.QUALITY -> {
                                if (uiState.videoQualities.isNotEmpty() && !isLivePlayback && PlayerControlButton.QUALITY !in hiddenControls) {
                                    ControlButton(
                                        icon = Icons.Default.HighQuality,
                                        contentDescription = "Video quality",
                                        onClick = onShowQualityDialog,
                                        upFocusRequester = progressUpTarget,
                                        onDownKey = onMainDown,
                                        onFocused = onResetHideTimer
                                    )
                                }
                            }

                            PlayerControlButton.CHAPTERS -> {
                                if (uiState.chapters.isNotEmpty() && !isLivePlayback && PlayerControlButton.CHAPTERS !in hiddenControls) {
                                    ControlButton(
                                        icon = Icons.AutoMirrored.Filled.Toc,
                                        contentDescription = stringResource(R.string.player_chapters),
                                        onClick = onShowChaptersPanel,
                                        upFocusRequester = progressUpTarget,
                                        onDownKey = onMainDown,
                                        onFocused = onResetHideTimer
                                    )
                                }
                            }

                            // A YouTube video has no other sources to switch to.
                            PlayerControlButton.SOURCES -> {
                                if (!showYouTubeButton && PlayerControlButton.SOURCES !in hiddenControls) {
                                    ControlButton(
                                        icon = Icons.Default.SwapHoriz,
                                        iconPainter = customSourcePainter,
                                        contentDescription = stringResource(R.string.cd_sources),
                                        onClick = onShowSourcesPanel,
                                        upFocusRequester = progressUpTarget,
                                        onDownKey = onMainDown,
                                        onFocused = onResetHideTimer
                                    )
                                }
                            }

                            PlayerControlButton.EPISODES -> {
                                if (hasEpisodeContext && PlayerControlButton.EPISODES !in hiddenControls) {
                                    ControlButton(
                                        icon = Icons.AutoMirrored.Filled.List,
                                        iconPainter = customEpisodesPainter,
                                        contentDescription = stringResource(R.string.cd_episodes),
                                        onClick = onShowEpisodesPanel,
                                        upFocusRequester = progressUpTarget,
                                        onDownKey = onMainDown,
                                        onFocused = onResetHideTimer
                                    )
                                }
                            }

                            PlayerControlButton.PARTY -> {
                                if (onShowPartyPanel != null && PlayerControlButton.PARTY !in hiddenControls) {
                                    ControlButton(
                                        icon = Icons.Rounded.Groups,
                                        contentDescription = stringResource(R.string.party_title),
                                        onClick = onShowPartyPanel,
                                        upFocusRequester = progressUpTarget,
                                        onDownKey = onMainDown,
                                        onFocused = onResetHideTimer,
                                        contentColor = if (partyActive) NuvioTheme.colors.Secondary else Color.White
                                    )
                                }
                            }

                            // Play/Pause, Subtitles, Audio, More and Info are not in the movable list.
                            else -> Unit
                        }
                    }

                    AnimatedVisibility(
                        // OneTube keeps the extra controls open; they don't collapse behind the arrow.
                        visible = PlayerControlButton.MORE !in hiddenControls && (uiState.showMoreDialog || showYouTubeButton),
                        enter = slideInHorizontally(
                            animationSpec = tween(NuvioMotion.tokens.durations.fast),
                            initialOffsetX = { it / 2 }
                        ) + fadeIn(animationSpec = tween(NuvioMotion.tokens.durations.fast)),
                        exit = slideOutHorizontally(
                            animationSpec = tween(160),
                            targetOffsetX = { it / 2 }
                        ) + fadeOut(animationSpec = tween(160))
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.xs),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // OneTube: aspect ratio, engine switch and external player do nothing for a
                            // YouTube video, so its slot holds Save to playlist instead.
                            if (showYouTubeButton) {
                                onYouTubeSavePlaylist?.let { savePlaylist ->
                                    ControlButton(
                                        icon = Icons.Default.PlaylistAdd,
                                        contentDescription = stringResource(R.string.onetube_save_to_playlist),
                                        onClick = savePlaylist,
                                        upFocusRequester = progressUpTarget,
                                        onDownKey = onMainDown,
                                        onFocused = onResetHideTimer
                                    )
                                }
                                ControlButton(
                                    icon = Icons.Default.BugReport,
                                    contentDescription = stringResource(R.string.onetube_send_debug_report),
                                    onClick = { showYouTubeDebugReport = true },
                                    upFocusRequester = progressUpTarget,
                                    onDownKey = onMainDown,
                                    onFocused = onResetHideTimer
                                )
                            } else {
                                ControlButton(
                                    icon = Icons.Default.AspectRatio,
                                    iconPainter = customAspectPainter,
                                    contentDescription = stringResource(R.string.cd_aspect_ratio),
                                    onClick = {
                                        onToggleAspectRatio()
                                    },
                                    upFocusRequester = progressUpTarget,
                                    onDownKey = onMainDown,
                                    onFocused = onResetHideTimer
                                )
                                ControlButton(
                                    icon = Icons.Default.ZoomIn,
                                    contentDescription = stringResource(R.string.player_zoom_title),
                                    onClick = onShowZoomDialog,
                                    upFocusRequester = progressUpTarget,
                                    onDownKey = onMainDown,
                                    onFocused = onResetHideTimer
                                )
                                ControlButton(
                                    icon = Icons.Default.SwapHoriz,
                                    contentDescription = stringResource(R.string.cd_switch_player_engine),
                                    onClick = { showEngineSwitchConfirm = true },
                                    upFocusRequester = progressUpTarget,
                                    onDownKey = onMainDown,
                                    onFocused = onResetHideTimer
                                )
                                onOpenInExternalPlayer?.let { openInExternalPlayer ->
                                    ControlButton(
                                        icon = Icons.AutoMirrored.Filled.OpenInNew,
                                        contentDescription = stringResource(R.string.cd_open_external_player),
                                        onClick = openInExternalPlayer,
                                        upFocusRequester = progressUpTarget,
                                        onDownKey = onMainDown,
                                        onFocused = onResetHideTimer
                                    )
                                }
                            }
                            if (PlayerControlButton.STREAM_INFO !in hiddenControls) {
                                ControlButton(
                                    icon = Icons.Default.Info,
                                    contentDescription = stringResource(R.string.cd_stream_info),
                                    onClick = {
                                        onShowStreamInfo()
                                    },
                                    focusRequester = streamInfoFocusRequester,
                                    upFocusRequester = progressUpTarget,
                                    onDownKey = onMainDown,
                                    onFocused = onResetHideTimer
                                )
                            }
                            if (!uiState.isServerStream && uiState.currentStreamUrl != null) {
                                ControlButton(
                                    icon = Icons.Default.Close,
                                    contentDescription = stringResource(R.string.player_mark_link_not_working),
                                    // Asks first, so a stray press can't drop a working link.
                                    onClick = { showMarkDeadLinkConfirm = true },
                                    upFocusRequester = progressUpTarget,
                                    onDownKey = onMainDown,
                                    onFocused = onResetHideTimer
                                )
                            }
                            if (uiState.playbackIssueReportsEnabled) {
                                ReportControlButton(
                                    reportId = uiState.playbackIssueReportId,
                                    showReportId = reportCodeVisible,
                                    onClick = onReportPlaybackIssue,
                                    enabled = uiState.playbackIssueReportStatus != PlaybackIssueReportStatus.Sending &&
                                        uiState.playbackIssueReportStatus != PlaybackIssueReportStatus.Sent,
                                    upFocusRequester = progressUpTarget,
                                    onDownKey = onMainDown,
                                    onFocused = onResetHideTimer
                                )
                            }
                        }
                    }

                    if (PlayerControlButton.MORE !in hiddenControls && !showYouTubeButton) {
                        ControlButton(
                            icon = if (uiState.showMoreDialog) Icons.AutoMirrored.Filled.KeyboardArrowLeft else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = if (uiState.showMoreDialog) stringResource(R.string.cd_close_more_actions) else stringResource(R.string.cd_more_actions),
                            onClick = onToggleMoreActions,
                            focusRequester = if (rightmostControl == PlayerControlButton.MORE) rightmostControlFocusRequester else null,
                            rightFocusRequester = if (rightmostControl == PlayerControlButton.MORE) playPauseFocusRequester else null,
                            upFocusRequester = progressUpTarget,
                            onDownKey = onMainDown,
                            onFocused = onResetHideTimer
                        )
                    }
                }

                // Subtitles and audio sit at the right end of the row, where their drawers open.
                Row(
                    horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.xs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if ((uiState.subtitleTracks.isNotEmpty() || uiState.addonSubtitles.isNotEmpty()) &&
                        PlayerControlButton.SUBTITLES !in hiddenControls
                    ) {
                        ControlButton(
                            icon = Icons.Default.ClosedCaption,
                            iconPainter = customSubtitlePainter,
                            contentDescription = stringResource(R.string.cd_subtitles),
                            onClick = onShowSubtitleDialog,
                            focusRequester = if (rightmostControl == PlayerControlButton.SUBTITLES) rightmostControlFocusRequester else null,
                            rightFocusRequester = if (rightmostControl == PlayerControlButton.SUBTITLES) playPauseFocusRequester else null,
                            upFocusRequester = progressUpTarget,
                            onDownKey = onMainDown,
                            onFocused = onResetHideTimer
                        )
                    }
                    if (uiState.audioTracks.isNotEmpty() && PlayerControlButton.AUDIO !in hiddenControls) {
                        ControlButton(
                            icon = Icons.AutoMirrored.Filled.VolumeUp,
                            iconPainter = customAudioPainter,
                            contentDescription = stringResource(R.string.cd_audio_tracks),
                            onClick = onShowAudioDialog,
                            focusRequester = if (rightmostControl == PlayerControlButton.AUDIO) rightmostControlFocusRequester else null,
                            rightFocusRequester = if (rightmostControl == PlayerControlButton.AUDIO) playPauseFocusRequester else null,
                            upFocusRequester = progressUpTarget,
                            onDownKey = onMainDown,
                            onFocused = onResetHideTimer
                        )
                    }
                }

            }
            }
        }
    }

    if (showYouTubeDebugReport) {
        DebugReportDialog(onDismiss = { showYouTubeDebugReport = false })
    }

    if (showEngineSwitchConfirm) {
        val targetEngine = if (uiState.internalPlayerEngine == InternalPlayerEngine.MVP_PLAYER) {
            R.string.playback_engine_exoplayer
        } else {
            R.string.playback_engine_mvplayer
        }
        ConfirmDialog(
            title = stringResource(R.string.player_engine_switch_title, stringResource(targetEngine)),
            message = stringResource(R.string.player_engine_switch_message),
            confirmLabel = stringResource(R.string.action_switch),
            onConfirm = {
                showEngineSwitchConfirm = false
                onSwitchPlayerEngine()
            },
            onDismiss = { showEngineSwitchConfirm = false }
        )
    }

    if (showMarkDeadLinkConfirm) {
        ConfirmDialog(
            title = stringResource(R.string.player_mark_dead_title),
            message = stringResource(R.string.player_mark_dead_message),
            confirmLabel = stringResource(R.string.player_mark_dead_confirm),
            onConfirm = {
                showMarkDeadLinkConfirm = false
                onMarkCurrentLinkNotWorking()
            },
            onDismiss = { showMarkDeadLinkConfirm = false }
        )
    }
}
