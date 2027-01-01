package com.nuvio.tv.youtube

import android.content.Context
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import com.nuvio.tv.launcher.PlayerWindow
import com.nuvio.tv.mobile.MobileMode
import com.nuvio.tv.ui.components.findActivity
import com.nuvio.tv.ui.screens.player.PlayerViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * TV: leaving a nuTube video. Its last picture stays on screen while the player closes and the page is built again,
 * then fades into the finished page. Without it the screen is black for most of a second on a slow box.
 *
 * Everything here runs on the main thread.
 */
object NuTubeLastPicture {
    /** A copy of the video's surface, and where that is in the window. */
    internal class Still(val picture: ImageBitmap, val at: Offset)

    internal var still by mutableStateOf<Still?>(null)
        private set

    /** The player is closing under the video's last picture. */
    val covers: Boolean get() = still != null

    /** Runs [leave], which closes the player: under the video's last picture when there is one to hold, else at once. */
    fun leave(context: Context, player: PlayerViewModel, leave: () -> Unit) {
        val activity = context.findActivity()
        // The same players as can go on in the small window: one with a picture, and not MPV or tunneled, which can't be copied.
        if (activity == null || MobileMode.isPhoneDevice(context) || !player.isYouTubePlayback() || !PlayerWindow.canShrink(player)) { leave(); return }
        player.viewModelScope.launch {
            still = withTimeoutOrNull(COPY_MS) { videoStill(activity) }
            // On screen before the player goes.
            if (still != null) delay(DRAWN_MS)
            leave()
        }
    }

    internal fun done(shown: Still) { if (still === shown) still = null }

    private const val COPY_MS = 200L
    private const val DRAWN_MS = 40L
}

/** The picture [NuTubeLastPicture] holds, over every page. */
@Composable
internal fun BoxScope.NuTubeLastPictureHost(nav: NavController) {
    val still = NuTubeLastPicture.still ?: return
    val alpha = remember(still) { Animatable(1f) }
    LaunchedEffect(still) {
        try {
            withTimeoutOrNull(LEAVE_MS) { nav.currentBackStackEntryFlow.first { it.destination.route?.startsWith("player") != true } }
            // The page is built in the first frame; its pictures come in the next few.
            repeat(PAGE_FRAMES) { withFrameNanos { } }
            delay(PICTURES_MS)
            alpha.animateTo(0f, tween(FADE_MS))
        } finally {
            NuTubeLastPicture.done(still)
        }
    }
    var at by remember { mutableStateOf(Offset.Zero) }
    Canvas(Modifier.matchParentSize().onGloballyPositioned { at = it.positionInWindow() }.graphicsLayer { this.alpha = alpha.value }) {
        drawRect(Color.Black) // theme-check: ok: behind a video
        translate(still.at.x - at.x, still.at.y - at.y) { drawImage(still.picture) }
    }
}

/** The player closes well within this; otherwise it stayed, and its own picture is wanted back. */
private const val LEAVE_MS = 1_500L
private const val PAGE_FRAMES = 3
private const val PICTURES_MS = 100L
private const val FADE_MS = 200
