package com.nuvio.tv.core.launcher

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.provider.Settings
import android.view.View
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.nuvio.tv.SplashBackground
import com.nuvio.tv.StartupSplashOverlay
import com.nuvio.tv.ui.components.StartupDestination
import com.nuvio.tv.ui.screens.profile.ProfileIdleStore
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Only a real start gets the start-up animation and the profile picker; coming back from another app doesn't. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-land-television-xhdpi", application = android.app.Application::class)
class ReturnToHomeTest {
    @get:Rule val compose = createComposeRule()

    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Before
    fun on() = boot(5)

    @After
    fun off() {
        ReturnToHome.forget(context)
        ProfileIdleStore.setOnStandby(context, false)
    }

    private fun boot(count: Int) { Settings.Global.putInt(context.contentResolver, Settings.Global.BOOT_COUNT, count) }

    @Test
    fun `the first start since the TV was switched on is a real one`() {
        assertNull(ReturnToHome.read(context, restored = false))
        ReturnToHome.save(context, picked = true, background = Color.Black)
        boot(6)
        assertNull(ReturnToHome.read(context, restored = false))
    }

    @Test
    fun `closed by Android behind another app, it carries on with the same profile and Home's colour`() {
        ReturnToHome.save(context, picked = true, background = Color.DarkGray)
        assertEquals(ReturnToHome.Returning(true, Color.DarkGray), ReturnToHome.read(context, restored = false))
    }

    @Test
    fun `no profile picked, or one with a PIN, still gets the picker`() {
        ReturnToHome.save(context, picked = false, background = Color.Black)
        assertFalse(ReturnToHome.read(context, restored = false)!!.picked)
    }

    @Test
    fun `Return to Profile Picker on Standby still asks`() {
        ReturnToHome.save(context, picked = true, background = Color.Black)
        ProfileIdleStore.setOnStandby(context, true)
        assertFalse(ReturnToHome.read(context, restored = false)!!.picked)
    }

    @Test
    fun `restarting itself on purpose is a real start`() {
        ReturnToHome.save(context, picked = true, background = Color.Black)
        ReturnToHome.forget(context)
        assertNull(ReturnToHome.read(context, restored = false))
        assertFalse(ReturnToHome.read(context, restored = true)!!.picked)
    }

    @Test
    fun `where Android doesn't count starts, every start is a real one`() {
        Settings.Global.putString(context.contentResolver, Settings.Global.BOOT_COUNT, null)
        ReturnToHome.save(context, picked = true, background = Color.Black)
        assertNull(ReturnToHome.read(context, restored = false))
    }

    @Test
    @Config(qualifiers = "w400dp-h800dp-port-notnight-xhdpi")
    fun `phones open as before`() {
        ReturnToHome.save(context, picked = true, background = Color.Black)
        assertTrue(ReturnToHome.read(context, restored = false) == null)
    }

    @Test
    fun `while Home loads again there is only its background, and a spinner when that takes long`() {
        compose.mainClock.autoAdvance = false
        lateinit var view: View
        compose.setContent {
            view = LocalView.current
            StartupSplashOverlay(
                showSplash = true, startupDestination = StartupDestination.Loading, splashBackground = SplashBackground(),
                returning = ReturnToHome.Returning(true, Color(0xFF102030)), onSplashHidden = {}
            )
        }
        fun colours(): Set<Int> {
            compose.waitForIdle()
            val shot = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(Canvas(shot))
            return IntArray(shot.width * shot.height).also { shot.getPixels(it, 0, shot.width, 0, 0, shot.width, shot.height) }.toSet()
        }
        compose.mainClock.advanceTimeBy(600)
        assertEquals(setOf(0xFF102030.toInt()), colours())
        compose.mainClock.advanceTimeBy(1_200)
        assertTrue("the spinner", colours().size > 1)
    }
}
