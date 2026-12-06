package com.nuvio.tv.mobile

import androidx.annotation.StringRes
import com.nuvio.tv.R
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource

private enum class MobileTab(@StringRes val label: Int, val icon: ImageVector) {
    Home(R.string.mobile_tab_home, Icons.Filled.Home),
    Search(R.string.mobile_tab_search, Icons.Filled.Search),
    Library(R.string.mobile_tab_library, Icons.Filled.VideoLibrary),
    Settings(R.string.mobile_tab_settings, Icons.Filled.Settings),
}

/** Bottom-navigation shell. Each tab is a placeholder until its screen is built (see CLAUDE.md, "Mobile plan"). */
@Composable
fun MobileApp() {
    var tab by rememberSaveable { mutableStateOf(MobileTab.Home) }
    Scaffold(
        bottomBar = {
            NavigationBar {
                MobileTab.entries.forEach { t ->
                    NavigationBarItem(
                        selected = tab == t,
                        onClick = { tab = t },
                        icon = { Icon(t.icon, contentDescription = null) },
                        label = { Text(stringResource(t.label)) },
                    )
                }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
            Text(stringResource(tab.label))
        }
    }
}
