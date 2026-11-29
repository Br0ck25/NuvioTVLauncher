package com.nuvio.tv.ui.screens.home

import android.content.Context
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuvio.tv.music.MusicPlaybackService
import com.nuvio.tv.music.MusicPlayer
import com.nuvio.tv.music.NowPlayingChip

/**
 * Launcher: the Music "now playing" pill on Home, under the Notifications, Settings and time bar.
 * Shown only while a song is loaded. OK opens the Music page; a long press stops and clears the music,
 * the same as the pill on the Music page. Fork file; `LauncherHomeOverlays` makes the one call.
 */
@Composable
fun BoxScope.HomeMusicPill(onOpenMusic: () -> Unit) {
    val playback by MusicPlayer.state.collectAsStateWithLifecycle()
    if (playback.song == null) return
    val context: Context = LocalContext.current
    NowPlayingChip(
        playback = playback,
        onClick = onOpenMusic,
        onLongClick = { MusicPlaybackService.stopAndClear(context) },
        // Below the top bar (28dp from the top, ~36dp tall), same right edge.
        modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(end = 48.dp, top = 72.dp)
    )
}
