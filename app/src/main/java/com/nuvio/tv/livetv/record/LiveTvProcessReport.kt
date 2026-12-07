package com.nuvio.tv.livetv.record

import android.app.ActivityManager
import android.app.Application
import android.content.ComponentCallbacks2
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import com.nuvio.tv.livetv.model.LiveTvLoadReport
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * What the debug report needs to tell a recording that stopped because Android ended the app from
 * one that stopped for some other reason: why the previous app process died, and memory pressure
 * while this one runs. The report's log is kept in memory, so these lines are written at start-up.
 */
internal object LiveTvProcessReport {

    fun start(app: Application) {
        logPreviousExits(app)
        app.registerComponentCallbacks(object : ComponentCallbacks2 {
            override fun onTrimMemory(level: Int) {
                LiveTvLoadReport.add("Memory trim: ${trimName(level)} ($level)")
            }

            override fun onLowMemory() {
                LiveTvLoadReport.add("Low memory warning from the system")
            }

            override fun onConfigurationChanged(newConfig: Configuration) = Unit
        })
    }

    private fun logPreviousExits(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            LiveTvLoadReport.add("Previous exits: not recorded before Android 11")
            return
        }
        runCatching {
            val am = context.getSystemService(ActivityManager::class.java)
            if (am == null) {
                LiveTvLoadReport.add("Previous exits: activity manager unavailable")
                return
            }
            val exits = am.getHistoricalProcessExitReasons(context.packageName, 0, 5)
            if (exits.isEmpty()) LiveTvLoadReport.add("Previous exits: none recorded")
            exits.forEach { exit ->
                val description = exit.description?.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty()
                LiveTvLoadReport.add(
                    "Previous exit: ${exitName(exit.reason)} (${exit.reason}), " +
                        "at ${formatTime(exit.timestamp)}$description"
                )
            }
        }.onFailure {
            LiveTvLoadReport.add("Previous exits couldn't be read: ${it.javaClass.simpleName}")
        }
    }

    private fun formatTime(millis: Long): String =
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(millis))

    // The numbers are ApplicationExitInfo's reasons; written out here so older Android versions still compile.
    private fun exitName(reason: Int): String = when (reason) {
        0 -> "unknown"
        1 -> "app exited itself"
        2 -> "signalled"
        3 -> "low memory kill"
        4 -> "crash"
        5 -> "native crash"
        6 -> "not responding"
        7 -> "initialization failure"
        8 -> "permission change"
        9 -> "excessive resource use"
        10 -> "user requested"
        11 -> "dependency died"
        12 -> "other"
        13 -> "frozen"
        14 -> "package updated"
        15 -> "package state change"
        16 -> "user stopped (force stop)"
        else -> "reason $reason"
    }

    private fun trimName(level: Int): String = when (level) {
        ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN -> "app left the screen"
        ComponentCallbacks2.TRIM_MEMORY_RUNNING_MODERATE -> "running, memory moderate"
        ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW -> "running, memory low"
        ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL -> "running, memory critical"
        ComponentCallbacks2.TRIM_MEMORY_BACKGROUND -> "in background"
        ComponentCallbacks2.TRIM_MEMORY_MODERATE -> "background, memory moderate"
        ComponentCallbacks2.TRIM_MEMORY_COMPLETE -> "background, memory critical"
        else -> "level $level"
    }
}
