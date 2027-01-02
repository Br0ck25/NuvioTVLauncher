package com.nuvio.tv.core.player

import com.nuvio.tv.domain.model.Stream
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class BusyHostsTest {
    private var time = 1_000_000L
    private val busy = stream("https://Busy.example/a.mkv")
    private val other = stream("https://other.example/b.mkv")

    @Before fun clock() { BusyHosts.clear(); BusyHosts.now = { time } }
    @After fun forget() = BusyHosts.clear()

    private fun stream(url: String) = Stream(
        name = url, title = null, description = null, url = url, ytId = null, infoHash = null, fileIdx = null,
        externalUrl = null, behaviorHints = null, addonName = "Addon", addonLogo = null
    )
    private fun first(streams: List<Stream>) = BusyHosts.freeFirst(streams) { it.firstOrNull() }

    @Test fun `a server that refused is passed over until its time is up`() {
        BusyHosts.onAnswer("busy.example", 429, 120_000L)
        assertFalse("still playing from it", BusyHosts.isBusy(busy))
        BusyHosts.onSourceLeft()
        assertEquals(other, first(listOf(busy, other)))
        time += 119_000L
        assertTrue(BusyHosts.isBusy(busy))
        time += 2_000L
        assertEquals(busy, first(listOf(busy, other)))
    }

    @Test fun `it still plays when nothing else is there`() {
        BusyHosts.onAnswer("busy.example", 429, null)
        BusyHosts.onSourceLeft()
        assertEquals(busy, first(listOf(busy)))
        assertEquals("the others can't be picked", busy, BusyHosts.freeFirst(listOf(busy, other)) { l -> l.firstOrNull { it === busy } })
    }

    @Test fun `a server that answers again, an old refusal and a plain error count for nothing`() {
        BusyHosts.onAnswer("busy.example", 429, null)
        BusyHosts.onAnswer("busy.example", 206, null)
        BusyHosts.onSourceLeft()
        assertFalse(BusyHosts.isBusy(busy))
        BusyHosts.onAnswer("busy.example", 429, null)
        time += BusyHosts.RECENT_MS + 1
        BusyHosts.onSourceLeft()
        assertFalse(BusyHosts.isBusy(busy))
        BusyHosts.onAnswer("busy.example", 503, null)
        BusyHosts.onSourceLeft()
        assertFalse(BusyHosts.isBusy(busy))
    }

    @Test fun `the wait is a minute at least and half an hour at most`() {
        BusyHosts.onAnswer("busy.example", 503, 5L)
        BusyHosts.onSourceLeft()
        time += BusyHosts.MIN_WAIT_MS - 1
        assertTrue(BusyHosts.isBusy(busy))
        BusyHosts.onAnswer("busy.example", 429, 24 * 60 * 60_000L)
        BusyHosts.onSourceLeft()
        time += BusyHosts.MAX_WAIT_MS + 1
        assertFalse(BusyHosts.isBusy(busy))
    }
}
