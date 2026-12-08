@file:OptIn(
    ExperimentalTvMaterial3Api::class,
    androidx.compose.ui.ExperimentalComposeUiApi::class
)

package com.nuvio.tv.ui.screens.player

import androidx.compose.ui.layout.boundsInWindow
import android.graphics.RectF

import android.util.Log
import android.view.View
import android.view.ViewGroup
import kotlinx.coroutines.flow.map
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Tracks
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import androidx.tv.material3.ExperimentalTvMaterial3Api
import com.nuvio.tv.R
import com.nuvio.tv.BuildConfig
import com.nuvio.tv.data.local.LibassRenderMode
import com.nuvio.tv.data.local.SubtitleStyleSettings
import java.util.Locale
import androidx.media3.exoplayer.ExoPlayer
import com.nuvio.tv.libass.media.widget.AssSubtitleSurfaceView

@Composable
internal fun VlcPlayerSurface(
    viewModel: PlayerViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val vlcView = remember(context) {
        NuvioVlcSurfaceView(context).apply {
            isFocusable = false
            isFocusableInTouchMode = false
        }
    }

    AndroidView(
        factory = { vlcView },
        modifier = modifier.focusProperties { canFocus = false }
    )

    DisposableEffect(viewModel, vlcView) {
        viewModel.attachVlcView(vlcView)
        onDispose {
            viewModel.attachVlcView(null)
            // Also release the view itself: attachVlcView(null) can return early if the
            // controller already dropped its reference, and this call is a no-op then.
            vlcView.releasePlayer()
        }
    }

    DisposableEffect(vlcView) {
        vlcView.keepScreenOn = true
        onDispose { vlcView.keepScreenOn = false }
    }
}

@Composable
internal fun MpvPlayerSurface(
    viewModel: PlayerViewModel,
    isPlaying: Boolean,
    isBuffering: Boolean,
    aspectMode: AspectMode,
    videoZoom: VideoZoom,
    subtitleStyle: SubtitleStyleSettings,
    assSubtitleStyle: SubtitleStyleSettings,
    subtitleLiftPx: Float,
    subtitleTrackKey: Any?,
    onSubtitleTextMetricsChanged: (SubtitleTextMetrics?) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val latestAspectMode by rememberUpdatedState(aspectMode)
    val latestSubtitleStyle by rememberUpdatedState(subtitleStyle)
    val latestMetricsCallback by rememberUpdatedState(onSubtitleTextMetricsChanged)
    val mpvView = remember(context) {
        NuvioMpvSurfaceView(context).apply {
            isFocusable = false
            isFocusableInTouchMode = false
        }
    }

    AndroidView(
        factory = { mpvView },
        modifier = modifier.focusProperties { canFocus = false }
    )

    DisposableEffect(viewModel, mpvView) {
        viewModel.attachMpvView(mpvView)
        onDispose {
            viewModel.attachMpvView(null)
        }
    }

    DisposableEffect(mpvView) {
        val listener = View.OnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            mpvView.applyAspectMode(latestAspectMode)
            latestMetricsCallback(mpvView.subtitleTextMetrics(latestSubtitleStyle))
        }
        mpvView.addOnLayoutChangeListener(listener)
        onDispose {
            mpvView.removeOnLayoutChangeListener(listener)
        }
    }

    LaunchedEffect(mpvView, isPlaying, isBuffering) {
        val shouldKeepScreenOn = isPlaying || isBuffering
        if (mpvView.keepScreenOn != shouldKeepScreenOn) {
            mpvView.keepScreenOn = shouldKeepScreenOn
        }
    }

    LaunchedEffect(mpvView, aspectMode) {
        mpvView.applyAspectMode(aspectMode)
    }

    LaunchedEffect(mpvView, videoZoom) {
        mpvView.applyVideoZoom(videoZoom)
    }

    LaunchedEffect(mpvView, subtitleStyle, assSubtitleStyle, subtitleLiftPx) {
        val height = mpvView.height
        mpvView.subtitleLiftFraction = if (subtitleLiftPx > 0f && height > 0) {
            (subtitleLiftPx / height).toDouble()
        } else {
            0.0
        }
        mpvView.applySubtitleStyle(subtitleStyle, assSubtitleStyle)
    }

    LaunchedEffect(mpvView, subtitleStyle, subtitleTrackKey) {
        latestMetricsCallback(mpvView.subtitleTextMetrics(subtitleStyle))
    }
}

