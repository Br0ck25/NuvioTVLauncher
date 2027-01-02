package com.nuvio.tv.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Test

class TvWindowMetricsTest {
    @Test fun `a switch to 720p and back keeps the same page`() {
        for (width in listOf(1920, 1280, 1920)) {
            val density = tvLayoutDensity(width, width * 9 / 16, 2f)
            assertEquals(960f, width / density, 0.01f)
            assertEquals(540f, width * 9 / 16 / density, 0.01f)
        }
    }

    @Test fun `a TV's usual densities and larger pages stay as they are`() {
        assertEquals(213f / 160, tvLayoutDensity(1280, 720, 213f / 160), 0f)
        assertEquals(2f, tvLayoutDensity(1920, 1080, 2f), 0f)
        assertEquals(4f, tvLayoutDensity(3840, 2160, 4f), 0f)
        assertEquals(1.5f, tvLayoutDensity(1920, 1080, 1.5f), 0f)
    }

    @Test fun `a window not measured yet, or upright, keeps the TV's density`() {
        assertEquals(2f, tvLayoutDensity(0, 0, 2f), 0f)
        assertEquals(2f, tvLayoutDensity(720, 1280, 2f), 0f)
    }
}
