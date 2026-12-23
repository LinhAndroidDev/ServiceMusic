package com.example.serviceandroid.playback

import android.content.Context
import com.example.serviceandroid.data.radio.LiveSchedule
import com.example.serviceandroid.data.radio.RadioStationRepository
import com.example.serviceandroid.data.repository.SongRepository
import com.example.serviceandroid.model.Radio
import com.example.serviceandroid.model.Song
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/** One row of a station's schedule: [song] starts at [startMillis] (epoch millis). */
data class ScheduleEntry(
    val song: Song,
    val startMillis: Long,
    val isOnAir: Boolean,
)

/**
 * Plays a [Radio] station as live radio: what is on air is decided by the clock
 * (see [LiveSchedule]), so everyone tuned in to a station hears the same song at the same time.
 * Tuning in joins the broadcast in the middle of the song that is on air.
 *
 * [MusicService] keeps playback in step with the clock while [LiveRadioState] holds a program.
 * The station stops being live as soon as the user plays something else (the queue no longer
 * starts with the song that was on air) or clears the player.
 */
@Singleton
class RadioSession @Inject constructor(
    private val stationRepository: RadioStationRepository,
    private val songRepository: SongRepository,
    private val connector: MusicServiceConnector,
    private val liveState: LiveRadioState,
    stateHolder: PlaybackStateHolder,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    /** The station the player is tuned in to, if any. */
    val activeStation: Flow<Radio?> =
        liveState.program.map { it?.station }.distinctUntilChanged()

    private class CachedProgram(val songs: List<Song>, val loadedAtMs: Long)

    private val programs = mutableMapOf<String, CachedProgram>()
    private var queueHeadId: String? = null

    init {
        scope.launch {
            stateHolder.state
                .map { it.currentSong?.id }
                .distinctUntilChanged()
                .collect(::onCurrentSongChanged)
        }
    }

    fun isTunedIn(station: Radio): Boolean = liveState.program.value?.station?.id == station.id

    /** Tunes in to [station] and starts playing. Returns false if it has nothing to play. */
    suspend fun play(context: Context, station: Radio): Boolean {
        val program = programFor(station)
        val slot = LiveSchedule.slotAt(program, System.currentTimeMillis()) ?: return false

        // Queue = the loop starting at the song on air, so "what comes next" matches the clock.
        val queue = program.drop(slot.index) + program.take(slot.index)
        queueHeadId = queue.first().id
        songRepository.setPlaybackQueue(queue)
        liveState.tuneIn(LiveProgram(station, program))
        connector.playSong(context.applicationContext, slot.song, slot.offsetMs.toInt())
        if (station.sleepTimerMinutes > 0) {
            connector.setSleepTimer(
                context.applicationContext,
                SleepTimerOption.CUSTOM,
                station.sleepTimerMinutes * 60_000L,
            )
        }
        return true
    }

    /** What [station] has on air now and next, with start times from the live clock. */
    suspend fun getSchedule(station: Radio): List<ScheduleEntry> {
        val program = programFor(station)
        val slot = LiveSchedule.slotAt(program, System.currentTimeMillis()) ?: return emptyList()
        return LiveSchedule.upcoming(program, slot, SCHEDULE_SIZE.coerceAtMost(program.size * 2))
            .mapIndexed { i, s -> ScheduleEntry(s.song, s.startMs, isOnAir = i == 0) }
    }

    private suspend fun programFor(station: Radio): List<Song> {
        liveState.program.value?.takeIf { it.station.id == station.id }?.let { return it.songs }
        val now = System.currentTimeMillis()
        programs[station.id]?.takeIf { now - it.loadedAtMs < CACHE_MS }?.let { return it.songs }
        val songs = LiveSchedule.program(station.id, stationRepository.getSongs(station))
        if (songs.isNotEmpty()) programs[station.id] = CachedProgram(songs, now)
        return songs
    }

    private fun onCurrentSongChanged(songId: String?) {
        if (liveState.program.value == null) return
        if (songId == null || songRepository.getPlaylist().firstOrNull()?.id != queueHeadId) {
            liveState.tuneOut()
            queueHeadId = null
        }
    }

    private companion object {
        const val SCHEDULE_SIZE = 15
        /** How long a station's songs are reused before they are loaded again. */
        const val CACHE_MS = 10 * 60_000L
    }
}
