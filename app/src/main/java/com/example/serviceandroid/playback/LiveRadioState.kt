package com.example.serviceandroid.playback

import com.example.serviceandroid.data.radio.LiveSchedule
import com.example.serviceandroid.model.Radio
import com.example.serviceandroid.model.Song
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The looping [songs] of a live [station] that the player is tuned in to; the first loop
 * started at [epochMs].
 */
data class LiveProgram(
    val station: Radio,
    val songs: List<Song>,
    val epochMs: Long = LiveSchedule.EPOCH_MS,
) {
    fun slotAt(nowMs: Long): LiveSchedule.Slot? = LiveSchedule.slotAt(songs, nowMs, epochMs)
}

/**
 * Non-null while the player is tuned in to a live station. [MusicService] reads it to keep
 * playback in step with the clock; the UI reads it to lock seeking and skipping.
 */
@Singleton
class LiveRadioState @Inject constructor() {
    private val _program = MutableStateFlow<LiveProgram?>(null)
    val program: StateFlow<LiveProgram?> = _program.asStateFlow()

    fun tuneIn(program: LiveProgram) {
        _program.value = program
    }

    fun tuneOut() {
        _program.value = null
    }
}
