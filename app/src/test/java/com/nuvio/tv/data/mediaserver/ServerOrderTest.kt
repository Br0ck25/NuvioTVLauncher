package com.nuvio.tv.data.mediaserver

import com.nuvio.tv.core.player.EarlyAutoPlay
import com.nuvio.tv.core.player.LowQualityGroups
import com.nuvio.tv.core.player.StreamAutoPlaySelector
import com.nuvio.tv.core.tmdb.TmdbService
import com.nuvio.tv.core.usenet.BuiltInUsenetService
import com.nuvio.tv.data.local.PlayerSettings
import com.nuvio.tv.data.local.StreamAutoPlayMode
import com.nuvio.tv.data.local.StreamAutoPlaySource
import com.nuvio.tv.domain.model.Addon
import com.nuvio.tv.domain.model.AddonStreams
import com.nuvio.tv.domain.model.Stream
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Media servers moved up and down in the Add-ons list, and played first from the top of it. */
@OptIn(ExperimentalCoroutinesApi::class)
class ServerOrderTest {
    private val fake = fakeServerRepository()
    private val repository = fake.first
    private val server = fake.second
    private val key = SourceRows.key(server)
    private val streams = ServerStreams(repository, ServerMatcher(repository, mockk<TmdbService>(relaxed = true), mockk { every { getCachedMeta(any(), any()) } returns null }))
    private val addons = listOf(addon("a"), addon("b"))
    private val sharp = Stream("[RD+] a", "Movie.2024.2160p.WEB-DL.DDP5.1.HEVC-FLUX.mkv", null, "https://a.test/m.mkv", null, null, null, null, null, "a", null)

    private fun addon(name: String) = mockk<Addon> { every { baseUrl } returns "https://$name.test"; every { displayName } returns name }
    private fun place(vararg above: String) = repository.setAddonsAbove(mapOf(key to above.toList()))
    private fun listed(): List<String> = StreamAutoPlaySelector.orderAddonStreams(
        listOf("b", "Fake · Box", "a", "plugin").map { AddonStreams(it, null, emptyList()) },
        streams.sourceOrder(addons, null), streams.preferredSourceNames("movie", "tt0111161")
    ).map { it.addonName }
    private fun play(from: List<Stream>, mode: StreamAutoPlayMode) = StreamAutoPlaySelector.selectAutoPlayStream(
        from, mode, "2160p", StreamAutoPlaySource.ALL_SOURCES, setOf("a", "b"), emptySet(), emptySet()
    )

    @After fun clear() = repository.clearAllProfiles()

    @Test fun `a server that was never moved stays where it was`() {
        assertEquals(listOf("a", "b", BuiltInUsenetService.GROUP_NAME), streams.sourceOrder(addons, null))
        assertEquals(listOf("a", "b", "Fake · Box", "plugin"), listed())
        repository.setCatalogMetadata(server.id, true)
        assertEquals(listOf("Fake · Box", "a", "b", "plugin"), listed())
        assertNull(ServerFirst.id)
    }

    @Test fun `its sources are listed where it was put`() {
        place("https://a.test/")
        assertEquals(listOf("a", "Fake · Box", "b", "plugin"), listed())
        // Its own place wins over the details switch, and it follows what is still above it.
        repository.setCatalogMetadata(server.id, true)
        assertEquals(listOf("a", "Fake · Box", "b", "plugin"), listed())
        place()
        assertEquals(listOf("Fake · Box", "a", "b", "plugin"), listed())
    }

    @Test fun `two servers keep their order among the add-ons`() {
        val one = server.copy(id = "1", remoteServerId = "1", addonsAbove = listOf("x"))
        val two = server.copy(id = "2", remoteServerId = "2", addonsAbove = listOf("x", SourceRows.key(one)))
        val last = server.copy(id = "3", remoteServerId = "3")
        val placed = listOf("x", SourceRows.key(one), SourceRows.key(two), "y", SourceRows.USENET, SourceRows.key(last))
        assertEquals(placed, SourceRows.place(listOf("x", "y", SourceRows.USENET), listOf(two, last, one)))
        assertEquals(listOf("x", "y"), placed.filter(SourceRows::isAddon))
    }

    @Test fun `at the top its copy is played first, with Best quality too`() = runBlocking {
        val copy = streams.candidates(ServerItemRef(server.id, "42")).single()
        place("https://a.test")
        assertEquals(sharp, play(listOf(sharp, copy), StreamAutoPlayMode.QUALITY_RANK))
        place()
        for (mode in listOf(StreamAutoPlayMode.FIRST_STREAM, StreamAutoPlayMode.QUALITY_RANK)) assertEquals("$mode", copy, play(listOf(sharp, copy), mode))
        assertEquals("text match keeps to its text", sharp, play(listOf(sharp, copy), StreamAutoPlayMode.REGEX_MATCH))
        assertEquals("the server doesn't have it", sharp, play(listOf(sharp), StreamAutoPlayMode.QUALITY_RANK))
        assertNull(play(listOf(sharp, copy), StreamAutoPlayMode.MANUAL))
        repository.setEnabled(server.id, false)
        assertNull(ServerFirst.pick(listOf(copy), StreamAutoPlayMode.FIRST_STREAM, null, LowQualityGroups.PUSH_DOWN))
    }

    @Test fun `auto-play waits a moment for the server at the top, not for its whole time`() = runTest {
        place()
        val settings = PlayerSettings(streamAutoPlayMode = StreamAutoPlayMode.FIRST_STREAM)
        EarlyAutoPlay.awaitGoodSource(30_000, settings, { listOf("a") }) { listOf(AddonStreams("a", null, listOf(sharp))) }
        assertTrue("waited $currentTime ms", currentTime in 4_000..4_400)
    }

    @Test fun `its place goes along with Setup Sync, and an older version can't lose it`() {
        place("https://a.test")
        val synced = repository.setupLists().getValue(1).servers
        assertEquals(listOf("https://a.test"), synced.single().addonsAbove)
        assertFalse("addons_above" in synced.toSyncPayload().jsonArray.single().jsonObject)
        assertTrue("import_watch_state" in synced.toSyncPayload().jsonArray.single().jsonObject)

        repository.applySetup(1, synced.map { it.copy(addonsAbove = null) })
        assertEquals(listOf("https://a.test"), repository.connection(server.id)?.addonsAbove)
        repository.applySetup(1, synced.map { it.copy(addonsAbove = emptyList()) })
        assertEquals(emptyList<String>(), repository.connection(server.id)?.addonsAbove)
    }
}
