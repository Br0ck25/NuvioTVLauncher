package com.nuvio.tv.livetv.data

import android.content.Context
import android.util.Log
import com.nuvio.tv.R
import com.nuvio.tv.core.util.withAppLocale
import com.nuvio.tv.livetv.model.LiveTvLoadReport as LIVE_REPORT
import com.nuvio.tv.livetv.record.LiveTvNotice
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.withLock

import com.nuvio.tv.livetv.data.LiveTvRepository.Companion.HOUR
import com.nuvio.tv.livetv.data.LiveTvRepository.Companion.TAG

internal suspend fun LiveTvRepository.refreshInternal(
    forcePlaylists: Boolean,
    forceEpg: Boolean,
    forceIds: Set<String> = emptySet(),
    quiet: Boolean = false
): Unit {
    val automatic = !forcePlaylists && !forceEpg && forceIds.isEmpty()
    if (!automatic) {
        // An update you asked for (Update now, a new playlist…) doesn't queue up behind an
        // automatic check that's waiting for Nuvio's player to close: that check stops
        // waiting and finishes now. (It could wait for hours, and "Update now" did nothing.)
        manualQueued.value = true
        if (mutex.isLocked) LIVE_REPORT.add("Update asked for: finishing the update already running first")
    }
    mutex.withLock { refreshLocked(forcePlaylists, forceEpg, forceIds, automatic, quiet) }
}

internal suspend fun LiveTvRepository.refreshLocked(
    forcePlaylists: Boolean,
    forceEpg: Boolean,
    forceIds: Set<String>,
    automatic: Boolean,
    quiet: Boolean = false
) {
    if (!automatic) manualQueued.value = false
    val t0Update = System.currentTimeMillis()
    LIVE_REPORT.add(if (automatic) "Update check started" else "Update started")
    // A scheduled check works without a pill; an update you asked for (or a new playlist) shows it.
    routineRun = automatic || quiet
    runCatching { sweepStrayTempFiles() }.onFailure { Log.w(TAG, "Temp file sweep failed", it) }
    try { refreshBody(forcePlaylists, forceEpg, forceIds, automatic) }
    finally {
        routineRun = false
        if (automatic) lastAutoCheckAt = System.currentTimeMillis()
        LIVE_REPORT.add("Update finished in ${(System.currentTimeMillis() - t0Update) / 1000} s")
    }
    runCatching { sweepLeftoverFiles() }.onFailure { Log.w(TAG, "Leftover file sweep failed", it) }
}

/**
 * Deletes saved guide and playlist files no source uses any more. A playlist's built-in
 * guide is saved under a name made from its web address, so removing the playlist, or the
 * provider changing that address (a new domain, a new login), left the old file behind for
 * good. Guides are often 50–200 MB, and a box with little storage left slows right down.
 * Only files untouched for two weeks go, so a guide that's just turned off for a while, or
 * a source being added right now, is left alone (one turned back on is downloaded again).
 */
internal suspend fun LiveTvRepository.sweepLeftoverFiles() {
    val now = System.currentTimeMillis()
    val oldEnough = now - 14L * 24 * HOUR
    // Files are named by the id made file-safe (see fileNameForId), so the names kept are those.
    val guideIds = collectEpgTargets().mapTo(HashSet()) { fileNameForId(it.fileId) }
    prefs.currentEpgSources().forEach { guideIds += fileNameForId(it.id) }
    val playlistIds = prefs.currentPlaylists().mapTo(HashSet()) { fileNameForId(it.id) }
    var freed = 0L
    var count = 0
    fun sweep(dir: File, idOf: (String) -> String, keep: Set<String>) {
        dir.listFiles()?.forEach { f ->
            if (!f.isFile || f.lastModified() > oldEnough) return@forEach
            if (idOf(f.name) in keep) return@forEach
            val size = f.length()
            if (f.delete()) { freed += size; count++ }
        }
    }
    sweep(epgDir, { it.substringBefore(".xml").substringBefore(".tmp") }, guideIds)
    // A playlist's ".m3u", and its ".groups" (Xtream group order) and ".addonguide" (add-on list) beside it.
    sweep(playlistDir, { name ->
        val n = name.removeSuffix(".tmp")
        listOf(".m3u", ".groups", ".addonguide").firstOrNull { n.contains(it) }?.let { n.substringBefore(it) } ?: n
    }, playlistIds)
    if (count > 0) LIVE_REPORT.add("Cleanup: deleted $count saved guide/playlist files no source uses (${freed / (1024 * 1024)} MB freed)")
}