@Composable
internal fun ExoPlayerSurface(
    player: ExoPlayer,
    controller: PlayerRuntimeController,
    isPlaying: Boolean,
    isBuffering: Boolean,
    aspectMode: AspectMode,
    videoZoom: VideoZoom,
    tunnelingEnabled: Boolean,
    tunneledSurfaceFill: Boolean,
    useLibass: Boolean,
    libassRenderMode: LibassRenderMode,
    subtitleStyle: SubtitleStyleSettings,
    assSubtitleStyle: SubtitleStyleSettings,
    subtitleLiftPx: Float,
    hideSubtitles: Boolean = false,
    onBindSubtitleView: (androidx.media3.ui.SubtitleView?) -> Unit = {},
    onSubtitleTextMetricsChanged: (SubtitleTextMetrics?) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val latestAspectMode by rememberUpdatedState(aspectMode)
    val latestVideoZoom by rememberUpdatedState(videoZoom)
    val latestTunnelingEnabled by rememberUpdatedState(tunnelingEnabled)
    val latestTunneledSurfaceFill by rememberUpdatedState(tunneledSurfaceFill)
    val latestBindSubtitleView by rememberUpdatedState(onBindSubtitleView)
    val latestSubtitleStyle by rememberUpdatedState(subtitleStyle)
    val latestAssSubtitleStyle by rememberUpdatedState(assSubtitleStyle)
    val latestSubtitleLiftPx by rememberUpdatedState(subtitleLiftPx)
    val latestMetricsCallback by rememberUpdatedState(onSubtitleTextMetricsChanged)
    val playerView = remember(context, player) {
        PlayerView(context).apply {
            useController = false
            isFocusable = false
            isFocusableInTouchMode = false
            descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
            keepScreenOn = false
            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
            setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER)
            enableComposeSurfaceSyncWorkaroundIfAvailable()
            this.player = player
        }
    }

    AndroidView(
        factory = { playerView },
        modifier = modifier.focusProperties { canFocus = false },
        update = {
            if (!hideSubtitles) {
                it.syncLibassOverlay(
                    player = player,
                    enabled = useLibass,
                    renderMode = libassRenderMode
                )
            }
            it.applySubtitleVisibility(hideSubtitles)
            latestBindSubtitleView(it.subtitleView)
        }
    )

    LaunchedEffect(playerView, hideSubtitles, useLibass, libassRenderMode) {
        playerView.applySubtitleVisibility(hideSubtitles)
        if (!hideSubtitles) {
            playerView.syncLibassOverlay(
                player = player,
                enabled = useLibass,
                renderMode = libassRenderMode
            )
        }
    }

    DisposableEffect(playerView, player) {
        if (playerView.player !== player) {
            playerView.player = player
        }
        latestBindSubtitleView(playerView.subtitleView)
        onDispose {
            latestBindSubtitleView(null)
            runCatching {
                if (playerView.player === player) {
                    playerView.player = null
                }
                // Drop the surface with the player, so it cannot stay on top of the next screen.
                playerView.visibility = View.GONE
            }
        }
    }

    DisposableEffect(playerView) {
        controller.exoPlayerView = playerView
        onDispose {
            if (controller.exoPlayerView === playerView) {
                controller.exoPlayerView = null
            }
        }
    }

    DisposableEffect(player, playerView) {
        val listener = object : androidx.media3.common.Player.Listener {
            override fun onVideoSizeChanged(videoSize: androidx.media3.common.VideoSize) {
                controller.videoAspectRatio = if (videoSize.width > 0 && videoSize.height > 0) {
                    videoSize.width.toFloat() * videoSize.pixelWidthHeightRatio / videoSize.height.toFloat()
                } else {
                    0f
                }
                playerView.post {
                    playerView.syncExoSurfaceLayout(
                        tunnelingEnabled = latestTunnelingEnabled,
                        tunneledSurfaceFill = latestTunneledSurfaceFill,
                        aspectMode = latestAspectMode,
                videoZoom = latestVideoZoom
                    )
                }
            }

            override fun onRenderedFirstFrame() {
                playerView.post {
                    playerView.syncExoSurfaceLayout(
                        tunnelingEnabled = latestTunnelingEnabled,
                        tunneledSurfaceFill = latestTunneledSurfaceFill,
                        aspectMode = latestAspectMode,
                videoZoom = latestVideoZoom
                    )
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                // Re-apply subtitle style when tracks change so style is applied
                // even when subtitles are enabled after initial player setup.
                playerView.post {
                    playerView.applySubtitleStyleIfNeeded(
                        latestSubtitleStyle,
                        latestAssSubtitleStyle,
                        latestSubtitleLiftPx,
                        force = true
                    )
                }
            }
        }
        player.addListener(listener)
        playerView.post {
            playerView.syncExoSurfaceLayout(
                tunnelingEnabled = latestTunnelingEnabled,
                tunneledSurfaceFill = latestTunneledSurfaceFill,
                aspectMode = latestAspectMode,
                videoZoom = latestVideoZoom
            )
        }
        onDispose {
            player.removeListener(listener)
        }
    }

    DisposableEffect(playerView) {
        val listener = View.OnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            playerView.post {
                playerView.syncExoSurfaceLayout(
                    tunnelingEnabled = latestTunnelingEnabled,
                    tunneledSurfaceFill = latestTunneledSurfaceFill,
                    aspectMode = latestAspectMode,
                videoZoom = latestVideoZoom
                )
            }
        }
        val removeListener = addExoAspectLayoutChangeListener(playerView, listener)
        onDispose {
            removeListener()
        }
    }

    LaunchedEffect(playerView, isPlaying, isBuffering) {
        val shouldKeepScreenOn = isPlaying || isBuffering
        if (playerView.keepScreenOn != shouldKeepScreenOn) {
            playerView.keepScreenOn = shouldKeepScreenOn
        }
    }

    LaunchedEffect(playerView, aspectMode, videoZoom, tunnelingEnabled, tunneledSurfaceFill) {
        playerView.syncExoSurfaceLayout(
            tunnelingEnabled = tunnelingEnabled,
            tunneledSurfaceFill = tunneledSurfaceFill,
            aspectMode = aspectMode,
            videoZoom = videoZoom
        )
    }

    LaunchedEffect(playerView, player, useLibass, libassRenderMode) {
        playerView.syncLibassOverlay(
            player = player,
            enabled = useLibass,
            renderMode = libassRenderMode
        )
    }

    DisposableEffect(playerView) {
        val callback: (SubtitleTextMetrics?) -> Unit = { latestMetricsCallback(it) }
        playerView.setTag(R.id.player_view_subtitle_metrics_callback_tag, callback)
        onDispose {
            playerView.setTag(R.id.player_view_subtitle_metrics_callback_tag, null)
        }
    }

    LaunchedEffect(playerView, subtitleStyle, assSubtitleStyle, subtitleLiftPx) {
        playerView.applySubtitleStyleIfNeeded(subtitleStyle, assSubtitleStyle, subtitleLiftPx)
    }
}

