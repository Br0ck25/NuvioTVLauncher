package com.nuvio.tv.core.apps

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Launcher: settings for what fills the background of Home while an app on the Apps row has the highlight.
 *  - "Show icon background": the app's own artwork, blurred (on by default). Low-resolution icons can look poor this way.
 *  - A wallpaper of the user's own, picked from a file manager, shown instead of the artwork for every app.
 * Fork file; AppsRowBackdrop reads it and the tile shape dialog edits it.
 */
object AppsRowBackdropStore {
    private const val PREFS = "launcher_apps_row_backdrop"
    private const val KEY_SHOW_ICON = "show_icon_background"
    private const val KEY_WALLPAPER = "wallpaper_file"
    private const val WALLPAPER_MAX_PX = 1920

    private val _showIcon = MutableStateFlow(true)
    val showIcon: StateFlow<Boolean> = _showIcon.asStateFlow()

    /** Name of the wallpaper file in the app's files dir, or null for none. */
    private val _wallpaper = MutableStateFlow<String?>(null)
    val wallpaper: StateFlow<String?> = _wallpaper.asStateFlow()

    @Volatile
    private var loaded = false

    fun ensureLoaded(context: Context) {
        if (loaded) return
        synchronized(this) {
            if (loaded) return
            val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            _showIcon.value = prefs.getBoolean(KEY_SHOW_ICON, true)
            _wallpaper.value = prefs.getString(KEY_WALLPAPER, null)?.takeIf { File(context.applicationContext.filesDir, it).exists() }
            loaded = true
        }
    }

    fun setShowIcon(context: Context, show: Boolean) {
        ensureLoaded(context)
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_SHOW_ICON, show).apply()
        _showIcon.value = show
    }

    /** Copies the picked image (scaled down to at most 1920 px) in as the wallpaper. False if it could not be read. */
    suspend fun setWallpaper(context: Context, uri: Uri): Boolean {
        val app = context.applicationContext
        val name = "apps_row_wallpaper_${System.currentTimeMillis()}.jpg"
        if (!importPicture(app, uri, name)) return false
        clearWallpaperFile(app)
        app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_WALLPAPER, name).apply()
        _wallpaper.value = name
        return true
    }

    /** Reads the picture at [uri], scales it to at most 1920 px and saves it as [fileName] in the app's files dir. */
    internal suspend fun importPicture(app: Context, uri: Uri, fileName: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = app.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching false
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= WALLPAPER_MAX_PX) sample *= 2
            val decoded = resolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
            } ?: return@runCatching false
            val longest = maxOf(decoded.width, decoded.height)
            val bitmap = if (longest > WALLPAPER_MAX_PX) {
                val scale = WALLPAPER_MAX_PX.toFloat() / longest
                Bitmap.createScaledBitmap(decoded, (decoded.width * scale).toInt().coerceAtLeast(1), (decoded.height * scale).toInt().coerceAtLeast(1), true)
            } else decoded
            File(app.filesDir, fileName).outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }
            true
        }.getOrDefault(false)
    }

    fun clearWallpaper(context: Context) {
        val app = context.applicationContext
        clearWallpaperFile(app)
        app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY_WALLPAPER).apply()
        _wallpaper.value = null
    }

    private fun clearWallpaperFile(app: Context) {
        _wallpaper.value?.let { runCatching { File(app.filesDir, it).delete() } }
    }

    suspend fun loadWallpaper(context: Context, name: String): Bitmap? = withContext(Dispatchers.IO) {
        runCatching { BitmapFactory.decodeFile(File(context.applicationContext.filesDir, name).path) }.getOrNull()
    }
}
