package com.example.serviceandroid.playback

import android.content.Context
import com.example.serviceandroid.data.radio.RadioStationRepository
import com.example.serviceandroid.data.repository.SongRepository
import com.example.serviceandroid.model.Radio
import com.example.serviceandroid.model.Song
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
 * Plays a [Radio] station as a never-ending queue: the station's songs are
 * shuffled into the playback queue, and a fresh shuffle is appended whenever
 * playback gets close to the end.
 *
 * The station stops being "active" as soon as the user plays something else
 * (the queue no longer starts with the station's first song) or clears the player.
 */
@Singleton
class RadioSession @Inject constructor(
    private val stationRepository: RadioStationRepository,
    private val songRepository: SongRepository,
    private val connector: MusicServiceConnector,
    private val stateHolder: PlaybackStateHolder,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _activeStation = MutableStateFlow<Radio?>(null)
    val activeStation: StateFlow<Radio?> = _activeStation.asStateFlow()

    /**
     * Shuffled order planned for stations that are not on air, so the schedule the user
     * sees is the order that actually plays when they tune in.
     */
    private val plannedSongs = mutableMapOf<String, List<Song>>()

    private var stationSongs: List<Song> = emptyList()
    private var queueHeadId: String? = null

    init {
        scope.launch {
            stateHolder.state
                .map { it.currentSong?.id to it.queueIndex }
                .distinctUntilChanged()
                .collect { (songId, index) -> onPlaybackMoved(songId, index) }
        }
    }

    /** Loads [station]'s songs and starts playing. Returns false if it has none. */
    suspend fun play(context: Context, station: Radio): Boolean {
        val songs = plannedSongsFor(station)
        plannedSongs.remove(station.id)
        if (songs.isEmpty()) return false
        stationSongs = songs
        queueHeadId = songs.first().id
        songRepository.setPlaybackQueue(songs)
        _activeStation.value = station
        connector.playSong(context.applicationContext, songs.first())
        if (station.sleepTimerMinutes > 0) {
            connector.setSleepTimer(
                context.applicationContext,
                SleepTimerOption.CUSTOM,
                station.sleepTimerMinutes * 60_000L,
            )
        }
        return true
    }

    /**
     * Upcoming songs of [station] with estimated start times. For the station on air this is
     * the current song followed by the real queue; otherwise it is the planned order, starting now.
     */
    suspend fun getSchedule(station: Radio): List<ScheduleEntry> {
        val now = System.currentTimeMillis()
        val onAir = _activeStation.value?.id == station.id
        val songs: List<Song>
        var start = now
        if (onAir) {
            val state = stateHolder.state.value
            val queue = songRepository.getPlaylist()
            songs = queue.drop(state.queueIndex.coerceAtLeast(0)).take(SCHEDULE_SIZE)
            start = now - state.positionMs
        } else {
            songs = plannedSongsFor(station).take(SCHEDULE_SIZE)
        }
        return songs.mapIndexed { index, song ->
            ScheduleEntry(song, start, isOnAir = onAir && index == 0).also {
                start += songDurationMs(song)
            }
        }
    }

    private suspend fun plannedSongsFor(station: Radio): List<Song> {
        plannedSongs[station.id]?.let { return it }
        val songs = stationRepository.getSongs(station)
        if (songs.isNotEmpty()) plannedSongs[station.id] = songs
        return songs
    }

    private fun songDurationMs(song: Song): Long =
        (song.durationSec.takeIf { it > 0 } ?: DEFAULT_DURATION_SEC) * 1000L

    private fun onPlaybackMoved(songId: String?, index: Int) {
        if (_activeStation.value == null) return
        val queue = songRepository.getPlaylist()
        if (songId == null || queue.firstOrNull()?.id != queueHeadId) {
            stop()
            return
        }
        if (index >= queue.size - REFILL_THRESHOLD) {
            songRepository.appendToPlaybackQueue(nextRound(lastId = queue.lastOrNull()?.id))
        }
    }

    /** A new shuffle of the station that does not repeat the song just queued. */
    private fun nextRound(lastId: String?): List<Song> {
        val round = stationSongs.shuffled()
        if (round.size > 1 && round.first().id == lastId) return round.drop(1) + round.first()
        return round
    }

    private fun stop() {
        _activeStation.value = null
        stationSongs = emptyList()
        queueHeadId = null
    }

    private companion object {
        /** Append more songs once the current song is this close to the end of the queue. */
        const val REFILL_THRESHOLD = 2
        const val SCHEDULE_SIZE = 15
        /** Used for songs without a known length. */
        const val DEFAULT_DURATION_SEC = 240L
    }
}
