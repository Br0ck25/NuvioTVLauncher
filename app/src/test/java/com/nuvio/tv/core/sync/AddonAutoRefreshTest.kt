package com.nuvio.tv.core.sync

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AddonAutoRefreshTest {
    private val hour = 60 * 60 * 1000L

    @Test
    fun offNeverRefreshesAndAChosenTimeDoesOncePerPeriod() = runTest {
        val hours = MutableStateFlow(0)
        var refreshes = 0
        val job = launch {
            autoRefreshAddons(hours, now = { currentTime }, awaitInFront = {}) { refreshes++ }
        }

        advanceTimeBy(2 * hour)
        assertEquals(0, refreshes)

        hours.value = 3
        advanceTimeBy(hour + 60_000L)
        runCurrent()
        assertEquals(1, refreshes)

        advanceTimeBy(3 * hour)
        runCurrent()
        assertEquals(2, refreshes)
        job.cancel()
    }
}
