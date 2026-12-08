package com.nuvio.tv.livetv.data

import android.util.Log
import com.nuvio.tv.R
import com.nuvio.tv.livetv.model.EpgAssignment
import com.nuvio.tv.livetv.model.EpgChannelEntry
import com.nuvio.tv.livetv.model.EpgProgram
import com.nuvio.tv.livetv.model.EpgSourceChannels
import com.nuvio.tv.livetv.model.LiveChannel
import com.nuvio.tv.livetv.model.LiveTvLoadReport as LIVE_REPORT
import com.nuvio.tv.livetv.model.LiveTvSettings
import com.nuvio.tv.livetv.record.LiveTvNotice
import java.io.File
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

import com.nuvio.tv.livetv.data.LiveTvRepository.Companion.HOUR
import com.nuvio.tv.livetv.data.LiveTvRepository.Companion.PLACEHOLDER_TITLES
import com.nuvio.tv.livetv.data.LiveTvRepository.Companion.REUSE_MAX_AGE_MS
import com.nuvio.tv.livetv.data.LiveTvRepository.Companion.TAG
import com.nuvio.tv.livetv.data.LiveTvRepository.Companion.guideCountry
import com.nuvio.tv.livetv.data.LiveTvRepository.Companion.guideReadCollapsed
import com.nuvio.tv.livetv.data.LiveTvRepository.Companion.idName
import com.nuvio.tv.livetv.data.LiveTvRepository.Companion.normalize
import com.nuvio.tv.livetv.data.LiveTvRepository.Companion.sameCountry
import com.nuvio.tv.livetv.data.LiveTvRepository.EpgTarget

internal suspend fun LiveTvRepository.buildPrograms(settings: LiveTvSettings, targets: List<EpgTarget>, forceRead: Boolean = false) {
    val t0 = System.currentTimeMillis()
    guideSkippedForMemory = false
    BackgroundWork.guideBuilding.value = true
    try { BackgroundWork.heavy { buildProgramsInner(settings, targets, forceRead) } } finally { BackgroundWork.guideBuilding.value = false }
    LIVE_REPORT.add("Guide matched and stored: ${_programs.value.size} channels in ${System.currentTimeMillis() - t0} ms")
    if (guideSkippedForMemory) scheduleSkippedGuideRetry()
}

/**
 * Tries the left-out guide again a little later, quietly, instead of waiting for the next
 * scheduled update: memory is usually free again once the update that ran short has finished.
 * Waits while something plays and while other heavy work runs; gives up after three tries.
 */
internal fun LiveTvRepository.scheduleSkippedGuideRetry() {
    if (skippedGuideRetry?.isActive == true) return
    skippedGuideRetry = scope.launch(BackgroundWork.quietUpdate) {
        var tries = 0
        while (guideSkippedForMemory && tries++ < 3) {
            delay(2 * 60_000L)
            BackgroundWork.awaitIdle()
            BackgroundWork.awaitNoHeavy()
            mutex.withLock {
                if (!guideSkippedForMemory) return@withLock
                LIVE_REPORT.add("Guide: trying the guide left out for memory again (try $tries of 3)")
                routineRun = true
                try { buildPrograms(prefs.currentSettings(), collectEpgTargets()) }
                finally {
                    routineRun = false
                    _status.value = _status.value.copy(loading = false, message = null)
                }
            }
        }
    }
}

/**
 * Matches the guides to the channels and stores the result.
 *
 * Each guide file's listings are kept in the guide database under the guide channel they
 * belong to, and playlist channels only point at a guide channel. So a guide file that hasn't
 * changed since it was last read isn't read again (only the matching is done again, which
 * takes moments), and nothing is copied: before, every update read every guide file from
 * start to finish, stored it, copied it out per playlist channel and deleted the first copy,
 * even when only one playlist or one guide had changed.
 * [forceRead]: read every guide file again anyway ("Update now", Full EPG Scan).
 */
