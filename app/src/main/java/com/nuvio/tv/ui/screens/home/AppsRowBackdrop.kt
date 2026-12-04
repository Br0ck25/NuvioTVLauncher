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
import com.nuvio.tv.core.apps.AppBackgroundStore
import com.nuvio.tv.core.apps.AppsRowBackdropStore
import com.nuvio.tv.core.apps.InstalledApp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Launcher: while an app on the Home Apps row has the highlight, its artwork fills the background of Home,
 * softly blurred and dimmed, and fades away again when the highlight leaves the row.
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
    AppBackgroundStore.ensureLoaded(context)
    val ownBackgrounds by AppBackgroundStore.files.collectAsState()
    // Nothing to show (icon background off, no wallpaper, no app with a background of its own): leave Home as it is.
    if (!showIcon && wallpaperName == null && ownBackgrounds.isEmpty()) return false
    val focus by AppsRowFocus.current.collectAsState()
    // Keep showing the last app while the picture fades out.
    var shown by remember { mutableStateOf<AppsRowFocus.Focus?>(null) }
    if (focus != null && focus?.app?.packageName != shown?.app?.packageName) shown = focus
    val alpha by animateFloatAsState(
        targetValue = if (focus != null) 1f else 0f,
        animationSpec = tween(durationMillis = 450),
        label = "appsRowBackdrop"
    )
    val active = focus != null
    val current = shown ?: return active
    if (alpha <= 0.01f) return active
    val bitmap by produceState<Bitmap?>(initialValue = null, current.app.packageName, current.app.iconKey) {
        value = current.loadImage(current.app)
    }
    // A background picked for this app wins, then the Apps row wallpaper; both replace the app's artwork and are not blurred.
    val ownName = ownBackgrounds[current.app.packageName]
    val own by produceState<Bitmap?>(initialValue = null, ownName) {
        value = ownName?.let { AppsRowBackdropStore.loadWallpaper(context, it) }
    }
    val art = own ?: wallpaper ?: (if (wallpaperName == null && showIcon) bitmap else null) ?: return active
    val isWallpaper = own != null || wallpaper != null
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
