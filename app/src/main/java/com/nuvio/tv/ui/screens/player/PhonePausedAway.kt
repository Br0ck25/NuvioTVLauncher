package com.nuvio.tv.ui.screens.player

import android.os.SystemClock
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Away this long, a paused nuTube video gives up its player: a phone freezes the app soon after. */
internal const val PAUSED_AWAY_MS = 5_000L

/**
 * A phone left with a nuTube video paused: another app can take its decoder while Android has Nuvio frozen, and the
 * video then played on black and silent. It gives up its player, and comes back paused at the same place.
 */
internal fun PlayerRuntimeController.releaseWhenAway(nowMs: Long = SystemClock.elapsedRealtime()) {
    if (nuTubeVideoId() == null) return
    leftPausedAtMs = nowMs
    standbyReleaseJob?.cancel()
    standbyReleaseJob = scope.launch {
        delay(PAUSED_AWAY_MS)
        if (isInBackground && !isUsingMpvEngine() && !pendingBackgroundCrashRecovery) freePlayerUntilReturn()
    }
}

/** Back in front. Frozen before [releaseWhenAway] got to it, the player is given up now, before it is played again. */
internal fun PlayerRuntimeController.releaseIfWasAway(nowMs: Long = SystemClock.elapsedRealtime()) {
    val left = leftPausedAtMs
    leftPausedAtMs = 0L
    if (left > 0L && nowMs - left >= PAUSED_AWAY_MS && !isUsingMpvEngine() && !pendingBackgroundCrashRecovery) freePlayerUntilReturn()
}
