package com.nuvio.tv.ui.screens.curio

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.nuvio.tv.LocalRootContentInset
import com.nuvio.tv.livetv.calendar.CalendarEntryPoint
import com.nuvio.tv.livetv.calendar.SideMenuPages
import com.nuvio.tv.ui.theme.NuvioTheme
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** Curio is switched on in Menu & Features. Its Rate buttons elsewhere follow the switch. */
@Composable
fun rememberCurioOn(): Boolean {
    val context = LocalContext.current
    val hidden = remember(context) {
        EntryPointAccessors.fromApplication(context.applicationContext, CalendarEntryPoint::class.java)
            .liveTvPreferences().settings.map { SideMenuPages.CURIO !in SideMenuPages.hidden(it.sideMenuHidden) }
            .distinctUntilChanged()
    }
    return hidden.collectAsState(initial = true).value
}

/**
 * Curio beside the side menu, as Home has it. Curio paints its own purple ground, so a little room in the menu's own
 * color, then a fade into Curio, instead of its purple meeting the menu's edge in a hard line.
 */
@Composable
fun CurioMenuRoom(content: @Composable () -> Unit) {
    val inset = LocalRootContentInset.current
    if (inset == 0.dp) return content()
    val menu = NuvioTheme.colors.Background
    Box(Modifier.fillMaxSize().padding(start = inset)) {
        Box(Modifier.fillMaxSize().padding(start = CURIO_GAP)) { content() }
        Box(
            Modifier.fillMaxHeight().width(CURIO_GAP + CURIO_FADE)
                .background(Brush.horizontalGradient(0f to menu, 0.45f to menu, 1f to Color.Transparent))
        )
    }
}

private val CURIO_GAP = 20.dp
private val CURIO_FADE = 24.dp