internal suspend fun LiveTvRepository.buildProgramsInner(settings: LiveTvSettings, targets: List<EpgTarget>, forceRead: Boolean = false) = withContext(BackgroundWork.cpu()) {
    val all = _channels.value
    // What the guide is pointed at right now, before this read replaces it. How many of these
    // channels the new read matches decides whether the new result is worth storing at all.
    val matchesBefore = _autoMatches.value
    if (all.isEmpty()) {
        rangeMutex.withLock {
            guideShowing.incrementAndGet()
            rangeBusy.set(0)
            guideRangeCache.clear()
            guideNowNext.clear()
            fullRangeChannels.clear()
            _programs.value = emptyMap()
            storedGuideMode.value = false
        }
        return@withContext
    }
    // Channels no profile shows (hidden, or in a hidden group, in every profile) get no
    // listings: nobody sees them, and big providers' hidden groups made the guide database
    // many times bigger than what's watched. Showing them again reads their listings back.
    val hidden = prefs.currentHiddenEverywhere()
    val skipped = HashSet<String>()
    val channels = all.filter { c -> (!hidden.hides(c.key, c.groupId, c.group)).also { shown -> if (!shown) skipped += c.key } }
    LIVE_REPORT.add(
        "Guide matching: ${channels.size} of ${all.size} channels shown somewhere" +
            " (${channels.count { !it.tvgId.isNullOrBlank() }} with a tvg-id)"
    )
    // Which playlist the channels come from (so "171,518 channels" can be told apart: one huge
    // playlist, or several), and how full the app's memory is to begin with.
    run {
        val counts = all.groupingBy { it.sourceId }.eachCount()
        LIVE_REPORT.add("Playlists: " + counts.entries.sortedByDescending { it.value }.joinToString { "${it.key.take(12)} ${it.value}" })
        val rt = Runtime.getRuntime()
        LIVE_REPORT.add("Memory before matching: ${(rt.totalMemory() - rt.freeMemory()) / 1048576} of ${rt.maxMemory() / 1048576} MB")
    }
    val now = System.currentTimeMillis()
    val windowStart = now - settings.epgPastHours.coerceAtLeast(1) * HOUR
    val futureMs = settings.epgFutureDays.coerceAtLeast(1) * 24 * HOUR
    val windowEnd = now + futureMs

    // Hand-picked guides (long-press > Change EPG) win over automatic matching.
    val channelKeys = channels.mapTo(HashSet()) { it.key }
    val overrides = prefs.userState.first().epgOverrides.filterKeys { it in channelKeys }

    val byTvgId = HashMap<String, MutableList<LiveChannel>>()
    val byName = HashMap<String, MutableList<LiveChannel>>()
    // No guide can use these indexes when this setup has no EPG sources.
    // Add-on lists with guide matching switched off: their channels only get listings that
    // were picked by hand (they have no guide ids, so name matching is all they'd get).
    val noNameMatch = nameMatchOff()
    if (targets.isNotEmpty()) channels.forEach { c ->
        if (c.key in overrides) return@forEach
        // An add-on channel's own id: its list's own guide (when it has one) lists it under that.
        val addonId = if (c.tvgId.isNullOrBlank()) AddonChannels.channelId(c.url) else null
        if (addonId != null) {
            byTvgId.getOrPut(addonId.lowercase()) { ArrayList() }.add(c)
            // Guide matching off: only the add-on's own guide (by id), no matching by name.
            if (c.sourceId in noNameMatch) return@forEach
            normalize(c.tvgName ?: "").takeIf { it.isNotEmpty() }?.let { byName.getOrPut(it) { ArrayList() }.add(c) }
            normalize(c.name).takeIf { it.isNotEmpty() }?.let { byName.getOrPut(it) { ArrayList() }.add(c) }
            return@forEach
        }
        if (c.sourceId in noNameMatch) return@forEach
        c.tvgId?.lowercase()?.let { byTvgId.getOrPut(it) { ArrayList() }.add(c) }
        normalize(c.tvgName ?: "").takeIf { it.isNotEmpty() }?.let { byName.getOrPut(it) { ArrayList() }.add(c) }
        normalize(c.name).takeIf { it.isNotEmpty() }?.let { byName.getOrPut(it) { ArrayList() }.add(c) }
        // The tvg-id read as a name ("GloboSP.br" ~ a guide channel called "Globo SP").
        c.tvgId?.let { idName(it) }?.takeIf { it.length >= 3 }?.let { k ->
            val l = byName.getOrPut(k) { ArrayList() }
            if (c !in l) l.add(c)
        }
    }

    // What an earlier run left when it was interrupted (the app closed mid-update) is marked for
    // clearing up; the deleting itself happens in the background, after the guide is on screen.
    guideDb.tidy()

    /**
     * One guide file as far as matching goes: its channel list, what's known about each guide
     * channel kept from it, and which of its guide channels the playlist channels could use.
     */
    class GuideRead(
        val target: EpgTarget,
        val order: Int,
        val entries: List<EpgChannelEntry>,
        val meta: Map<String, EpgDatabase.StagedMeta>,
        val idHits: Map<String, Set<LiveChannel>>,
        val nameHits: Map<String, Set<LiveChannel>>,
        val reused: Boolean
    )
    // What a guide's stored listings depend on besides the file itself: the hours kept.
    val windowStamp = "|${settings.epgPastHours}|${settings.epgFutureDays}"

    /**
     * A guide file's listings, in the guide database: used as they are when the file was
     * already read in and nothing it depends on has changed, otherwise read in now. Not a
     * suspending function on purpose: a read is written in one go, on one thread.
     * [force]: read the file even if its stored copy looks up to date.
     */
    fun readGuide(order: Int, target: EpgTarget, force: Boolean): GuideRead? {
        val file = epgFile(target.fileId)
        val src = target.fileId
        val stamp = targetStamp(target) + windowStamp
        val pinnedIds = overrides.values.filter { it.sourceId == target.fileId }.mapTo(HashSet()) { it.xmltvId }
        val idHits = HashMap<String, MutableSet<LiveChannel>>()
        val nameHits = HashMap<String, MutableSet<LiveChannel>>()
        fun matchList(xmlChannels: Collection<Pair<String, List<String>>>) {
            xmlChannels.forEach { (id, names) ->
                byTvgId[id.lowercase()]?.let { idHits.getOrPut(id) { LinkedHashSet() }.addAll(it) }
                // Names match only within the same country: "AT| TV1" isn't Bulgaria's "TV1.bg".
                val theirs = guideCountry(id)
                (names.map { normalize(it) } + normalize(id) + idName(id)).distinct().forEach { k ->
                    byName[k]?.let { l ->
                        val ok = sameCountry(l, theirs)
                        if (ok.isNotEmpty()) nameHits.getOrPut(id) { LinkedHashSet() }.addAll(ok)
                    }
                }
            }
        }
        // A guide with no channel list: a guide channel is wanted when a playlist channel could
        // use it (the same id / name test the matching uses) or it's picked by hand.
        fun wantedUnlisted(id: String): Boolean =
            byTvgId.containsKey(id.lowercase()) || byName.containsKey(normalize(id)) || byName.containsKey(idName(id)) || id in pinnedIds
        fun done(entries: List<EpgChannelEntry>, meta: Map<String, EpgDatabase.StagedMeta>, reused: Boolean): GuideRead {
            if (idHits.isEmpty() && nameHits.isEmpty()) {
                // Guide had no <channel> list before programs: match program channel ids directly.
                meta.keys.forEach { id ->
                    byTvgId[id.lowercase()]?.let { idHits.getOrPut(id) { LinkedHashSet() }.addAll(it) }
                    (byName[normalize(id)] ?: byName[idName(id)])?.let { l ->
                        val ok = sameCountry(l, guideCountry(id))
                        if (ok.isNotEmpty()) nameHits.getOrPut(id) { LinkedHashSet() }.addAll(ok)
                    }
                }
            }
            return GuideRead(target, order, entries, meta, idHits, nameHits, reused)
        }
        /**
         * The guide channels wanted from a guide whose shows came before any channel list:
         * every channel id it mentions that a playlist channel could use, plus hand-picked ones.
         */
        fun wantedUnlistedFrom(ids: Collection<String>): Set<String> = ids.filterTo(HashSet()) { wantedUnlisted(it) } + pinnedIds
        /**
         * The stored copy's channel list, and the guide channels wanted from it now: worked out
         * exactly the way a read of the file works them out (from the channels it lists before
         * its first show, which also fills in the matches; or by id alone when it lists none).
         */
        fun stored(state: EpgDatabase.SourceState): Pair<List<EpgChannelEntry>, Set<String>>? {
            val list = runCatching { guideDb.sourceChannels(src) }.getOrNull() ?: return null
            val entries = list.map { (id, names, icon) -> EpgChannelEntry(id, names, icon) }
            idHits.clear(); nameHits.clear()
            val wanted = if (state.listed > 0) {
                matchList(entries.take(state.listed).map { it.id to it.names })
                idHits.keys + nameHits.keys + pinnedIds
            } else {
                val extra = runCatching { guideDb.sourceExtraIds(src) }.getOrNull() ?: return null
                wantedUnlistedFrom(entries.map { it.id } + extra)
            }
            return entries to wanted
        }
        /** Reading the file didn't work out: what was stored from it before is kept in use. */
        fun fallBack(): GuideRead? {
            val state = runCatching { guideDb.sourceState(src) }.getOrNull() ?: return null
            val (entries, _) = stored(state) ?: return null
            LIVE_REPORT.add("Guide \"${target.name}\": kept the listings stored from it before")
            return done(entries, state.meta, reused = true)
        }

        if (!file.exists()) {
            LIVE_REPORT.add("Guide \"${target.name}\": no file downloaded yet")
            return fallBack()
        }
        val before = runCatching { guideDb.sourceState(src) }.getOrNull()
        if (!force) {
            val state = before
            if (state != null && state.stamp == stamp) {
                // The file had more days than were kept, and that was a while ago: reading it
                // again brings the later days in (the days kept count from when it's read).
                val cutShort = (state.meta.values.maxOfOrNull { it.lastStop } ?: 0L) >= state.made + futureMs - HOUR
                val old = cutShort && now - state.made > REUSE_MAX_AGE_MS
                val got = if (old) null else stored(state)
                if (got != null) {
                    val (entries, wanted) = got
                    val missing = wanted.count { it !in state.meta }
                    if (missing == 0) {
                        LIVE_REPORT.add("Guide \"${target.name}\": file unchanged, used the listings stored before (${state.meta.count { it.value.count > 0 }} guide channels)")
                        return done(entries, state.meta, reused = true)
                    }
                    LIVE_REPORT.add("Guide \"${target.name}\": file unchanged, but $missing more of its channels are needed now: reading it again")
                } else if (old) {
                    LIVE_REPORT.add("Guide \"${target.name}\": file unchanged, read again for its later days")
                }
                idHits.clear(); nameHits.clear()
            }
        }

        // Memory nearly full (a huge playlist): reading another guide would freeze the
        // app, so it's left for later and the report says so.
        if (order > 0) {
            val rt = Runtime.getRuntime()
            fun used() = rt.totalMemory() - rt.freeMemory()
            if (used() > rt.maxMemory() * 0.85) System.gc()
            if (used() > rt.maxMemory() * 0.85) {
                LIVE_REPORT.add("Guide \"${target.name}\" skipped: memory nearly full (${used() / 1048576} of ${rt.maxMemory() / 1048576} MB)")
                guideSkippedForMemory = true
                // Its listings from before stay in use: nothing to see, so nothing said during
                // an automatic update. With nothing kept from it, it's always said.
                val kept = fallBack()
                setStatus(loading = true, message = statusText(R.string.iptv_repository_status_guide_memory_skipped, target.name), loud = kept == null)
                return kept
            }
        }
        // How far through each guide file it is, so a big guide doesn't look frozen.
        val fileSize = file.length().coerceAtLeast(1L)
        var shownAt = 0L
        val showProgress: (Long) -> Unit = { bytes ->
            val at = System.currentTimeMillis()
            if (at - shownAt > 750) {
                shownAt = at
                setStatus(loading = true, message = readingGuideMessage(target.name, order + 1, targets.size, (bytes * 100 / fileSize).coerceIn(0, 99)))
            }
        }
        setStatus(loading = true, message = readingGuideMessage(target.name, order + 1, targets.size))
        val readStart = System.currentTimeMillis()
        val writer = runCatching { guideDb.startSource(src) }
            .onFailure { Log.w(TAG, "Couldn't start storing ${target.name}", it) }.getOrNull()
        if (writer == null) { LIVE_REPORT.add("Guide \"${target.name}\": couldn't be stored"); return fallBack() }
        var selected: Set<String>? = null
        var listed = 0
        // Guide channels no playlist channel used last time (another guide was the better
        // pick): their shows are only counted, not stored, so they aren't written and deleted
        // again at every update. If one becomes the pick, the file is read once more for it.
        val countOnly: Set<String> =
            if (force || before == null) emptySet()
            else before.meta.filterValues { !it.hasRows && it.count > 0 }.keys - pinnedIds
        val parsed = runCatching {
            openMaybeGzip(file, showProgress).use { input ->
                XmltvParser.parse(
                    input, windowStart, windowEnd,
                    // No channel list in this guide: keep only shows for channels the matching
                    // can use (the same id / name test) or picked by hand.
                    keepUnlisted = { id -> wantedUnlisted(id) },
                    // Each channel's shows go to the database as soon as they're read, with
                    // this guide's own time shift applied as they're stored.
                    onPrograms = { xid, list ->
                        writer.add(xid, cleanListings(list).shiftedBy(target.shiftMs), { isPlaceholder(it) }, keepRows = xid !in countOnly)
                    },
                    selectChannels = { xmlChannels ->
                        matchList(xmlChannels.values.map { it.id to it.displayNames })
                        if (xmlChannels.isEmpty()) null
                        else (idHits.keys + nameHits.keys + pinnedIds).also { selected = it; listed = xmlChannels.size }
                    }
                )
            }
        }.onFailure {
            writer.abort()
            Log.w(TAG, "EPG parse ${target.name} failed", it)
            if (isStorageFull(it)) {
                LIVE_REPORT.add("Guide \"${target.name}\": storage full while storing it (${runCatching { baseDir.usableSpace / 1048576 }.getOrDefault(-1)} MB free); kept the listings from before")
                LiveTvNotice.show(statusText(R.string.iptv_repository_status_guide_update_failed, target.name, statusText(R.string.iptv_repository_status_storage_full_short)))
                return fallBack()
            }
            val start = runCatching {
                openMaybeGzip(file).use { inp -> String(inp.readNBytesCompat(120), Charsets.UTF_8) }
            }.getOrDefault("").replace(Regex("\\s+"), " ").trim()
            LIVE_REPORT.add("Guide \"${target.name}\" couldn't be read (${it.message?.take(140) ?: it.javaClass.simpleName}); ${file.length() / 1024} KB starting \"$start\"")
        }.getOrNull() ?: return fallBack()
        parsed.error?.let { err ->
            LIVE_REPORT.add("Guide \"${target.name}\" is broken at $err. Kept what was read before that.")
        }
        val entries = if (parsed.channels.isNotEmpty()) {
            parsed.channels.values.map { EpgChannelEntry(it.id, it.displayNames, it.icon) }
        } else {
            // No channel list: every channel the shows mention (kept or not), for Change EPG.
            parsed.programChannelIds.map { EpgChannelEntry(it, emptyList(), null) }
        }
        // Every guide channel this read looked for, with or without shows in the days kept: the
        // next update works out the same list from the stored copy, so the file isn't read
        // again just for a guide channel that has nothing.
        val listedIds = entries.mapTo(HashSet()) { it.id }
        val extraIds = if (selected == null) parsed.programChannelIds.filter { it !in listedIds } else emptyList()
        val kept = selected ?: wantedUnlistedFrom(listedIds + extraIds)
        // A guide file broken part-way (cut off, bad characters) is still used for what it has,
        // but not when the listings stored from it before reach further ahead: a short broken
        // copy then replaced a good one, leaving channels with empty guides for days.
        if (parsed.error != null && before != null) {
            val (newCount, newLast) = writer.progress()
            val oldLast = before.meta.values.maxOfOrNull { if (it.hasRows) it.lastStop else 0L } ?: 0L
            val oldCount = before.meta.values.sumOf { if (it.hasRows) it.count.toLong() else 0L }
            if (oldLast > now && oldLast > newLast && newCount < oldCount) {
                writer.abort()
                LIVE_REPORT.add("Guide \"${target.name}\": the new copy is broken and has less in it ($newCount listings) than the one stored before ($oldCount); kept the stored one")
                return fallBack()
            }
        }
        val meta = runCatching { writer.finish(stamp, entries.map { Triple(it.id, it.names, it.icon) }, kept, listed, extraIds, keepFrom = windowStart, isPlaceholder = { isPlaceholder(it) }) }
            .onFailure {
                writer.abort(); Log.w(TAG, "Couldn't store ${target.name}", it)
                if (isStorageFull(it)) {
                    LIVE_REPORT.add("Guide \"${target.name}\": storage full while saving it; kept the listings from before")
                    LiveTvNotice.show(statusText(R.string.iptv_repository_status_guide_update_failed, target.name, statusText(R.string.iptv_repository_status_storage_full_short)))
                }
            }
            .getOrNull() ?: run { LIVE_REPORT.add("Guide \"${target.name}\": couldn't be stored"); return fallBack() }
        LIVE_REPORT.add(
            "Guide \"${target.name}\": read and stored in ${(System.currentTimeMillis() - readStart) / 1000} s " +
                "(${meta.values.sumOf { if (it.hasRows) it.count else 0 }} listings" +
                (if (countOnly.isEmpty()) ")" else ", ${meta.values.sumOf { if (it.hasRows) 0 else it.count }} more not needed)")
        )
        return done(entries, meta, reused = false)
    }

    val reads = LinkedHashMap<String, GuideRead>()
    for ((order, target) in targets.withIndex()) {
        val read = readGuide(order, target, force = forceRead) ?: continue
        reads[target.fileId] = read
        val meta = read.meta
        val entries = read.entries
        setStatus(loading = true, message = matchingGuideMessage(target.name, order + 1, targets.size))
        // How far ahead this guide's listings actually go (the file's own last show), so a
        // guide that stops early can be told apart from the app cutting it short.
        run {
            val lastStop = meta.values.maxOfOrNull { it.lastStop } ?: 0L
            // A guide whose listings have all run out: the next download asks for the whole
            // file (not "only if changed"), in case a cache keeps answering "not changed".
            if (lastStop in 1 until System.currentTimeMillis()) {
                val file = epgFile(target.fileId)
                runCatching { File(file.parentFile, file.name + ".meta").delete() }
            }
            if (lastStop > 0) {
                val fmt = java.text.SimpleDateFormat("EEE d MMM, ${com.nuvio.tv.livetv.ui.LiveClock.timePattern()}", java.util.Locale.getDefault())
                val hours = ((lastStop - System.currentTimeMillis()) / HOUR).coerceAtLeast(0)
                LIVE_REPORT.add(
                    "Guide \"${target.name}\": listings until ${fmt.format(java.util.Date(lastStop))} " +
                        "(about $hours hours ahead; set to ${settings.epgFutureDays} days)"
                )
            }
        }
        var count = 0
        read.idHits.keys.forEach { id -> count += meta[id]?.count?.coerceAtLeast(0) ?: 0 }
        read.nameHits.keys.forEach { id -> count += meta[id]?.count?.coerceAtLeast(0) ?: 0 }
        // What this guide matched, and when it's nothing, a few ids from each side, so a
        // "0 programs matched" can be told apart: ids that don't line up, a guide with no
        // listings for these days, or no channels left to match.
        run {
            val rt = Runtime.getRuntime()
            LIVE_REPORT.add("  memory after \"${target.name}\": ${(rt.totalMemory() - rt.freeMemory()) / 1048576} of ${rt.maxMemory() / 1048576} MB")
        }
        val matchedChannels = (read.idHits.values.flatten() + read.nameHits.values.flatten()).mapTo(HashSet()) { it.key }.size
        LIVE_REPORT.add(
            "Guide \"${target.name}\": ${entries.size} guide channels, ${meta.count { it.value.count > 0 }} with listings kept; " +
                "matched ${read.idHits.size} by id, ${read.nameHits.size} by name → $matchedChannels channels, $count listings"
        )
        // Most of the guide left unmatched: a few names from each side, so it's clear why.
        if (count > 0 && entries.size >= 20 && read.idHits.size + read.nameHits.size < entries.size / 5) {
            val hit = read.idHits.keys + read.nameHits.keys
            val guideSide = entries.filter { it.id !in hit }.take(4).joinToString { e -> e.id + (e.names.firstOrNull()?.let { " ($it)" } ?: "") }
            val ourSide = channels.filter { it.tvgId?.isNotBlank() == true }.take(4).joinToString { "${it.tvgId} (${it.name})" }
            LIVE_REPORT.add("Guide \"${target.name}\" mostly unmatched: guide has [$guideSide], playlist has [$ourSide]")
        }
        if (count == 0) {
            val guideIds = entries.take(3).joinToString { it.id }
            val ourIds = channels.mapNotNull { it.tvgId?.takeIf { id -> id.isNotBlank() } }.take(3).joinToString()
            val totalListings = meta.values.sumOf { it.count }
            LIVE_REPORT.add(
                "Guide \"${target.name}\" matched nothing: guide ids like [$guideIds], playlist tvg-ids like [$ourIds], " +
                    "$totalListings listings in the guide between ${settings.epgPastHours} h ago and ${settings.epgFutureDays} days ahead"
            )
        }
        if (target.sourceId != null) {
            prefs.updateEpgSources { l -> l.map { if (it.id == target.sourceId) it.copy(programCount = count) else it } }
        }
    }

    // Every guide is looked at; each channel keeps its best candidate:
    //   1. real listings beat placeholder listings ("Programming", "No information", …)
    //   2. a tvg-id match beats a name match
    //   3. then the one that goes further ahead, then the earlier guide in the list
    // so a guide full of placeholders can't hide real listings from another guide.
    // A fill-in country guide (CountryGuides) only offers channels of its own country, and a
    // channel any other guide covers keeps that guide's pick.
    data class Candidate(val score: Long, val sourceId: String, val xmltvId: String, val fallback: Boolean = false)
    fun choose(): HashMap<String, Candidate> {
        val best = HashMap<String, Candidate>()
        for (read in reads.values) {
            val fallbackCountry = read.target.fallbackCountry
            fun offer(xmlId: String, chans: Set<LiveChannel>, idMatch: Boolean) {
                val m = read.meta[xmlId] ?: return
                if (m.count <= 0) return
                val real = m.placeholders * 10 < m.count * 8
                // Higher is better; then more days ahead, then the guide's position.
                val score = guideRank(real, idMatch, m.lastStop, read.order)
                chans.forEach { c ->
                    if (!guideFor(read.target.fileId, c.sourceId)) return@forEach // switched off for its playlist
                    if (fallbackCountry != null && CountryGuides.countryOf(c.name, c.tvgId) != fallbackCountry) return@forEach
                    val cur = best[c.key]
                    val fallback = fallbackCountry != null
                    // A fill-in only takes a channel no ordinary guide has; otherwise the best score wins.
                    val wins = cur == null || (!fallback && cur.fallback) || (fallback == cur.fallback && score > cur.score)
                    if (wins) best[c.key] = Candidate(score, read.target.fileId, xmlId, fallback)
                }
            }
            read.idHits.forEach { (xmlId, chans) -> offer(xmlId, chans, idMatch = true) }
            read.nameHits.forEach { (xmlId, chans) -> offer(xmlId, chans, idMatch = false) }
        }
        return best
    }
    var best = choose()
    // A guide channel that's now the pick (or picked by hand) but whose listings weren't kept,
    // because no channel used it last time: its guide file is read once more to get them.
    run {
        val picks = best.values.map { it.sourceId to it.xmltvId } + overrides.values.filter { !it.isNone }.map { it.sourceId to it.xmltvId }
        val again = LinkedHashMap<String, Int>()
        picks.forEach { (src, xid) ->
            val m = reads[src]?.meta?.get(xid) ?: return@forEach
            if (!m.hasRows && m.count > 0) again[src] = (again[src] ?: 0) + 1
        }
        if (again.isNotEmpty()) {
            again.forEach { (src, n) ->
                val old = reads[src] ?: return@forEach
                LIVE_REPORT.add("Guide \"${old.target.name}\": read again, $n channel(s) use listings from it that weren't kept")
                readGuide(old.order, old.target, force = true)?.let { reads[src] = it }
            }
            best = choose()
        }
    }

    val auto = HashMap<String, EpgAssignment>()
    best.forEach { (key, c) -> auto[key] = EpgAssignment(c.sourceId, c.xmltvId) }
    // Unassigned in Assign EPG: no guide for these channels, automatic match included.
    val unassigned = overrides.filterValues { it.isNone }.keys
    unassigned.forEach { key -> auto.remove(key) }
    // Which guide channels ended up feeding a playlist channel (for "Unassigned" in Assign EPG).
    val usedBySource = HashMap<String, MutableSet<String>>()
    auto.values.forEach { usedBySource.getOrPut(it.sourceId) { HashSet() } += it.xmltvId }
    overrides.values.forEach { usedBySource.getOrPut(it.sourceId) { HashSet() } += it.xmltvId }
    _autoMatches.value = auto
    // Assign EPG's lists: only kept in memory while a picker that shows them is open.
    if (listsWanted) _epgSources.value = reads.values.map { read ->
        EpgSourceChannels(
            read.target.fileId, read.target.name, guideLabel(read.target),
            read.entries.sortedBy { it.displayName.lowercase() }, usedBySource[read.target.fileId].orEmpty(),
            guideUsers[read.target.fileId]
        )
    }
    // Each channel's logo in the guide it's matched to (or assigned), for playlists that
    // prefer the guide's logos, and for channels whose playlist has none.
    val iconsBySource = reads.values.associate { read ->
        read.target.fileId to read.entries.mapNotNull { e -> e.icon?.takeIf { it.isNotBlank() }?.let { e.id to it } }.toMap()
    }
    val logos = HashMap<String, String>()
    (auto + overrides).forEach { (key, a) -> iconsBySource[a.sourceId]?.get(a.xmltvId)?.let { logos[key] = it } }
    _epgLogos.value = logos
    saveEpgLogos(logos)
    epgDetailsPending = false
    // The guide shown: each channel pointed at its guide channel (the automatic pick, or the
    // hand-picked one), with the playlist's tvg-shift for it. Nothing is copied.
    val tvgShifts = channels.filter { it.tvgShiftMinutes != 0 }.associate { it.key to it.tvgShiftMinutes * 60_000L }
    if (tvgShifts.isNotEmpty()) LIVE_REPORT.add("Guide: ${tvgShifts.size} channels moved by the playlist's tvg-shift")
    val links = HashMap<String, EpgDatabase.GuideLink>(auto.size + overrides.size)
    auto.forEach { (key, a) -> links[key] = EpgDatabase.GuideLink(a.sourceId, a.xmltvId, tvgShifts[key] ?: 0L) }
    overrides.forEach { (key, a) -> if (!a.isNone) links[key] = EpgDatabase.GuideLink(a.sourceId, a.xmltvId, tvgShifts[key] ?: 0L) }
    // A re-read must never leave the guide worse off than it already was.
    //
    // A guide file whose listings have not arrived yet — a provider still filling in its
    // schedule, or a read that only sees part of it — matches almost nothing, where the copy
    // already stored matched thousands. Storing that result wiped a working guide and left it
    // empty, and the next update read the same incomplete file and wiped it again, so it never
    // came back. Keeping the copy we have is always better than replacing it with less.
    //
    // Only a collapse is refused, and only for guides still switched on:
    //  * more than half the coverage lost is a file that is still filling in, never a real
    //    change — a playlist edit or a guide losing a few channels is stored as before.
    //  * channels that are gone from the playlist are not counted, so deleting channels or a
    //    playlist never trips this.
    //  * removing or disabling a guide leaves its channels out of the count for the same
    //    reason: taking its listings away is what was asked for.
    val liveGuideFiles = reads.values.mapTo(HashSet()) { it.target.fileId }
    val previousLinks = matchesBefore.count { (key, match) ->
        key in channelKeys && key !in overrides && match.sourceId in liveGuideFiles
    }
    val newCoverage = auto.size
    if (guideReadCollapsed(previousLinks, newCoverage)) {
        LIVE_REPORT.add(
            "Guide: kept the guide already stored — this read matched $newCoverage channels " +
                "against the ${previousLinks} it had before. The file is probably still " +
                "filling in, so nothing was replaced."
        )
        // Nothing is stored and nothing on screen is touched: the guide that already works
        // stays exactly as it is, and the next update tries the file again.
        return@withContext
    }

    val storeStart = System.currentTimeMillis()
    val stored = runCatching {
        val fp = guideFingerprint(settings, targets)
        guideDb.applyGuide(fp, links, auto, guideParts(settings, targets, fp), targets.map { it.fileId })
    }.onFailure { Log.w(TAG, "Couldn't store the guide", it) }.isSuccess
    val reusedCount = reads.values.count { it.reused }
    LIVE_REPORT.add(
        "Guide: ${links.size} channels pointed at their guide in ${System.currentTimeMillis() - storeStart} ms" +
            " ($reusedCount of ${reads.size} guide files used as stored, ${reads.size - reusedCount} read)"
    )
    if (stored) {
        // Only now/next stays global. Detailed hours are read for visible/recent channels.
        val at = guideClock()
        val window = runCatching { guideDb.nowNext(at) }
            .onFailure { Log.w(TAG, "Couldn't read the guide back", it) }.getOrDefault(emptyMap())
        rangeMutex.withLock {
            // A stored guide still being put on screen from before this update is dropped.
            guideShowing.incrementAndGet()
            rangeBusy.set(0)
            guideRangeCache.clear()
            guideNowNext.clear()
            guideNowNext.record(mappedGuideKeys(), window, at)
            fullRangeChannels.clear()
            _programs.value = window
        }
        lightPrograms = true
        browseRangeJob?.cancel()
        fullRangeJob?.cancel()
        _guideGeneration.value++
        guideInDb = true
        storedGuideMode.value = true
        saveSkipped(skipped)
        if (skipped.isNotEmpty()) LIVE_REPORT.add("Guide: ${skipped.size} hidden channels left out")
        scheduleCompact()
    } else {
        // Not stored: what was on screen before stays until the next update.
        LIVE_REPORT.add("Guide couldn't be stored: the guide stays as it was until the next update")
    }
}

