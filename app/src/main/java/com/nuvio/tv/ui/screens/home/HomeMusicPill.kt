package com.nuvio.tv.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuvio.tv.music.MusicArtwork
import com.nuvio.tv.music.MusicPalette
import com.nuvio.tv.music.MusicPlayer
import com.nuvio.tv.music.MusicPlayingIndicator

/**
 * Launcher: the Music "now playing" pill on Home, under the Notifications, Settings and time bar.
 * Display only: it shows the song and artist while music is loaded, takes no focus and opens nothing, so
 * Home stays Home. Fork file; `LauncherHomeOverlays` makes the one call.
 */
@Composable
fun BoxScope.HomeMusicPill() {
    val playback by MusicPlayer.state.collectAsStateWithLifecycle()
    val song = playback.song ?: return
    Row(
        modifier = Modifier
            .align(Alignment.TopEnd)
            // Below the top bar (28dp from the top, ~36dp tall), same right edge.
            .padding(end = 48.dp, top = 72.dp)
            .width(185.dp)
            .height(32.dp)
            .clip(RoundedCornerShape(50))
            .background(MusicPalette.surface)
            .border(1.dp, MusicPalette.border, RoundedCornerShape(50))
            .padding(start = 5.dp, end = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MusicArtwork(
            url = song.thumbnailUrl,
            modifier = Modifier.size(23.dp),
            cornerRadius = 12.dp,
            iconSize = 10.dp,
            artworkPx = 180
        )
        Spacer(Modifier.width(6.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = song.title,
                color = MusicPalette.text,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = song.artist,
                color = MusicPalette.textSecondary,
                fontSize = 7.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        MusicPlayingIndicator(playing = playback.isPlaying, modifier = Modifier.width(13.dp))
    }
}
