package com.example.serviceandroid.model

/** Where a radio station takes its songs from. */
enum class RadioSource {
    TOP,
    CATEGORY,
    SINGER,
}

/**
 * A radio station built from songs already in the catalog.
 *
 * @param sourceId category id or singer id; empty for [RadioSource.TOP].
 * @param coverUrl large round image of the station.
 * @param badgeUrl small round image at the bottom corner; hidden when blank.
 */
data class Radio(
    val id: String,
    val name: String,
    val description: String,
    val source: RadioSource,
    val sourceId: String = "",
    val coverUrl: String = "",
    val badgeUrl: String = "",
)
