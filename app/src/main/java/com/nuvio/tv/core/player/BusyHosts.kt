package com.nuvio.tv.core.player

import android.os.SystemClock
import com.nuvio.tv.domain.model.Stream
import java.net.URI
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Servers that answered "too many requests" (429, or 503 with a time to wait) right before playback gave up on a source.
 * The automatic picks take a source from another server while there is one, until the wait is over or the server plays
 * again. One refusal from a server that goes on playing counts for nothing. From NuvioPLaucher 4885455d1 (Nuvio Arc).
 */
internal object BusyHosts {
    const val MIN_WAIT_MS = 60_000L
    const val MAX_WAIT_MS = 30 * 60_000L
    /** A refusal longer ago than this isn't why the source was left. */
    const val RECENT_MS = 30_000L
    private const val MAX_HOSTS = 64

    private class Refusal(val atMs: Long, val waitMs: Long)

    private val refusals = ConcurrentHashMap<String, Refusal>()
    private val busyUntil = ConcurrentHashMap<String, Long>()

    /** For tests. */
    internal var now: () -> Long = { SystemClock.elapsedRealtime() }

    fun onAnswer(host: String, code: Int, retryAfterMs: Long?) {
        val key = host.lowercase(Locale.ROOT)
        if (key.isBlank()) return
        if (code == 429 || (code == 503 && retryAfterMs != null)) {
            if (refusals.size >= MAX_HOSTS) refusals.clear()
            refusals[key] = Refusal(now(), (retryAfterMs ?: 0L).coerceIn(MIN_WAIT_MS, MAX_WAIT_MS))
        } else if (code in 200..399) {
            refusals.remove(key)
            busyUntil.remove(key)
        }
    }

    /** Playback gave up on its source. */
    fun onSourceLeft() {
        val time = now()
        refusals.forEach { (key, refusal) ->
            if (time - refusal.atMs <= RECENT_MS) busyUntil[key] = refusal.atMs + refusal.waitMs
            refusals.remove(key, refusal)
        }
    }

    fun isBusy(stream: Stream): Boolean {
        if (busyUntil.isEmpty() || stream.serverTarget != null) return false
        val host = stream.getStreamUrl()?.let(::hostOf) ?: return false
        return (busyUntil[host] ?: return false) > now()
    }

    /** What [pick] takes from [streams] without the busy servers' ones, or from all of them when it finds nothing there. */
    fun freeFirst(streams: List<Stream>, pick: (List<Stream>) -> Stream?): Stream? {
        if (busyUntil.isEmpty()) return pick(streams)
        val free = streams.filterNot(::isBusy)
        return (if (free.size == streams.size) null else pick(free)) ?: pick(streams)
    }

    private fun hostOf(url: String): String? = runCatching { URI(url.trim()).host?.lowercase(Locale.ROOT) }.getOrNull()

    internal fun clear() {
        refusals.clear()
        busyUntil.clear()
    }
}
