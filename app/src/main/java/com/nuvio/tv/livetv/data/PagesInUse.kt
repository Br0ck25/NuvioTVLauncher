package com.nuvio.tv.livetv.data

import com.nuvio.tv.livetv.calendar.CalendarPlan
import com.nuvio.tv.livetv.calendar.SideMenuPages
import com.nuvio.tv.livetv.home.HomeLiveRow
import com.nuvio.tv.livetv.model.LiveTvSettings
import com.nuvio.tv.livetv.sports.SportsFollows
import com.nuvio.tv.livetv.sports.SportsSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

// A page switched off in Settings → Sidebar stops only what nothing else uses. In doubt, the work goes on.
// What was saved stays, and so does what someone added or set by hand.

/** Whether the Sports page is on for the profile in use, as it changes. */
internal val LiveTvPreferences.sportsOn: Flow<Boolean>
    get() = combine(sportsSettingsJson, sportsShowInSidebar) { _, _ -> }.map { sportsShowInSidebarNow() }.distinctUntilChanged()

/** Teams, leagues and games chosen by hand: their scores, reminders and Calendar entries don't depend on a page. */
internal val SportsFollows.chosen: Boolean
    get() = teams.isNotEmpty() || leagues.isNotEmpty() || reminders.isNotEmpty() || alertGames.isNotEmpty()

/** Whether something besides the Sports page uses Sports: followed teams, scores in Live TV, or a Sports row on Home. */
internal val LiveTvPreferences.sportsStillNeeded: Flow<Boolean>
    get() = combine(
        sportsMineJson.map { SportsFollows.fromJson(it).chosen }.distinctUntilChanged(),
        sportsSettingsJson.map { json -> SportsSettings.fromJson(json).let { it.scoreOnInfoBar || it.pinnedScores } }.distinctUntilChanged(),
        homeRowsJson.map { json -> HomeLiveRow.decode(json).any { it.kind == HomeLiveRow.KIND_SPORTS } }.distinctUntilChanged(),
        settings.map { it.showInSidebar }.distinctUntilChanged(),
        playlists.map { list -> list.any { it.liveEnabled } }.distinctUntilChanged()
    ) { chosen, scores, homeRow, liveTv, channels -> chosen || (liveTv && channels && (scores || homeRow)) }.distinctUntilChanged()

/** Whether anything uses Sports: its page, or something else ([sportsStillNeeded]). */
internal val LiveTvPreferences.sportsInUse: Flow<Boolean>
    get() = combine(sportsOn, sportsStillNeeded) { on, needed -> on || needed }.distinctUntilChanged()

/** Whether a Home row still shows with [s]: Live TV and On Demand switched off take theirs. Every row was added by hand. */
internal fun HomeLiveRow.staysOnHome(s: LiveTvSettings): Boolean =
    (s.showInSidebar || isSavedRow) && (kind != HomeLiveRow.KIND_VOD || s.onDemandEnabled)

/** With Live TV off: a recording, reminder, Calendar plan or followed team still needs the channels and the guide. */
internal suspend fun LiveTvRepository.neededForWhatIsSet(): Boolean =
    recordingsSet() || SportsFollows.fromJson(prefs.sportsMineJson.first()).chosen || prefs.userState.first().reminders.isNotEmpty() || CalendarPlan.decode(prefs.calendarPlans.first()).isNotEmpty()

/** Whether anything uses the channels and the guide: Live TV, Sports, or something already set. */
internal suspend fun LiveTvRepository.inUse(): Boolean =
    prefs.settings.first().showInSidebar || prefs.sportsShowInSidebarNow() || neededForWhatIsSet()

/** Switched off while the app runs: lets go of the guide in memory. Switched on again: catches up at once. */
internal suspend fun LiveTvRepository.followPageSwitch() {
    combine(prefs.settings.map { it.showInSidebar }.distinctUntilChanged(), prefs.sportsInUse) { live, sports -> live || sports }
        .distinctUntilChanged().drop(1).collect { on ->
            if (on) refreshIfStale() else if (!inUse()) releaseOffScreenGuide()
        }
}

/**
 * The pages ([SideMenuPages]) that are off and that nothing still on uses: their own page in Settings goes too. Live TV's is
 * where Sports and On Demand get their playlists, so it stays for them. [nuTubeOnHome]: Home's row of nuTube videos is on.
 */
internal fun LiveTvRepository.pagesWithNothingToSet(nuTubeOnHome: Flow<Boolean>): Flow<Set<String>> {
    val alreadySet = combine(prefs.sportsMineJson, prefs.userState, prefs.calendarPlans) { _, _, _ -> }.map { neededForWhatIsSet() }.distinctUntilChanged()
    val liveTv = combine(prefs.settings, prefs.sportsOn, prefs.playlists, alreadySet) { s, sports, playlists, set ->
        s.showInSidebar || set || (playlists.isNotEmpty() && (sports || s.onDemandEnabled))
    }.distinctUntilChanged()
    val rows = prefs.homeRowsJson.map { json -> HomeLiveRow.decode(json).map { it.kind }.toSet() }.distinctUntilChanged()
    return combine(prefs.settings, liveTv, prefs.sportsInUse, rows, nuTubeOnHome) { s, live, sports, onHome, videos ->
        val off = SideMenuPages.hidden(s.sideMenuHidden)
        buildSet {
            if (!live) add(SideMenuPages.LIVE_TV)
            if (!sports) add(SideMenuPages.SPORTS)
            if (!s.onDemandEnabled) add(SideMenuPages.ON_DEMAND)
            if (SideMenuPages.CALENDAR in off) add(SideMenuPages.CALENDAR)
            if (SideMenuPages.YOUTUBE in off && !videos && HomeLiveRow.KIND_NUTUBE !in onHome) add(SideMenuPages.YOUTUBE)
            // Radio is Music's own tab, with its settings among Music's.
            if (SideMenuPages.MUSIC in off && SideMenuPages.RADIO in off && HomeLiveRow.KIND_MUSIC !in onHome) add(SideMenuPages.MUSIC)
        }
    }.distinctUntilChanged()
}
