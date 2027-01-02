package com.nuvio.tv.music

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.music.bitchord.data.model.Song
import com.nuvio.tv.mobile.PhoneTvLink
import com.nuvio.tv.mobile.mobileDp
import com.nuvio.tv.ui.components.pageBackground
import com.nuvio.tv.ui.theme.NuvioTheme

/** Integrations and the pages its cards open. */
internal enum class MusicServicePage { INTEGRATIONS, SOURCES, NAVIDROME, EMBY, WEBDAV }

/** [page] of Integrations; [onPage] gets the one to show next, or null when Integrations closes. In the Music page and in Settings. */
@Composable
internal fun MusicIntegrationsPages(page: MusicServicePage, onPage: (MusicServicePage?) -> Unit, onPlay: (List<Song>, Int) -> Unit) {
    val back = { onPage(MusicServicePage.INTEGRATIONS) }
    val play: (List<Song>, Int) -> Unit = { songs, index -> onPage(null); onPlay(songs, index) }
    when (page) {
        MusicServicePage.INTEGRATIONS -> MusicIntegrationsScreen(
            onClose = { onPage(null) },
            onOpenWebDav = { onPage(MusicServicePage.WEBDAV) },
            onOpenNavidrome = { onPage(MusicServicePage.NAVIDROME) },
            onOpenEmby = { onPage(MusicServicePage.EMBY) },
            onOpenSources = { onPage(MusicServicePage.SOURCES) }
        )
        MusicServicePage.SOURCES -> MusicSourcesScreen(onClose = back)
        MusicServicePage.NAVIDROME -> MusicNavidromeScreen(onClose = back, onPlay = play)
        MusicServicePage.EMBY -> MusicEmbyScreen(onClose = back, onPlay = play)
        MusicServicePage.WEBDAV -> MusicWebDavScreen(onClose = back, onPlay = play)
    }
}

/** Settings › Music › Integrations, a page of its own over Settings. Songs played from a server there open Now Playing ([onOpenMusic]). */
@Composable
internal fun MusicIntegrationsInSettings(onBack: () -> Unit, onOpenMusic: () -> Unit) = MusicTextTheme {
    val context = LocalContext.current
    var page by rememberSaveable { mutableStateOf(MusicServicePage.INTEGRATIONS) }
    // As the Music page does, before the pages' own: they write to the library and the sync it loads.
    LaunchedEffect(Unit) { MusicPlayer.init(context) }
    // Without Music's bar over it: as far from a TV's edges as the other pages of Settings.
    Box(Modifier.fillMaxSize().pageBackground(NuvioTheme.colors.Page).padding(horizontal = mobileDp(NuvioTheme.spacing.xl, NuvioTheme.spacing.none)).padding(top = mobileDp(NuvioTheme.spacing.xl, NuvioTheme.spacing.none))) {
        MusicIntegrationsPages(page, onPage = { if (it != null) page = it else onBack() }) { songs, index ->
            MusicPlayer.playQueue(songs, index)
            // A TV this phone is connected to plays them instead.
            if (!PhoneTvLink.state.value.connected) { MusicLaunch.openNowPlaying(); onOpenMusic() }
        }
    }
}
