package com.nuvio.tv.music

import com.music.bitchord.data.model.Song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MusicQuickDealTest {
    private fun songs(name: String, count: Int) = (1..count).map { Song("$name$it", "$name $it", "Artist $it", null) }
    private val curation = MusicCuration(quickPicks = songs("day", 15), quickFresh = songs("new", 40), quickFamiliar = songs("own", 20))

    @Test fun `each time Home opens it is another set, and it stays while Home is open`() {
        val deal = MusicQuickDeal()
        val first = deal.deal(curation).quickPicks
        assertEquals(15, first.distinctBy { it.videoId }.size)
        assertEquals(9, first.count { it.videoId.startsWith("new") })
        assertEquals("Newer picks don't change what is on the screen", first, deal.deal(curation.copy(quickFresh = songs("later", 40))).quickPicks)
        deal.next()
        assertTrue("None of them again", deal.deal(curation).quickPicks.none { it in first })
    }

    @Test fun `it starts over once every song was dealt`() {
        val deal = MusicQuickDeal()
        repeat(20) {
            deal.next()
            assertEquals(15, deal.deal(curation).quickPicks.distinctBy { song -> song.videoId }.size)
        }
    }

    @Test fun `picks saved without more to deal from come in another order`() {
        val old = MusicCuration(quickPicks = songs("day", 15))
        val dealt = MusicQuickDeal(kotlin.random.Random(1)).deal(old).quickPicks
        assertNotEquals(old.quickPicks, dealt)
        assertEquals(old.quickPicks.toSet(), dealt.toSet())
    }
}
