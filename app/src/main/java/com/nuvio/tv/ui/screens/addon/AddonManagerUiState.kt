package com.nuvio.tv.ui.screens.addon

import android.graphics.Bitmap
import com.nuvio.tv.core.usenet.BuiltInUsenetOrder
import com.nuvio.tv.data.mediaserver.ServerConnection
import com.nuvio.tv.data.mediaserver.SourceRows
import com.nuvio.tv.domain.model.Addon

internal const val BUILT_IN_USENET_KEY = SourceRows.USENET

data class AddonManagerUiState(
    val isLoading: Boolean = false,
    val isInstalling: Boolean = false,
    val installUrl: String = "",
    val installedAddons: List<Addon> = emptyList(),
    val movingAddonKey: String? = null,
    val error: String? = null,
    val transientMessage: String? = null,
    val transientMessageIsError: Boolean = false,
    // QR mode
    val isQrModeActive: Boolean = false,
    val qrCodeBitmap: Bitmap? = null,
    val serverUrl: String? = null,
    // Pending change from phone
    val pendingChange: PendingChangeInfo? = null,
    /** Null when built-in Usenet has no provider or indexer yet. */
    val builtInUsenet: BuiltInUsenetRow? = null,
    val servers: List<ServerRow> = emptyList(),
    /** The rows as they stand while one is being moved. */
    internal val draftOrder: List<String>? = null
) {
    internal val addonOrderKeys: List<String>
        get() = draftOrder ?: SourceRows.place(
            installedAddons.mapTo(mutableListOf()) { it.baseUrl }.apply {
                builtInUsenet?.let { row -> add(BuiltInUsenetOrder.index(this, row.addonsAbove), BUILT_IN_USENET_KEY) }
            },
            servers.map { it.connection }
        )
}

/** A Plex, Jellyfin, Emby or Silo server, listed among the add-ons. [service]: which of them it is. */
data class ServerRow(val connection: ServerConnection, val service: String) {
    val key: String = SourceRows.key(connection)
}

data class BuiltInUsenetRow(
    val enabled: Boolean,
    val addonsAbove: List<String>?,
    val firstUseAccepted: Boolean,
    val customName: String = ""
)

data class PendingChangeInfo(
    val changeId: String,
    val proposedUrls: List<String>,
    val proposedCatalogOrderKeys: List<String> = emptyList(),
    val proposedDisabledCatalogKeys: List<String> = emptyList(),
    val addedUrls: List<String>,
    val removedUrls: List<String>,
    val catalogsReordered: Boolean = false,
    val disabledCatalogNames: List<String> = emptyList(),
    val enabledCatalogNames: List<String> = emptyList(),
    val addedNames: Map<String, String> = emptyMap(),
    val removedNames: Map<String, String> = emptyMap(),
    val collectionsChanged: Boolean = false,
    val proposedCollectionsJson: String? = null,
    val proposedCollectionCount: Int = 0,
    val proposedDisabledCollectionKeys: List<String> = emptyList(),
    val proposedFollowAddonsOrder: Boolean? = null,
    val isApplying: Boolean = false,
    val trackingAddonNames: List<String>? = null,
    val trackingConsentUrls: List<String> = emptyList(),
    val awaitingTrackingConsent: Boolean = false,
    /** The Live TV, Sports and On Demand rows from the phone (null = unchanged). */
    val proposedLiveRowsJson: String? = null,
    val addedLiveRowNames: List<String> = emptyList(),
    val removedLiveRowNames: List<String> = emptyList(),
    val liveRowsEdited: Boolean = false
)
