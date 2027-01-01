package com.nuvio.tv.livetv.ondemand

import com.nuvio.tv.livetv.model.PlaylistSource
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

/** "Update Now" on a playlist, after its channels were asked for again: its movies and series too, when they're on. */
suspend fun OnDemandRepository.followPlaylistUpdate(source: PlaylistSource) {
    if (!source.enabled || !source.hasVod || !source.importVod) { refreshSoon(); return }
    // Movies listed in the playlist itself are read from its saved file, so the new one has to be there first.
    if (!source.hasCatalog && source.vodInPlaylist) withTimeoutOrNull(120_000) {
        prefs.playlists.first { list ->
            list.firstOrNull { it.id == source.id }.let { it == null || it.lastUpdatedMs != source.lastUpdatedMs || it.lastError != source.lastError }
        }
    }
    refreshNow(source.id)
}
