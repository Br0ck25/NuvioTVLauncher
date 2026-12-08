package com.nuvio.tv.music

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * Music is playing or loading. Only this answer, not the player's whole state: that changes several times a second
 * with the play position, and read where the screensaver is wired it redrew the app's frame each time.
 */
@Composable
fun rememberMusicActive(): Boolean {
    val active = remember {
        MusicPlayer.state.map { it.isPlaying || it.isBuffering }.distinctUntilChanged()
    }
    return active.collectAsState(initial = MusicPlayer.state.value.let { it.isPlaying || it.isBuffering }).value
}
