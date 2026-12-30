package com.nuvio.tv.mobile

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.ui.components.NUVIO_ROUND_PICTURE
import com.nuvio.tv.ui.components.NuvioRoundButton
import com.nuvio.tv.ui.components.ProfileAvatarCircle
import com.nuvio.tv.ui.screens.home.HomeTopBarScroll
import com.nuvio.tv.ui.screens.home.LocalHomeProfile
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.util.spokenHeading
import com.nuvio.tv.youtube.CARD_EDGE

/**
 * The line at the top of Home on an upright phone, the same as nuTube's and Music's: the app's name at the start, then
 * your picture, which opens the profiles, and the gear. It stays in place, on a shade once the page scrolls under it.
 */
@Composable
internal fun MobileHomeTop(onSettings: () -> Unit, modifier: Modifier = Modifier) {
    val page = NuvioTheme.colors.Background
    val shade by animateFloatAsState(if (HomeTopBarScroll.contentScrolled) 1f else 0f, label = "homeTop") // theme-check: ok: an animation's debug name, never shown
    Row(
        modifier.fillMaxWidth()
            .drawBehind {
                if (shade > 0f) drawRect(Brush.verticalGradient(0f to page.copy(alpha = 0.95f * shade), 0.7f to page.copy(alpha = 0.8f * shade), 1f to page.copy(alpha = 0f)))
            }
            .statusBarsPadding().height(PHONE_LINE).padding(horizontal = CARD_EDGE),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.sm)
    ) {
        Text(
            stringResource(R.string.app_name), Modifier.weight(1f).spokenHeading(), color = NuvioTheme.colors.TextPrimary,
            style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis
        )
        LocalHomeProfile.current?.let { profile ->
            NuvioRoundButton(Icons.Default.AccountCircle, profile.name, profile.onSwitch) {
                ProfileAvatarCircle(profile.name, profile.colorHex, size = NUVIO_ROUND_PICTURE, avatarImageUrl = profile.avatarImageUrl, imageCrossfade = false)
            }
        }
        NuvioRoundButton(Icons.Default.Settings, stringResource(R.string.nav_settings), onSettings)
    }
}

/** Where Home starts without a hero: under [MobileHomeTop] upright on a phone, else as [underMenuPill]. */
@Composable
internal fun underHomeTop(usual: Dp): Dp =
    if (rememberIsMobileView()) WindowInsets.Companion.statusBars.asPaddingValues().calculateTopPadding() + PHONE_LINE else underMenuPill(usual)
