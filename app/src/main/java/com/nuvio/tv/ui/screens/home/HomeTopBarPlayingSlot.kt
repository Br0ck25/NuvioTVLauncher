package com.nuvio.tv.ui.screens.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Icon
import com.nuvio.tv.core.media.NowPlaying
import com.nuvio.tv.livetv.sports.SportsEvent
import kotlinx.coroutines.delay

/**
 * Launcher: the top bar's first spot holds Now Playing and the followed teams' score (HomeSportsCard) like a small
 * vertical carousel. With only one of them it simply shows. With both, Now Playing shows with a small up arrow; Up
 * slides the score in (with a down arrow), Down slides Now Playing back. A live score change brings the score in for a
 * few seconds, unless the remote is on this spot.
 */
@Composable
fun HomeTopBarPlayingSlot() {
    val context = LocalContext.current
    val sports = rememberHomeSportsState()
    val cardOn by remember { com.nuvio.tv.launcher.LauncherNowPlayingSettings.cardOnHome(context) }.collectAsStateWithLifecycle()
    val playing by NowPlaying.card.collectAsStateWithLifecycle()
    val nowShown = playing != null && cardOn
    val openGame = com.nuvio.tv.livetv.home.LocalLiveTvHomeActions.current.openGame

    var upShown by remember { mutableStateOf(false) }
    var flashing by remember { mutableStateOf(false) }
    var slotFocused by remember { mutableStateOf(false) }
    // After a held OK dismisses the game, the card stays until OK is let go (or the release would press what's next).
    var releasing by remember { mutableStateOf(false) }
    var lastGame by remember { mutableStateOf<SportsEvent?>(null) }
    LaunchedEffect(sports.game, releasing) { if (sports.game != null && !releasing) lastGame = sports.game }

    LaunchedEffect(sports.scoreChanges) {
        if (sports.scoreChanges == 0 || slotFocused) return@LaunchedEffect
        flashing = true
        delay(FLASH_MS)
        flashing = false
    }
    LaunchedEffect(releasing) {
        if (releasing) {
            delay(8_000) // safety: never keep the card for good
            releasing = false
        }
    }
    val game = if (releasing) lastGame else sports.game
    LaunchedEffect(game == null) { if (game == null) upShown = false }
    val showSports = game != null && (!nowShown || upShown || flashing)

    val sportsFocus = remember { FocusRequester() }
    val playingFocus = remember { FocusRequester() }
    // The remote stays on this spot when it switches.
    LaunchedEffect(showSports) {
        if (!slotFocused) return@LaunchedEffect
        withFrameNanos { }
        runCatching { if (showSports) sportsFocus.requestFocus() else playingFocus.requestFocus() }
    }

    Box(
        modifier = Modifier
            .onFocusChanged { slotFocused = it.hasFocus }
            .onPreviewKeyEvent { event ->
                val ok = event.key == Key.DirectionCenter || event.key == Key.Enter || event.key == Key.NumPadEnter
                if (releasing && ok && event.type == KeyEventType.KeyUp) releasing = false
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when {
                    event.key == Key.DirectionUp && nowShown && game != null && !showSports -> { upShown = true; true }
                    event.key == Key.DirectionDown && nowShown && showSports -> { upShown = false; flashing = false; true }
                    else -> false
                }
            }
    ) {
        AnimatedContent(
            targetState = showSports,
            transitionSpec = {
                // Subtle: a short slide (a third of the card) with a fade. The score comes from above.
                val dir = if (targetState) -1 else 1
                (slideInVertically(tween(260)) { dir * it / 3 } + fadeIn(tween(260)))
                    .togetherWith(slideOutVertically(tween(200)) { -dir * it / 3 } + fadeOut(tween(200)))
                    .using(SizeTransform(clip = false))
            },
            contentAlignment = Alignment.CenterEnd,
            label = "topBarPlayingSlot"
        ) { sportsShown ->
            val shown = (if (releasing) null else sports.game) ?: lastGame
            if (sportsShown && shown != null) {
                HomeSportsCardBody(
                    ev = shown,
                    focusRequester = sportsFocus,
                    onOpen = { openGame(shown.id) },
                    onDismiss = {
                        releasing = true
                        upShown = false
                        HomeSportsScores.dismiss(context, homeDismissKey(shown))
                    }
                )
            } else {
                HomeNowPlayingCard(focusRequester = playingFocus)
            }
        }
        // Which way the other card is: a small arrow above Now Playing, below the score.
        if (nowShown && game != null) {
            Icon(
                imageVector = if (showSports) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowUp,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.55f),
                modifier = Modifier
                    .size(14.dp)
                    .align(if (showSports) Alignment.BottomCenter else Alignment.TopCenter)
                    .offset(y = if (showSports) 13.dp else (-13).dp)
            )
        }
    }
}

private const val FLASH_MS = 6_000L