/**
 * Half-written download files (".tmp") left by an update that was cut off when the app was
 * closed or the box lost power. A big guide's can be 100 MB or more, and on a box that is
 * nearly full that space is what the next update needs. Only ones untouched for an hour go,
 * so nothing being written right now is touched.
 */
internal fun LiveTvRepository.sweepStrayTempFiles() {
    val cutoff = System.currentTimeMillis() - HOUR
    var freed = 0L
    var count = 0
    listOf(epgDir, playlistDir, baseDir).forEach { dir ->
        dir.listFiles()?.forEach { f ->
            if (!f.isFile || !f.name.endsWith(".tmp") || f.lastModified() > cutoff) return@forEach
            val size = f.length()
            if (f.delete()) { freed += size; count++ }
        }
    }
    if (count > 0) LIVE_REPORT.add("Cleanup: deleted $count unfinished download file(s) from an update that was cut off (${freed / (1024 * 1024)} MB freed)")
}

internal suspend fun LiveTvRepository.refreshBody(
    forcePlaylists: Boolean,
    forceEpg: Boolean,
    forceIds: Set<String>,
    automatic: Boolean
) {
    val settings = prefs.currentSettings()
    val now = System.currentTimeMillis()
    val playlists = prefs.currentPlaylists().filter { it.liveEnabled }
    var changed = false
    // Playlists downloaded for the first time (just added): the channel list is still read
    // from every saved playlist, but the message only names these.
    val newlyAdded = ArrayList<String>()
    // Automatic checks wait while a movie or episode is playing in Nuvio's player (unless
    // an update you asked for is waiting behind this one).
    suspend fun outOfTheWay() {
        if (!automatic || !(BackgroundWork.nuvioPlaying.value || BackgroundWork.liveHold.value) || manualQueued.value) return
        LIVE_REPORT.add("Update check waiting while a channel is playing full screen or Nuvio's player is open")
        kotlinx.coroutines.flow.combine(BackgroundWork.nuvioPlaying, BackgroundWork.liveHold, manualQueued) { playing, hold, manual -> (!playing && !hold) || manual }
            .first { it }
    }

    for (pl in playlists) {
        outOfTheWay()
        val file = playlistFile(pl.id)
        val stale = !file.exists() ||
            now - file.lastModified() > settings.playlistRefreshHours.coerceAtLeast(1) * HOUR
        if (forcePlaylists || stale || pl.id in forceIds) {
            LIVE_REPORT.add("Checking playlist \"${pl.name}\" for updates")
            setStatus(loading = true, message = statusText(R.string.iptv_repository_status_updating_playlist, pl.name))
            val before = if (file.exists()) file.length() to file.lastModified() else null
            val result = runCatching {
                if (pl.hasCatalog || pl.isAddon) {
                    val old = if (file.exists()) File(file.parentFile, file.name + ".prev").also { file.copyTo(it, overwrite = true) } else null
                    when {
                        pl.isAddon -> downloadAddonList(pl, file)
                        pl.isStalker -> downloadStalker(pl, file)
                        else -> downloadXtream(pl, file)
                    }
                    // Xtream lists are rebuilt each time: unchanged if identical to before.
                    val unchanged = old != null && sameDecoded(old, file)
                    old?.delete()
                    if (!unchanged) markChanged(file)
                    LIVE_REPORT.add(if (unchanged) "Playlist \"${pl.name}\": no changes" else "Playlist \"${pl.name}\": new content")
                    !unchanged
                } else downloadM3u(pl, file, full = forcePlaylists || pl.id in forceIds)
            }
            // M3U links from Xtream providers (get.php with a login): the account's details.
            if (!pl.hasCatalog && !pl.isAddon) refreshM3uAccount(pl)
            val err = result.exceptionOrNull()?.let { e ->
                if (pl.isStalker) com.nuvio.tv.livetv.stalker.StalkerGateway.safeUpdateError(e) else when (e) {
                    is java.net.UnknownHostException -> "Couldn't find the provider's server (${e.message?.substringAfter("\"")?.substringBefore("\"") ?: "address"}). Check the address, your internet, or try again later."
                    is java.net.SocketTimeoutException -> "The provider took too long to answer (timeout). It may be busy; try again later."
                    else -> e.message ?: e.javaClass.simpleName
                }
            }
            prefs.updatePlaylists { list ->
                list.map {
                    if (it.id == pl.id) it.copy(lastUpdatedMs = if (err == null) now else it.lastUpdatedMs, lastError = err) else it
                }
            }
            if (err != null) {
                LiveTvNotice.show(statusText(R.string.iptv_repository_status_playlist_update_failed, pl.name, if (pl.isStalker || pl.isAddon) err else result.exceptionOrNull()?.let { playlistNoticeError(it) }.orEmpty()))
                Log.w(TAG, "Playlist ${pl.name} failed: $err")
                LIVE_REPORT.add("Playlist \"${pl.name}\" failed: $err" + if (pl.isXtream) " (Xtream login: server ${if (pl.xtreamServer.isBlank()) "missing" else "set"}, user ${if (pl.xtreamUsername.isBlank()) "missing" else "set"}, password ${if (pl.xtreamPassword.isBlank()) "missing" else "set"})" else "")
            }
            if (before == null && file.exists()) newlyAdded += pl.name
            if (result.getOrNull() == true || (before == null && file.exists())) changed = true
        } else if (!pl.hasCatalog && !pl.isAddon && pl.m3uLogin == null && !pl.vodInPlaylist && file.exists() && linkLoginChecked.add(pl.id)) {
            // Playlists saved before movies, series and logins were read from their links:
            // looked at once per start, so On Demand doesn't wait for the next playlist update.
            refreshM3uAccount(pl)
        }
    }

    // Build channels first so EPG matching knows which channels exist.
    if (changed || _channels.value.isEmpty()) {
        outOfTheWay()
        setStatus(loading = true, message = addingMessage(newlyAdded) ?: statusText(R.string.iptv_repository_status_reading_channels))
        buildChannels(addingMessage(newlyAdded))
        saveChannels() // so the next start uses it straight away
    }

    val epgTargets = collectEpgTargets()
    // Files saved by earlier versions, unzipped: zipped once (see download()).
    (epgTargets.map { epgFile(it.fileId) } + playlists.map { playlistFile(it.id) }).forEach { zipInPlace(it) }
    for (target in epgTargets) {
        outOfTheWay()
        val file = epgFile(target.fileId)
        val stale = !file.exists() ||
            now - file.lastModified() > settings.epgRefreshHours.coerceAtLeast(1) * HOUR
        // A playlist saved again (its login, user agent…): its own guide is downloaded again too.
        val forcedHere = target.sourceId in forceIds || target.playlistId in forceIds
        // A fill-in country guide checks the database's index on every refresh (a small file); its
        // data is only downloaded when the index shows it changed.
        if (forceEpg || stale || forcedHere || guideHoles || target.fallbackCountry != null || (target.sourceId == null && changed && !file.exists())) {
            setStatus(loading = true, message = statusText(R.string.iptv_repository_status_downloading_guide, target.name))
            LIVE_REPORT.add("Downloading guide \"${target.name}\" (user agent: ${target.userAgent.ifBlank { "app default" }})")
            val result = runCatching {
                if (target.url.startsWith("stalker:")) {
                    val source = playlists.firstOrNull { it.id == target.playlistId }
                        ?: throw com.nuvio.stalker.StalkerException(com.nuvio.stalker.StalkerError.STALE_SESSION)
                    downloadStalkerGuide(source, file, settings)
                } else if (target.url.startsWith("addon:")) {
                    val source = playlists.firstOrNull { it.id == target.playlistId }
                        ?: throw AddonChannels.AddonLinkException("This add-on list was removed.")
                    downloadAddonGuide(source, file, settings)
                } else downloadGuide(
                    target, file,
                    // Also whole when the guide has gone stale: a provider that keeps answering
                    // "not changed" to the short check left channels without listings overnight.
                    full = forceEpg || forcedHere || stale || guideHoles
                )
            }
            if (result.getOrNull() == true) changed = true
            val isStalkerGuide = target.url.startsWith("stalker:")
            val isAddonGuide = target.url.startsWith("addon:")
            val err = result.exceptionOrNull()?.let {
                if (isStalkerGuide) com.nuvio.tv.livetv.stalker.StalkerGateway.safeUpdateError(it) else it.message ?: it.javaClass.simpleName
            }
            if (target.sourceId != null) {
                prefs.updateEpgSources { list ->
                    list.map { if (it.id == target.sourceId) it.copy(lastUpdatedMs = if (err == null) now else it.lastUpdatedMs, lastError = err) else it }
                }
            }
            if (err != null) {
                LiveTvNotice.show(statusText(R.string.iptv_repository_status_guide_update_failed, target.name, if (isStalkerGuide || isAddonGuide) err else result.exceptionOrNull()?.let { plainDownloadError(it) }.orEmpty()))
                Log.w(TAG, "EPG ${target.name} failed: $err")
                LIVE_REPORT.add("Guide \"${target.name}\" failed: $err")
            }
        }
    }

    // A guide kept in the database fills in in the background (empty for a moment), so an
    // empty list then doesn't mean there's no guide: only re-match if something changed.
    // "Update guide now" always matches the guides again, even when the files came back
    // unchanged: a guide matched wrong or stored empty was otherwise kept until a file
    // changed, so pressing Update did nothing for it.
    if (changed || forceEpg || guideHoles || (_programs.value.isEmpty() && (!guideInDb || storedGuideEmpty))) {
        storedGuideEmpty = false
        guideHoles = false
        outOfTheWay()
        setStatus(loading = true, message = statusText(R.string.iptv_repository_status_matching_data))
        // An update you asked for by hand reads every guide file again, whatever is stored.
        buildPrograms(settings, epgTargets, forceRead = forceEpg)
    }
    _status.value = LiveTvStatus(loading = false, loadedOnce = true)
}

