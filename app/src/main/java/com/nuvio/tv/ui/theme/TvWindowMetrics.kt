package com.nuvio.tv.ui.theme

import android.content.res.Configuration
import android.util.DisplayMetrics
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Density
import com.nuvio.tv.MAX_SUPPORTED_FONT_SCALE
import com.nuvio.tv.mobile.MobileMode
import com.nuvio.tv.mobile.rememberIsPhoneDevice
import kotlin.math.roundToInt

/** The density that keeps a TV page at least 960 x 540 dp: a switch to 720p can leave the larger picture's density in place. */
internal fun tvLayoutDensity(widthPx: Int, heightPx: Int, systemDensity: Float): Float {
    if (heightPx <= 0 || widthPx <= heightPx) return systemDensity
    return minOf(systemDensity, widthPx / 960f, heightPx / 540f)
}

internal class TvWindowMetrics(val density: Density, val configuration: Configuration)

/** The density and sizes the app is drawn with, kept in scale when the TV's resolution changes. A phone keeps its own. */
@Composable
internal fun rememberTvWindowMetrics(): TvWindowMetrics {
    val window = LocalWindowInfo.current.containerSize
    val system = LocalDensity.current
    val configuration = LocalConfiguration.current
    val phone = rememberIsPhoneDevice()
    return remember(window, system, configuration, phone) {
        val density = if (phone) system.density else tvLayoutDensity(window.width, window.height, system.density)
        val layout = if (density == system.density) configuration else Configuration(configuration).apply {
            densityDpi = (density * DisplayMetrics.DENSITY_DEFAULT).roundToInt()
            screenWidthDp = (window.width / density).roundToInt()
            screenHeightDp = (window.height / density).roundToInt()
            smallestScreenWidthDp = minOf(screenWidthDp, screenHeightDp)
        }
        TvWindowMetrics(Density(density, system.fontScale.coerceAtMost(MAX_SUPPORTED_FONT_SCALE)), layout)
    }
}

/** How much smaller than Android's own size a plain view's text is drawn, to match [rememberTvWindowMetrics]. */
internal fun View.tvTextScale(): Float {
    val system = resources.displayMetrics.density
    return if (MobileMode.isPhoneDevice(context)) 1f else tvLayoutDensity(rootView.width, rootView.height, system) / system
}
