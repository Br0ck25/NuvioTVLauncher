package com.nuvio.tv.livetv.multiview

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuvio.tv.R
import com.nuvio.tv.core.profile.ActiveProfile
import com.nuvio.tv.mobile.rememberMultiviewOffered
import com.nuvio.tv.ui.components.NuvioMenuRow

/** Multiview's entries for the menu of [video], each with what it does: add it, and open Multiview once something waits there. */
@Composable
internal fun rememberMultiviewActions(video: PaneVideo?): List<Pair<String, () -> Unit>> {
    if (video == null || !rememberMultiviewOffered()) return emptyList()
    val context = LocalContext.current
    val waiting by MultiviewQueue.count.collectAsStateWithLifecycle()
    val add = stringResource(R.string.iptv_menu_add_to_multiview) to {
        MultiviewQueue.addAndAnnounce(context, PaneVideos.remember(ActiveProfile.id, video).key)
    }
    return if (waiting == 0) listOf(add) else listOf(add, stringResource(R.string.multiview_open_with, waiting) to MultiviewQueue::requestOpen)
}

/** Multiview's rows in the menu of a film, show, nuTube video or recording; none where Multiview isn't offered. */
@Composable
internal fun MultiviewLines(video: PaneVideo?, onDone: () -> Unit) {
    rememberMultiviewActions(video).forEach { (label, act) -> NuvioMenuRow(label, onClick = { onDone(); act() }) }
}
