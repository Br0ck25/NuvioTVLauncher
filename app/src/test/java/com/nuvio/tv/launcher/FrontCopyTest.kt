package com.nuvio.tv.launcher

import android.app.Application
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Nuvio open twice (its icon, then the Home button): only the copy in front draws the small window. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class FrontCopyTest {
    @get:Rule val compose = createComposeRule()

    private class Copy : LifecycleOwner {
        override val lifecycle = LifecycleRegistry.createUnsafe(this)
        var draws = false
    }

    private val icon = Copy()
    private val homeButton = Copy()

    @Composable
    private fun Window(copy: Copy) = CompositionLocalProvider(LocalLifecycleOwner provides copy) { copy.draws = isFrontCopy() }

    private fun expect(iconDraws: Boolean, homeButtonDraws: Boolean) {
        compose.waitForIdle()
        assertEquals(iconDraws to homeButtonDraws, icon.draws to homeButton.draws)
    }

    @Test fun `the copy last in front has the window, also while another app is open`() {
        icon.lifecycle.currentState = Lifecycle.State.RESUMED
        homeButton.lifecycle.currentState = Lifecycle.State.CREATED
        compose.setContent { Window(icon); Window(homeButton) }
        expect(iconDraws = true, homeButtonDraws = false)

        compose.runOnUiThread { icon.lifecycle.currentState = Lifecycle.State.CREATED }
        expect(iconDraws = true, homeButtonDraws = false)

        compose.runOnUiThread { homeButton.lifecycle.currentState = Lifecycle.State.RESUMED }
        expect(iconDraws = false, homeButtonDraws = true)
    }
}
