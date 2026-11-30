package com.nuvio.tv.livetv.record

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A recording has to be named after the show, not after its internal id.
 *
 * Recordings published to the share were named `rec1796062805069`, so nobody could tell what
 * they were from a TV, a phone or a file manager. The same name now drives the share folder,
 * the joined `.ts` and the export.
 */
class RecordingNameTest {

    private fun rec(title: String, startedAtMs: Long = 1_796_062_805_069L) = LiveTvRecording(
        id = "rec1796062805069",
        channelKey = "ch",
        channelName = "Channel",
        channelLogo = null,
        title = title,
        startedAtMs = startedAtMs,
        stopAtMs = startedAtMs + 1,
        dir = "/recordings/rec1796062805069"
    )

    @Test
    fun `the name is the show and when it was recorded, never the id`() {
        val name = RecordingMedia.showName(rec("Death in Paradise"))

        assertTrue(name, name.startsWith("Death in Paradise "))
        assertFalse("the internal id must not appear", name.contains("rec1796062805069"))
    }

    @Test
    fun `the same name is used for the folder and the joined file`() {
        val r = rec("Death in Paradise")

        assertEquals(RecordingMedia.showName(r), RecordingMedia.showName(r.title, r.startedAtMs))
        assertEquals(RecordingMedia.showName(r) + ".ts", RecordingMedia.fileName(r))
    }

    @Test
    fun `characters a share cannot hold are replaced`() {
        val name = RecordingMedia.showName(rec("Law & Order: S.V.U. / UK"))

        // Colon and slash break an SMB path; the rest of the title has to survive.
        assertFalse(name, name.contains(":"))
        assertFalse(name, name.contains("/"))
        assertTrue(name, name.contains("Law & Order"))
    }

    @Test
    fun `an empty title still gives a usable name`() {
        val name = RecordingMedia.showName(rec("   "))

        assertTrue(name, name.startsWith("Recording "))
    }

    @Test
    fun `a long title is cut so the path stays usable`() {
        val name = RecordingMedia.showName(rec("A".repeat(300)))

        assertTrue("kept to 80 characters plus the stamp", name.length <= 80 + 17)
    }
}