internal suspend fun LiveTvRepository.rebuildLocked() {
    // Reading the saved channels and guide takes a second or two and changes nothing, so no
    // "Loading channels…" bubble for it (people took it for a full reload every time). The
    // bubble only shows if the playlists really have to be read again.
    setStatus(loading = true, message = null, quiet = true)
    // The channel list as it was last read, when no playlist has changed since: Live TV
    // (Favorites included) appears straight away instead of re-reading every playlist file.
    var t0 = System.currentTimeMillis()
    // The stored guide is read at the same time as the channel list (it only has to be
    // checked against the channels afterwards), so the two waits overlap.
    val guidePreRead = scope.async(Dispatchers.IO) { preReadGuide() }
    try {
    val savedUsed = loadSavedChannels()
    // The saved list was out of date but is on screen anyway (see loadSavedChannels).
    val shownOutdated = !savedUsed && _channels.value.isNotEmpty()
    // Channels are already there: bringing them and the guide up to date isn't announced.
    // (Only a first setup, with nothing to show yet, says what it's doing.)
    if (savedUsed || shownOutdated) routineRun = true
    var guideShown = false
    val pre = if (shownOutdated) guidePreRead.await() else null
    if (pre?.fingerprint != null) {
        // The stored guide too, as it was, while the changed playlists are read again.
        guideShown = showStoredGuide(pre, checkGaps = false, targets = emptyList())
        if (guideShown) LIVE_REPORT.add("Saved channels and stored guide shown while the channel list is brought up to date")
    }
    if (!savedUsed) {
        // No bubble here: buildChannels says so itself for each playlist it has to read.
        buildChannels()
        saveChannels()
        LIVE_REPORT.add("Channel list updated: ${_channels.value.size} in ${System.currentTimeMillis() - t0} ms")
    } else {
        LIVE_REPORT.add("Saved channel list used: ${_channels.value.size} channels in ${System.currentTimeMillis() - t0} ms")
        carryOverRenamedChannels(null, _channels.value)
    }
    val targets = collectEpgTargets()
    val settings = prefs.currentSettings()
    // The guide as it was last matched, if nothing it depends on has changed: the guide
    // fills in straight away instead of re-reading every guide file at each start.
    t0 = System.currentTimeMillis()
    if (!loadGuideFromDb(settings, targets, guidePreRead.await(), alreadyShown = guideShown)) {
        if (dropRemovedPlaylistsFromGuide(settings, targets)) {
            LIVE_REPORT.add("Guide kept: turned-off playlists' channels taken out in ${System.currentTimeMillis() - t0} ms")
        } else {
            buildPrograms(settings, targets)
            LIVE_REPORT.add("Guide re-read from guide files in ${System.currentTimeMillis() - t0} ms")
        }
    } else {
        LIVE_REPORT.add("Stored guide used: ${_programs.value.size} channels with listings in ${System.currentTimeMillis() - t0} ms")
    }
    } finally { routineRun = false }
    _status.value = LiveTvStatus(loading = false, loadedOnce = true)
}

