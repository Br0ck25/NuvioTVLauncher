package com.nuvio.tv.mobile

import org.junit.Assert.assertEquals
import org.junit.Test

class MobileTabSwipeTest {
    @Test fun `far enough or fast enough goes to the tab beside it`() {
        assertEquals(1, tabStep(-0.3f, 0f, 0, 3))
        assertEquals(-1, tabStep(0.3f, 0f, 1, 3))
        assertEquals(1, tabStep(-0.05f, -2_000f, 0, 3))
        assertEquals(0, tabStep(-0.1f, -100f, 0, 3))
    }

    @Test fun `a flick back the other way stays`() = assertEquals(0, tabStep(-0.1f, 2_000f, 1, 3))

    @Test fun `nothing before the first or after the last`() {
        assertEquals(0, tabStep(0.6f, 0f, 0, 3))
        assertEquals(0, tabStep(-0.6f, 0f, 2, 3))
    }
}
