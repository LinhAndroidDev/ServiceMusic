package com.example.serviceandroid.fragment.radio

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.serviceandroid.model.Radio
import com.example.serviceandroid.playback.RadioSession
import com.example.serviceandroid.playback.ScheduleEntry
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RadioScheduleUiState(
    val entries: List<ScheduleEntry> = emptyList(),
    val isLoading: Boolean = true,
    /** The player is tuned in to this station. */
    val isTunedIn: Boolean = false,
)

@HiltViewModel
class RadioScheduleViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val radioSession: RadioSession,
) : ViewModel() {

    val station: Radio? = savedStateHandle[BottomSheetRadioSchedule.ARG_STATION]

    private val _uiState = MutableStateFlow(RadioScheduleUiState())
    val uiState: StateFlow<RadioScheduleUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val entries = station
                ?.let { runCatching { radioSession.getSchedule(it) }.getOrDefault(emptyList()) }
                .orEmpty()
            _uiState.value = RadioScheduleUiState(
                entries = entries,
                isLoading = false,
                isTunedIn = station?.let(radioSession::isTunedIn) == true,
            )
        }
    }
}
