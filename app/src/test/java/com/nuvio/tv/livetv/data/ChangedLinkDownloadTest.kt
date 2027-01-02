package com.nuvio.tv.livetv.data

import android.content.pm.ProviderInfo
import com.nuvio.tv.applicationWithTexts
import com.nuvio.tv.livetv.model.LiveTvSettings
import com.nuvio.tv.livetv.model.LiveUserState
import com.nuvio.tv.livetv.model.PlaylistSource
import com.nuvio.vpn.android.VpnInitializationProvider
import com.nuvio.vpn.android.VpnPlaybackProtection
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.spyk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** A link changed just before the app closed: the next start downloads the list again instead of playing the old addresses for a day. */
@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [28])
class ChangedLinkDownloadTest {
    @Before fun initializeVpnProfile() {
        val context = RuntimeEnvironment.getApplication()
        VpnInitializationProvider().attachInfo(context, ProviderInfo().apply { authority = "${context.packageName}.vpn.test" })
        VpnPlaybackProtection.setActiveUserProfile(1)
    }

    @Test fun `a list saved from another link is downloaded again until it works`() = runBlocking {
        MockWebServer().use { server ->
            val asked = mutableListOf<String>()
            var works = true
            server.dispatcher = object : Dispatcher() {
                override fun dispatch(request: RecordedRequest): MockResponse {
                    val path = request.requestUrl!!.encodedPath
                    synchronized(asked) { asked += path }
                    return if (works) MockResponse().setBody("#EXTM3U\n#EXTINF:-1,One\nhttp://fixture.test$path/1.ts\n") else MockResponse().setResponseCode(503)
                }
            }
            var list = PlaylistSource("one", "One", server.url("/old").toString(), useEmbeddedEpg = false, importVod = false)
            val prefs = spyk(LiveTvPreferences(applicationWithTexts(),
                mockk(relaxed = true) { every { activeProfileId } returns MutableStateFlow(1) },
                mockk(relaxed = true), mockk(relaxed = true), mockk(relaxed = true),
                mockk(relaxed = true) { every { changes } returns flowOf(Unit) }, mockk(relaxed = true)))
            every { prefs.userState } returns flowOf(LiveUserState())
            coEvery { prefs.currentPlaylists() } answers { listOf(list) }
            coEvery { prefs.currentSettings() } returns LiveTvSettings()
            val repository = LiveTvRepository(applicationWithTexts(), prefs, mockk(relaxed = true), mockk(relaxed = true))
            suspend fun check(): List<String> {
                synchronized(asked) { asked.clear() }
                repository.refreshBody(forcePlaylists = false, forceEpg = false, forceIds = emptySet(), automatic = false)
                return synchronized(asked) { asked.toList() }
            }

            assertEquals(listOf("/old"), check())
            assertEquals("unchanged: not asked again", emptyList<String>(), check())
            list = list.copy(url = server.url("/new").toString())
            works = false
            assertEquals(listOf("/new"), check().distinct())
            works = true
            assertEquals("the failed download is tried again", listOf("/new"), check())
            assertEquals("http://fixture.test/new/1.ts", repository.channels.value.single().url)
            assertEquals(emptyList<String>(), check())
        }
    }
}
