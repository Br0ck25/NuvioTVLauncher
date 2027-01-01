package com.nuvio.tv.livetv.sports

import java.io.File
import java.io.IOException

/**
 * A league's teams: from [file] while it is newer than [keepMs], otherwise from [download], and from an older [file]
 * when that fails. Only an answer with teams in it is saved: a bad one used to be kept for a week, and the league then
 * had "no teams" all that time. Throws [IOException] when there is no list to show; empty means the league has none.
 */
internal fun loadTeamList(file: File, keepMs: Long, now: Long, download: () -> String, parse: (String) -> List<TeamInfo>): List<TeamInfo> {
    fun saved() = runCatching { parse(file.readText()) }.getOrNull()?.takeIf { it.isNotEmpty() }
    if (file.exists() && now - file.lastModified() < keepMs) saved()?.let { return it }
    return try {
        val raw = download()
        parse(raw).also { if (it.isNotEmpty()) runCatching { file.writeText(raw) } }
    } catch (e: Exception) {
        saved() ?: throw IOException("Couldn't load the teams", e)
    }
}