private fun PlayerView.enableComposeSurfaceSyncWorkaroundIfAvailable() {
    runCatching {
        javaClass
            .getMethod("setEnableComposeSurfaceSyncWorkaround", java.lang.Boolean.TYPE)
            .invoke(this, false)
    }
}

private fun PlayerView.applyExoAspectMode(mode: AspectMode, zoom: VideoZoom) {
    setTag(R.id.player_view_aspect_mode_tag, mode)
    applyExoAspectMode(this, mode, zoom)
}

private fun PlayerView.syncExoSurfaceLayout(
    tunnelingEnabled: Boolean,
    tunneledSurfaceFill: Boolean,
    aspectMode: AspectMode,
    videoZoom: VideoZoom
) {
    val targetResizeMode = PlayerDisplayModeUtils.exoSurfaceResizeMode(
        tunnelingEnabled = tunnelingEnabled,
        tunneledSurfaceFill = tunneledSurfaceFill
    )
    if (resizeMode != targetResizeMode) {
        resizeMode = targetResizeMode
    }
    val appliedAspectMode = aspectModeAppliedToExoSurface(tunnelingEnabled, aspectMode)
    // Manual zoom needs the plain (non-tunneled) surface.
    applyExoAspectMode(appliedAspectMode, if (tunnelingEnabled) VideoZoom.IDENTITY else videoZoom)
    setTag(
        R.id.player_view_libass_geometry_context_tag,
        LibassOverlayGeometryContext(
            requestedAspectMode = aspectMode,
            appliedAspectMode = appliedAspectMode,
            tunnelingEnabled = tunnelingEnabled,
            tunneledSurfaceFill = tunneledSurfaceFill
        )
    )
    syncLibassOverlayGeometry()
    reportSubtitleTextMetrics()
}

