package com.nuvio.tv.youtube

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nuvio.tv.R
import com.nuvio.tv.mobile.ChannelPicture
import com.nuvio.tv.ui.components.NuvioActionButton
import com.nuvio.tv.ui.components.NuvioRoundButton
import com.nuvio.tv.ui.components.NuvioSectionHeading
import com.nuvio.tv.ui.screens.settings.LocalAllSettings
import com.nuvio.tv.ui.screens.settings.NuTubeAccountMenu
import com.nuvio.tv.ui.screens.settings.SettingsCategory
import com.nuvio.tv.ui.theme.NuvioTheme

/*
 * The top of the You page on a TV, the same as Music's (MusicYouPage.kt): Back, your picture and name, and Manage for
 * the accounts. The Library's line comes under it, and nuTube's settings are behind the gear in the top line.
 */

@Composable
internal fun NuTubeYouLine(account: YouTubeAccountState, accounts: YouTubeAccountViewModel, back: FocusRequester, down: FocusRequester, onBack: () -> Unit) {
    com.nuvio.tv.mobile.MobileOwnBack()
    Row(
        Modifier.fillMaxWidth().padding(start = CARD_EDGE, end = CARD_EDGE, bottom = HEADER_GAP),
        horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.lg), verticalAlignment = Alignment.CenterVertically
    ) {
        NuvioRoundButton(
            Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.music_back), onBack,
            Modifier.focusRequester(back).focusProperties { this.down = down }
        )
        ChannelPicture(account.accounts.firstOrNull { it.selected }?.avatar, account.accountName.orEmpty(), 64.dp)
        NuvioSectionHeading(account.accountName.orEmpty(), Modifier.weight(1f))
        NuTubeManageButton(account, accounts, Modifier.focusProperties { this.down = down })
    }
}

/** Your accounts: switch, add one or sign out. */
@Composable
internal fun NuTubeManageButton(account: YouTubeAccountState, accounts: YouTubeAccountViewModel, modifier: Modifier = Modifier) {
    val settings = LocalAllSettings.current
    var open by remember { mutableStateOf(false) }
    NuvioActionButton(stringResource(R.string.music_account_manage), { open = true }, modifier, icon = Icons.Default.ManageAccounts)
    if (open) NuTubeAccountMenu(account, accounts, onAdd = { settings(SettingsCategory.YOUTUBE) }) { open = false }
}

/** Another account was picked, or you signed out: the pages are read again as that one's. */
@Composable
internal fun NuTubeAccountSwitched(account: YouTubeAccountState, viewModel: YouTubeViewModel) {
    var last by remember { mutableStateOf<Int?>(null) }
    val now = account.accounts.firstOrNull { it.selected }?.id
    LaunchedEffect(account.checked, account.signedIn, now) {
        if (!account.checked) return@LaunchedEffect
        val before = last
        if (now != null || !account.signedIn) last = now
        if (before != null && before != now && (now != null || !account.signedIn)) viewModel.accountSwitched(account.signedIn)
    }
}

internal fun YouTubeViewModel.accountSwitched(signedIn: Boolean) {
    val onYou = _state.value.yours == YtYours.YOU
    tabCache.clear()
    selectTab(_state.value.tab)
    if (onYou && signedIn) openYours(YtYours.YOU)
}
