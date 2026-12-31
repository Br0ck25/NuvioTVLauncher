package com.nuvio.tv.mobile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nuvio.tv.ui.screens.settings.LocalAllSettings
import com.nuvio.tv.R
import com.nuvio.tv.ui.components.NuvioSectionHeading
import com.nuvio.tv.ui.screens.settings.NuTubeAccountMenu
import com.nuvio.tv.ui.screens.settings.SettingsCategory
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.youtube.IconChip
import com.nuvio.tv.youtube.YouTubeAccountState
import com.nuvio.tv.youtube.YouTubeAccountViewModel
import com.nuvio.tv.youtube.YouTubeViewModel
import com.nuvio.tv.youtube.YtYours
import com.nuvio.tv.youtube.checkBell
import com.nuvio.tv.youtube.openYours

/** The dot that says there is something new. */
@Composable
internal fun NewDot(modifier: Modifier = Modifier) = Box(modifier.size(10.dp).clip(CircleShape).background(NuvioTheme.colors.Secondary))

/** What your picture opens at the top of nuTube and Music while the bar has their pages: who is signed in, then [rows]. */
@Composable
internal fun MobileAccountSheet(picture: String?, name: String?, onDismiss: () -> Unit, rows: @Composable (close: (then: () -> Unit) -> Unit) -> Unit) = MobileSheet(onDismiss) { close ->
    if (name != null) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = NuvioTheme.spacing.xl, vertical = NuvioTheme.spacing.sm),
            horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.lg), verticalAlignment = Alignment.CenterVertically
        ) {
            ChannelPicture(picture, name, 40.dp)
            NuvioSectionHeading(name, Modifier.weight(1f))
        }
        Box(Modifier.fillMaxWidth().padding(horizontal = NuvioTheme.spacing.xl, vertical = NuvioTheme.spacing.xs).height(NuvioTheme.spacing.hairline).background(NuvioTheme.colors.Border))
    }
    rows(close)
}

/** A row of [MobileAccountSheet], with a dot when there is something [new] behind it. */
@Composable
internal fun MobileAccountRow(label: String, icon: ImageVector, new: Boolean = false, onClick: () -> Unit) = MobileSheetRow(label, onClick = onClick) {
    Icon(icon, contentDescription = null, tint = NuvioTheme.colors.TextSecondary)
    if (new) NewDot(Modifier.align(Alignment.TopEnd).padding(NuvioTheme.spacing.sm))
}

/** nuTube's one button at the top of a phone: your picture, with a dot when your channels have something new. */
@Composable
internal fun NuTubeAccountButton(
    viewModel: YouTubeViewModel,
    accounts: YouTubeAccountViewModel,
    account: YouTubeAccountState,
    picture: String?,
    signedIn: Boolean,
    modifier: Modifier,
    onLibrary: () -> Unit,
    onSettings: () -> Unit,
    onOpen: () -> Unit,
) {
    LaunchedEffect(account.checked, signedIn) { if (account.checked && signedIn) viewModel.checkBell() }
    val new = viewModel.bellNew.collectAsState().value && signedIn
    val allSettings = LocalAllSettings.current
    var open by remember { mutableStateOf(false) }
    var switching by remember { mutableStateOf(false) }
    Box {
        IconChip(Icons.Default.AccountCircle, stringResource(R.string.nutube_account), pictureUrl = picture, modifier = modifier) { onOpen(); open = true }
        if (new) NewDot(Modifier.align(Alignment.TopEnd).padding(NuvioTheme.spacing.sm))
    }
    if (open) MobileAccountSheet(picture, account.accountName, { open = false }) { close ->
        if (signedIn) {
            MobileAccountRow(stringResource(R.string.notifications_title), Icons.Default.Notifications, new) { close { viewModel.openYours(YtYours.BELL) } }
            MobileAccountRow(stringResource(R.string.library_title), Icons.Default.VideoLibrary) { close(onLibrary) }
            MobileAccountRow(stringResource(R.string.phone_switch_account), Icons.Default.Person) { close { switching = true } }
        } else MobileAccountRow(stringResource(R.string.nutube_settings_sign_in), Icons.Default.Person) { close { allSettings(SettingsCategory.YOUTUBE) } }
        MobileAccountRow(stringResource(R.string.nutube_settings_title), Icons.Default.Settings) { close(onSettings) }
    }
    if (switching) NuTubeAccountMenu(account, accounts, onAdd = { allSettings(SettingsCategory.YOUTUBE) }) { switching = false }
}