private data class LibassOverlayGeometryContext(
    val requestedAspectMode: AspectMode,
    val appliedAspectMode: AspectMode,
    val tunnelingEnabled: Boolean,
    val tunneledSurfaceFill: Boolean
)

private const val LIBASS_OVERLAY_GEOMETRY_TAG = "LibassOverlayGeometry"

private fun PlayerView.syncLibassOverlayGeometry() {
    val overlay = findViewById<android.widget.FrameLayout>(R.id.libass_overlay_container_gl)
    val assOverlayView = overlay?.findAssOverlayChild()
    val contentFrame = findViewById<AspectRatioFrameLayout>(androidx.media3.ui.R.id.exo_content_frame)
    val exoPlayer = player as? ExoPlayer
    val assHandler = exoPlayer?.getAssHandlerCompat()
    val context = getTag(R.id.player_view_libass_geometry_context_tag) as? LibassOverlayGeometryContext
    val videoSize = exoPlayer?.videoSize
    val overlayWidth = overlay?.width ?: 0
    val overlayHeight = overlay?.height ?: 0
    val videoBounds = contentFrame?.let(::transformedChildBoundsInParent)
    val margins = videoBounds?.let { libassOverlayMargins(overlayWidth, overlayHeight, it) }

    if (assOverlayView == null || assHandler == null || margins == null) {
        logLibassOverlayGeometry(
            "event=skip overlay=${overlayWidth}x${overlayHeight} hasOverlay=${assOverlayView != null} " +
                "handler=${assHandler != null} videoBounds=$videoBounds"
        )
        return
    }

    assHandler.setMargins(margins.top, margins.bottom, margins.left, margins.right)
    assHandler.setUseMargins(false)
    assOverlayView.invalidateSubtitles()
    logLibassOverlayGeometry(
        "event=apply requested=${context?.requestedAspectMode} applied=${context?.appliedAspectMode} " +
            "tunneling=${context?.tunnelingEnabled} tunneledFill=${context?.tunneledSurfaceFill} " +
            "overlay=${overlayWidth}x${overlayHeight} video=${videoSize?.width}x${videoSize?.height} " +
            "par=${videoSize?.pixelWidthHeightRatio} content=${describeRect(videoBounds)} " +
            "margins=top:${margins.top},bottom:${margins.bottom},left:${margins.left},right:${margins.right}"
    )
}

private fun PlayerView.logLibassOverlayGeometry(message: String) {
    if (!BuildConfig.IS_DEBUG_BUILD) return
    if (getTag(R.id.player_view_libass_geometry_snapshot_tag) == message) return
    setTag(R.id.player_view_libass_geometry_snapshot_tag, message)
    Log.d(LIBASS_OVERLAY_GEOMETRY_TAG, message)
}

