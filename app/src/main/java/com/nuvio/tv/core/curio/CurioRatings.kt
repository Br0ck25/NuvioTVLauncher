package com.nuvio.tv.core.curio

import com.nuvio.tv.domain.model.ContentType
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/**
 * The key a title is rated under for Curio, or null when Curio does not rank it (only films and series are).
 * Matches the key the Curio page and its shelf use, so a rating from any screen moves the same title.
 */
internal fun curioRatingKey(apiType: String, id: String): String? =
    curioKindOf(ContentType.fromString(apiType))?.let { CurioDeckBuilder.keyFor(it, id) }

/**
 * Lets composables that are not Hilt-injected reach the Curio store, so the poster menus on Home and Search
 * can rate a title the same way the Curio page does.
 */
@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface CurioStoreEntryPoint {
    fun curioStore(): CurioStore
}
