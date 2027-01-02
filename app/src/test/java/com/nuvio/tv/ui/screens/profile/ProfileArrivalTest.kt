package com.nuvio.tv.ui.screens.profile

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.nuvio.tv.MainUiPrefs
import com.nuvio.tv.domain.model.UserProfile
import com.nuvio.tv.ui.components.LaunchAnimationGpu
import com.nuvio.tv.ui.components.ProfileAvatarCircle
import com.nuvio.tv.ui.screens.home.HomeProfile
import com.nuvio.tv.ui.screens.home.HomeTopBarHeader
import com.nuvio.tv.ui.screens.home.HomeTopBarKeysApp
import com.nuvio.tv.ui.screens.home.LocalHomeProfile
import com.nuvio.tv.ui.testing.Screens
import com.nuvio.tv.ui.testing.asTelevision
import com.nuvio.tv.ui.theme.NuvioTheme
import io.mockk.every
import io.mockk.mockkObject
import io.mockk.unmockkAll
import java.io.File
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper

/** From the profile picker into Home: the ring while it loads, Home out of sight until then, and the picture's way to the top bar. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = Screens.TV, application = HomeTopBarKeysApp::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ProfileArrivalTest {
    @get:Rule val compose = createComposeRule()

    @Before fun noGraphicsChip() {
        mockkObject(LaunchAnimationGpu)
        every { LaunchAnimationGpu.surfaceSupported(any()) } returns false
    }

    @After fun after() = unmockkAll()

    private val arrival = ProfileArrival()
    private var ready by mutableStateOf(false)
    private val people = listOf("Alex" to "#1E88E5", "Sam" to "#E5661E", "Kids" to "#2EA65A").mapIndexed { at, (name, color) -> UserProfile(id = at + 1, name = name, avatarColorHex = color) }
    private val shots = mutableListOf<Bitmap>()

    /** Home is bright green here, so that one look at a picture tells whether any of it shows. */
    @Composable private fun Home(topBar: Boolean) = Box(Modifier.fillMaxSize().background(Color.Green)) {
        if (topBar) CompositionLocalProvider(LocalHomeProfile provides HomeProfile("Sam", "#E5661E", null) {}) { HomeTopBarHeader({}, {}) }
        Column(Modifier.padding(start = 48.dp, top = 200.dp), Arrangement.spacedBy(24.dp)) {
            repeat(3) { row ->
                Row(Modifier.risesIntoHome(row), Arrangement.spacedBy(16.dp)) { repeat(5) { Box(Modifier.size(140.dp, 80.dp).background(Color.Gray)) } }
            }
        }
    }

    private fun open(topBar: Boolean) {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NuvioTheme {
                CompositionLocalProvider(LocalProfileArrival provides arrival) {
                    Box {
                        if (arrival.active || ready) Box(Modifier.fillMaxSize().arrivesFromPicker(arrival)) { Home(topBar) }
                        if (arrival.active || !ready) ProfileArrivalStage(arrival, ready, MainUiPrefs()) { Picker() }
                    }
                }
            }
        }
        step(600)
    }

    @Composable private fun Picker() = Box {
        Box(Modifier.fillMaxSize().staysBehindHome()) { ProfileSelectionBackground(Color(0xFF1E88E5), null) }
        Box(Modifier.leavesForHome()) {
            ProfileSelectionMainContent(
                screenTitle = "Who's watching?", screenSubtitle = "Select a profile to continue", screenHint = "Hold to manage profile",
                isManagementMode = false, enabled = !arrival.active, profiles = people, activeProfileId = 2, canAddProfile = true,
                profilePinEnabled = emptyMap(), avatarImageUrlsById = emptyMap(),
                onProfileFocused = {}, onProfileSelected = {}, onProfileLongPress = {}, onAddProfileClick = {}
            )
        }
        PickedPicture { ProfileAvatarCircle("Sam", "#E5661E", it, size = 102.dp, imageCrossfade = false) }
    }

    private fun step(ms: Long) {
        repeat((ms / 16).toInt().coerceAtLeast(1)) { Snapshot.sendApplyNotifications(); compose.mainClock.advanceTimeBy(16); ShadowLooper.idleMainLooper() }
    }

    private fun shot(): Bitmap {
        val view = (compose.onAllNodes(isRoot()).fetchSemanticsNodes().first().root as ViewRootForTest).view
        return compose.runOnUiThread { Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888).also { view.draw(Canvas(it)) } }.also { shots += it }
    }

    private fun save(name: String, columns: Int) {
        val folder = System.getenv("MENU_SHOTS") ?: return
        shots.forEachIndexed { at, shot -> if (at in 1..3) File(folder, "$name $at.png").outputStream().use { shot.compress(Bitmap.CompressFormat.PNG, 90, it) } }
        val (w, h) = shots[0].width / 2 to shots[0].height / 2
        val sheet = Bitmap.createBitmap(w * columns, h * ((shots.size + columns - 1) / columns), Bitmap.Config.ARGB_8888)
        shots.forEachIndexed { at, shot -> Canvas(sheet).drawBitmap(Bitmap.createScaledBitmap(shot, w, h, true), (at % columns * w).toFloat(), (at / columns * h).toFloat(), null) }
        File(folder, "$name.png").outputStream().use { sheet.compress(Bitmap.CompressFormat.PNG, 90, it) }
    }

    /** Green of Home in the middle of the left edge, where the picker has only its dark background. */
    private fun home(shot: Bitmap) = android.graphics.Color.green(shot.getPixel(8, shot.height / 2)) - android.graphics.Color.blue(shot.getPixel(8, shot.height / 2))

    private fun pickAndLoad() {
        shot()
        compose.runOnUiThread { arrival.pick(2) }
        step(300); shot()
        step(320); shot()
        step(380); val waiting = shot()
        step(2_000); shot()
        assertTrue("it waits for Home", arrival.active && !arrival.leaving)
        assertTrue("Home shows before it is ready: ${home(shots[0])} ${home(waiting)}", home(waiting) <= home(shots[0]) + 2)
        ready = true
        var waited = 0
        while (!arrival.leaving && waited++ < 60) step(16)
        assertTrue("it never left", arrival.leaving)
        assertTrue("Home flashes as it starts", home(shot()) <= home(shots[0]) + 2)
    }

    private fun finish() {
        step(600)
        assertFalse("it never ended", arrival.active)
        assertTrue("Home is there", home(shot()) > 200)
    }

    @Test fun `on a TV the picture flies to the top bar`() {
        asTelevision()
        open(topBar = true)
        pickAndLoad()
        assertTrue("there is a place for it in the top bar", arrival.flies)
        val from = arrival.pictureAt
        repeat(6) { step(112); shot() }
        val to = arrival.pictureAt
        assertTrue("$from $to", to.top < from.top && to.width < from.width / 2)
        finish()
        save("arrival tv", 3)
    }

    @Test fun `the ring is handed to its own surface and back before Home shows`() {
        asTelevision()
        open(topBar = true)
        val calls = mutableListOf<String>()
        arrival.surface = object : ArrivalSurface {
            override suspend fun close(): Float { calls += "close"; delay(366); return 2_500f }
            override fun letGo() { calls += "letGo ${arrival.onSurface} ${arrival.leaving}" }
        }
        fun ring(shot: Bitmap): Int { // Coloured pixels just outside the picture
            val at = arrival.pictureAt
            val out = at.width / 2f * 115f / 96f
            return (0 until 360 step 5).count { val a = Math.toRadians(it.toDouble()); val p = shot.getPixel((at.center.x + out * cos(a)).toInt(), (at.center.y + out * sin(a)).toInt()); android.graphics.Color.blue(p) > 200 }
        }
        compose.runOnUiThread { arrival.pick(2) }
        step(700)
        assertTrue("the page draws the ring until the surface does", ring(shot()) > 10)
        compose.runOnUiThread { arrival.onSurfaceShown() }
        step(100)
        assertEquals("the page leaves the ring to the surface", 0, ring(shot()))
        ready = true
        var waited = 0
        while (!arrival.leaving && waited++ < 60) step(16)
        assertEquals(listOf("close", "letGo false false"), calls)
        assertTrue("the page has the closed ring again", ring(shot()) > 60)
        step(700)
        finish()
    }

    @Test @Config(qualifiers = Screens.PHONE) fun `on a phone the page fades through to Home`() {
        open(topBar = false)
        pickAndLoad()
        assertFalse(arrival.flies)
        repeat(6) { step(112); shot() }
        finish()
        save("arrival phone", 6)
    }

    @Test @Config(qualifiers = Screens.PHONE_SIDEWAYS) fun `on a phone held sideways too`() {
        open(topBar = false)
        pickAndLoad()
        repeat(6) { step(112); shot() }
        finish()
        save("arrival phone sideways", 3)
    }

    @Test fun `a profile that can't be opened gives the picker back`() {
        asTelevision()
        open(topBar = true)
        compose.runOnUiThread { arrival.pick(2) }
        step(800)
        assertTrue(arrival.othersAlpha < 0.3f)
        compose.runOnUiThread { arrival.reset() }
        step(50)
        assertEquals(1f, arrival.othersAlpha, 0f)
        assertFalse(arrival.active)
    }
}