private fun describeRect(rect: RectF?): String =
    rect?.let { "${it.left},${it.top},${it.right},${it.bottom}" } ?: "null"

private data class SubtitleAppliedConfig(
    val style: SubtitleStyleSettings,
    val assSize: Int,
    val isAss: Boolean,
    val liftPx: Float
)

internal val SUBTITLE_CONTROLS_LIFT = 130.dp
internal val SUBTITLE_CONTROLS_GAP = 8.dp
internal val SUBTITLE_TITLE_MARGIN = 16.dp
private const val EXO_SUBTITLE_BASE_SP = 24f
private const val EXO_SUBTITLE_INNER_PADDING_RATIO = 0.125f

@Composable
internal fun Modifier.reportRightEdge(key: String, rights: MutableMap<String, Float>): Modifier {
    DisposableEffect(key, rights) {
        onDispose { rights.remove(key) }
    }
    return onGloballyPositioned { rights[key] = it.boundsInWindow().right }
}

internal fun Modifier.reportSubtitleClearance(gapPx: Float, onClearance: (Float) -> Unit): Modifier =
    onGloballyPositioned { coordinates ->
        val rootHeight = coordinates.findRootCoordinates().size.height
        if (rootHeight > 0 && coordinates.size.height > 0) {
            onClearance((rootHeight - coordinates.boundsInRoot().top + gapPx).coerceAtLeast(0f))
        }
    }

private fun PlayerView.isAssOrSsaSubtitleSelected(): Boolean {
    val currentTracks = player?.currentTracks
    if (currentTracks != null) {
        for (group in currentTracks.groups) {
            if (group.type != androidx.media3.common.C.TRACK_TYPE_TEXT) continue
            for (index in 0 until group.length) {
                if (!group.isTrackSelected(index)) continue
                val format = group.getTrackFormat(index)
                if (format.sampleMimeType == androidx.media3.common.MimeTypes.TEXT_SSA) return true
                val hasAssCodec = format.codecs
                    ?.split(',')
                    ?.asSequence()
                    ?.map { it.trim().lowercase(java.util.Locale.US) }
                    ?.any { codec ->
                        codec == androidx.media3.common.MimeTypes.TEXT_SSA ||
                            codec == "s_text/ass" ||
                            codec == "s_text/ssa" ||
                            codec.endsWith("/x-ssa")
                    } == true
                if (hasAssCodec) return true
            }
        }
    }
    val sidecarKey = subtitleView?.getTag(R.id.player_view_sidecar_generation_tag) as? String
    if (sidecarKey != null && (sidecarKey.contains(".ass", ignoreCase = true) || sidecarKey.contains(".ssa", ignoreCase = true))) {
        return true
    }
    return false
}

