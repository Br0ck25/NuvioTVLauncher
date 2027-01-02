package com.nuvio.tv.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The start-up animations' time: a stall doesn't make them skip, and they are on time again soon after. */
class SmoothClockTest {
    /** The animation's time at each frame, given how long each frame took. */
    private fun play(frames: List<Float>): List<Float> {
        val clock = SmoothClock()
        var now = 5_000_000_000L
        return listOf(clock.at(now)) + frames.map { now += (it * 1_000_000).toLong(); clock.at(now) }
    }

    @Test fun `on time it follows the clock at any frame rate`() {
        for (frame in listOf(8.3f, 16.7f, 33.3f, 41.7f)) assertEquals(frame * 50, play(List(50) { frame }).last(), 0.1f)
    }

    @Test fun `a stall is not skipped and is made up for`() {
        val times = play(List(10) { 16.7f } + 300f + List(60) { 16.7f })
        assertTrue("$times", times.zipWithNext { a, b -> b - a }.all { it in 0f..50.1f })
        assertEquals(16.7f * 70 + 300f, times.last(), 0.1f)
    }

    @Test fun `it never falls far behind`() {
        val times = play(listOf(16.7f, 3_000f))
        assertEquals(3_016.7f - SmoothClock.MOST_BEHIND_MS, times.last(), 0.1f)
    }
}
