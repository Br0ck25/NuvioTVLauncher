package com.nuvio.tv.ui.screens.settings

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import com.nuvio.tv.core.apps.AppTileShape
import com.nuvio.tv.core.apps.InstalledApp
import com.nuvio.tv.core.apps.InstalledAppsViewModel
import com.nuvio.tv.core.profile.ProfileManager
import com.nuvio.tv.mediaextras.LocalMediaAccess
import com.nuvio.tv.mediaextras.MediaAccess
import com.nuvio.tv.mediaextras.MusicSession
import com.nuvio.tv.ui.components.NuvioScrollDefaults
import com.nuvio.tv.core.torrent.TorrentCacheState
import com.nuvio.tv.core.torrent.TorrentSettingsData
import com.nuvio.tv.core.torrent.TorrentState
import com.nuvio.tv.data.local.LayoutPreferenceDataStore
import com.nuvio.tv.data.local.PlayerSettings
import com.nuvio.tv.domain.model.AppSkin
import com.nuvio.tv.domain.model.AppTheme
import com.nuvio.tv.domain.model.ExperienceMode
import com.nuvio.tv.domain.model.SettingsUiStyle
import com.nuvio.tv.launcher.AppIconSettingsState
import com.nuvio.tv.livetv.model.LiveTvSettings
import com.nuvio.tv.livetv.ondemand.VodDownloadFolder
import com.nuvio.tv.livetv.ondemand.VodDownloads
import com.nuvio.tv.livetv.ondemand.VodDownloadsEntryPoint
import com.nuvio.tv.livetv.startup.LiveTvStartupEntryPoint
import com.nuvio.tv.livetv.ui.HomeCardSizeEntryPoint
import com.nuvio.tv.ui.screens.party.PartyViewModel
import com.nuvio.tv.ui.theme.NuvioTheme
import dagger.hilt.internal.GeneratedComponent
import dagger.hilt.internal.GeneratedComponentManager
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf

/** Stands in for the app where a settings row reaches past its view model for the profile and its downloads. */
class SettingsTestApp : Application(), GeneratedComponentManager<Any> {
    private val profiles = mockk<ProfileManager>(relaxed = true) {
        every { rememberLastProfileEnabled } returns MutableStateFlow(false)
        every { startupSplashEnabled } returns MutableStateFlow(true)
        every { activeProfileId } returns MutableStateFlow(1)
        every { activeProfileReady } returns MutableStateFlow(true)
    }
    private val downloads = mockk<VodDownloads>(relaxed = true) {
        every { folder(any()) } returns MutableStateFlow(VodDownloadFolder("usb", "USB Drive/Nuvio Downloads"))
        every { videoFolder(any()) } returns MutableStateFlow(null)
        every { songFolder(any()) } returns MutableStateFlow(null)
    }
    private val layout = mockk<LayoutPreferenceDataStore>(relaxed = true) { every { pageCards } returns flowOf(null) }
    private val component = mockk<GeneratedComponent>(
        moreInterfaces = arrayOf(LiveTvStartupEntryPoint::class, VodDownloadsEntryPoint::class, HomeCardSizeEntryPoint::class, ProfileManagerEntryPoint::class)
    ) {
        every { (this@mockk as HomeCardSizeEntryPoint).layoutPreferences() } returns layout
        every { (this@mockk as LiveTvStartupEntryPoint).profileManager() } returns profiles
        every { (this@mockk as ProfileManagerEntryPoint).profileManager() } returns profiles
        every { (this@mockk as VodDownloadsEntryPoint).vodDownloads() } returns downloads
    }

    /** In place of the one above, for a test about more of the app. */
    var otherComponent: GeneratedComponent? = null

    override fun generatedComponent(): Any = otherComponent ?: component
}