private fun PlayerView.applySubtitleStyleIfNeeded(
    subtitleStyle: SubtitleStyleSettings,
    assSubtitleStyle: SubtitleStyleSettings,
    liftPx: Float,
    force: Boolean = false
) {
    val isAss = isAssOrSsaSubtitleSelected()
    val config = SubtitleAppliedConfig(subtitleStyle, assSubtitleStyle.size, isAss, liftPx)
    if (!force && getTag(R.id.player_view_subtitle_style_tag) == config) {
        return
    }
    (player as? ExoPlayer)?.getAssHandlerCompat()?.applyAssFontScaleCompat(
        (assSubtitleStyle.size / 100f).coerceIn(0.5f, 3.0f)
    )
    findViewById<android.widget.FrameLayout>(R.id.libass_overlay_container_gl)
        ?.findAssOverlayChild()
        ?.invalidateSubtitles()
    val subView = subtitleView
    if (subView == null) {
        // SubtitleView not yet available (no track selected yet). Don't set the
        // tag so that when subtitles become active the style is re-applied.
        return
    }
    setTag(R.id.player_view_subtitle_style_tag, config)
    subView.apply {
        val baseFontSize = EXO_SUBTITLE_BASE_SP
        val scaledFontSize = baseFontSize * (subtitleStyle.size / 100f)
        setFixedTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, scaledFontSize)
        setApplyEmbeddedFontSizes(false)

        val typeface = if (subtitleStyle.bold) {
            android.graphics.Typeface.DEFAULT_BOLD
        } else {
            android.graphics.Typeface.DEFAULT
        }

        val edgeType = if (subtitleStyle.outlineEnabled) {
            androidx.media3.ui.CaptionStyleCompat.EDGE_TYPE_OUTLINE
        } else {
            androidx.media3.ui.CaptionStyleCompat.EDGE_TYPE_NONE
        }

        setStyle(
            androidx.media3.ui.CaptionStyleCompat(
                subtitleStyle.textColor,
                subtitleStyle.backgroundColor,
                android.graphics.Color.TRANSPARENT,
                edgeType,
                subtitleStyle.outlineColor,
                typeface
            )
        )

        setApplyEmbeddedStyles(!isAss)

        val bottomPaddingFraction =
            (0.06f + (subtitleStyle.verticalOffset / 250f)).coerceIn(0f, 0.4f)
        val applyPosition = {
            val extraPadding = (height * (subtitleStyle.verticalOffset / 400f)).toInt().coerceAtLeast(0)
            setPadding(paddingLeft, paddingTop, paddingRight, extraPadding)
            val availableHeight = height - extraPadding
            setBottomPaddingFraction(
                if (liftPx > 0f && availableHeight > 0) {
                    maxOf(bottomPaddingFraction, (liftPx - extraPadding) / availableHeight).coerceIn(0f, 0.5f)
                } else {
                    bottomPaddingFraction
                }
            )
        }
        if (height > 0) applyPosition() else post { applyPosition() }
    }
    if (subView.width > 0) reportSubtitleTextMetrics() else post { reportSubtitleTextMetrics() }
}

private fun PlayerView.reportSubtitleTextMetrics() {
    @Suppress("UNCHECKED_CAST")
    val callback = getTag(R.id.player_view_subtitle_metrics_callback_tag) as? (SubtitleTextMetrics?) -> Unit ?: return
    callback(exoSubtitleTextMetrics())
}

private fun PlayerView.exoSubtitleTextMetrics(): SubtitleTextMetrics? {
    val applied = getTag(R.id.player_view_subtitle_style_tag) as? SubtitleAppliedConfig ?: return null
    if (applied.isAss) return null
    val subView = subtitleView ?: return null
    if (subView.width <= 0) return null
    val textSizePx = android.util.TypedValue.applyDimension(
        android.util.TypedValue.COMPLEX_UNIT_SP,
        EXO_SUBTITLE_BASE_SP * (applied.style.size / 100f),
        resources.displayMetrics
    )
    val innerPaddingPx = textSizePx * EXO_SUBTITLE_INNER_PADDING_RATIO
    val location = IntArray(2)
    subView.getLocationInWindow(location)
    return SubtitleTextMetrics(
        textSizePx = textSizePx,
        bold = applied.style.bold,
        scaleX = 1f,
        innerPaddingPx = innerPaddingPx,
        wrapWidthPx = (subView.width - subView.paddingLeft - subView.paddingRight - innerPaddingPx * 2f).coerceAtLeast(0f),
        centerXPx = location[0] + subView.width / 2f
    )
}

internal fun measureSubtitleBlockPx(
    paint: android.graphics.Paint,
    text: String,
    metrics: SubtitleTextMetrics
): Float {
    paint.textSize = metrics.textSizePx
    paint.typeface = if (metrics.bold) android.graphics.Typeface.DEFAULT_BOLD else android.graphics.Typeface.DEFAULT
    return subtitleBlockWidthPx(text, metrics) { paint.measureText(it) }
}

