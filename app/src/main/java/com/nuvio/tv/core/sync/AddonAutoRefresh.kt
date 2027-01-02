package com.nuvio.tv.core.sync

import android.os.SystemClock
import com.nuvio.tv.core.launcher.LauncherInFront
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged

private const val CHECK_EVERY_MS = 60_000L
private const val HOUR_MS = 60 * 60 * 1000L

/**
 * Calls [refresh] every [hours] hours (0: never), for a launcher that stays open for days and so never gets the
 * refresh a cold start gives. One that comes due behind another app waits until the launcher is back. Time is
 * counted by the clock that runs on while the TV sleeps, which [delay]'s doesn't.
 */
internal suspend fun autoRefreshAddons(
    hours: Flow<Int>,
    now: () -> Long = SystemClock::elapsedRealtime,
    awaitInFront: suspend () -> Unit = LauncherInFront::await,
    refresh: suspend () -> Unit
) {
    var last = now()
    hours.distinctUntilChanged().collectLatest { every ->
        if (every <= 0) return@collectLatest
        while (true) {
            delay(CHECK_EVERY_MS)
            if (now() - last < every * HOUR_MS) continue
            awaitInFront()
            last = now()
            refresh()
        }
    }
}