/**
 * How good a guide's listings for a channel are, higher is better: real listings over
 * placeholders, then a tvg-id match over a name match, then the one that goes further ahead
 * (in half-days, so a few hours either way don't count), and only then the guide higher in
 * the list. Before, the guide higher in the list won even with a day of listings against
 * another guide's week, so the same provider showed "until Saturday" on one TV and "until
 * Monday" on another depending on the order of their guides.
 */
internal fun LiveTvRepository.guideRank(real: Boolean, idMatch: Boolean, listings: List<EpgProgram>, order: Int): Long =
    guideRank(real, idMatch, listings.maxOfOrNull { it.stopMs } ?: 0L, order)

internal fun LiveTvRepository.guideRank(real: Boolean, idMatch: Boolean, lastStop: Long, order: Int): Long {
    val halfDaysAhead = ((lastStop - System.currentTimeMillis()).coerceAtLeast(0L) / (12 * HOUR)).coerceAtMost(999L)
    return (if (real) 4_000_000L else 0L) + (if (idMatch) 2_000_000L else 0L) + halfDaysAhead * 1_000L - order
}

/**
 * Some guides add a long placeholder ("Programming", "No information") that overlaps the real
 * listings for the same time. Keep the real ones wherever they overlap.
 */
internal fun LiveTvRepository.cleanListings(list: List<EpgProgram>): List<EpgProgram> {
    if (list.size < 2) return list
    val real = list.filter { !isPlaceholder(it.title) }
    val kept = if (real.isEmpty() || real.size == list.size) list else {
        // The real shows' time spans, merged into separate stretches, so each placeholder is
        // checked against them with a quick search (every placeholder against every real show
        // took minutes on big guides).
        val spans = ArrayList<LongArray>()
        for (r in real.sortedBy { it.startMs }) {
            val last = spans.lastOrNull()
            if (last != null && r.startMs <= last[1]) { if (r.stopMs > last[1]) last[1] = r.stopMs }
            else spans += longArrayOf(r.startMs, r.stopMs)
        }
        fun overlapsReal(p: EpgProgram): Boolean {
            var lo = 0; var hi = spans.size - 1; var idx = -1
            while (lo <= hi) {
                val mid = (lo + hi) ushr 1
                if (spans[mid][0] < p.stopMs) { idx = mid; lo = mid + 1 } else hi = mid - 1
            }
            return idx >= 0 && spans[idx][1] > p.startMs
        }
        list.filter { p -> !isPlaceholder(p.title) || !overlapsReal(p) }
    }
    return resolveOverlaps(kept)
}

