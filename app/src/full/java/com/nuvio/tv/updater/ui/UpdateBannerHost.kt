package com.nuvio.tv.updater.ui

import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.nuvio.tv.updater.UpdateUiState

@Composable
fun UpdateBannerHost(
    state: UpdateUiState,
    onDismissBanner: () -> Unit,
    onDownload: () -> Unit,
    onInstall: () -> Unit,
    onDismissUnknownSources: () -> Unit,
    onOpenUnknownSources: () -> Unit,
    onFeedbackShown: () -> Unit,
    /** Launcher: false over the player and similar full-screen views, where no banner should appear. */
    overlaysAllowed: Boolean = true,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var showReleaseNotes by remember { mutableStateOf(false) }

    LaunchedEffect(state.update?.tag) {
        showReleaseNotes = false
    }

    LaunchedEffect(state.feedbackMessage) {
        val message = state.feedbackMessage ?: return@LaunchedEffect
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        onFeedbackShown()
    }

    DisposableEffect(lifecycleOwner, state.showUnknownSourcesDialog) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && state.showUnknownSourcesDialog) {
                onInstall()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Launcher: banners across the top, as in base Nuvio. A newer release first; otherwise "updated to …" once after
    // an update (its release notes, WhatsNewViewModel), or the release that was just installed automatically.
    val whatsNew: com.nuvio.tv.updater.WhatsNewViewModel = androidx.hilt.navigation.compose.hiltViewModel()
    val installedNotes by whatsNew.notes.collectAsState()
    val newer = state.update?.takeIf { state.showBanner }
    val installed = installedNotes ?: state.installedUpdate?.takeIf { state.showBanner }
    val update = newer ?: installed

    Box(modifier = Modifier.fillMaxSize()) {
        content()
        if (overlaysAllowed && update != null) {
            LauncherUpdateBanner(
                state = state,
                update = update,
                justInstalled = newer == null,
                onDownload = onDownload,
                onInstall = onInstall,
                onShowReleaseNotes = { showReleaseNotes = true },
                onDismiss = { if (newer == null && installedNotes != null) whatsNew.dismiss() else onDismissBanner() },
                modifier = Modifier.align(Alignment.TopCenter),
                paused = showReleaseNotes
            )
        }
    }

    if (showReleaseNotes && update != null) {
        UpdateReleaseNotesDialog(
            update = update,
            onDismiss = { showReleaseNotes = false }
        )
    }

    if (state.showUnknownSourcesDialog) {
        UpdateUnknownSourcesDialog(
            onOpenSettings = onOpenUnknownSources,
            onDismiss = onDismissUnknownSources
        )
    }
}
