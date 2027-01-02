package com.nuvio.tv.livetv.lists

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.nuvio.tv.domain.model.DiscoverMix
import com.nuvio.tv.domain.model.DiscoverMixShow
import com.nuvio.tv.domain.model.Video
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class ListChannelMixesTest {
    private fun episode(at: Int) = Video("tt1:1:$at", "Episode $at", null, null, season = 1, episode = at, overview = null)
    private val episodes = (1..20).map(::episode)
    private val friends = DiscoverMixShow("tt1", "Friends")
    private val mix = DiscoverMix("abc", "Friends Channel", listOf(friends), liveTv = true)

    @Test
    fun `every episode is on once, in a random order, before any comes back`() {
        var played = emptySet<String>()
        val order = (0 until 20).map { at ->
            val next = ListChannelMixes.pick(episodes, played, emptySet(), unwatchedOnly = false, random = Random(at))!!
            played = played - next.id + next.id
            next.episode
        }
        assertEquals((1..20).toList(), order.sortedBy { it })
        assertNotEquals((1..20).toList(), order)
        repeat(50) { at ->
            val lately = played.toList().takeLast(10)
            val next = ListChannelMixes.pick(episodes, played, emptySet(), unwatchedOnly = false, random = Random(at))!!
            assertTrue("${next.id} was on lately", next.id !in lately)
            played = played - next.id + next.id
        }
    }

    @Test
    fun `seen episodes wait until the unseen ones have been on`() {
        val watched = (1..18).map { 1 to it }.toSet()
        val first = ListChannelMixes.pick(episodes, emptySet(), watched, unwatchedOnly = true, random = Random(1))!!
        assertTrue(first.episode!! > 18)
        val after = ListChannelMixes.pick(episodes, setOf("tt1:1:19", "tt1:1:20"), watched, unwatchedOnly = true, random = Random(1))!!
        assertTrue(after.episode!! <= 18)
        assertEquals("tt1:1:1", ListChannelMixes.pick(episodes.take(1), setOf("tt1:1:1"), watched, true, Random(1))?.id)
        assertNull(ListChannelMixes.pick(emptyList(), emptySet(), emptySet(), true, Random(1)))
    }

    @Test
    fun `a channel is the same on every device, and other shows are another schedule`() {
        val channel = ListChannelMixes.channelOf(mix)
        assertEquals(channel, ListChannelMixes.channelOf(mix.copy()))
        val source = ListChannelSharing.sourceOf(channel)
        assertEquals(source, ListChannelSharing.sourceOf(ListChannelMixes.channelOf(mix.copy(name = "Renamed", keepPlaying = false, shows = listOf(friends.copy(logo = "l"))))))
        assertNotEquals(source, ListChannelSharing.sourceOf(ListChannelMixes.channelOf(mix.adding(DiscoverMixShow("tt2", "The Office")))))
        assertNotEquals(source, ListChannelSharing.sourceOf(ListChannelMixes.channelOf(mix.copy(unwatchedOnly = false))))
    }

    @Test
    fun `a channel of chosen episodes keeps to them`() {
        assertEquals(RandomEpisodes(true, null), ListChannelMixes.itemsOf(mix).single().random)
        assertEquals(RandomEpisodes(true, setOf(2 to 3)), ListChannelMixes.itemsOf(mix.copy(only = mapOf("tt1" to setOf(2 to 3)))).single().random)
    }

    @Test
    fun `channels are kept with their switch, and older ones are in Live TV`() {
        val store = ListChannelStore(ApplicationProvider.getApplicationContext<Context>(), 7)
        val made = ListChannel("1", "Mine", listOf(ListRef.Library("watchlist", "Watchlist")), 5L, shown = false)
        store.saveChannels(listOf(made))
        store.saveMixChannels(listOf(ListChannelMixes.channelOf(mix)))
        assertEquals(listOf(made), store.channels())
        assertEquals(listOf(ListChannelMixes.channelOf(mix)), store.mixChannels())
        assertEquals(true, store.parseDefinitions("""[{"id":"1","name":"Old","seed":3,"refs":[]}]""")?.single()?.shown)
    }
}