/** The whole Settings screen, with its rail and pages, on made-up view models. */
internal class SettingsScreenHarness(
    private val style: SettingsUiStyle = SettingsUiStyle.ZEN,
    private val skin: AppSkin = AppSkin.CLASSIC,
    mode: ExperienceMode = ExperienceMode.ADVANCED,
    ambient: AmbientModeSettingsUiState = AmbientModeSettingsUiState(),
    phoneSameAsTv: Boolean = true,
    ownSkins: Map<com.nuvio.tv.domain.model.SkinPiece, AppSkin> = emptyMap(),
    modernSidebar: Boolean = false,
    sidebarHidden: Boolean = false,
    pickedSidebar: Boolean? = null,
) {
    private val store = ViewModelStore()
    private val owner = object : ViewModelStoreOwner {
        override val viewModelStore = store
    }

    private inline fun <reified T : ViewModel> put(model: T) =
        store.put("androidx.lifecycle.ViewModelProvider.DefaultKey:" + T::class.java.canonicalName, model)

    val themes = mockk<ThemeSettingsViewModel>(relaxed = true) {
        every { uiState } returns MutableStateFlow(
            ThemeSettingsUiState(themesLoaded = true, selectedTheme = AppTheme.OCEAN, settingsUiStyle = style, ownSkins = ownSkins, launcherSkin = skin,
                phoneSameAsTv = phoneSameAsTv)
        )
        every { appIconState } returns MutableStateFlow(AppIconSettingsState())
        every { consumeStyleFocusRestore() } returns false
    }

    init {
        put(mockk<ProfileSettingsViewModel>(relaxed = true) {
            every { isPrimaryProfileActive } returns MutableStateFlow(true)
            every { isAddonManagementReadOnly } returns MutableStateFlow(false)
        })
        put(mockk<ExperienceModeSettingsViewModel>(relaxed = true) { every { this@mockk.mode } returns flowOf(mode) })
        put(mockk<PartyViewModel>(relaxed = true) { every { party.available } returns MutableStateFlow(false) })
        put(themes)
        put(mockk<LayoutSettingsViewModel>(relaxed = true) {
            every { uiState } returns MutableStateFlow(LayoutSettingsUiState(modernSidebarEnabled = modernSidebar, sidebarCollapsedByDefault = sidebarHidden))
            every { streamBadgeUiState } returns MutableStateFlow(StreamBadgeSettingsUiState())
            every { customPosterQrState } returns MutableStateFlow(CustomPosterQrState())
        })
        put(mockk<InstalledAppsViewModel>(relaxed = true) {
            every { homeApps } returns MutableStateFlow(ownApps)
            coEvery { image(any(), any(), any()) } answers { art(firstArg(), secondArg()) }
        })
        put(mockk<LookViewModel>(relaxed = true) {
            every { liveSettings } returns MutableStateFlow(LiveTvSettings())
            every { this@mockk.playerSettings } returns MutableStateFlow(PlayerSettings())
            every { pageCards } returns MutableStateFlow(null)
            every { cardPage } returns com.nuvio.tv.ui.components.CardPage.DISCOVER
            every { consumePickedSidebar() } returns pickedSidebar
        })
        put(mockk<IconPackSettingsViewModel>(relaxed = true) {
            every { uiState } returns MutableStateFlow(IconPackSettingsUiState())
            every { ownPackInstalled } returns MutableStateFlow(false)
            every { ownPackStatus } returns null
        })
        put(mockk<AmbientModeSettingsViewModel>(relaxed = true) { every { uiState } returns MutableStateFlow(ambient) })
        put(mockk<PlaybackSettingsViewModel>(relaxed = true) {
            every { playerSettings } returns flowOf(PlayerSettings())
            every { lastPlaybackDiagnostics } returns flowOf(com.nuvio.tv.core.player.LastPlaybackDiagnostics.EMPTY)
            every { transparentLetterbox } returns flowOf(false)
            every { zeroDoviLevel5 } returns flowOf(false)
            every { releaseDecoderOnBackground } returns flowOf(false)
            every { torrentSettingsFlow } returns flowOf(TorrentSettingsData())
            every { torrentCacheState } returns MutableStateFlow(TorrentCacheState())
            every { torrentState } returns MutableStateFlow(TorrentState.Idle)
            every { installedAddonNames } returns flowOf(emptyList())
            every { enabledPluginNames } returns flowOf(emptyList())
        })
        put(mockk<AdvancedSettingsViewModel>(relaxed = true) { every { uiState } returns MutableStateFlow(AdvancedSettingsUiState()) })
        put(mockk<TraktViewModel>(relaxed = true) { every { uiState } returns MutableStateFlow(TraktUiState()) })
        put(mockk<SimklSettingsViewModel>(relaxed = true) { every { uiState } returns MutableStateFlow(SimklSettingsUiState()) })
        put(mockk<MdbListTrackerViewModel>(relaxed = true) {
            every { uiState } returns MutableStateFlow(MdbListTrackerUiState())
            every { libraryLists } returns MutableStateFlow(MdbListLibraryListsUiState())
        })
        put(mockk<WeTrakrSettingsViewModel>(relaxed = true) { every { state } returns MutableStateFlow(com.nuvio.tv.data.wetrakr.WeTrakrAuthState()) })
        put(mockk<TrackingSettingsViewModel>(relaxed = true) {
            every { uiState } returns MutableStateFlow(TrackingSettingsUiState())
            every { rewatchUpgradeRequested } returns MutableStateFlow(false)
        })
    }

    /** The pages of their own that were opened. */
    val opened = mutableListOf<String>()

    /** [content] on these view models. */
    @Composable
    fun Provide(content: @Composable () -> Unit) = CompositionLocalProvider(LocalViewModelStoreOwner provides owner, content = content)

    @OptIn(ExperimentalFoundationApi::class) // LocalBringIntoViewSpec
    @Composable
    fun Content() {
        val context = LocalContext.current
        val access = remember { MediaAccess(1, MusicSession(context, 1), openVideos = {}, openMusic = { opened += "music" }, openMusicIntegrations = { opened += "music_integrations" }) }
        NuvioTheme(appTheme = AppTheme.OCEAN, settingsUiStyle = style, launcherSkin = skin) {
            CompositionLocalProvider(
                LocalViewModelStoreOwner provides owner,
                LocalBringIntoViewSpec provides NuvioScrollDefaults.smoothScrollSpec, // As MainActivity does
                LocalMediaAccess provides access,
            ) { SettingsScreen(
                    showBuiltInHeader = true,
                    onNavigateToDiscoverRoute = { opened += it },
                    onNavigateToCatalogOrder = { opened += "catalog order" },
                    onNavigateToSearchResults = { opened += "search results" },
                    onNavigateToCollections = { opened += "collections" },
                    onNavigateToPlugins = { opened += "plugins" },
                    onNavigateToSupportersContributors = { opened += "supporters" }
                ) }
        }
    }
}

/** Apps with art of their own, as on a person's TV: banners on a color, and icons. */
internal val ownApps = listOf("Netflix", "YouTube", "Plex", "Spotify", "Prime Video", "Disney+", "Twitch", "Jellyfin Media Player", "Kodi", "Tubi", "VLC", "Steam Link", "Files")
    .mapIndexed { i, name -> InstalledApp("app.$i", name, isTvApp = true) }

private fun art(app: InstalledApp, shape: AppTileShape): Bitmap {
    val wide = shape == AppTileShape.BANNER
    val at = ownApps.indexOf(app)
    return Bitmap.createBitmap(if (wide) 320 else 180, 180, Bitmap.Config.ARGB_8888).also { bitmap ->
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE; textSize = if (wide) 44f else 90f; textAlign = Paint.Align.CENTER }
        Canvas(bitmap).apply {
            drawColor(android.graphics.Color.HSVToColor(floatArrayOf(at * 47f % 360, 0.7f, 0.6f)))
            drawText(if (wide) app.label.take(12) else app.label.take(1), bitmap.width / 2f, if (wide) 105f else 122f, paint)
        }
    }
}
