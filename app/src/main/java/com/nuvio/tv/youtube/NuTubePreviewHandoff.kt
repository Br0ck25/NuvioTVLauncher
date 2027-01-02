package com.nuvio.tv.youtube

import android.os.SystemClock
import android.view.TextureView
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage

/**
 * Carries a card's preview over to the player: a video opened while its preview plays goes on from there, with the
 * preview's last picture up until the player has its own. (From Nuvio One 1.2.0-beta.9.3, OneTubePreviewHandoff.)
 */
internal object NuTubePreviewHandoff {
    /** Less than this and the video simply starts at its beginning. */
    private const val WORTH_KEEPING_MS = 3_000L

    /** A handover the player never picked up must not move a later start of the same video. */
    private const val VALID_MS = 30_000L
    private const val FRAME_WIDTH = 960

    /** What the preview on screen can tell: where it is, how long the video is, and its picture. */
    class Live(val videoId: String, val spot: () -> Pair<Long, Long>, val texture: () -> TextureView?)

    private class Spot(val videoId: String, val positionMs: Long, val durationMs: Long, val atMs: Long, val frame: ImageBitmap?)

    private var live: Live? = null
    @Volatile private var spot: Spot? = null

    fun showing(preview: Live) { live = preview }

    fun gone(preview: Live) { if (live === preview) live = null }

    /** The video was opened. Main thread, while its preview is still on screen. */
    fun opened(videoId: String) {
        spot = null
        val preview = live?.takeIf { it.videoId == videoId } ?: return
        val (positionMs, durationMs) = preview.spot()
        if (positionMs < WORTH_KEEPING_MS || durationMs <= 0L) return
        spot = Spot(videoId, positionMs, durationMs, SystemClock.elapsedRealtime(), runCatching { copyOf(preview.texture()) }.getOrNull())
    }

    /** The preview's last picture, while [videoId] starts from it. */
    fun frame(videoId: String): ImageBitmap? = current(videoId)?.frame

    /** Where to start [videoId] and its length: the preview's spot, unless [saved] is further on. */
    fun startFrom(videoId: String?, saved: Pair<Long, Long>?): Pair<Long, Long>? {
        val preview = current(videoId) ?: return saved
        return if (saved != null && saved.first >= preview.positionMs) saved else preview.positionMs to preview.durationMs
    }

    /** The player has its own picture now. */
    fun done(videoId: String) { if (spot?.videoId == videoId) spot = null }

    private fun current(videoId: String?): Spot? =
        spot?.takeIf { it.videoId == videoId && SystemClock.elapsedRealtime() - it.atMs < VALID_MS }

    private fun copyOf(view: TextureView?): ImageBitmap? {
        if (view == null || !view.isAvailable || view.width < 2 || view.height < 2) return null
        val width = minOf(view.width, FRAME_WIDTH)
        return view.getBitmap(width, (width.toLong() * view.height / view.width).toInt().coerceAtLeast(1))?.asImageBitmap()
    }
}

/** What a nuTube video shows while it loads: its card's last preview picture, or its thumbnail, where the video will be. */
@Composable
internal fun NuTubeLoadingStill(videoId: String, thumbnail: String?) {
    val frame = remember(videoId) { NuTubePreviewHandoff.frame(videoId) }
    DisposableEffect(videoId) { onDispose { NuTubePreviewHandoff.done(videoId) } }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val picture = Modifier.aspectRatio(16f / 9f)
        // YouTube's 4:3 thumbnails have black bars above and below, which the crop leaves out
        if (frame != null) Image(frame, contentDescription = null, modifier = picture, contentScale = ContentScale.Crop)
        else AsyncImage(thumbnail, contentDescription = null, modifier = picture, contentScale = ContentScale.Crop)
    }
}
