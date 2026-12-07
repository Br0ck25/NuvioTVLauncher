package com.nuvio.tv.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuvio.tv.core.curio.CurioHomeType
import com.nuvio.tv.core.curio.CurioMood
import com.nuvio.tv.core.curio.CurioStore
import com.nuvio.tv.core.curio.CurioStoreEntryPoint
import com.nuvio.tv.core.curio.curioRowHomeKey
import com.nuvio.tv.core.curio.homeRowTitle
import com.nuvio.tv.ui.theme.NuvioTheme
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Curio's own settings. Each kind of Home row (Movies, Series, Documentaries, Anime) is a section that
 * starts closed; opening it lists a switch for each mood. Only Movies for you is on until the viewer
 * chooses otherwise.
 */
@Composable
fun CurioSettingsContent(initialFocusRequester: FocusRequester? = null) {
    val context = LocalContext.current
    val store = remember {
        EntryPointAccessors.fromApplication(context.applicationContext, CurioStoreEntryPoint::class.java).curioStore()
    }
    val homeRowKeys by store.homeRowKeys.collectAsStateWithLifecycle()
    val trailersOn by store.trailersOn.collectAsStateWithLifecycle()
    val trailersMuted by store.trailersMuted.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val first = initialFocusRequester ?: remember { FocusRequester() }

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.md)) {
        SettingsDetailHeader(
            title = "Curio",
            subtitle = "Rows Curio puts on Home, ranked by what you watch and rate. Reorder Home Catalogs sets where they sit."
        )
        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.md)
        ) {
            CurioHomeType.entries.forEachIndexed { index, section ->
                item(key = "section-${section.storageKey}") {
                    if (section.hasMoods) {
                        CurioKindSection(
                            store = store,
                            section = section,
                            homeRowKeys = homeRowKeys,
                            scope = scope,
                            focusRequester = if (index == 0) first else null,
                        )
                    } else {
                        CurioSingleRowSection(
                            store = store,
                            section = section,
                            homeRowKeys = homeRowKeys,
                            scope = scope,
                            focusRequester = if (index == 0) first else null,
                        )
                    }
                }
            }
            item(key = "trailers") {
                SettingsGroupCard(title = "Trailers") {
                    SettingsToggleRow(
                        "Trailers on Curio",
                        "Play a title's trailer while it's focused on the Curio page",
                        trailersOn,
                        { scope.launch { store.setTrailersOn(!trailersOn) } },
                    )
                    SettingsToggleRow(
                        "Play trailers muted",
                        "Curio's trailers play without sound",
                        trailersMuted,
                        { scope.launch { store.setTrailersMuted(!trailersMuted) } },
                    )
                }
            }
        }
    }
}

/** A kind of Curio Home row with no moods (Documentaries, Anime): one switch for the row. */
@Composable
private fun CurioSingleRowSection(
    store: CurioStore,
    section: CurioHomeType,
    homeRowKeys: List<String>,
    scope: CoroutineScope,
    focusRequester: FocusRequester?,
) {
    val shown = curioRowHomeKey(section, CurioMood.ForYou) in homeRowKeys
    SettingsGroupCard(title = section.homeRowTitle()) {
        SettingsToggleRow(
            "${section.homeRowTitle()} row",
            "A row of ${section.homeRowTitle().lowercase()} picks on Home",
            shown,
            { scope.launch { store.setHomeRow(section, CurioMood.ForYou, !shown) } },
            modifier = if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier,
        )
    }
}

/** One kind of Curio Home row: a closed section that lists a switch for each mood once opened. */
@Composable
private fun CurioKindSection(
    store: CurioStore,
    section: CurioHomeType,
    homeRowKeys: List<String>,
    scope: CoroutineScope,
    focusRequester: FocusRequester?,
) {
    var open by rememberSaveable { mutableStateOf(false) }
    val onCount = CurioMood.entries.count { curioRowHomeKey(section, it) in homeRowKeys }
    SettingsCollapsibleSection(
        title = section.homeRowTitle(),
        description = if (onCount == 0) "No rows on" else "$onCount row${if (onCount == 1) "" else "s"} on",
        expanded = open,
        onToggle = { open = !open },
        focusRequester = focusRequester,
    ) {
        CurioMood.entries.forEach { mood ->
            val shown = curioRowHomeKey(section, mood) in homeRowKeys
            SettingsToggleRow(
                mood.homeRowTitle(),
                "A ${section.homeRowTitle().lowercase()} row of ${mood.homeRowTitle().lowercase()} picks on Home",
                shown,
                { scope.launch { store.setHomeRow(section, mood, !shown) } },
            )
        }
    }
}
