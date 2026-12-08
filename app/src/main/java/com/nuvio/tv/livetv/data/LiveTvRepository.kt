package com.nuvio.tv.livetv.data

import android.content.Context
import android.util.Log
import com.nuvio.tv.livetv.model.EpgAssignment
import com.nuvio.tv.livetv.model.EpgChannelEntry
import com.nuvio.tv.livetv.model.EpgProgram
import com.nuvio.tv.livetv.model.EpgSourceChannels
import com.nuvio.tv.livetv.model.LiveChannel
import com.nuvio.tv.livetv.model.LiveTvLoadReport as LIVE_REPORT
import com.nuvio.tv.livetv.model.PlaylistGroupOrder
import com.nuvio.vpn.android.VpnHttpClient
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.InputStream
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject

data class LiveTvStatus(
    val loading: Boolean = false,
    val message: String? = null,
    val error: String? = null,
    val loadedOnce: Boolean = false,
    /** Busy, but nothing worth announcing (reading the saved channels at start-up). */
    val quiet: Boolean = false,
    /** A routine update (scheduled check, start-up): no "working on it" pill; failures still get their own. */
    val silent: Boolean = false
)

@Singleton
class LiveTvRepository @Inject constructor(
    @ApplicationContext internal val context: Context,
    internal val prefs: LiveTvPreferences,
    internal val guideDb: EpgDatabase,
    internal val stalker: com.nuvio.tv.livetv.stalker.StalkerGateway
) {
    internal val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // Declared before anything that starts work on [scope] (a playlist update reads them).
    /** Server time zone lookups in progress, per playlist (shared, so a second replay doesn't ask again). */
    internal val zoneLookups = HashMap<String, kotlinx.coroutines.Deferred<String?>>()

    /** Playlist id -> when its server time zone lookup last failed (asked again after [ZONE_RETRY_MS]). */
    internal val zoneFailedAt = java.util.concurrent.ConcurrentHashMap<String, Long>()

    /** Playlist id -> when its time zone was last found (this session), for the background re-check. */
    internal val zoneCheckedAt = java.util.concurrent.ConcurrentHashMap<String, Long>()

    internal val mutex = Mutex()

    private val playlistClient = ForkHttp.builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        // A provider that trickles data forever would otherwise hold up every other update
        // (deleting a playlist, turning one off) until the app is restarted.
        .callTimeout(10, TimeUnit.MINUTES)
        .followRedirects(true)
        .followSslRedirects(true)
        .retryOnConnectionFailure(true)
        .dns(ForkDns.provider)
        .apply { ForgivingTls.trustManager?.let { tm -> ForgivingTls.socketFactory?.let { sslSocketFactory(it, tm) } } }
        .build()

    internal val http = VpnHttpClient.wrapForRefresh(playlistClient)

    /** Guide files: a busy provider can take minutes to start sending one (playlists keep 90 s). */
    internal val guideHttp by lazy {
        VpnHttpClient.wrapForRefresh(playlistClient.newBuilder().readTimeout(4, TimeUnit.MINUTES).build())
    }

    internal val baseDir = File(context.filesDir, "livetv")
    internal val playlistDir = File(baseDir, "playlists")
    internal val epgDir = File(baseDir, "epg")

    internal val _channels = MutableStateFlow<List<LiveChannel>>(emptyList())

    /** The playlists' channels, plus the viewer's list channels (see [com.nuvio.tv.livetv.lists.ListChannels]). */
    val channels: StateFlow<List<LiveChannel>> = kotlinx.coroutines.flow.combine(
        _channels, com.nuvio.tv.livetv.lists.ListChannels.liveChannelsFlow
    ) { playlist, lists -> if (lists.isEmpty()) playlist else playlist + lists }
        .stateIn(scope, kotlinx.coroutines.flow.SharingStarted.Eagerly, emptyList())

    /** Programs keyed by [LiveChannel.key], sorted by start. Offset is not applied here. */
    internal val _programs = MutableStateFlow<Map<String, List<EpgProgram>>>(emptyMap())
    // The viewer's list channels carry their own schedule (see ListChannels.programmesFlow).
    val programs: StateFlow<Map<String, List<EpgProgram>>> =
        combine(_programs, com.nuvio.tv.livetv.lists.ListChannels.programmesFlow) { guide, lists -> if (lists.isEmpty()) guide else guide + lists }
            .stateIn(scope, SharingStarted.Eagerly, emptyMap())
    internal val storedGuideMode = MutableStateFlow(false)
    /** Guide/archive/remap writes, excluding now/next and viewport-cache publication. */
    internal val guideContentChanges = programs.guideContentChanges(
        guideDb.writeEvents.storedGuideRevisions(storedGuideMode, BackgroundWork.guideBuilding) {
            runCatching { guideDb.revision() }.getOrElse { guideDb.changes }
        }.flowOn(Dispatchers.IO)
    )

    /** Channel key -> the guide channel picked automatically (shown in Assign EPG). */
    internal val _autoMatches = MutableStateFlow<Map<String, EpgAssignment>>(emptyMap())
    val autoMatches: StateFlow<Map<String, EpgAssignment>> = _autoMatches.asStateFlow()

    /** Every loaded EPG source with its channel list (for "Change EPG"). */
    internal val _epgSources = MutableStateFlow<List<EpgSourceChannels>>(emptyList())
    val epgSources: StateFlow<List<EpgSourceChannels>> = _epgSources.asStateFlow()

    internal val _status = MutableStateFlow(LiveTvStatus())
    val status: StateFlow<LiveTvStatus> = _status.asStateFlow()

    private var initialized = false
    /** The start-up update check has run (later checks may start). */
    @Volatile private var firstCheckDone = false

    /** Loads cached data immediately, then refreshes anything older than the configured interval. */
    fun ensureLoaded(updateCheckDelayMs: Long = 0L) {
        if (initialized) return
        initialized = true
        scope.launch {
            // The guides' channel lists used to be saved in a file of their own; they're in the
            // stored guide now.
            withContext(Dispatchers.IO) { runCatching { File(baseDir, "epg_channel_lists.bin").delete() } }
            // Saved channels and guide first: reading them only uses the device's storage.
            loadFromCache()
            // The same add-on catalog saved twice (an old random id and the shared one): keep one.
            runCatching {
                val n = prefs.collapseAddonDuplicates()
                if (n > 0) LIVE_REPORT.add("Took out $n duplicate add-on list(s)")
            }.onFailure { Log.w(TAG, "Duplicate add-on list clean-up failed", it) }
            // Settings left behind by playlists deleted before this was done on delete (or deleted
            // on another TV and synced here). Not with no playlists at all: a fresh install or a
            // restore still on its way.
            runCatching {
                val ids = prefs.currentPlaylists().mapTo(HashSet()) { it.id }
                if (ids.isNotEmpty()) {
                    val n = prefs.forgetDeletedPlaylists(ids)
                    if (n > 0) LIVE_REPORT.add("Took out $n saved settings for channels and groups of deleted playlists")
                }
            }.onFailure { Log.w(TAG, "Clean-up of deleted playlists failed", it) }
            // The servers channels play from get the player's automatic DNS retry.
            scope.launch { channels.collect { ForkDns.addProviderHosts(it) } }
            // A playlist running out within a week: say so (once per app start).
            runCatching {
                val names = prefs.currentPlaylists().associate { it.id to it.name }
                prefs.playlistAccounts.first().forEach { (id, a) -> names[id]?.let { warnIfExpiring(id, it, a) } }
            }
            // Groups hidden or shown since the guide was stored (and from now on).
            watchHidden()
            // Add-on lists are playlists only now. The old per-catalog rows are read by nothing, so they are
            // cleared at start-up; otherwise they keep syncing to the other devices.
            prefs.currentAddonChannelSources().takeIf { it.isNotEmpty() }?.let { prefs.updateAddonChannelSources { emptyList() } }
            // Space left empty in the guide database by earlier versions or updates.
            scheduleCompact()
            // Checking for playlist / guide updates uses the network and a lot of processing,
            // so when this starts with the app it waits a little, out of Nuvio's way.
            if (updateCheckDelayMs > 0 && _channels.value.isNotEmpty()) delay(updateCheckDelayMs)
            // A failed first check must not stop the checks below (the app can run for weeks as Home).
            runCatching { refreshStale() }.onFailure { Log.w(TAG, "Start-up update check failed", it) }
            firstCheckDone = true
            // The box waking from standby: check straight away (the timer doesn't run while it sleeps).
            registerWakeCheck()
            // Then keep checking while the app stays open. TV boxes keep the app running for
            // days (Home only sends it to the background), and the check used to happen only
            // when the app started: the guide ran out after a day or two and never refreshed
            // until the box restarted or someone pressed Update now.
            while (true) {
                delay(STALE_CHECK_MS)
                com.nuvio.tv.core.launcher.LauncherInFront.await() // Checks on return instead
                runCatching { refreshStale() }.onFailure { Log.w(TAG, "Update check failed", it) }
            }
        }
    }

    private var wakeReceiver: android.content.BroadcastReceiver? = null

    /** Screen on (the box woke from standby): the same check as opening Live TV. */
    private fun registerWakeCheck() {
        if (wakeReceiver != null) return
        val receiver = object : android.content.BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: android.content.Intent?) {
                refreshIfStale()
            }
        }
        runCatching {
            androidx.core.content.ContextCompat.registerReceiver(
                context, receiver,
                android.content.IntentFilter(android.content.Intent.ACTION_SCREEN_ON),
                androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED
            )
            wakeReceiver = receiver
        }.onFailure { Log.w(TAG, "Couldn't watch for the screen waking", it) }
    }

    /** Opening Live TV: update anything past its update time (the playlist or guide interval). */
    fun refreshIfStale() {
        // Not before the start-up check (the saved channels may not be read yet).
        if (!firstCheckDone) return
        if (mutex.isLocked) return // an update is already running
        // Just checked (the start-up check, or Live TV opened a moment ago): nothing can be due yet.
        if (System.currentTimeMillis() - lastAutoCheckAt < RECHECK_GAP_MS) return
        scope.launch { runCatching { refreshStale() } }
    }

    fun refreshAll(force: Boolean = true) {
        scope.launch { refreshInternal(forcePlaylists = force, forceEpg = force) }
    }

    /** After a restore from Google Drive: rebuild from the new sources, downloading what's missing. */
    /** After another TV's setup was applied: [changedPlaylists] get downloaded again straight away. */
    fun reloadAfterSync(changedPlaylists: Set<String> = emptySet()) {
        scope.launch {
            rebuild()
            // Brought in from the other TV in the background: no bubble while this TV already has
            // channels to show (a new TV restoring its setup still shows what it's doing).
            refreshInternal(forcePlaylists = false, forceEpg = false, forceIds = changedPlaylists, quiet = _channels.value.isNotEmpty())
        }
    }

    fun refreshEpgOnly() {
        scope.launch { refreshInternal(forcePlaylists = false, forceEpg = true) }
    }

    /** The countries this TV fills its guide in from (kept on this device, not synced). */
    internal fun fallbackCountries(): Set<String> = CountryGuides.selected(context)

    /** Saves this TV's fill-in countries, then reads the guides again. */
    internal fun setFallbackCountries(codes: Set<String>) {
        CountryGuides.setSelected(context, codes)
        refreshEpgOnly()
    }

    /** The countries the fill-in database holds, for the settings list. Throws when it can't be reached. */
    internal suspend fun fallbackIndex(): List<CountryGuides.Country> = CountryGuides.index(http)

    // Automatic updates run at low priority, so the screen and video stay smooth meanwhile.
    internal suspend fun refreshStale() = withContext(BackgroundWork.quietUpdate) { refreshInternal(forcePlaylists = false, forceEpg = false) }

    // ---------------------------------------------------------------- sources CRUD

    private suspend fun loadFromCache() {
        if (_epgLogos.value.isEmpty()) _epgLogos.value = withContext(Dispatchers.IO) { readEpgLogos() }
        mutex.withLock { rebuildLocked() }
    }

    // ---------------------------------------------------------------- logos from the guide

    private val epgLogosFile get() = File(baseDir, "epg_logos.json")
    internal val _epgLogos = MutableStateFlow<Map<String, String>>(emptyMap())

    /** Channel key -> the logo its matched guide channel has (playlists can prefer these). */
    val epgLogos: StateFlow<Map<String, String>> = _epgLogos.asStateFlow()

    private fun readEpgLogos(): Map<String, String> = runCatching {
        val f = epgLogosFile
        if (!f.exists()) return@runCatching emptyMap<String, String>()
        val o = org.json.JSONObject(f.readText())
        val out = HashMap<String, String>(o.length())
        o.keys().forEach { k -> o.optString(k).takeIf { it.isNotBlank() }?.let { out[k] = it } }
        out
    }.getOrDefault(emptyMap())

    // ---- The guides' channel lists (Assign EPG and the logo picker), only while one of them is open.
    /** A picker that shows the lists is open: only then are they kept in memory. */
    @Volatile internal var listsWanted = false

    /** Stops reading a guide once its channel list has been read (the programmes aren't needed). */
    private class ChannelListRead(val channels: Map<String, XmltvChannel>) : RuntimeException()

    /** Short label shown under each guide channel in the picker, e.g. "github.com". */
    internal fun guideLabel(t: EpgTarget): String =
        runCatching { java.net.URI(t.url).host?.removePrefix("www.") }.getOrNull()?.takeIf { it.isNotBlank() } ?: t.name

    /** Just a guide file's channel list (the short part at the top of the file), for a guide not stored yet. */
    private fun readChannelList(t: EpgTarget): List<EpgChannelEntry> {
        val channels: Map<String, XmltvChannel> = try {
            openMaybeGzip(epgFile(t.fileId)).use { input ->
                XmltvParser.parse(input, 0L, 0L) { xc -> throw ChannelListRead(LinkedHashMap(xc)) }
            }
            emptyMap()
        } catch (e: ChannelListRead) {
            e.channels
        } catch (e: Exception) {
            Log.w(TAG, "Couldn't read the channel list of ${t.name}", e)
            emptyMap()
        }
        return channels.values.map { EpgChannelEntry(it.id, it.displayNames, it.icon) }
    }

    /**
     * The guides' channel lists, as the last guide update left them: from the stored guide (each
     * file's own list), or for a guide not stored yet, read from the top of its file. Marked with
     * the guide channels already feeding a playlist channel (matched or assigned).
     */
    internal suspend fun sourceListsFromDb(targets: List<EpgTarget>): List<EpgSourceChannels> {
        // Hand-picked guides of channels that are shown, as a guide update counts them.
        val hidden = prefs.currentHiddenEverywhere()
        val shown = _channels.value.filter { !hidden.hides(it.key, it.groupId, it.group) }.mapTo(HashSet()) { it.key }
        val overrides = prefs.userState.first().epgOverrides.filterKeys { it in shown }
        val used = HashMap<String, MutableSet<String>>()
        (_autoMatches.value.values + overrides.values).forEach { used.getOrPut(it.sourceId) { HashSet() } += it.xmltvId }
        val lists = ArrayList<EpgSourceChannels>()
        var fromFiles = 0
        for (t in targets) {
            if (!epgFile(t.fileId).exists()) continue
            val stored = runCatching { guideDb.sourceChannels(t.fileId) }.getOrNull().orEmpty()
            val entries = if (stored.isNotEmpty() || runCatching { guideDb.sourceState(t.fileId) }.getOrNull() != null) {
                stored.map { (id, names, icon) -> EpgChannelEntry(id, names, icon) }
            } else {
                fromFiles++
                readChannelList(t)
            }
            lists += EpgSourceChannels(t.fileId, t.name, guideLabel(t), entries.sortedBy { it.displayName.lowercase() }, used[t.fileId].orEmpty(), guideUsers[t.fileId])
        }
        if (fromFiles > 0) LIVE_REPORT.add("Assign EPG lists: $fromFiles guide(s) not stored yet, their channel lists read from the files")
        return lists
    }

    private val _epgListsLoading = MutableStateFlow(false)
    /** Assign EPG's channel lists are being read (see [ensureSourceLists]). */
    val epgListsLoading: StateFlow<Boolean> = _epgListsLoading.asStateFlow()

    /**
     * Assign EPG or the logo picker opened: the guides' channel lists, from the stored guide.
     * Kept in memory until [releaseSourceLists] (both pickers closed).
     */
    fun ensureSourceLists() {
        listsWanted = true
        if (_epgSources.value.isNotEmpty() || _epgListsLoading.value) return
        _epgListsLoading.value = true
        scope.launch(Dispatchers.IO) {
            try {
                val lists = sourceListsFromDb(collectEpgTargets())
                // Only if still wanted, and nothing filled them in the meantime (a guide update wins).
                if (listsWanted && _epgSources.value.isEmpty()) _epgSources.value = lists
            } catch (e: Exception) {
                Log.w(TAG, "Couldn't get the guides' channel lists", e)
            } finally {
                _epgListsLoading.value = false
            }
        }
    }

    /** Both pickers closed: the lists aren't kept in memory (they're read again next time, in a moment). */
    fun releaseSourceLists() {
        listsWanted = false
        _epgSources.value = emptyList()
    }

    internal fun saveEpgLogos(map: Map<String, String>) {
        runCatching {
            val o = org.json.JSONObject()
            map.forEach { (k, v) -> o.put(k, v) }
            baseDir.mkdirs()
            epgLogosFile.writeText(o.toString())
        }
    }

    internal suspend fun rebuild() {
        mutex.withLock { rebuildLocked() }
    }

    /** "Hide stray entries" switched: the channel list is made again from the downloaded playlists. */
    fun rebuildChannelList() {
        scope.launch { rebuild() }
    }

    /** When the last automatic check finished (see [refreshIfStale]). */
    @Volatile internal var lastAutoCheckAt = 0L

    /** An update you asked for is waiting: automatic checks stop waiting for Nuvio's player. */
    internal val manualQueued = MutableStateFlow(false)

    internal val savedChannelsFile get() = File(baseDir, "channels_cache3.bin")

    /** Channels from the saved list kept for [buildChannels], with each playlist's fingerprint part. */
    internal class Reusable(val channels: List<LiveChannel>, val segments: Map<String, String>)
    @Volatile internal var reusable: Reusable? = null

    /** Each playlist's part of the fingerprint the current channel list was read with. */
    @Volatile internal var builtSegments: Map<String, String> = emptyMap()

    /** Assign EPG needs the full guide-channel lists, which the saved guide skips. */
    @Volatile internal var epgDetailsPending = false

    // ---------------------------------------------------------------- hidden channels

    /** The channels the stored guide left out (hidden in every profile), as last stored. */
    internal val skippedFile get() = File(baseDir, "guide_skipped.txt")
    @Volatile internal var guideSkipped: Set<String>? = null

    internal var hiddenWatch: kotlinx.coroutines.Job? = null

    private var compactJob: kotlinx.coroutines.Job? = null

    /** Gives the guide database's empty space back, a little after a big change, out of the way. */
    internal fun scheduleCompact() {
        compactJob?.cancel()
        compactJob = scope.launch {
            delay(30_000)
            BackgroundWork.awaitIdle()
            mutex.withLock { withContext(Dispatchers.IO) { guideDb.compact() } }
        }
    }

    internal val savedGuideFile get() = File(baseDir, "guide_cache.bin")

    // ---------------------------------------------------------------- guide database

    /** Now/next is a pair of rows, not proof that a contiguous time window was read. */
    internal val noBaseWindow = GuideRangeCache.Window(Long.MAX_VALUE, Long.MIN_VALUE)
    @Volatile internal var guideInDb = false
    /** The stored guide turned out to have no listings around now: match the guides again. */
    @Volatile internal var storedGuideEmpty = false

    /** The stored guide is missing listings for many channels that were matched (it ran out for them). */
    @Volatile internal var guideHoles = false
    @Volatile internal var holeRefreshTried = false
    internal val rangeMutex = Mutex()
    internal val guideNowNext = GuideNowNext()
    @Volatile internal var mappedGuideCache: Pair<Long, Set<String>>? = null

    /** The shown channels' keys that have a guide; kept until the channels or the guide change. */
    @Volatile internal var liveGuideKeysCache: Triple<List<LiveChannel>, Set<String>, Set<String>>? = null

    // This is optional browsing prefetch; the full guide always remains in SQLite.
    internal val guidePrefetchLimit = if (com.nuvio.tv.ui.screens.settings.MemoryBudget.isLowRamTier) 128 else MAX_FULL_RANGE_CHANNELS
    internal val guideRangeCache = GuideRangeCache(maxChannels = guidePrefetchLimit,
        maxPrograms = if (com.nuvio.tv.ui.screens.settings.MemoryBudget.isLowRamTier) 24_000 else 80_000)
    internal var browseRangeJob: kotlinx.coroutines.Job? = null
    internal data class GuideViewport(val keys: Set<String>, val window: GuideRangeCache.Window?)
    @Volatile internal var guideViewport = GuideViewport(emptySet(), null)
    internal val scheduleWindow = GuideWindowLease()
    internal var scheduleReadJob: kotlinx.coroutines.Job? = null
    internal val catchupWindow = GuideWindowLease()
    internal var catchupReadJob: kotlinx.coroutines.Job? = null
    @Volatile internal var catchupLoadedRequest = -1L
    @Volatile internal var catchupLoadedGeneration = -1
    @Volatile internal var catchupLoadedRevision = -1L

    /**
     * Opening Live TV reads only current/next programme models; schedules stay in SQLite.
     */
    /** What [preReadGuide] read ahead: the stored fingerprint, and the priority channels' listings. */
    internal class GuidePreRead(val fingerprint: String?, val at: Long, val keys: List<String>,
        val revision: Long, val window: Map<String, List<EpgProgram>>)

    /** Channels to fill in first: the group you were last looking at, and your Favorites. */
    internal val priorityFile get() = File(baseDir, "guide_priority.txt")

    /** Bumped each time a different guide goes on screen, so a slower read of the one before is dropped. */
    internal val guideShowing = java.util.concurrent.atomic.AtomicInteger()

    /** Programs in memory may be the short form (no descriptions): see [programDetails]. */
    @Volatile var lightPrograms = false
        internal set

    /** A calendar recording can have just the title and times, including with an in-memory guide. */
    internal suspend fun recordingProgramDetails(channelKey: String, startMs: Long): EpgProgram? =
        if (guideInDb) programDetails(channelKey, startMs) else withContext(Dispatchers.Default) {
            _programs.value[channelKey]?.firstOrNull { it.startMs == startMs }
        }

    /**
     * Replenishes due now/next pairs, and loads [fromMs]..[toMs] for supplied visible channels.
     * Browse windows remain bounded; no time span is retained for all channels.
     */
    /** A big read is running: further requests wait for it instead of starting another. */
    internal val rangeBusy = java.util.concurrent.atomic.AtomicInteger(0)

    @Volatile internal var pendingRange: Pair<Long, Long>? = null

    /** Channels whose listings are loaded for the whole guide (as many days ahead as set). */
    internal val fullRangeChannels = java.util.Collections.synchronizedSet(HashSet<String>())

    /**
     * Goes up each time the guide baseline is replaced (a guide
     * update, a rebuild after changing Guide Days Ahead…). The guide screen then asks for its
     * group's days ahead again: before, they were only asked for when you changed group, so
     * after an update the guide ran out "tomorrow" whatever Guide Days Ahead was set to.
     */
    internal val _guideGeneration = MutableStateFlow(0)
    val guideGeneration: StateFlow<Int> = _guideGeneration.asStateFlow()

    internal var fullRangeJob: kotlinx.coroutines.Job? = null

    /** Channels whose archive listings were already fetched this session. */
    internal val archiveFetched = java.util.Collections.synchronizedSet(HashSet<String>())
    internal val archivePermits = kotlinx.coroutines.sync.Semaphore(3)
    @Volatile internal var archivePausedUntil = 0L
    /**
     * Space between catch-up lookups. 0 for providers that never refuse; each "too many
     * requests" doubles it (2 s to 1 minute), and every answer that comes back halves it again.
     */
    @Volatile internal var archiveSpacingMs = 0L
    @Volatile internal var apiFillReported = false

    /** One channel's whole schedule (overlay mode's days, catch-up following into later shows). */
    /** A channel's listings from an hour ago to [days] ahead (series recordings look through these). */
    suspend fun upcomingListings(channelKey: String, days: Int): List<EpgProgram> = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        if (channelKey.startsWith("list:")) return@withContext com.nuvio.tv.livetv.lists.ListChannels.schedule(channelKey).filter { it.stopMs > now - HOUR && it.startMs < now + days * 24 * HOUR }
        if (!guideInDb) return@withContext _programs.value[channelKey].orEmpty()
        runCatching { guideDb.channelRange(channelKey, now - HOUR, now + days * 24 * HOUR) }
            .getOrNull()?.takeIf { it.isNotEmpty() } ?: _programs.value[channelKey].orEmpty()
    }

    /** True while a routine update runs (see [refreshLocked], [rebuildLocked]): its progress isn't announced. */
    @Volatile internal var routineRun = false

    internal data class EpgTarget(
        val fileId: String,
        val sourceId: String?,
        val name: String,
        val url: String,
        val userAgent: String,
        /** A playlist's own (built-in) guide: that playlist. */
        val playlistId: String? = null,
        /** How far this guide's listings are moved (its own time shift), in ms. */
        val shiftMs: Long = 0L,
        /** No user agent typed in for it (or its playlist): turned away, it's asked again as a media player. */
        val autoAgent: Boolean = false,
        /** A country guide from the fill-in database: only for channels of this country, and only where no other guide has them. */
        val fallbackCountry: String? = null
    )

    /** Each guide file's time shift (ms), and each playlist's built-in guide shift, as last collected. */
    @Volatile internal var targetShifts: Map<String, Long> = emptyMap()
    @Volatile internal var playlistGuideShifts: Map<String, Long> = emptyMap()

    internal fun List<EpgProgram>.shiftedBy(ms: Long): List<EpgProgram> =
        if (ms == 0L || isEmpty()) this else map { it.copy(startMs = it.startMs + ms, stopMs = it.stopMs + ms) }

    /**
     * Guide file id -> the playlists it's switched on for, for guides that aren't on for every
     * playlist (as last collected). A guide not listed here is used by every playlist.
     */
    @Volatile internal var guideUsers: Map<String, Set<String>> = emptyMap()

    internal val embeddedEpgUrls = HashMap<String, List<String>>()

    /** Channel key → stream link from an out-of-date saved channel list (see [loadSavedChannels]). */
    internal var previousLinks: Map<String, String> = emptyMap()

    internal class ChannelEntryFailure(cause: Throwable) : RuntimeException(cause)

    /** A guide was left out because memory was nearly full (its earlier listings stay in use). */
    @Volatile internal var guideSkippedForMemory = false
    internal var skippedGuideRetry: kotlinx.coroutines.Job? = null

    // Guides repeat the same few titles a million times: each is checked once.
    internal val placeholderCache = java.util.concurrent.ConcurrentHashMap<String, Boolean>()

    // Named by the playlist's id, made file-safe (see fileNameForId).
    internal fun playlistFile(id: String) = File(playlistDir, "${fileNameForId(id)}.m3u")
    /** An Xtream login's group names in the provider's order (see [PlaylistGroupOrder]). */
    internal fun groupOrderFile(id: String) = File(playlistDir, "${fileNameForId(id)}.groups")
    /** Present for an add-on list that brings its own guide (found when the list is read). */
    internal fun addonGuideFile(id: String) = File(playlistDir, "${fileNameForId(id)}.addonguide")

    /** The providers' own group order, for the guide's group list. */
    internal suspend fun loadGroupOrder() {
        PlaylistGroupOrder.ranks = runCatching {
            val playlists = prefs.currentPlaylists().filter { it.liveEnabled }
            // The same rule as buildChannels: add-on lists don't count.
            val multi = playlists.count { !it.isAddon } > 1
            val ranks = HashMap<String, Int>()
            for (pl in playlists) {
                val f = groupOrderFile(pl.id)
                if (!f.exists()) continue
                f.readLines().filter { it.isNotBlank() }.forEachIndexed { i, name ->
                    ranks.putIfAbsent(if (multi) "${pl.id}::$name" else name, i)
                }
            }
            ranks
        }.getOrDefault(emptyMap())
    }
    // An add-on list's built-in guide is "auto_addon_<playlist id>", so the id is made file-safe here too.
    internal fun epgFile(id: String) = File(epgDir, "${fileNameForId(id)}.xml")

    /** An M3U link answered with something other than channels; [what] says what came back. */
    internal class NotAPlaylistException(val what: String) : Exception(what)

    /** The server answered with an error code (same message as before, the code kept for retries). */
    internal class HttpStatusException(val code: Int, message: String) : IllegalStateException(message)

    internal class XtreamLoginError(message: String) : Exception(message)

    /** Stream formats the provider allows for the account being loaded (from user_info). */
    @Volatile internal var allowedFormats: Set<String> = emptySet()

    internal val expiryWarned = java.util.Collections.synchronizedSet(HashSet<String>())

    /** M3U playlists already looked at for movies, series and a login since the app started. */
    internal val linkLoginChecked: MutableSet<String> = java.util.Collections.synchronizedSet(HashSet())

    /** Counts what's been read from a file, for "Reading guide… 45%". */
    internal class ProgressInputStream(inner: InputStream, private val onProgress: (Long) -> Unit) : java.io.FilterInputStream(inner) {
        private var done = 0L
        override fun read(): Int = super.read().also { if (it >= 0) { done++; onProgress(done) } }
        override fun read(b: ByteArray, off: Int, len: Int): Int = super.read(b, off, len).also { if (it > 0) { done += it; onProgress(done) } }
        override fun skip(n: Long): Long = super.skip(n).also { done += it }
    }

    companion object {

        /** A guide that lost most of its links is a bad download, not the new truth. */
        internal fun guideReadCollapsed(previousLinks: Int, newCoverage: Int): Boolean =
            previousLinks > 2 && newCoverage * 2 < previousLinks
        internal const val TAG = "LiveTvRepository"
        internal const val HOUR = 60L * 60L * 1000L
        /** A server time zone lookup that failed is tried again after this long. */
        internal const val ZONE_RETRY_MS = 2L * 60L * 1000L
        /** A worked-out time zone (fixed offset) is looked up again after this long, in the background. */
        internal const val ZONE_RECHECK_MS = 12L * 60L * 60L * 1000L
        /** How much of the provider's guide is read to find its time zone. */
        internal const val GUIDE_PROBE_BYTES = 64 * 1024
        /** How often to look for playlists and guides past their update time while the app is open. */
        private const val STALE_CHECK_MS = 30L * 60L * 1000L
        /** Opening Live TV doesn't check again this soon after the last automatic check. */
        private const val RECHECK_GAP_MS = 5L * 60L * 1000L
        /** Extra guide hours read ahead, so the window moves along a few times a day, not constantly. */
        /** The most channels of one group whose listings are loaded for every day ahead. */
        internal const val MAX_FULL_RANGE_CHANNELS = 400
        // 3: reparse saved XMLTV files once to recover language-tagged programme titles.
        internal const val GUIDE_CACHE_VERSION = 4
        /**
         * A guide file that had more days than were kept is read again after this long even when
         * the file itself hasn't changed, so its later days come in (see buildProgramsInner).
         */
        internal const val REUSE_MAX_AGE_MS = 20 * HOUR
        internal const val CHANNELS_CACHE_VERSION = 10
        /** Titles guides use when they have no real listing. */
        internal val PLACEHOLDER_TITLES = Regex(
            """(programming|program|programme|no information|no info|no program information|no programme information|""" +
                """to be announced|tba|tbd|n/?a|off air|no data|no epg|not available|information not available|""" +
                """regular programming|scheduled programming|paid programming|coming soon|no program guide available)\.?"""
        )
        /** A movie or episode in an M3U (by its link), not a live channel. */
        /** An Xtream channel, movie or episode link, with the login in it. */
        internal val XTREAM_CHANNEL_LINK = Regex(
            """^(https?://[^/\s?#]+)/(?:live/|movie/|series/)?([^/\s?#]+)/([^/\s?#]+)/\d+(?:\.[A-Za-z0-9]+)?(?:\?.*)?$""",
            RegexOption.IGNORE_CASE
        )

        fun isVodEntry(url: String): Boolean = PlaylistLinks.classify(url) == PlaylistLinks.Kind.VOD

        /** "S01E02", "S1 E2", "S01.E02": named like a series episode, not a channel. */
        internal val EPISODE_NAME = Regex("""\bS\d{1,3}\s*[._-]?\s*E\d{1,4}\b""", RegexOption.IGNORE_CASE)

        /**
         * A playlist whose links say what each entry is (/live/, /movie/, /series/): at least 50
         * marked, and no more than 1 in 100 unmarked. Many providers' live links have no marker at
         * all, so the stray check only applies where nearly everything has one.
         */
        internal fun isMarkedPlaylist(marked: Int, unmarked: Int): Boolean =
            marked >= 50 && unmarked * 100 <= marked

        /**
         * A stray entry in a marked playlist: no marker in its link and named like an episode.
         * Providers' exports sometimes tack these on; they showed up as one-item Live TV groups
         * ("EURO Russian" with "RU | Telekanal S02 E02"). A marked live channel is never one.
         */
        internal fun isStrayEntry(e: M3uEntry): Boolean =
            !PlaylistLinks.hasLivePath(e.url) && EPISODE_NAME.containsMatchIn(e.name)

        /** "Programming", "No information", "To Be Announced"… (no real show to show a poster for). */
        fun isPlaceholderTitle(title: String): Boolean = PLACEHOLDER_TITLES.matches(title.trim().lowercase())

        const val DEFAULT_UA = "Mozilla/5.0 (Linux; Android 12; Android TV) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0 Safari/537.36"
        /** Tried for M3U links that don't send channels to [DEFAULT_UA] (see downloadM3u). */
        const val PLAYER_UA = "VLC/3.0.20 LibVLC/3.0.20"
        /** Answers a guide server gives a user agent it doesn't like (see downloadGuide). */
        internal val GUIDE_AGENT_RETRY_CODES = setOf(401, 403, 404, 406, 451, 884)

        private val qualityTokens = Regex("""\b(fhd|uhd|hd|sd|4k|8k|hevc|h265|h264|1080p|720p|backup|raw)\b|\b(?:fhd|uhd|hd|sd)?\s?\d{2,3}\s?fps\b""")
        private val prefixToken = Regex("""^[a-z]{2,3}\s*[:|]\s*""")
        private val leadingSymbols = Regex("""^[^\p{L}\p{N}\[(|]+""")
        private val bracketed = Regex("""\[.*?]|\(.*?\)""")

        private val countryEnd = Regex("""(\.(com|co|net|tv))?\.[a-z]{2}$""", RegexOption.IGNORE_CASE)

        /** A guide or tvg-id as a name: "GloboSP.br" -> "globosp". */
        internal fun idName(id: String): String = normalize(id.trim().replace(countryEnd, ""))

        /**
         * Country codes a guide id or a channel's tag can name, as the area they belong to. Places
         * whose providers often mix each other's channels under one tag share an area (Germany,
         * Austria and Switzerland; the UK and Ireland; the US and Canada; Australia and New
         * Zealand), so only clearly different countries are told apart. Codes that are just as
         * often a language (EN, ES, AR, PT…) aren't here: those never block a match.
         */
        private val COUNTRY_AREA: Map<String, String> = buildMap {
            listOf("de", "at", "ch").forEach { put(it, "dach") }
            listOf("uk", "gb", "ie").forEach { put(it, "ukie") }
            listOf("us", "ca").forEach { put(it, "usca") }
            listOf("au", "nz").forEach { put(it, "aunz") }
            listOf("fr", "it", "nl", "be", "pl", "bg", "ro", "hu", "gr", "tr", "se", "no", "dk", "fi", "cz", "sk",
                "hr", "rs", "si", "ba", "mk", "al", "ua", "lt", "lv", "ee", "in", "pk", "br", "mx", "il", "za")
                .forEach { put(it, it) }
        }
        private val guideCountryRx = Regex("""\.([a-z]{2})(?:@.*)?$""", RegexOption.IGNORE_CASE)
        private val tagCountryRx = Regex("""^\s*[\[(]?([A-Za-z]{2})[\])]?\s*[|:\-]""")

        /** "TV1.bg" -> Bulgaria's area; null when the id names no country (or a language-like code). */
        internal fun guideCountry(id: String): String? =
            guideCountryRx.find(id.trim())?.groupValues?.get(1)?.lowercase()?.let { COUNTRY_AREA[it] }

        /** "AT| TV1 HD" (or a group "AT | Sport") -> Austria's area; null when it doesn't say. */
        internal fun channelCountry(c: LiveChannel): String? =
            tagCountryRx.find(c.name)?.groupValues?.get(1)?.lowercase()?.let { COUNTRY_AREA[it] }
                ?: tagCountryRx.find(c.group)?.groupValues?.get(1)?.lowercase()?.let { COUNTRY_AREA[it] }

        /** [list] without the channels that clearly belong to another country than [area]. */
        internal fun sameCountry(list: Collection<LiveChannel>, area: String?): Collection<LiveChannel> =
            if (area == null) list else list.filter { c -> channelCountry(c).let { it == null || it == area } }

        internal fun normalize(name: String): String {
            // Fancy letters read as plain ones ("ᴿᴬᵂ ⁶⁰ᶠᵖˢ" is "RAW 60fps", so it's dropped like the
            // plain words are), and emoji or symbols in front ("📺 TV: A&E") don't hide the tag.
            val plain = if (name.all { it.code < 0x80 }) name else com.nuvio.tv.livetv.ui.ChannelNameSort.foldFancy(name)
            var n = plain.lowercase().trim()
            n = n.replace(leadingSymbols, "")
            n = n.replace(prefixToken, "")
            n = n.replace(bracketed, " ")
            n = n.replace(qualityTokens, " ")
            return n.filter { it.isLetterOrDigit() }
        }
    }
}

/** Up to [n] bytes from the start of a stream (InputStream.readNBytes needs Android 13). */
internal fun java.io.InputStream.readNBytesCompat(n: Int): ByteArray {
    val buf = ByteArray(n)
    var total = 0
    while (total < n) {
        val r = read(buf, total, n - total)
        if (r < 0) break
        total += r
    }
    return buf.copyOf(total)
}