internal fun LiveTvRepository.setStatus(loading: Boolean, message: String?, quiet: Boolean = false, loud: Boolean = false) {
    _status.value = _status.value.copy(loading = loading, message = message, quiet = quiet, silent = routineRun && !loud)
}

/** Resolve UI text at emission, against the app setting rather than the system locale. */
internal fun LiveTvRepository.statusText(id: Int, vararg args: Any): String =
    context.withAppLocale().getString(id, *args)

internal fun LiveTvRepository.readingChannelsMessage(name: String, current: Int, total: Int): String =
    if (total > 1) statusText(R.string.iptv_repository_status_reading_channels_from_numbered, name, current, total)
    else statusText(R.string.iptv_repository_status_reading_channels_from, name)

internal fun LiveTvRepository.readingGuideMessage(name: String, current: Int = 1, total: Int = 1, percent: Long? = null): String {
    val localized = context.withAppLocale()
    return when {
        percent != null && total > 1 -> localized.getString(R.string.iptv_repository_status_reading_guide_progress_numbered, name, current, total, percent)
        percent != null -> localized.getString(R.string.iptv_repository_status_reading_guide_progress, name, percent)
        total > 1 -> localized.getString(R.string.iptv_repository_status_reading_guide_numbered, name, current, total)
        else -> localized.getString(R.string.iptv_repository_status_reading_guide, name)
    }
}

