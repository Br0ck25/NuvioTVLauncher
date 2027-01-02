package com.nuvio.tv.ui.components

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Rect
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.requestFocus
import androidx.test.core.app.ApplicationProvider
import com.airbnb.lottie.LottieCompositionFactory
import com.airbnb.lottie.LottieDrawable
import com.nuvio.tv.R
import com.nuvio.tv.SplashBackground
import com.nuvio.tv.StartupSplashOverlay
import com.nuvio.tv.domain.model.AppIconOption
import com.nuvio.tv.domain.model.UserProfile
import com.nuvio.tv.launcher.AppIconSettingsState
import com.nuvio.tv.launcher.AppIconSplash
import com.nuvio.tv.ui.screens.profile.ProfileSelectionBackground
import com.nuvio.tv.ui.screens.profile.ProfileSelectionMainContent
import com.nuvio.tv.ui.screens.settings.AppIconPickerDialog
import com.nuvio.tv.ui.testing.Screens
import com.nuvio.tv.ui.testing.assertNothingCutOff
import com.nuvio.tv.ui.testing.asTelevision
import com.nuvio.tv.ui.theme.NuvioTheme
import io.mockk.every
import io.mockk.mockkObject
import io.mockk.unmockkAll
import java.io.File
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The Nuvio Ultra start-up animation as the app draws it: its colours, the room its last frame needs, and the way into the profiles. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = Screens.TV, application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class UltraLaunchTest {
    @get:Rule val compose = createComposeRule()

    @After fun after() = unmockkAll()

    private val context get() = ApplicationProvider.getApplicationContext<Context>()
    private val side = 768

    private fun frame(frame: Float, option: AppIconOption = AppIconOption.ORIGINAL, coloured: Boolean = true): Bitmap {
        val logo = LottieDrawable().apply {
            setComposition(LottieCompositionFactory.fromRawResSync(context, R.raw.splash).value!!)
            AppIconSplash.apply(context, this, option, coloured)
            progress = frame / composition.durationFrames
            setBounds(0, 0, side, side)
        }
        return Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888).also { logo.draw(Canvas(it)) }
    }

    /** What is drawn in the U and the A of ULTRA: their colours, as the average of the solid pixels. */
    private fun ultra(bitmap: Bitmap): List<List<Int>> = listOf(332..368, 614..656).map { columns ->
        val solid = (405..438).flatMap { y -> columns.map { x -> bitmap.getPixel(x, y) } }.filter { Color.alpha(it) == 255 }
        assertTrue("ULTRA isn't there", solid.size > 50)
        listOf(solid.sumOf(Color::red), solid.sumOf(Color::green), solid.sumOf(Color::blue)).map { it / solid.size }
    }

    private fun save(name: String, shots: List<Bitmap>, columns: Int) {
        val folder = System.getenv("MENU_SHOTS") ?: return
        val (w, h) = shots[0].width to shots[0].height
        val sheet = Bitmap.createBitmap(w * columns, h * ((shots.size + columns - 1) / columns), Bitmap.Config.ARGB_8888).apply { eraseColor(0xFF0A0617.toInt()) }
        shots.forEachIndexed { at, shot -> Canvas(sheet).drawBitmap(shot, (at % columns * w).toFloat(), (at / columns * h).toFloat(), null) }
        File(folder, "$name.png").outputStream().use { sheet.compress(Bitmap.CompressFormat.PNG, 90, it) }
    }

    @Test fun `ULTRA takes each icon colour, or stays white`() {
        val colours = AppIconOption.entries.associateWith { frame(129f, it) }
        save("ultra colours", colours.values.toList(), 3)
        assertEquals("every colour differs", colours.size, colours.values.map(::ultra).distinct().size)
        AppIconOption.entries.forEach { option ->
            val white = ultra(frame(129f, option, coloured = false))
            assertTrue("$option $white", white.flatten().all { it > 250 })
        }
    }

    @Test fun `the finished logo fits the box its page gives it`() {
        val logo = frame(129f)
        val drawn = Rect(side, side, 0, 0)
        for (y in 0 until side) for (x in 0 until side) if (Color.alpha(logo.getPixel(x, y)) > 8) drawn.union(x, y)
        assertTrue("$drawn", drawn.width() <= 1096 / 2 && drawn.height() <= 352 / 2)
        assertEquals("$drawn", side / 2f, drawn.exactCenterX(), 2f)
        assertEquals("$drawn", side / 2f, drawn.exactCenterY(), 2f)
    }

    @Test fun `it begins exactly on the start-up icon`() {
        fun drawn(size: Float, draw: (Canvas, Int) -> Unit): Rect {
            val px = size.toInt()
            val shot = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888).also { draw(Canvas(it), px) }
            val found = Rect(px, px, 0, 0)
            for (y in 0 until px) for (x in 0 until px) if (Color.alpha(shot.getPixel(x, y)) > 128) found.union(x, y)
            return found.apply { offset(-px / 2, -px / 2) }
        }
        val icon = drawn(IconSize.value * 2) { canvas, px -> context.getDrawable(R.drawable.ic_splash_logo)!!.apply { setBounds(0, 0, px, px) }.draw(canvas) }
        val first = drawn(OpeningSize.value * 2) { canvas, px ->
            LottieDrawable().apply { setComposition(LottieCompositionFactory.fromRawResSync(context, R.raw.splash).value!!); progress = 0f; setBounds(0, 0, px, px) }.draw(canvas)
        }
        val apart = listOf(icon.left - first.left, icon.top - first.top, icon.right - first.right, icon.bottom - first.bottom).maxOf { kotlin.math.abs(it) }
        assertTrue("$icon $first", apart <= 3)
    }

    @Test fun `it moves from the bare symbol to the whole name`() {
        val shots = listOf(0f, 9f, 20f, 30f, 40f, 50f, 60f, 66f, 72f, 80f, 100f, 129f).map { frame(it) }
        save("ultra frames", shots, 4)
        fun width(shot: Bitmap) = (0 until side).filter { x -> (0 until side step 2).any { y -> Color.alpha(shot.getPixel(x, y)) > 200 } }.let { it.last() - it.first() }
        assertTrue("the symbol alone first, then the name", width(shots[3]) * 2 < width(shots.last()))
    }

    @Test fun `the logo zooms away and the profiles float in`() {
        mockkObject(LaunchAnimationGpu) // No graphics chip here
        every { LaunchAnimationGpu.surfaceSupported(any()) } returns false
        asTelevision()
        val intro = LaunchAnimationState(R.raw.splash, R.drawable.ic_splash_logo, colouredLauncher = true)
        var covering by mutableStateOf(false)
        val seen = mutableListOf<Boolean>()
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NuvioTheme {
                Box {
                    ProfileSelectionBackground(ComposeColor(0xFF1E88E5), null, likeLaunch = true)
                    Box(Modifier.arrivesAfterLaunch(covering)) {
                        ProfileSelectionMainContent(
                            screenTitle = "Who's watching?", screenSubtitle = "Select a profile to continue", screenHint = "Hold to manage profile",
                            isManagementMode = false, enabled = true,
                            profiles = listOf("Alex", "Sam", "Kids").mapIndexed { at, name -> UserProfile(id = at + 1, name = name, avatarColorHex = "#1E88E5") },
                            activeProfileId = 1, canAddProfile = true, profilePinEnabled = emptyMap(), avatarImageUrlsById = emptyMap(),
                            onProfileFocused = {}, onProfileSelected = {}, onProfileLongPress = {}, onAddProfileClick = {}
                        )
                    }
                    StartupSplashOverlay(
                        showSplash = intro.playing, startupDestination = StartupDestination.ProfileSelection, splashBackground = SplashBackground(),
                        intro = intro, onCovering = { covering = it; seen += it }, onSplashHidden = {}
                    )
                }
            }
        }
        fun step(ms: Long) { Snapshot.sendApplyNotifications(); compose.waitForIdle(); compose.mainClock.advanceTimeBy(ms) }
        repeat(20) { Thread.sleep(50); step(16) } // The animation is read off the main thread
        intro.windowEntered.complete(Unit)
        val shots = mutableListOf<Bitmap>()
        fun shot() { Snapshot.sendApplyNotifications(); compose.waitForIdle(); shots += screen() }
        shot()
        step(1_200); shot()
        var waited = 0
        while (intro.playing && waited++ < 200) step(16)
        assertFalse("it never ended", intro.playing)
        shot()
        repeat(9) { step(64); shot() }
        save("ultra into the profiles", shots, 4)
        assertEquals(listOf(true, false), seen.distinct())
    }

    @Test fun `the icon picker shows every colour with its name`() {
        asTelevision()
        compose.setContent { NuvioTheme { AppIconPickerDialog(AppIconSettingsState(), {}, {}) } }
        repeat(6) { Thread.sleep(150); compose.waitForIdle() } // The logos are read in the background
        compose.picture("icon picker")
        listOf("Original", "Arctic Blue", "Emerald", "Rose Gold", "Copper", "Graphite").forEach { compose.onNodeWithText(it).assertIsDisplayed() }
        compose.onNodeWithText("Graphite").requestFocus()
        compose.waitForIdle()
        compose.picture("icon picker last")
        compose.assertNothingCutOff { repeat(3) { Thread.sleep(50); compose.waitForIdle() } }
    }

    private fun screen(): Bitmap {
        val view = (compose.onAllNodes(isRoot()).fetchSemanticsNodes().first().root as ViewRootForTest).view
        return compose.runOnUiThread { Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888).also { view.draw(Canvas(it)) } }
    }
}
