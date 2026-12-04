package com.nuvio.tv.ui.screens.home

import android.graphics.Bitmap
import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.nuvio.tv.core.apps.AppsRowBackdropStore
import com.nuvio.tv.core.apps.InstalledApp
import com.nuvio.tv.livetv.ui.guideBackdrop
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Launcher: while an app on the Home Apps row has the highlight, Home's background changes: a soft glow in the theme's
 * colours (the default), the app's own artwork blurred and dimmed, or the user's wallpaper. It fades away again
 * when the highlight leaves the row.
 * Fork file. The two Apps-row tiles call [reportAppsRowFocus]; HomeScreen makes one call to [AppsRowBackdrop],
 * placed behind the rows.
 */
object AppsRowFocus {
    data class Focus(val app: InstalledApp, val loadImage: suspend (InstalledApp) -> Bitmap?)

    private val _current = MutableStateFlow<Focus?>(null)
    val current: StateFlow<Focus?> = _current.asStateFlow()

    fun set(focus: Focus) {
        _current.value = focus
    }

    /** Clears the focus, but only if it is still [packageName]'s (the next tile may already have taken it). */
    fun clearIf(packageName: String) {
        if (_current.value?.app?.packageName == packageName) _current.value = null
    }
}

/** Put on an Apps-row tile's modifier: tells [AppsRowBackdrop] which app has the highlight. */
@Composable
fun Modifier.reportAppsRowFocus(app: InstalledApp, loadImage: suspend (InstalledApp) -> Bitmap?): Modifier {
    DisposableEffect(app.packageName) {
        onDispose { AppsRowFocus.clearIf(app.packageName) }
    }
    return this.onFocusChanged { state ->
        if (state.hasFocus) AppsRowFocus.set(AppsRowFocus.Focus(app, loadImage)) else AppsRowFocus.clearIf(app.packageName)
    }
}

@Composable
/** [coverHero]: also paints an opaque black base (Modern Home, where a hero picture sits behind). Returns whether an app is highlighted. */
fun AppsRowBackdrop(coverHero: Boolean = false): Boolean {
    val context = androidx.compose.ui.platform.LocalContext.current
    AppsRowBackdropStore.ensureLoaded(context)
    val showIcon by AppsRowBackdropStore.showIcon.collectAsState()
    val wallpaperName by AppsRowBackdropStore.wallpaper.collectAsState()
    val wallpaper by produceState<Bitmap?>(initialValue = null, wallpaperName) {
        value = wallpaperName?.let { AppsRowBackdropStore.loadWallpaper(context, it) }
    }
    val focus by AppsRowFocus.current.collectAsState()
    // Keep showing the last app while the picture fades out. Switch to another app's artwork only once the highlight
    // has rested on it: scrolling along the row used to load and fade in a picture for every app passed on the way.
    var shown by remember { mutableStateOf<AppsRowFocus.Focus?>(null) }
    LaunchedEffect(focus?.app?.packageName) {
        val next = focus ?: return@LaunchedEffect
        if (shown != null) kotlinx.coroutines.delay(250)
        shown = next
    }
    val alpha by animateFloatAsState(
        targetValue = if (focus != null) 1f else 0f,
        animationSpec = tween(durationMillis = 450),
        label = "appsRowBackdrop"
    )
    val active = focus != null
    if (!showIcon && wallpaperName == null) {
        // Neither the app's artwork nor a wallpaper: the Live TV guide's soft glow in the theme's colours, instead of
        // leaving the last show's picture behind the apps. Drawn once at half size and copied, so it costs nothing to fade.
        if (alpha > 0.01f) Box(Modifier.fillMaxSize().alpha(alpha).guideBackdrop("auto"))
        return active
    }
    val current = shown ?: return active
    if (alpha <= 0.01f) return active
    val bitmap by produceState<Bitmap?>(initialValue = null, current.app.packageName, current.app.iconKey) {
        value = current.loadImage(current.app)
    }
    // A wallpaper of the user's own replaces the app's artwork; it is not blurred.
    val art = wallpaper ?: (if (wallpaperName == null && showIcon) bitmap else null) ?: return active
    val isWallpaper = wallpaper != null
    Box(Modifier.fillMaxSize().alpha(alpha).then(if (coverHero) Modifier.background(Color.Black) else Modifier)) {
        Image(
            bitmap = art.asImageBitmap(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            // Blur works on Android 12 and up; older versions just show the enlarged, soft picture.
            modifier = Modifier
                .fillMaxSize()
                .then(if (!isWallpaper && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Modifier.blur(5.dp) else Modifier)
                .alpha(0.85f)
        )
        // Darker toward the bottom, where the rows and their names are.
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.15f), Color.Black.copy(alpha = 0.6f))
                    )
                )
        )
    }
    return active
}
