package com.example.serviceandroid.fragment.radio

import android.os.Bundle
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.serviceandroid.R
import com.example.serviceandroid.adapter.RadioScheduleAdapter
import com.example.serviceandroid.base.BaseBottomSheetDialogFragment
import com.example.serviceandroid.databinding.LayoutBottomSheetRadioScheduleBinding
import com.example.serviceandroid.model.Radio
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

/**
 * "Lịch Phát Sóng": what a station plays now and next, with estimated start times.
 * Tapping the button reports the station back through [RESULT_PLAY_STATION].
 */
@AndroidEntryPoint
class BottomSheetRadioSchedule :
    BaseBottomSheetDialogFragment<LayoutBottomSheetRadioScheduleBinding>() {

    private val viewModel by viewModels<RadioScheduleViewModel>()
    private val adapter = RadioScheduleAdapter()

    override val layoutResId: Int = R.layout.layout_bottom_sheet_radio_schedule

    override fun initView() {
        val station = viewModel.station
        binding.tvScheduleTitle.text = getString(R.string.radio_schedule_title, station?.name.orEmpty())
        binding.rcvSchedule.adapter = adapter
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    adapter.items = state.entries.toMutableList()
                    adapter.notifyDataSetChanged()
                    binding.progressSchedule.isVisible = state.isLoading
                    binding.tvScheduleEmpty.isVisible = !state.isLoading && state.entries.isEmpty()
                    binding.btnSchedulePlay.isEnabled = !state.isLoading && state.entries.isNotEmpty()
                    binding.btnSchedulePlay.alpha = if (binding.btnSchedulePlay.isEnabled) 1f else 0.5f
                    binding.btnSchedulePlay.setText(
                        if (state.isTunedIn) R.string.radio_schedule_open_player
                        else R.string.radio_schedule_listen,
                    )
                }
            }
        }
    }

    override fun onClickView() {
        binding.btnSchedulePlay.setOnClickListener {
            val station = viewModel.station ?: return@setOnClickListener
            parentFragmentManager.setFragmentResult(
                RESULT_PLAY_STATION,
                bundleOf(ARG_STATION to station),
            )
            dismiss()
        }
    }

    companion object {
        const val TAG = "BottomSheetRadioSchedule"
        const val ARG_STATION = "station"
        const val RESULT_PLAY_STATION = "radio_schedule_play_station"

        fun newInstance(station: Radio) = BottomSheetRadioSchedule().apply {
            arguments = Bundle().apply { putParcelable(ARG_STATION, station) }
        }
    }
}
