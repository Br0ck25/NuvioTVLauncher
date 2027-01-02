package com.nuvio.tv.livetv.multiview

import com.nuvio.tv.core.util.withAppLocale
import com.nuvio.tv.R
import android.content.Context
import com.nuvio.tv.livetv.model.ChannelPlacement
import com.nuvio.tv.livetv.record.LiveTvNotice
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Channels and videos set aside with "Add to Multiview" (guide menu, full-screen menu, a title's hold-OK menu). Multiview takes
 * them when it opens and starts with them in its panes. Held in memory only, as channel keys:
 * no stream links, and each one is re-checked against what the active profile may watch.
 */
object MultiviewQueue {
    const val MAX = 4
    private val keys = ArrayList<String>()
    private val _count = MutableStateFlow(0)

    /** How many wait to be shown, for the menus that open Multiview. */
    internal val count: StateFlow<Int> = _count.asStateFlow()

    private val _openRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    internal val openRequests: SharedFlow<Unit> = _openRequests.asSharedFlow()

    /** Opens Multiview from a menu anywhere in the app (LauncherNavEffects). */
    internal fun requestOpen() { _openRequests.tryEmit(Unit) }

    private var primary: Pair<Int, String>? = null

    /** Snapshot the playing channel before navigation can release the single player. */
    @Synchronized
    internal fun preparePrimary(profileId: Int, channelKey: String?) {
        primary = channelKey?.let { profileId to it }
    }

    @Synchronized
    internal fun takePrimary(profileId: Int): String? =
        primary.also { primary = null }?.takeIf { it.first == profileId }?.second

    /** Returns how many are set aside now, or -1 when Multiview is already full. */
    @Synchronized
    fun add(key: String): Int {
        val original = ChannelPlacement.baseKeyOf(key)
        if (original in keys) return keys.size
        if (keys.size >= MAX) return -1
        keys.add(original)
        _count.value = keys.size
        return keys.size
    }

    /** Hands over the set-aside channels and empties the list. */
    @Synchronized
    fun take(): List<String> = keys.toList().also { keys.clear(); _count.value = 0 }

    fun addAndAnnounce(context: Context, key: String) {
        val c = context.withAppLocale()
        val original = ChannelPlacement.baseKeyOf(key)
        val (before, count) = synchronized(this) { (original in keys) to add(original) }
        LiveTvNotice.show(when {
            count < 0 -> c.getString(R.string.multiview_queue_full)
            before -> c.getString(R.string.iptv_multiview_queue_already, count, MAX)
            PaneVideo.isKey(original) -> c.getString(R.string.multiview_video_added, count, MAX)
            else -> c.getString(R.string.iptv_multiview_queue_added, count, MAX)
        })
    }
}
