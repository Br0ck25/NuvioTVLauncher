package com.nuvio.tv.core.launcher

import android.content.Context
import com.nuvio.tv.livetv.player.LiveTvPlaybackController
import com.nuvio.tv.livetv.sports.SportsLive
import com.nuvio.tv.ui.screens.home.HomeSportsScores
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface WatchedGameAlertsEntryPoint {
    fun liveTvPlayback(): LiveTvPlaybackController
}

/**
 * Launcher: no scoring alert for the game you're watching on Live TV. Its feed runs behind, so the alert would tell
 * the score before you see it. Sports' alerts go through SportsLive.alerts; one for the game on the channel playing
 * (SportsLive.cardByChannel) is cleared before it shows. Alerts for other games still show. Switch: Settings →
 * Launcher → Now playing (HomeSportsScores.quietWatched, on by default). Started once from LauncherHost.
 */
internal object LauncherWatchedGameAlerts {
    private val started = AtomicBoolean(false)

    fun start(context: Context) {
        if (!started.compareAndSet(false, true)) return
        val app = context.applicationContext
        val playback = runCatching {
            EntryPointAccessors.fromApplication(app, WatchedGameAlertsEntryPoint::class.java).liveTvPlayback()
        }.getOrNull() ?: return
        val quiet = HomeSportsScores.quietWatched(app)
        CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate).launch {
            combine(SportsLive.alerts, playback.state, SportsLive.cardByChannel, quiet) { alert, state, cards, on ->
                val watching = state.isPlaying || state.isBuffering || state.userPaused
                alert?.takeIf { on && watching && state.channelKey?.let { key -> cards[key]?.id } == it.event.id }
            }.collect { it?.let(SportsLive::done) }
        }
    }
}
