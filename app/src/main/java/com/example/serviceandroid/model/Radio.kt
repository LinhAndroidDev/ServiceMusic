package com.example.serviceandroid.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

/** Where a radio station takes its songs from. */
enum class RadioSource {
    TOP,
    CATEGORY,
    SINGER,
    MOOD,
}

/**
 * A radio station built from songs already in the catalog.
 *
 * @param sourceId category id, singer id or mood id; empty for [RadioSource.TOP].
 * @param songCount number of songs known for this station when it was built; 0 if unknown.
 * @param sleepTimerMinutes if above 0, a sleep timer of this length starts with the station.
 * @param coverUrl large round image of the station.
 * @param badgeUrl small round image at the bottom corner; hidden when blank.
 */
@Parcelize
data class Radio(
    val id: String,
    val name: String,
    val description: String,
    val source: RadioSource,
    val sourceId: String = "",
    val coverUrl: String = "",
    val badgeUrl: String = "",
    val songCount: Int = 0,
    val sleepTimerMinutes: Int = 0,
) : Parcelable
