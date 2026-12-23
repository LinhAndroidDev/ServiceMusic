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
 * The program and its start time come from Supabase when available, and the clock is corrected
 * to the server's ([LiveClock]).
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
    private val clock: LiveClock,
    stateHolder: PlaybackStateHolder,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    /** The station the player is tuned in to, if any. */
    val activeStation: Flow<Radio?> =
        liveState.program.map { it?.station }.distinctUntilChanged()

    /** A station's loop: [songs] in order, the first loop starting at [epochMs]. */
    private class Program(val songs: List<Song>, val epochMs: Long)

    private class CachedProgram(val program: Program, val loadedAtMs: Long)

    /** On-device programs, used when the station did not come from Supabase. */
    private val localPrograms = mutableMapOf<String, CachedProgram>()
    private var queueHeadId: String? = null

    init {
        scope.launch {
            stateHolder.state
                .map { it.currentSong?.id }
                .distinctUntilChanged()
                .collect(::onCurrentSongChanged)
        }
    }

    /** The station tuned in to right now, read without waiting for [activeStation]. */
    val currentStation: Radio? get() = liveState.program.value?.station

    fun isTunedIn(station: Radio): Boolean = liveState.program.value?.station?.id == station.id

    /** Tunes in to [station] and starts playing. Returns false if it has nothing to play. */
    suspend fun play(context: Context, station: Radio): Boolean {
        clock.syncIfStale()
        val program = programFor(station)
        val songs = program.songs
        val slot = LiveSchedule.slotAt(songs, clock.now(), program.epochMs) ?: return false

        // Queue = the loop starting at the song on air, so "what comes next" matches the clock.
        val queue = songs.drop(slot.index) + songs.take(slot.index)
        queueHeadId = queue.first().id
        songRepository.setPlaybackQueue(queue)
        liveState.tuneIn(LiveProgram(station, songs, program.epochMs))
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
        clock.syncIfStale()
        val program = programFor(station)
        val songs = program.songs
        val slot = LiveSchedule.slotAt(songs, clock.now(), program.epochMs) ?: return emptyList()
        return LiveSchedule.upcoming(songs, slot, SCHEDULE_SIZE.coerceAtMost(songs.size * 2))
            .mapIndexed { i, s -> ScheduleEntry(s.song, s.startMs, isOnAir = i == 0) }
    }

    private suspend fun programFor(station: Radio): Program {
        liveState.program.value?.takeIf { it.station.id == station.id }?.let {
            return Program(it.songs, it.epochMs)
        }
        // Supabase: the server already fixed the order and start time; play it as is.
        stationRepository.remoteProgram(station)?.let { remote ->
            val songs = remote.songs.filter { it.durationSec > 0 }.distinctBy { it.id }
            if (songs.isNotEmpty()) return Program(songs, remote.programStartedAtMs)
        }
        // Offline or not configured: derive the same order on every device from the ids.
        val now = System.currentTimeMillis()
        localPrograms[station.id]?.takeIf { now - it.loadedAtMs < CACHE_MS }?.let { return it.program }
        val songs = LiveSchedule.program(station.id, stationRepository.getSongs(station))
        val program = Program(songs, LiveSchedule.EPOCH_MS)
        if (songs.isNotEmpty()) localPrograms[station.id] = CachedProgram(program, now)
        return program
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
