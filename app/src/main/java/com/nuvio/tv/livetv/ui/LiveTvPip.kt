package com.nuvio.tv.livetv.ui

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.core.profile.ProfileManager
import com.nuvio.tv.livetv.model.LiveSubtitleAppearance
import com.nuvio.tv.livetv.model.LiveTvSettings
import com.nuvio.tv.livetv.player.LivePlaybackState
import com.nuvio.tv.livetv.player.LiveTvPlaybackController
import com.nuvio.tv.livetv.record.RecordingLaunch
import com.nuvio.tv.livetv.sports.SportsLaunch
import com.nuvio.tv.ui.navigation.Screen
import com.nuvio.tv.ui.theme.NuvioTheme
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first

/**
 * A Live TV channel in the picture-in-picture window ([com.nuvio.tv.launcher.PipWindowHost]). It is the same shared
 * player ([LiveTvPlaybackController]) with its picture moved, so the channel never reconnects and the provider sees
 * one connection.
 */
object LiveTvPip {
    private val _active = MutableStateFlow(false)
    val active: StateFlow<Boolean> = _active.asStateFlow()

    private val _leaveRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    /** Full screen gives way to Home (LauncherNavEffects navigates). */
    val leaveRequests: SharedFlow<Unit> = _leaveRequests.asSharedFlow()

    /** The Picture-in-Picture button in full screen: the channel plays on in the window, over Home. */
    fun start() {
        RecordingLaunch.clearReturn()
        SportsLaunch.clearReturn()
        _active.value = true
        _leaveRequests.tryEmit(Unit)
    }

    /**
     * The page changes from [from] to [to]: what the guide or Sports was playing goes on in the window (the Play It in a
     * Small Window setting). Said before the old page lets go of the player, so the channel doesn't reconnect.
     */
    internal fun keepOnLeaving(entry: LiveTvPipEntryPoint, from: String?, to: String?) {
        if (!goesOnInWindow(from, to)) return
        val playback = entry.liveTvPlayback()
        val (owner, key) = playback.guidePreview ?: return
        if (owner == entry.profileManager().activeProfileId.value && playback.state.value.channelKey == key) _active.value = true
    }

    internal fun end() { _active.value = false }
}

/** The phone's guide offers what it plays to the window, as the TV's guide and Sports do. Not from full screen, as there. */
@Composable
internal fun OfferToWindow(playback: LiveTvPlaybackController, state: LivePlaybackState, settings: LiveTvSettings, profile: Int) {
    val full by LiveTvFullscreen.active.collectAsState()
    val offered = state.channelKey?.takeIf {
        settings.keepLiveOnHome && settings.keepLiveInWindow && !full && state.catchupTitle == null && playback.sportsProbeChannel?.key == it
    }
    LaunchedEffect(offered, profile) { playback.guidePreview = offered?.let { profile to it } }
}

/** Whether a channel left behind on page [from] plays on over page [to]: not over a player, or where channels play anyway. */
internal fun goesOnInWindow(from: String?, to: String?): Boolean =
    (from == Screen.LiveTv.route || from == Screen.Sports.route) && to != null && to != from && !to.startsWith("player") &&
        to !in CHANNEL_PAGES && to != Screen.ProfileSelection.route

private val CHANNEL_PAGES = setOf(
    Screen.LiveTv.route, Screen.Sports.route, Screen.LiveTvPlayer.route, Screen.LiveTvMultiview.route, Screen.SportsMultiview.route
)

@EntryPoint
@InstallIn(SingletonComponent::class)
interface LiveTvPipEntryPoint {
    fun liveTvPlayback(): LiveTvPlaybackController
    fun liveTvPreferences(): com.nuvio.tv.livetv.data.LiveTvPreferences
    fun profileManager(): ProfileManager
}

/** The channel in the window. */
internal class LiveTvPipSession(val entry: LiveTvPipEntryPoint, val state: LivePlaybackState) {
    fun togglePause() = entry.liveTvPlayback().togglePause()

    fun close() {
        entry.liveTvPlayback().stop()
        LiveTvPip.end()
    }
}

/**
 * The channel to show in the window, or null. Keeps the shared player alive while there is one, and ends when another
 * screen takes the picture (the guide, Sports' video window, the search preview) or the channel stops (the sleep
 * timer, a film opening). Another profile's channel never carries over.
 */
@Composable
internal fun rememberLiveTvPip(): LiveTvPipSession? {
    val active by LiveTvPip.active.collectAsState()
    if (!active) return null
    val context = LocalContext.current
    val entry = remember {
        EntryPointAccessors.fromApplication(context.applicationContext, LiveTvPipEntryPoint::class.java)
    }
    val playback = entry.liveTvPlayback()
    val state by playback.state.collectAsState()
    // Full screen has let go of the picture.
    var ours by remember { mutableStateOf(false) }
    DisposableEffect(playback) {
        playback.attach()
        onDispose { playback.detach() }
    }
    LaunchedEffect(playback) {
        playback.attachments.first { it == 1 }
        ours = true
        playback.attachments.first { it > 1 }
        LiveTvPip.end()
    }
    LaunchedEffect(playback) {
        playback.state.first { it.channelKey == null }
        LiveTvPip.end()
    }
    LaunchedEffect(playback) {
        entry.profileManager().activeProfileId.drop(1).first()
        playback.stop()
        LiveTvPip.end()
    }
    return if (ours) LiveTvPipSession(entry, state) else null
}

/** The channel's picture, filling the window; what's wrong when it can't play. */
@Composable
internal fun BoxScope.LiveTvPipPicture(session: LiveTvPipSession) {
    val playback = session.entry.liveTvPlayback()
    val settings by session.entry.liveTvPreferences().settings.collectAsState(null)
    KeepScreenAwake((session.state.isPlaying || session.state.isBuffering) && !session.state.userPaused)
    // A texture, not a surface: it can sit over Home's own trailers and have round corners.
    LivePlayerSurface(
        player = playback.player,
        subtitleAppearance = settings?.subtitleAppearance ?: LiveSubtitleAppearance(),
        modifier = Modifier.fillMaxSize(),
        useSurfaceView = false,
        onAttached = { playback.onSurfaceAttached() }
    )
    session.state.error?.let { reason ->
        Text(
            reason,
            style = MaterialTheme.typography.bodySmall,
            color = NuvioTheme.colors.TextPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier.align(Alignment.Center).padding(NuvioTheme.spacing.md)
        )
    }
}
