package com.nuvio.tv.launcher

import com.nuvio.tv.ui.screens.settings.SettingsCategory
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * A page asking Settings to open on one of its own sections (the OneTube page's gear goes to Settings → OneTube).
 * SettingsScreen takes the request when it composes and clears it.
 */
internal object SettingsCategoryLaunch {
    val pending = MutableStateFlow<SettingsCategory?>(null)
}
