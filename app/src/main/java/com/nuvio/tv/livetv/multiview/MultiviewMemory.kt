package com.nuvio.tv.livetv.multiview

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

/** What this box remembers of Multiview between visits. */
private fun multiviewMemory(context: android.content.Context) =
    context.getSharedPreferences("multiview", android.content.Context.MODE_PRIVATE) // sync-check: ok: this box's own layout and picture trial, never synced

/** Remembers the layout last used, so Multiview opens the way you left it (a plain preference, not synced). */
internal object MultiviewLayoutMemory {
    private const val KEY = "layout"

    fun load(context: android.content.Context): MultiviewLayout? {
        val name = multiviewMemory(context).getString(KEY, null) ?: return null
        return MultiviewLayout.entries.firstOrNull { it.name == name }
    }

    fun save(context: android.content.Context, layout: MultiviewLayout) {
        multiviewMemory(context).edit().putString(KEY, layout.name).apply()
    }
}

/**
 * How this box did when an HDR pane tried one of the TV's video windows in the grid: "passed"
 * (smooth, picture shown), "failed" (black or choppy — never tried again), or nothing yet.
 * Remembered per box (a plain preference, not synced), so a failed box is not retried every visit.
 */
internal object MultiviewHdrWindowMemory {
    private const val KEY = "hdr_grid_window"

    /** True when the trial passed, false when it failed, null when this box has not been tried. */
    fun verdict(context: android.content.Context): Boolean? =
        when (multiviewMemory(context).getString(KEY, null)) {
            "passed" -> true
            "failed" -> false
            else -> null
        }

    fun rememberPassed(context: android.content.Context) {
        multiviewMemory(context).edit().putString(KEY, "passed").apply()
    }

    fun rememberFailed(context: android.content.Context) {
        multiviewMemory(context).edit().putString(KEY, "failed").apply()
    }
}

/** Playlists folded away in the channel list, remembered between visits (a plain preference, not synced). */
internal object MultiviewCollapseMemory {
    private const val KEY = "collapsed_playlists"

    fun load(context: android.content.Context): Set<String> =
        multiviewMemory(context).getStringSet(KEY, emptySet())?.toSet() ?: emptySet()

    fun save(context: android.content.Context, collapsed: Set<String>) {
        multiviewMemory(context).edit().putStringSet(KEY, collapsed).apply()
    }
}
