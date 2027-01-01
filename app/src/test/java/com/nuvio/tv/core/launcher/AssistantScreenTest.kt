package com.nuvio.tv.core.launcher

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Gemini's answer on Google TV stays on screen; the launcher's home screen is still taken over. */
class AssistantScreenTest {
    private val google = "com.google.android.apps.tv.launcherx"
    private val home = "$google.home.HomeActivity"
    private val chat = "$google.gemini.chat.ChatActivity"
    private val screen = AssistantScreen()

    @Test
    fun `the home screen is taken over as before`() {
        assertFalse(screen.covers(google, home))
        assertFalse(screen.covers(google, "android.widget.FrameLayout"))
    }

    @Test
    fun `an answer and what opens on it stay, and going back from it ends at Nuvio`() {
        assertFalse(screen.covers("com.google.android.katniss", "android.widget.FrameLayout"))
        assertTrue(screen.covers(google, chat))
        assertTrue(screen.covers(google, "android.app.Dialog"))
        assertFalse(screen.covers("com.google.android.katniss", "android.widget.FrameLayout"))
        assertTrue(screen.covers(google, "android.app.Dialog"))
        assertFalse(screen.covers(google, home))
        assertFalse(screen.covers(google, "android.widget.FrameLayout"))
    }

    @Test
    fun `another app ends it`() {
        assertTrue(screen.covers(google, chat))
        assertFalse(screen.covers("com.netflix.ninja", "com.netflix.ninja.MainActivity"))
        assertFalse(screen.covers(google, "android.widget.FrameLayout"))
    }
}
