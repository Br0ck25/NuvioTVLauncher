package com.nuvio.tv.mobile

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import com.nuvio.tv.ui.navigation.Screen
import com.nuvio.tv.youtube.NuTubeUpright

/**
 * The bar at the bottom while an upright nuTube video plays, as on nuTube's own pages. Its buttons first send the video
 * to the small window (or close it, with that switched off), then open their page.
 */
internal object MobileVideoBar {
    /** The page under the video is on screen, and no sheet (comments, the chat) over it. */
    val shown get() = page && sheets == 0
    internal var page by mutableStateOf(false)
    internal var sheets by mutableIntStateOf(0)
    private var then: (() -> Unit)? = null

    /** Leaves the video, by [close] when it can't go on in the small window, then does [then]. */
    fun leave(close: () -> Unit, then: () -> Unit) {
        this.then = then
        if (!NuTubeUpright.back(asked = true)) close()
    }

    /** Another page than the video's is open. */
    fun arrived() { then.also { then = null }?.invoke() }
}

/** The page under an upright video, clear of the bar or running on under it as the other pages do. */
@Composable
internal fun OverMobileVideoBar(content: @Composable () -> Unit) {
    val room = LocalMobileBarRoom.current
    // An open panel (comments, playlists) takes all of its room; the bar goes then.
    var tall by remember { mutableStateOf(false) }
    if (tall && room != null) DisposableEffect(Unit) {
        MobileVideoBar.page = true
        onDispose { MobileVideoBar.page = false }
    }
    val under = room?.floating
    Box(
        Modifier.onSizeChanged { tall = it.height > 0 }.then(
            when {
                room == null -> Modifier
                under != null -> Modifier.liftsOverBar(under, with(LocalDensity.current) { room.height.toPx() })
                else -> Modifier.padding(bottom = room.height)
            }
        ).then(if (room != null) Modifier.consumeWindowInsets(PaddingValues(bottom = room.height)) else Modifier)
    ) { content() }
}

/** In a sheet over the video's page: the bar goes while it is open. */
@Composable
internal fun NoMobileVideoBar() = DisposableEffect(Unit) { MobileVideoBar.sheets++; onDispose { MobileVideoBar.sheets-- } }

/** For the scaffold: does what a button of the video's bar asked for once the video's page is gone. */
@Composable
internal fun MobileVideoBarArrives(route: String?) {
    val away = route != null && baseOf(route) != baseOf(Screen.Player.route)
    LaunchedEffect(route) { if (away) MobileVideoBar.arrived() }
}
