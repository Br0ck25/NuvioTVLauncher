package com.nuvio.tv.ui.screens.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.nuvio.tv.R
import com.nuvio.tv.livetv.model.LiveTvSettings
import com.nuvio.tv.livetv.parental.ParentalControls
import com.nuvio.tv.ui.screens.profile.PinInputDialog

/** Asks for the Live TV PIN each time, before something the parental controls guard. [onRight] runs once it's right. */
@Composable
internal fun ParentalPinDialog(settings: LiveTvSettings, confirmLabel: String, onDismiss: () -> Unit, title: String = stringResource(R.string.iptv_settings_enter_your_current_pin), onRight: () -> Unit) {
    var wrong by remember { mutableStateOf(false) }
    PinInputDialog(
        title = if (wrong) stringResource(R.string.iptv_settings_wrong_pin_try_again) else title,
        hint = stringResource(R.string.iptv_od_pin), confirmLabel = confirmLabel, length = settings.parentalPin.length, wrong = wrong,
        onDismiss = onDismiss,
        onConfirm = { if (ParentalControls.checkPin(it, settings)) onRight() else wrong = true }
    )
}
