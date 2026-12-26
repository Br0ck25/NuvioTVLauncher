package com.nuvio.tv.ui.screens.ambient

data class AmbientSlide(
    val id: String,
    val title: String,
    val backdropUrl: String,
    val logoUrl: String?,
    val genres: List<String>,
    val releaseYear: String? = null
) {
    val metadataLine: String
        get() = listOfNotNull(
            releaseYear?.takeIf { it.isNotBlank() },
            genres.joinToString("  •  ").takeIf { it.isNotBlank() }
        ).joinToString("  |  ")
}
