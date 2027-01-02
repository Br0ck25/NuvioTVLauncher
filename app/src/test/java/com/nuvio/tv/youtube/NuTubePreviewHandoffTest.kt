package com.nuvio.tv.youtube

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowSystemClock
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class NuTubePreviewHandoffTest {
    private fun open(atMs: Long, lengthMs: Long = 600_000, id: String = "a") {
        val live = NuTubePreviewHandoff.Live("a", { atMs to lengthMs }, { null })
        NuTubePreviewHandoff.showing(live)
        NuTubePreviewHandoff.opened(id)
        NuTubePreviewHandoff.gone(live)
    }

    @Test fun `goes on from the preview unless more was watched already`() {
        open(8_000)
        assertEquals(8_000L to 600_000L, NuTubePreviewHandoff.startFrom("a", null))
        assertEquals(8_000L to 600_000L, NuTubePreviewHandoff.startFrom("a", 2_000L to 600_000L))
        assertEquals(90_000L to 600_000L, NuTubePreviewHandoff.startFrom("a", 90_000L to 600_000L))
        assertNull(NuTubePreviewHandoff.startFrom("b", null))
    }

    @Test fun `a short look, a live video or another card starts as usual`() {
        open(2_000)
        assertNull(NuTubePreviewHandoff.startFrom("a", null))
        open(0, 0)
        assertNull(NuTubePreviewHandoff.startFrom("a", null))
        open(8_000, id = "b")
        assertNull(NuTubePreviewHandoff.startFrom("b", null))
    }

    @Test fun `is used once and not long after`() {
        open(8_000)
        NuTubePreviewHandoff.done("a")
        assertNull(NuTubePreviewHandoff.startFrom("a", null))
        open(8_000)
        ShadowSystemClock.advanceBy(Duration.ofSeconds(31))
        assertNull(NuTubePreviewHandoff.startFrom("a", null))
    }
}
