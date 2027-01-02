package com.nuvio.tv.cameras

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.nuvio.tv.mobile.MobileMode
import com.nuvio.tv.ui.testing.Screens
import com.nuvio.tv.ui.testing.asTelevision
import com.nuvio.tv.ui.testing.assertNothingCutOff
import com.nuvio.tv.ui.testing.assertTapsFit
import com.nuvio.tv.ui.theme.NuvioTheme
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper

/** Adding cameras by an address: a Reolink hub's, another brand's, and one where nothing answers. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = Screens.TV, application = android.app.Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CameraAddressTest {
    @get:Rule val compose = createComposeRule()
    private val context get() = ApplicationProvider.getApplicationContext<Context>()
    private val server = MockWebServer()
    private val asked = java.util.Collections.synchronizedList(mutableListOf<Pair<String, String>>())
    private var hub = true
    private var rtsp = 1
    private val address get() = "127.0.0.1:${server.port}"

    @Before fun start() {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val body = request.body.readUtf8()
                val command = request.requestUrl?.queryParameter("cmd")
                asked += (command ?: "onvif") to body
                return MockResponse().setBody(
                    if (command == null) onvif(body) else if (hub) reolink(command, request.requestUrl?.queryParameter("token"), body) else "<html/>"
                )
            }
        }
        server.start()
    }

    @After fun stop() {
        MobileMode.touchscreen = null
        server.shutdown()
        Cameras.saved.value.forEach { Cameras.remove(context, it) }
    }

    private fun reolink(command: String, token: String?, body: String) = when {
        command == "Login" && "\"s3cret&\"" !in body -> """[{"cmd":"Login","code":1,"error":{"detail":"login failed","rspCode":-7}}]"""
        command == "Login" -> """[{"cmd":"Login","code":0,"value":{"Token":{"leaseTime":3600,"name":"abc"}}}]"""
        token != "abc" -> """[{"cmd":"$command","code":1,"error":{"detail":"please login first","rspCode":-6}}]"""
        command == "Logout" -> """[{"cmd":"Logout","code":0,"value":{"rspCode":200}}]"""
        else -> """[{"cmd":"GetDevInfo","code":0,"value":{"DevInfo":{"exactType":"HOMEHUB","type":"HOMEHUB"}}},
            {"cmd":"GetChannelstatus","code":0,"value":{"count":8,"status":[
            {"channel":0,"name":"Front Door","online":1,"sleep":0},{"channel":1,"name":"","online":0},
            {"channel":2,"name":"$LONG","online":1,"sleep":1},{"channel":3,"name":"","online":1},
            {"channel":4,"name":"Garage","online":1},{"channel":5,"name":"Garden","online":1},
            {"channel":6,"name":"Side Gate","online":1},{"channel":7,"name":"Cellar","online":1}]}},
            {"cmd":"GetNetPort","code":0,"value":{"NetPort":{"rtspEnable":$rtsp,"rtspPort":8554}}}]"""
    }

    private fun onvif(body: String) = when {
        hub -> ""
        "GetSystemDateAndTime" in body -> "<s:Envelope/>"
        "GetProfiles" in body -> """<s:Envelope><trt:Profiles token="a"><x/></trt:Profiles></s:Envelope>"""
        "GetStreamUri" in body -> "<s:Envelope><tt:Uri>rtsp://127.0.0.1/live</tt:Uri></s:Envelope>"
        else -> "<s:Envelope/>"
    }

    private fun at(typed: String, password: String = "s3cret&") = runBlocking { camerasAt(typed, null, "admin", password) }

    @Test fun `a hub lists its connected cameras`() {
        val cameras = at(address)
        assertEquals(listOf("Front Door", LONG, "127.0.0.1 4", "Garage", "Garden", "Side Gate", "Cellar"), cameras.map { it.name })
        assertEquals("rtsp://admin:s3cret%26@127.0.0.1:8554/Preview_03_main", cameras[1].link)
        assertEquals("the session is closed again", "Logout", asked.last().first)
    }

    @Test(expected = OnvifCameras.WrongLogin::class) fun `a hub refuses the password`() { at(address, "wrong") }

    @Test fun `a hub with its video switched off is no empty list`() {
        rtsp = 0
        assertTrue(runCatching { at(address) }.exceptionOrNull() is IllegalStateException)
    }

    @Test fun `another brand is asked over ONVIF and never sent the password as it is`() {
        hub = false
        assertEquals(listOf(Camera("127.0.0.1", "rtsp://admin:s3cret%26@127.0.0.1/live")), at(address))
        assertTrue(asked.none { "s3cret" in it.second })
    }

    @Test fun `nothing at the address`() {
        val dead = address
        server.shutdown()
        assertTrue(runCatching { at(dead) }.exceptionOrNull() is NoCameraThere)
        assertTrue(runCatching { at(" ") }.exceptionOrNull() is NoCameraThere)
    }

    @Test fun `typing the address and picking cameras on a TV, all in full view`() {
        asTelevision()
        addFromAHub()
    }

    @Test @Config(qualifiers = Screens.PHONE) fun `and on a phone, all in reach of a finger`() {
        MobileMode.touchscreen = true
        addFromAHub()
    }

    private fun addFromAHub() {
        compose.setContent { NuvioTheme { Box(Modifier.width(392.dp)) { CamerasPanel(FocusRequester()) {} } } }
        press("Find on Your Network")
        waitFor("Enter an Address")
        look()
        press("Enter an Address")
        waitFor("Address")
        press("Add")
        waitFor("No camera answered", part = true)
        look()
        compose.onAllNodes(hasSetTextAction())[0].performTextInput(address)
        compose.onAllNodes(hasSetTextAction())[2].performTextInput("s3cret&")
        press("Add")
        waitFor("Choose Cameras")
        look()
        press("Front Door")
        press(LONG)
        settle()
        assertEquals(listOf("Front Door", LONG), Cameras.saved.value.map { it.name })
        look()
        press("Front Door")
        settle()
        assertEquals("OK again takes it off", listOf(LONG), Cameras.saved.value.map { it.name })
        press("Done")
        settle()
        assertTrue(compose.onAllNodesWithText("Choose Cameras").fetchSemanticsNodes().isEmpty())
    }

    /** The last one: a camera just added is in the page behind the dialog too. */
    private fun press(text: String) { compose.onAllNodesWithText(text).onLast().performSemanticsAction(SemanticsActions.OnClick); settle() }
    private fun waitFor(text: String, part: Boolean = false) {
        repeat(150) {
            settle()
            if (compose.onAllNodesWithText(text, substring = part).fetchSemanticsNodes().isNotEmpty()) return
            Thread.sleep(100) // The search and the hub answer in their own time
        }
        error("\"$text\" never came")
    }

    /** By hand: a text box's blinking cursor never comes to rest. */
    private fun settle() {
        compose.mainClock.autoAdvance = false
        repeat(6) { compose.mainClock.advanceTimeBy(100); ShadowLooper.idleMainLooper() }
    }

    private fun look() {
        settle()
        if (MobileMode.touchscreen == true) return compose.assertTapsFit()
        // An empty text box lies over its own hint.
        compose.assertNothingCutOff({ it.startsWith("unnamed") }) { settle() }
    }


    private companion object {
        const val LONG = "Back Garden Over the Old Shed, Facing the Neighbour's Gate"
    }
}
