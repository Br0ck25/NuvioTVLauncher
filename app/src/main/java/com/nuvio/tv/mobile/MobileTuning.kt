package com.nuvio.tv.mobile

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Home on a phone: the side margin (the TV's is wide for the overscan and the side menu). */
@Composable
fun mobileHomeRowPadding(tv: Dp): Dp = if (rememberIsMobileView()) 16.dp else tv

/** Home on a phone: the share of the screen height the rows get (the hero above shrinks to match). */
@Composable
fun mobileHomeRowsFraction(tv: Float): Float = if (rememberIsMobileView()) 0.7f else tv

/**
 * A finger tap on a TV card. The TV cards act on D-pad select and accessibility clicks only, so on a phone a tap did
 * nothing; this adds the tap. On a TV it adds nothing.
 */
@Composable
fun Modifier.mobileTap(onClick: () -> Unit, onLongPress: (() -> Unit)? = null): Modifier {
    if (!rememberIsMobileView()) return this
    val latest = androidx.compose.runtime.rememberUpdatedState(onClick)
    val latestLong = androidx.compose.runtime.rememberUpdatedState(onLongPress)
    return pointerInput(Unit) {
        detectTapGestures(onTap = { latest.value() }, onLongPress = { latestLong.value?.invoke() })
    }
}

/** A row that does not fit the narrow screen scrolls sideways (the TV row just runs off the edge). */
@Composable
fun Modifier.mobileScrollX(): Modifier =
    if (rememberIsMobileView()) horizontalScroll(rememberScrollState()) else this

/** In the mobile view, a tap opens [url] in the browser (the phone cannot scan its own QR code). No-op elsewhere. */
@androidx.compose.runtime.Composable
fun Modifier.mobileOpenLink(url: String): Modifier {
    if (!rememberIsMobileView()) return this
    val context = androidx.compose.ui.platform.LocalContext.current
    return this.clickable {
        val target = if (url.startsWith("http")) url else "https://$url"
        runCatching { context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(target))) }
    }
}
