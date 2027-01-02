package com.nuvio.tv.music

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.nuvio.tv.youtube.AccountScope
import fi.iki.elonen.NanoHTTPD
import io.mockk.every
import io.mockk.mockkObject
import io.mockk.unmockkAll
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.security.MessageDigest

/** Signing in to Last.fm on its own page: a token, the wait until it is allowed, then the session. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class LastFmSignInTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private lateinit var lastFm: MusicScrobblerStore
    private lateinit var before: Pair<Pair<String, String>, String>
    private val asked = ArrayList<Map<String, String>>()
    private var session = """{"error":14,"message":"This token has not been authorized"}"""

    private val server = object : NanoHTTPD("127.0.0.1", 0) {
        override fun serve(request: IHTTPSession): Response {
            request.parseBody(HashMap())
            val sent = request.parameters.mapValues { it.value.first() }
            synchronized(asked) { asked += sent }
            val body = if (sent["method"] == "auth.getToken") """{"token":"tok"}""" else session
            return newFixedLengthResponse(if ("error" in body) Response.Status.FORBIDDEN else Response.Status.OK, "application/json", body)
        }
    }

    @Before fun start() {
        mockkObject(MusicSecurePreferencesStore.Companion)
        every { MusicSecurePreferencesStore.create(any(), any()) } answers { context.getSharedPreferences(secondArg(), Context.MODE_PRIVATE) }
        runBlocking { MusicRuntime.attach(1, AccountScope.MUSIC) {} }
        lastFm = MusicScrobbler
        before = lastFm.credentials to lastFm.endpoint
        server.start(NanoHTTPD.SOCKET_READ_TIMEOUT, true)
        lastFm.credentials = "key" to "secret"
        lastFm.endpoint = "http://127.0.0.1:${server.listeningPort}/2.0/"
    }

    @After fun stop() {
        lastFm.logout(context)
        lastFm.credentials = before.first
        lastFm.endpoint = before.second
        server.stop()
        MusicRuntime.current?.close(context)
        unmockkAll()
    }

    @Test fun `it waits until the app is allowed, then signs in and turns on scrobbling`() = runBlocking {
        val start = lastFm.startSignIn().getOrThrow()
        assertEquals("https://www.last.fm/api/auth/?api_key=key&token=tok", start.url)
        assertNull("not allowed yet: no error, just wait", lastFm.finishSignIn(context, start.token).getOrThrow())
        session = """{"session":{"name":"someone","key":"sk","subscriber":0}}"""
        assertEquals("someone", lastFm.finishSignIn(context, start.token).getOrThrow())
        val config = lastFm.config.value
        assertEquals("someone" to "sk", config.username to config.sessionKey)
        assertTrue(config.enabled)
        val sent = asked.last()
        val signed = sent.filterKeys { it != "format" && it != "api_sig" }.toSortedMap().entries.joinToString("") { it.key + it.value } + "secret"
        assertEquals(MessageDigest.getInstance("MD5").digest(signed.toByteArray()).joinToString("") { "%02x".format(it) }, sent["api_sig"])
    }

    @Test fun `a code that ran out says so`() = runBlocking {
        session = """{"error":15,"message":"This token has expired"}"""
        assertTrue(lastFm.finishSignIn(context, "tok").isFailure)
    }

    @Test fun `no answer is not the end of it`() = runBlocking {
        server.stop()
        assertNull(lastFm.finishSignIn(context, "tok").getOrThrow())
    }
}
