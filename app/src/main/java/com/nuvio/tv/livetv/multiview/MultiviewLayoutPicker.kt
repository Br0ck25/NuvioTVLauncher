package com.nuvio.tv.livetv.multiview

import com.nuvio.tv.livetv.ui.liveCellLook
import com.nuvio.tv.livetv.ui.LiveLook
import com.nuvio.tv.livetv.ui.LiveType
import androidx.compose.foundation.background
import com.nuvio.tv.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nuvio.tv.mobile.MobileTouchDialog as Dialog
import com.nuvio.tv.mobile.keyHintsShown
import com.nuvio.tv.mobile.mobileTapBeside
import com.nuvio.tv.mobile.mobileTapWithin
import androidx.annotation.StringRes
import androidx.compose.ui.window.DialogProperties
import com.nuvio.tv.livetv.sports.SportsBadge
import com.nuvio.tv.livetv.ui.LiveText
import com.nuvio.tv.livetv.ui.liveCellColors
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.livetv.ui.spokenCursor
import kotlinx.coroutines.delay

internal class MultiviewLayoutChoice(val layout: MultiviewLayout, @StringRes val title: Int, @StringRes val subtitle: Int)

/** The layouts in the order the picker lists them (with the little pictures). */
internal val MULTIVIEW_LAYOUT_CHOICES = listOf(
    MultiviewLayoutChoice(MultiviewLayout.ONE, R.string.iptv_multiview_layout_one_screen, R.string.iptv_multiview_full_screen),
    MultiviewLayoutChoice(MultiviewLayout.TWO, R.string.iptv_multiview_layout_two_screens, R.string.iptv_multiview_layout_side_by_side),
    MultiviewLayoutChoice(MultiviewLayout.TWO_STACKED, R.string.iptv_multiview_layout_two_screens, R.string.iptv_multiview_layout_stacked),
    MultiviewLayoutChoice(MultiviewLayout.THREE, R.string.iptv_multiview_layout_three_screens, R.string.iptv_multiview_layout_two_top_one_wide),
    MultiviewLayoutChoice(MultiviewLayout.THREE_WIDE_TOP, R.string.iptv_multiview_layout_three_screens, R.string.iptv_multiview_layout_one_wide_two_below),
    MultiviewLayoutChoice(MultiviewLayout.THREE_BIG_LEFT, R.string.iptv_multiview_layout_three_screens, R.string.iptv_multiview_layout_big_left),
    MultiviewLayoutChoice(MultiviewLayout.FOUR, R.string.iptv_multiview_layout_four_screens, R.string.iptv_multiview_layout_two_by_two),
    MultiviewLayoutChoice(MultiviewLayout.FOUR_WIDE_TOP, R.string.iptv_multiview_layout_four_screens, R.string.iptv_multiview_layout_one_wide_three_below),
)

@StringRes
internal fun multiviewLayoutTitle(layout: MultiviewLayout): Int =
    MULTIVIEW_LAYOUT_CHOICES.firstOrNull { it.layout == layout }?.title ?: R.string.settings_layout

/** Picks the screen layout: a list with a picture of each, OK applies it. */
@Composable
internal fun MultiviewLayoutPicker(
    current: MultiviewLayout,
    panelBackground: String,
    onPick: (MultiviewLayout) -> Unit,
    onClose: () -> Unit,
) {
    var index by remember { mutableIntStateOf(MULTIVIEW_LAYOUT_CHOICES.indexOfFirst { it.layout == current }.coerceAtLeast(0)) }
    var hasFocus by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val focus = remember { FocusRequester() }
    LaunchedEffect(index) { listState.keepRowVisible(index) }
    LaunchedEffect(Unit) {
        delay(60L)
        runCatching { focus.requestFocus() }
    }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(LiveLook.Shade.copy(alpha = 0.15f)).mobileTapBeside(onClose)) {
            Column(
                Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(10.dp).width(PickerWidth - 30.dp)
                    .multiviewPanel(panelBackground).mobileTapWithin()
            ) {
                Column(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 6.dp)) {
                    LiveText(stringResource(R.string.iptv_multiview_multiview), size = LiveType.Tiny, color = NuvioTheme.colors.TextSecondary)
                    LiveText(stringResource(R.string.iptv_multiview_layout), size = LiveType.Title, weight = FontWeight.SemiBold)
                }
                Box(
                    Modifier.weight(1f).fillMaxWidth()
                        .onPreviewKeyEvent { event ->
                            if (!isPickerKey(event.key)) return@onPreviewKeyEvent false
                            if (event.type == KeyEventType.KeyDown) {
                                when {
                                    event.key == Key.DirectionDown -> { if (index < MULTIVIEW_LAYOUT_CHOICES.lastIndex) index++ }
                                    event.key == Key.DirectionUp -> { if (index > 0) index-- }
                                    isPickerOk(event.key) -> {
                                        onPick(MULTIVIEW_LAYOUT_CHOICES[index].layout)
                                        onClose()
                                    }
                                }
                            }
                            true
                        }
                        .onFocusChanged { hasFocus = it.hasFocus }
                        .focusRequester(focus)
                        .spokenCursor(
                            stringResource(MULTIVIEW_LAYOUT_CHOICES[index].title), stringResource(MULTIVIEW_LAYOUT_CHOICES[index].subtitle),
                            stringResource(R.string.cd_current).takeIf { MULTIVIEW_LAYOUT_CHOICES[index].layout == current }
                        )
                        .focusable()
                ) {
                    LazyColumn(state = listState, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(vertical = 4.dp)) {
                        itemsIndexed(MULTIVIEW_LAYOUT_CHOICES, key = { _, c -> c.layout.name }) { i, choice ->
                            val colors = liveCellColors(focused = i == index && hasFocus,
                                idle = if (i == index) LiveLook.Tint.copy(alpha = 0.08f) else Color.Transparent)
                            Row(
                                Modifier.fillMaxWidth().height(54.dp).padding(horizontal = 8.dp, vertical = 3.dp)
                                    .liveCellLook(colors, RowShape)
                                    .clickable(role = Role.Button) {
                                        onPick(choice.layout)
                                        onClose()
                                    }
                                    .padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                MultiviewLayoutIcon(choice.layout, Modifier.width(48.dp).height(28.dp), color = colors.text.copy(alpha = 0.85f))
                                Column(Modifier.weight(1f)) {
                                    LiveText(stringResource(choice.title), color = colors.text, size = LiveType.Title, weight = FontWeight.SemiBold)
                                    LiveText(stringResource(choice.subtitle), color = NuvioTheme.colors.TextSecondary, size = LiveType.Small)
                                }
                                if (choice.layout == current) SportsBadge(stringResource(R.string.iptv_multiview_current), MultiviewNeutralTag, NuvioTheme.colors.TextPrimary)
                            }
                        }
                    }
                }
                if (keyHintsShown) Box(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp)) {
                    LiveText(stringResource(R.string.iptv_multiview_ok_apply_back_close), size = LiveType.Tiny, color = NuvioTheme.colors.TextSecondary)
                }
            }
        }
    }
}