/**
 * Makes sure only one program covers any moment. When a long entry (often a "Programming"
 * filler) runs across later shows, it's cut off where the next show starts. Otherwise the
 * filler, having started earlier, is what counts as "on now" even while a real show is airing.
 */
internal fun LiveTvRepository.resolveOverlaps(list: List<EpgProgram>): List<EpgProgram> {
    val sorted = list.sortedWith(compareBy<EpgProgram>({ it.startMs }, { isPlaceholder(it.title) }, { it.stopMs - it.startMs }))
    val out = ArrayList<EpgProgram>(sorted.size)
    for (p in sorted) {
        val last = out.lastOrNull()
        if (last != null && last.stopMs > p.startMs) {
            if (last.startMs == p.startMs) continue // same start: keep the one sorted first
            out[out.lastIndex] = last.copy(stopMs = p.startMs)
        }
        if (p.stopMs > p.startMs) out += p
    }
    return out
}

/** True when (almost) everything in a channel's listings is a placeholder. */
internal fun LiveTvRepository.isPlaceholderListing(list: List<EpgProgram>): Boolean {
    val placeholders = list.count { isPlaceholder(it.title) }
    return placeholders * 10 >= list.size * 8
}

internal fun LiveTvRepository.isPlaceholder(title: String): Boolean {
    if (placeholderCache.size > 50_000) placeholderCache.clear()
    return placeholderCache.getOrPut(title) { PLACEHOLDER_TITLES.matches(title.trim().lowercase()) }
}