private fun PlayerView.syncLibassOverlay(
    player: ExoPlayer,
    enabled: Boolean,
    renderMode: LibassRenderMode = LibassRenderMode.VIDEO_EFFECT
) {
    val containerId = R.id.libass_overlay_container_gl
    val overlayContainer = findViewById<android.widget.FrameLayout>(containerId) ?: return
    // Overlay is needed when libass is enabled AND the user chose OVERLAY mode.
    // OVERLAY mode skips setVideoEffects entirely so HDR passthrough is preserved.
    // VIDEO_EFFECT (default) draws subtitles onto the video frame - no overlay needed.
    val needsOverlay = enabled && renderMode == LibassRenderMode.OVERLAY
    val boundPlayer = getTag(R.id.libass_overlay_bound_player) as? ExoPlayer
    val hasOverlayChild = overlayContainer.hasAssOverlayChild()

    if (!needsOverlay) {
        if (hasOverlayChild) {
            overlayContainer.removeAssOverlayChildren()
        }
        if (boundPlayer != null) {
            boundPlayer.getAssHandlerCompat()?.videoFrameCallback = null
            setTag(R.id.libass_overlay_bound_player, null)
        }
        return
    }

    val assHandler = player.getAssHandlerCompat() ?: return
    if (boundPlayer === player && hasOverlayChild) {
        return
    }

    overlayContainer.removeAssOverlayChildren()
    // SurfaceView with atlas GL pipeline for best performance.
    // AssPositionRenderer provides position updates when VideoFrameMetadataListener
    // is not active (tunneled playback).
    val surfaceView = AssSubtitleSurfaceView(overlayContainer.context, assHandler)
    assHandler.videoFrameCallback = { presentationTimeUs, releaseTimeNs ->
        surfaceView.requestRender(presentationTimeUs, releaseTimeNs)
    }
    overlayContainer.addView(
        surfaceView,
        android.widget.FrameLayout.LayoutParams(
            android.view.ViewGroup.LayoutParams.MATCH_PARENT,
            android.view.ViewGroup.LayoutParams.MATCH_PARENT
        )
    )
    setTag(R.id.libass_overlay_bound_player, player)
    post { syncLibassOverlayGeometry() }
}

private fun android.widget.FrameLayout.hasAssOverlayChild(): Boolean {
    for (index in 0 until childCount) {
        val child = getChildAt(index)
        if (child is AssSubtitleSurfaceView) {
            return true
        }
    }
    return false
}

private fun android.widget.FrameLayout.findAssOverlayChild(): AssSubtitleSurfaceView? {
    for (index in 0 until childCount) {
        val child = getChildAt(index)
        if (child is AssSubtitleSurfaceView) {
            return child
        }
    }
    return null
}

private fun android.widget.FrameLayout.removeAssOverlayChildren() {
    for (index in childCount - 1 downTo 0) {
        val child = getChildAt(index)
        if (child is AssSubtitleSurfaceView) {
            removeViewAt(index)
        }
    }
}

/**
 * Remove ASS overlay views when hiding so the libass render thread stops.
 * [syncLibassOverlay] re-creates them on the next Compose update cycle.
 */
private fun PlayerView.setAssOverlayVisibility(visibility: Int) {
    if (visibility == android.view.View.GONE) {
        for (containerId in intArrayOf(R.id.libass_overlay_container_gl)) {
            val container = findViewById<android.widget.FrameLayout>(containerId) ?: continue
            container.removeAssOverlayChildren()
        }
        setTag(R.id.libass_overlay_bound_player, null)
        val player = player as? ExoPlayer ?: return
        player.getAssHandlerCompat()?.videoFrameCallback = null
    }
}

/**
 * The generated YouTube translated caption is drawn by Compose, and the post-play window covers
 * the player. Hide the normal subtitle view in both cases so two copies cannot be visible.
 */
private fun PlayerView.applySubtitleVisibility(hide: Boolean) {
    subtitleView?.visibility = if (hide) android.view.View.GONE else android.view.View.VISIBLE
    if (hide) setAssOverlayVisibility(android.view.View.GONE)
}
