package com.nuvio.tv.livetv.multiview

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuvio.tv.R
import com.nuvio.tv.livetv.mui.MuiRoundButton
import com.nuvio.tv.livetv.ondemand.rememberOnDemandSearchResults
import com.nuvio.tv.ui.screens.search.rememberNuTubeSearch
import com.nuvio.tv.youtube.YouTubeViewModel
import kotlinx.coroutines.delay

/** The Videos tab's lists and its search, as the channel picker takes them. */
internal class MultiviewVideos(
    val groups: List<MultiviewGroup>,
    val results: List<MultiviewChannelOption>,
    val searching: Boolean,
    val onSearch: (String) -> Unit,
    private val lists: Map<String, List<PaneVideo>>,
    private val found: List<PaneVideo>,
) {
    fun optionsIn(groupId: String?): List<MultiviewChannelOption> = lists[groupId].orEmpty().map(PaneVideo::asOption)

    /** The video behind a picked row. */
    fun video(key: String): PaneVideo? = found.firstOrNull { it.key == key } ?: lists.values.firstNotNullOfOrNull { list -> list.firstOrNull { it.key == key } }
}

private fun PaneVideo.asOption() = MultiviewChannelOption(key, name, 0, "", picture = picture, line = line.orEmpty())

/** [used]: the Videos tab has been opened; until then nothing is loaded for it. */
@Composable
internal fun rememberMultiviewVideos(used: Boolean): MultiviewVideos? {
    if (!used) return null
    val context = LocalContext.current
    val model: MultiviewVideosViewModel = hiltViewModel()
    val groups by model.groups.collectAsStateWithLifecycle()
    val nuTubeOffered by model.nuTubeOffered.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    val words = query.trim()
    val titles by produceState("" to emptyList<PaneVideo>(), words) {
        if (words.length < 2) { value = words to emptyList(); return@produceState }
        delay(TYPING_PAUSE_MS)
        value = words to model.searchTitles(words)
    }
    val provider = rememberOnDemandSearchResults(words, enabled = true)
    val nuTube = rememberNuTubeSearch(words, enabled = nuTubeOffered, everyKind = false)
    return remember(groups, titles, provider.items, provider.searching, nuTube.rows, nuTube.searching, words, context) {
        val lists = groups.associate { it.id to it.videos }
        val found = if (words.length < 2) emptyList() else {
            val own = lists.values.flatten().filter { it.name.contains(words, ignoreCase = true) }
            (own + titles.second + provider.items.map { PaneVideo.of(it) } + nuTube.rows.flatMap { it.items }.mapNotNull { PaneVideo.of(it) })
                .distinctBy(PaneVideo::key)
        }
        MultiviewVideos(
            groups = groups.map { MultiviewGroup(it.id, context.getString(it.title), it.videos.size) },
            results = found.map(PaneVideo::asOption),
            searching = words.length >= 2 && (titles.first != words || provider.searching || nuTube.searching),
            onSearch = { query = it },
            lists = lists,
            found = found,
        )
    }
}

/** nuTube's links are looked up by its own model, which has to be there while a pane plays a video of it. */
@Composable
internal fun KeepNuTubeReady(needed: Boolean) {
    if (needed) hiltViewModel<YouTubeViewModel>()
}

/** What a remote's media key does to a film or video: 0 for play and pause, or how far to move; null for other keys. */
internal fun multiviewSteerKey(key: Key): Long? = when (key) {
    Key.MediaPlayPause, Key.MediaPlay, Key.MediaPause -> 0L
    Key.MediaRewind, Key.MediaPrevious -> -STEP_MS
    Key.MediaFastForward, Key.MediaNext -> STEP_MS
    else -> null
}

/** The bar's buttons for a film or video with the sound: back, play or pause, forward. Nothing for a channel. */
@Composable
internal fun MultiviewSteerButtons(pane: MultiviewPaneState?, onPause: () -> Unit, onSeek: (Long) -> Unit) {
    if (pane?.isSteerable != true || pane.error != null) return
    val stopped = pane.isPaused || pane.isEnded
    MuiRoundButton(Icons.Default.FastRewind, stringResource(R.string.tv_link_rewind), small = true) { onSeek(-STEP_MS) }
    MuiRoundButton(
        if (stopped) Icons.Default.PlayArrow else Icons.Default.Pause, stringResource(if (stopped) R.string.cd_play else R.string.cd_pause), small = true,
        onClick = onPause,
    )
    MuiRoundButton(Icons.Default.FastForward, stringResource(R.string.tv_link_forward), small = true) { onSeek(STEP_MS) }
}

private const val STEP_MS = 10_000L
private const val TYPING_PAUSE_MS = 400L
