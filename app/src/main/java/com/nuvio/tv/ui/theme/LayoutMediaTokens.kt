package com.nuvio.tv.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class NuvioLayoutTokens(
    val tvSafeHorizontal: Dp,
    val tvSafeVertical: Dp,
    val compactSafeHorizontal: Dp,
    val compactSafeVertical: Dp,
    val sidebarContentOffset: Dp,
    val rowAnchor: Float,
    val detailsHeroWidthFraction: Float,
    val detailsHeroHeightFraction: Float
)

object NuvioLayout {
    val tokens = NuvioLayoutTokens(
        tvSafeHorizontal = 48.dp,
        tvSafeVertical = 24.dp,
        compactSafeHorizontal = 32.dp,
        compactSafeVertical = 16.dp,
        sidebarContentOffset = 54.dp,
        rowAnchor = 0.42f,
        detailsHeroWidthFraction = 0.62f,
        detailsHeroHeightFraction = 0.72f
    )
}
