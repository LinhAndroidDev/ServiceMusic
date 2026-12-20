package com.example.serviceandroid.data.radio

import androidx.annotation.StringRes
import com.example.serviceandroid.R
import com.example.serviceandroid.data.firestore.FirestoreSong

/**
 * A mood or activity shown in "Tâm trạng & hoạt động".
 *
 * A song matches when ANY of these holds:
 * - a whole word/phrase of [keywords] appears in its title (accents matter);
 * - its category name is one of [categories];
 * - [maxDurationSec] is set, [durationCategories] is empty or contains its category,
 *   and it is no longer than that.
 */
enum class RadioMood(
    val id: String,
    @StringRes val nameRes: Int,
    private val keywords: Set<String> = emptySet(),
    private val categories: Set<String> = emptySet(),
    private val maxDurationSec: Long? = null,
    private val durationCategories: Set<String> = emptySet(),
    val sleepTimerMinutes: Int = 0,
) {
    CHILL(
        "chill", R.string.radio_mood_chill,
        keywords = setOf("chill", "mưa", "nắng", "gió", "mơ", "hoàng hôn", "bình yên", "sing me to sleep"),
    ),
    SAD(
        "sad", R.string.radio_mood_sad,
        keywords = setOf(
            "buồn", "khóc", "nước mắt", "cô đơn", "alone", "đau", "chia tay", "ly biệt",
            "lặng im", "bỏ quên", "người dưng", "xa", "muộn", "quên", "faded",
        ),
    ),
    LOVE(
        "love", R.string.radio_mood_love,
        keywords = setOf("yêu", "tình yêu", "thương", "hôn", "vợ", "love"),
    ),
    PARTY(
        "party", R.string.radio_mood_party,
        keywords = setOf("đu đưa", "bùa", "rượu", "like", "điên", "party", "vui"),
        maxDurationSec = 220,
        durationCategories = setOf("Tiếng Anh", "Hàn Quốc"),
    ),
    FOCUS(
        "focus", R.string.radio_mood_focus,
        // Songs in a language the listener may not follow are less distracting.
        categories = setOf("Tiếng Anh", "Trung Quốc", "Hàn Quốc"),
    ),
    SLEEP(
        "sleep", R.string.radio_mood_sleep,
        keywords = setOf("sleep", "mơ", "mưa", "đêm", "ru", "bình yên", "âm thầm", "gác lại âu lo"),
        sleepTimerMinutes = 30,
    ),
    ;

    fun matches(song: FirestoreSong): Boolean {
        if (song.categoryName in categories) return true
        if (maxDurationSec != null && song.duration in 1..maxDurationSec &&
            (durationCategories.isEmpty() || song.categoryName in durationCategories)
        ) return true
        if (keywords.isEmpty()) return false
        val words = " ${song.title.lowercase().replace(NON_WORD, " ")} "
        return keywords.any { " $it " in words }
    }

    companion object {
        private val NON_WORD = Regex("[^\\p{L}\\p{N}]+")

        fun fromId(id: String): RadioMood? = entries.firstOrNull { it.id == id }
    }
}