internal fun LiveTvRepository.matchingGuideMessage(name: String, current: Int, total: Int): String =
    if (total > 1) statusText(R.string.iptv_repository_status_matching_guide_numbered, name, current, total)
    else statusText(R.string.iptv_repository_status_matching_guide, name)

internal fun LiveTvRepository.downloadProgressMessage(label: (Context) -> String, read: Long, total: Long?): String {
    val localized = context.withAppLocale()
    return if (total != null) localized.getString(R.string.iptv_repository_status_download_progress_total,
        label(localized), statusSizeLabel(localized, read), statusSizeLabel(localized, total))
    else localized.getString(R.string.iptv_repository_status_download_progress,
        label(localized), statusSizeLabel(localized, read))
}

/** UI-only sizes: leave [sizeLabel] unchanged for logs and reports. */
internal fun LiveTvRepository.statusSizeLabel(localized: Context, bytes: Long): String = when {
    bytes >= 1024L * 1024 * 1024 -> localized.getString(R.string.iptv_repository_status_size_gb, bytes / (1024.0 * 1024 * 1024))
    bytes >= 1024L * 1024 -> localized.getString(R.string.iptv_repository_status_size_mb, bytes / (1024.0 * 1024))
    else -> localized.getString(R.string.iptv_repository_status_size_kb, bytes / 1024)
}

/** The detailed notice only; the persisted/diagnostic error above stays unchanged. */
internal fun LiveTvRepository.playlistNoticeError(e: Throwable): String = when (e) {
    is java.net.UnknownHostException -> statusText(R.string.iptv_repository_status_unknown_host_address,
        e.message?.substringAfter("\"")?.substringBefore("\"") ?: statusText(R.string.iptv_repository_status_address))
    is java.net.SocketTimeoutException -> statusText(R.string.iptv_repository_status_provider_timeout)
    else -> e.message ?: e.javaClass.simpleName
}

/** What went wrong with a download, in plain words (for the pill). */
internal fun LiveTvRepository.plainDownloadError(e: Throwable): String = when {
    isStorageFull(e) -> statusText(R.string.iptv_repository_status_storage_full_short)
    else -> plainNetworkError(e)
}

internal fun LiveTvRepository.plainNetworkError(e: Throwable): String = when (e) {
    is java.net.UnknownHostException -> statusText(R.string.iptv_repository_status_unknown_host_short)
    is java.net.SocketTimeoutException -> statusText(R.string.iptv_repository_status_timeout_short)
    else -> e.message?.takeIf { it.isNotBlank() } ?: statusText(R.string.iptv_repository_status_generic_error)
}

/** The device ran out of storage (the database or a file couldn't be written). */
internal fun LiveTvRepository.isStorageFull(e: Throwable): Boolean {
    var t: Throwable? = e
    var depth = 0
    while (t != null && depth++ < 8) {
        if (t is android.database.sqlite.SQLiteFullException) return true
        val m = t.message.orEmpty()
        if ("ENOSPC" in m || "No space left" in m || "SQLITE_FULL" in m || "database or disk is full" in m) return true
        t = t.cause
    }
    return false
}
