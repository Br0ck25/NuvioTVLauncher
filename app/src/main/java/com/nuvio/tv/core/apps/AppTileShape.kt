package com.nuvio.tv.core.apps

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Launcher: the shape of the app tiles on the Home Apps row, the Apps page and the gear panel.
 * [BANNER] is the original wide tile; the others are drawn from each app's square icon at the same height,
 * so the Home rows keep their height. Fork file; InstalledAppCard, the Apps page grid, the icon loader and
 * the Appearance setting use it.
 */
enum class AppTileShape(val key: String) {
    BANNER("banner"),
    ROUNDED_SQUARE("rounded_square"),
    CIRCLE("circle"),
    SQUARE("square");

    /** True for the shapes drawn from the app's square icon rather than its TV banner. */
    val usesIcon: Boolean get() = this != BANNER

    companion object {
        fun fromKey(key: String?): AppTileShape = values().firstOrNull { it.key == key } ?: BANNER
    }
}

object AppTileShapeStore {
    private const val PREFS = "launcher_app_tile_shape"
    private const val KEY = "shape"

    private val _shape = MutableStateFlow(AppTileShape.BANNER)
    val shape: StateFlow<AppTileShape> = _shape.asStateFlow()

    @Volatile
    private var loaded = false

    /** Reads the saved shape once. Cheap to call again. */
    fun ensureLoaded(context: Context) {
        if (loaded) return
        synchronized(this) {
            if (loaded) return
            val saved = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
            _shape.value = AppTileShape.fromKey(saved)
            loaded = true
        }
    }

    fun set(context: Context, value: AppTileShape) {
        ensureLoaded(context)
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, value.key).apply()
        _shape.value = value
    }

    /** A tile's width for [shape]: banners keep [bannerWidth]; icon shapes are as tall as the banner would be. */
    fun widthFor(bannerWidth: Dp, shape: AppTileShape): Dp =
        if (shape == AppTileShape.BANNER) bannerWidth else bannerWidth * (9f / 16f)
}

@Composable
fun rememberAppTileShape(): AppTileShape {
    val context = LocalContext.current
    remember(context) { AppTileShapeStore.ensureLoaded(context) }
    val state: State<AppTileShape> = AppTileShapeStore.shape.collectAsState()
    return state.value
}
