package com.nuvio.tv.core.player

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/**
 * Tracks whether the in-app player is open, from controller creation until the player exits. One left open behind
 * another page (Home pressed during a film) does not count until it is back on screen.
 * Unlike TvRecommendationManager.isPlaybackActive it stays set while paused, buffering or seeking,
 * so work hidden behind the player can wait for it to close instead of competing with playback.
 * Sessions are counted because the next player can open before the previous one is cleared.
 */
object PlayerSessionTracker {
    private val openSessions = MutableStateFlow(0)

    val isSessionOpen: Flow<Boolean> = openSessions.map { it > 0 }.distinctUntilChanged()

    fun open(): Session {
        openSessions.update { it + 1 }
        return Session()
    }

    class Session internal constructor() {
        private var closed = false
        private var counted = true

        /** Whether the player is on screen. Nothing once the session is closed. */
        @Synchronized
        fun setOnScreen(onScreen: Boolean) {
            if (closed || counted == onScreen) return
            counted = onScreen
            openSessions.update { if (onScreen) it + 1 else (it - 1).coerceAtLeast(0) }
        }

        /** Safe to call more than once; only the first call closes the session. */
        @Synchronized
        fun close() {
            setOnScreen(false)
            closed = true
        }
    }
}
