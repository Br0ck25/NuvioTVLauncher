package com.nuvio.tv.livetv.multiview

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nuvio.tv.R
import com.nuvio.tv.core.network.NetworkResult
import com.nuvio.tv.core.poster.CustomPosterScreen
import com.nuvio.tv.data.mediaserver.ServerCatalog
import com.nuvio.tv.domain.model.enabledAddons
import com.nuvio.tv.domain.model.supportsExtra
import com.nuvio.tv.domain.repository.AddonRepository
import com.nuvio.tv.domain.repository.CatalogRepository
import com.nuvio.tv.domain.repository.LibraryRepository
import com.nuvio.tv.domain.repository.WatchProgressRepository
import com.nuvio.tv.livetv.calendar.SideMenuPages
import com.nuvio.tv.livetv.data.LiveTvPreferences
import com.nuvio.tv.livetv.ondemand.VodHomeIds
import com.nuvio.tv.livetv.ondemand.VodItem
import com.nuvio.tv.livetv.record.LiveTvRecorder
import com.nuvio.tv.livetv.record.RecordingStatus
import com.nuvio.tv.youtube.YouTubeProgress
import com.nuvio.tv.youtube.YtItem
import com.nuvio.tv.youtube.YtKind
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/** One group of the Videos tab. [title] is a string resource. */
internal class PaneVideoGroup(val id: String, @param:androidx.annotation.StringRes val title: Int, val videos: List<PaneVideo>)

/** What Multiview's Videos tab lists: what the viewer is watching, their library, nuTube's history and their recordings. */
@HiltViewModel
internal class MultiviewVideosViewModel @Inject constructor(
    @ApplicationContext context: Context,
    progress: WatchProgressRepository,
    library: LibraryRepository,
    recorder: LiveTvRecorder,
    preferences: LiveTvPreferences,
    private val addons: AddonRepository,
    private val catalogs: CatalogRepository,
    private val servers: ServerCatalog,
) : ViewModel() {

    /** nuTube is left out where it is taken off the side menu, as in the app's search. */
    val nuTubeOffered: StateFlow<Boolean> = preferences.settings.map { SideMenuPages.YOUTUBE !in SideMenuPages.hidden(it.sideMenuHidden) }
        .distinctUntilChanged().stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val nuTubeWatched: Flow<List<PaneVideo>> = flow {
        emit(YouTubeProgress.continueWatching(context, limit = NUTUBE_LIMIT, fillFromHistory = true)
            .map { PaneVideo.nuTube(it.videoId, it.title, it.channel, it.poster) })
    }

    val groups: StateFlow<List<PaneVideoGroup>> = combine(
        progress.continueWatching.onStart { emit(emptyList()) },
        library.libraryItems.onStart { emit(emptyList()) },
        nuTubeWatched.onStart { emit(emptyList()) },
        recorder.openRecordings,
        nuTubeOffered,
    ) { watching, saved, nuTube, recordings, offered ->
        listOf(
            PaneVideoGroup("watching", R.string.continue_watching, watching.sortedByDescending { it.lastWatched }.mapNotNull(PaneVideo::of)),
            PaneVideoGroup("library", R.string.library_title, saved.sortedByDescending { it.listedAt }.mapNotNull(PaneVideo::of)),
            PaneVideoGroup("nutube", R.string.button_mapper_page_nutube, if (offered) nuTube else emptyList()),
            PaneVideoGroup("recordings", R.string.home_rows_recordings_title,
                recordings.filter { it.status != RecordingStatus.FAILED }.sortedByDescending { it.startedAtMs }.map(PaneVideo::of)),
        ).map { PaneVideoGroup(it.id, it.title, it.videos.distinctBy(PaneVideo::key)) }.filter { it.videos.isNotEmpty() }
    }.flowOn(Dispatchers.IO).stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Films and shows the viewer's add-ons and media servers know by [query], the first of each catalog in turn. */
    suspend fun searchTitles(query: String): List<PaneVideo> = withContext(Dispatchers.IO) {
        val sources = (addons.getInstalledAddons().first().enabledAddons() + servers.searchAddons.first()).flatMap { addon ->
            addon.catalogs.filter { catalog ->
                catalog.supportsExtra("search") && catalog.extra.none { it.isRequired && !it.name.equals("search", ignoreCase = true) }
            }.map { addon to it }
        }
        val found = coroutineScope {
            sources.map { (addon, catalog) ->
                async {
                    withTimeoutOrNull(SEARCH_WAIT_MS) {
                        runCatching {
                            catalogs.getCatalog(
                                addonBaseUrl = addon.baseUrl, addonId = addon.id, addonName = addon.displayName, catalogId = catalog.id,
                                catalogName = catalog.name, type = catalog.apiType, extraArgs = mapOf("search" to query),
                                posterScreen = CustomPosterScreen.SEARCH,
                            ).first { it !is NetworkResult.Loading }
                        }.getOrNull()
                    }?.let { (it as? NetworkResult.Success)?.data?.items }.orEmpty().take(PER_CATALOG).mapNotNull(PaneVideo::of)
                }
            }.awaitAll()
        }
        (0 until PER_CATALOG).flatMap { at -> found.mapNotNull { it.getOrNull(at) } }.distinctBy(PaneVideo::key)
    }

    private companion object {
        const val NUTUBE_LIMIT = 40
        const val PER_CATALOG = 15
        const val SEARCH_WAIT_MS = 12_000L
    }
}

/** A title of the provider's for a pane. */
internal fun PaneVideo.Companion.of(item: VodItem): PaneVideo = PaneVideo(
    PaneVideo.Kind.TITLE, VodHomeIds.metaId(item.uid), item.name, item.icon, line = item.year?.toString(), type = item.kind.key,
)

/** A nuTube video for a pane, or null for a channel or playlist. */
internal fun PaneVideo.Companion.of(item: YtItem): PaneVideo? {
    val id = item.videoId?.takeIf { item.kind == YtKind.VIDEO } ?: return null
    return nuTube(id, item.title, item.author, item.thumbnail, item.isLive)
}
