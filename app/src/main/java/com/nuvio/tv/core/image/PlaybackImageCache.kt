package com.nuvio.tv.core.image

import coil3.memory.MemoryCache

/** Leaves room for the native player while keeping recent artwork available for its controls. */
object PlaybackImageCache {
    private val budget = PlaybackImageCacheBudget()

    /** Only native on-demand playback owns this temporary limit; browsing keeps its normal cache. */
    fun setOnDemandPlaying(playing: Boolean) = budget.setOnDemandPlaying(playing)

    /** The next player keeps the pictures of the page it opens over, so that page comes back with them (nuTube on a TV). */
    fun keepPagePictures() = budget.keepPagePictures()

    /** Memory runs low: what was kept for the page under the player goes. */
    fun letGoOfPage() = budget.letGoOfPage()

    internal fun trimForPlayback() = budget.trimForPlayback()

    // Attaching lazily avoids creating an ImageLoader merely to reduce its cache.
    internal fun attach(cache: MemoryCache) = budget.attach(cache)
}

internal class PlaybackImageCacheBudget(
    private val playbackMaxBytes: Long = 16L * 1024 * 1024
) {
    private var cache: MemoryCache? = null
    private var playing = false
    private var compact = false
    private var previousMaxBytes: Long? = null
    private var appliedMaxBytes: Long? = null
    private var keepPage = false
    private var page: List<Pair<MemoryCache.Key, MemoryCache.Value>> = emptyList()

    init { require(playbackMaxBytes >= 0) }

    @Synchronized
    fun attach(cache: MemoryCache) {
        if (this.cache === cache) return
        restore()
        this.cache = cache
        if (playing) reduce()
    }

    @Synchronized
    fun setOnDemandPlaying(playing: Boolean) {
        if (this.playing == playing) return
        this.playing = playing
        compact = false
        if (playing) {
            reduce()
            if (keepPage) page = newest()
        } else {
            restore()
            // Back among the others: the page under the player is being drawn.
            cache?.let { cache -> page.forEach { (key, picture) -> if (cache[key] == null) cache[key] = picture } }
            page = emptyList()
        }
        keepPage = false
    }

    /** The pictures used last, up to [PAGE_BYTES]. The cache names its own first, oldest first, then ones it only still knows of. */
    private fun newest(): List<Pair<MemoryCache.Key, MemoryCache.Value>> {
        val cache = cache ?: return emptyList()
        val size = cache.size
        var seen = 0L
        val own = cache.keys.asSequence().takeWhile { seen < size }.mapNotNull { key -> cache[key]?.let { seen += it.image.size; key to it } }.toList()
        var left = PAGE_BYTES
        return own.takeLastWhile { (_, picture) -> left -= picture.image.size; left >= 0 }
    }

    @Synchronized
    fun keepPagePictures() { keepPage = true }

    @Synchronized
    fun letGoOfPage() { page = emptyList() }

    @Synchronized
    fun trimForPlayback() {
        if (!playing || compact) return
        compact = true
        val cache = cache ?: return
        if (cache.maxSize != appliedMaxBytes) return
        val limit = minOf(cache.maxSize, COMPACT_BYTES)
        appliedMaxBytes = limit
        cache.maxSize = limit
    }

    private companion object {
        const val COMPACT_BYTES = 8L * 1024 * 1024
        /** About two screens of nuTube's cards. */
        const val PAGE_BYTES = 12L * 1024 * 1024
    }

    private fun reduce() {
        val cache = cache ?: return
        val previous = cache.maxSize
        val limited = minOf(previous, playbackMaxBytes, if (compact) COMPACT_BYTES else Long.MAX_VALUE)
        previousMaxBytes = previous
        appliedMaxBytes = limited
        // Coil evicts its oldest strong references when the maximum is reduced. Images still
        // displayed by the player remain owned by that UI; disk artwork and metadata stay intact.
        cache.maxSize = limited
    }

    private fun restore() {
        val previous = previousMaxBytes
        val applied = appliedMaxBytes
        val cache = cache
        // A separate memory-pressure policy may have changed the limit meanwhile. Preserve it.
        if (previous != null && applied != null && cache?.maxSize == applied) {
            cache.maxSize = previous
        }
        previousMaxBytes = null
        appliedMaxBytes = null
    }
}
