package com.nuvio.tv.music

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.music.bitchord.data.model.Song
import com.nuvio.tv.R
import com.nuvio.tv.mobile.ChannelPicture
import com.nuvio.tv.mobile.rememberIsMobileView
import com.nuvio.tv.ui.components.NuvioSectionHeading
import com.nuvio.tv.ui.components.listTopFade
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.youtube.focusSoon

/**
 * Your picture in Music's top bar opens this, as nuTube's opens its You page: your name, then Liked Songs, Downloaded
 * and History, what you played last and [playlists]. Accounts are behind Manage.
 */
@Composable
internal fun MusicYouScreen(
    picture: String?,
    name: String,
    likedCount: Int,
    recents: List<Song>,
    pageArt: MusicPageArt,
    onBack: () -> Unit,
    onManage: () -> Unit,
    onOpenLiked: () -> Unit,
    onOpenLocal: () -> Unit,
    onOpenHistory: () -> Unit,
    onPlay: (List<Song>, Int) -> Unit,
    playlists: @Composable () -> Unit,
) {
    val list = rememberLazyListState()
    val first = remember { FocusRequester() }
    pageArt.Show(photo = null, tint = null, list = list, onBack = onBack)
    LaunchedEffect(Unit) { focusSoon(first) }
    LazyColumn(
        Modifier.fillMaxSize().listTopFade(list),
        state = list,
        verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.xl),
        contentPadding = PaddingValues(top = NuvioTheme.spacing.sm, bottom = NuvioTheme.spacing.xl),
    ) {
        item(key = "name") {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = musicEdge()),
                horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.lg), verticalAlignment = Alignment.CenterVertically
            ) {
                if (!rememberIsMobileView()) MusicBackButton(onBack) // Upright it is in the top line
                ChannelPicture(picture, name, 64.dp)
                NuvioSectionHeading(name, Modifier.weight(1f))
                MusicButton(stringResource(R.string.music_account_manage), onManage, icon = Icons.Default.ManageAccounts)
            }
        }
        item(key = "pins") { LibraryPins(likedCount, onOpenLiked, onOpenLocal, onOpenHistory, Modifier.padding(horizontal = musicEdge()), first) }
        if (recents.isNotEmpty()) item(key = "recent") { MusicCuratedSongsRow(stringResource(R.string.music_section_recently_played), songs = recents, onPlay = onPlay) }
        item(key = "playlists") { playlists() }
    }
}
