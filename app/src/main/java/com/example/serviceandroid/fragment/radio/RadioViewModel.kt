package com.example.serviceandroid.fragment.radio

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.serviceandroid.data.radio.RadioStationRepository
import com.example.serviceandroid.model.Radio
import com.example.serviceandroid.model.Song
import com.example.serviceandroid.playback.PlaybackStateHolder
import com.example.serviceandroid.playback.PlaybackUiState
import com.example.serviceandroid.playback.RadioSession
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RadioUiState(
    val stations: List<Radio> = emptyList(),
    val isLoading: Boolean = true,
)

/** What is playing on the radio right now, if a station is active. */
data class RadioNowPlaying(
    val stationId: String? = null,
    val isPlaying: Boolean = false,
    val song: Song? = null,
)

sealed interface RadioEvent {
    data class OpenPlayer(val songId: String) : RadioEvent
    data object PlayFailed : RadioEvent
}

@HiltViewModel
class RadioViewModel @Inject constructor(
    private val stationRepository: RadioStationRepository,
    private val radioSession: RadioSession,
    playbackStateHolder: PlaybackStateHolder,
) : ViewModel() {

    private val _uiState = MutableStateFlow(RadioUiState())
    val uiState: StateFlow<RadioUiState> = _uiState.asStateFlow()

    // Starts from the current state, so a screen opened while a station plays can show it at once.
    val nowPlaying: StateFlow<RadioNowPlaying> =
        combine(radioSession.activeStation, playbackStateHolder.state, ::nowPlayingOf)
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5_000),
                nowPlayingOf(radioSession.currentStation, playbackStateHolder.state.value),
            )

    private val _moods = MutableStateFlow<List<Radio>>(emptyList())
    val moods: StateFlow<List<Radio>> = _moods.asStateFlow()

    private val _loadingStationId = MutableStateFlow<String?>(null)
    val loadingStationId: StateFlow<String?> = _loadingStationId.asStateFlow()

    private val _events = Channel<RadioEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        viewModelScope.launch {
            val stations = runCatching { stationRepository.getStations() }.getOrDefault(emptyList())
            _uiState.value = RadioUiState(stations = stations, isLoading = false)
        }
        viewModelScope.launch {
            _moods.value = runCatching { stationRepository.getMoodStations() }
                .getOrDefault(emptyList())
        }
    }

    private var tuneJob: Job? = null

    private fun nowPlayingOf(station: Radio?, playback: PlaybackUiState) =
        if (station == null) RadioNowPlaying()
        else RadioNowPlaying(station.id, playback.isPlaying, playback.currentSong)

    /** Opens the player if [station] is already on air, otherwise tunes in to it. */
    fun onStationClicked(context: Context, station: Radio) {
        val current = nowPlaying.value
        if (current.stationId == station.id && current.song != null) {
            _events.trySend(RadioEvent.OpenPlayer(current.song.id))
            return
        }
        tuneIn(context, station)
    }

    /**
     * The user scrolled the carousel to [station]: switch to it and join what it has on air,
     * without opening the player. Nothing happens if it is already on air.
     */
    fun onStationSwiped(context: Context, station: Radio) {
        val current = nowPlaying.value
        if (current.stationId == station.id && current.song != null) {
            // Back on the station that is playing: drop a switch still loading elsewhere.
            cancelTuning()
            return
        }
        tuneIn(context, station)
    }

    /** Starts [station], replacing a station that is still loading. */
    private fun tuneIn(context: Context, station: Radio) {
        if (_loadingStationId.value == station.id) return
        tuneJob?.cancel()
        tuneJob = viewModelScope.launch {
            _loadingStationId.value = station.id
            try {
                val started = try {
                    radioSession.play(context, station)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    false
                }
                if (!started) _events.trySend(RadioEvent.PlayFailed)
            } finally {
                // A newer station may already be loading; leave its indicator alone.
                if (_loadingStationId.value == station.id) _loadingStationId.value = null
            }
        }
    }

    private fun cancelTuning() {
        tuneJob?.cancel()
        tuneJob = null
        _loadingStationId.value = null
    }
}
