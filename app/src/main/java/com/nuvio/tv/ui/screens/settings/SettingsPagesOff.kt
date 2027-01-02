package com.nuvio.tv.ui.screens.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuvio.tv.data.local.LayoutPreferenceDataStore
import com.nuvio.tv.livetv.calendar.SideMenuPages
import com.nuvio.tv.livetv.data.LiveTvRepository
import com.nuvio.tv.livetv.data.pagesWithNothingToSet
import com.nuvio.tv.youtube.YouTubeSettings
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach

@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface SettingsPagesOffEntryPoint {
    fun liveTvRepository(): LiveTvRepository
    fun layoutPreferences(): LayoutPreferenceDataStore
}

/** What it was last time, so Settings doesn't open with a page that then goes away. */
@Volatile private var lastOff: Set<SettingsCategory> = emptySet()

/** The pages of Settings left out because their page is off in Settings › Sidebar and nothing else uses them; none with Hide Unused Settings off. */
@Composable
internal fun rememberSettingsPagesOff(): Set<SettingsCategory> {
    val context = LocalContext.current.applicationContext
    val pages = remember(context) {
        // Null only in a test whose app has no Live TV.
        val app = runCatching { EntryPointAccessors.fromApplication(context, SettingsPagesOffEntryPoint::class.java) }.getOrNull() ?: return@remember null
        val off = app.liveTvRepository().pagesWithNothingToSet(YouTubeSettings.homeRowChanges.map { YouTubeSettings.continueWatchingOnHome(context) })
        combine(app.layoutPreferences().hideUnusedSettings, off) { hide, pages -> if (hide) pages.mapNotNullTo(HashSet(), SETTINGS_OF_PAGE::get) else emptySet<SettingsCategory>() }
            .onEach { lastOff = it }
            .flowOn(Dispatchers.Default)
    }
    val off by remember(pages) { pages ?: flowOf(emptySet()) }.collectAsStateWithLifecycle(initialValue = if (pages == null) emptySet() else lastOff)
    return off
}

private val SETTINGS_OF_PAGE = mapOf(
    SideMenuPages.LIVE_TV to SettingsCategory.LIVE_TV,
    SideMenuPages.SPORTS to SettingsCategory.SPORTS,
    SideMenuPages.ON_DEMAND to SettingsCategory.ON_DEMAND,
    SideMenuPages.CALENDAR to SettingsCategory.CALENDAR,
    SideMenuPages.YOUTUBE to SettingsCategory.YOUTUBE,
    SideMenuPages.MUSIC to SettingsCategory.MUSIC,
)
