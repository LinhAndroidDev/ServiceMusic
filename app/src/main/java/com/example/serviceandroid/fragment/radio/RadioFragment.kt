package com.example.serviceandroid.fragment.radio

import android.annotation.SuppressLint
import android.view.LayoutInflater
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.PagerSnapHelper
import androidx.recyclerview.widget.RecyclerView
import com.example.serviceandroid.R
import com.example.serviceandroid.adapter.MoodAndActivityAdapter
import com.example.serviceandroid.adapter.RadioAdapter
import com.example.serviceandroid.base.BaseFragment
import com.example.serviceandroid.custom.ArcLayoutManager
import com.example.serviceandroid.custom.VoiceSearch
import com.example.serviceandroid.databinding.FragmentRadioBinding
import com.example.serviceandroid.utils.ExtensionFunctions.setColorTint
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class RadioFragment : BaseFragment<FragmentRadioBinding>() {

    private val viewModel by viewModels<RadioViewModel>()
    private val voiceSearch = VoiceSearch(this) { query ->
        findNavController().navigate(
            RadioFragmentDirections.actionRadioFragmentToFragmentSearchSong(query),
        )
    }

    @SuppressLint("ClickableViewAccessibility", "ResourceAsColor")
    override fun initView() {
        binding.header.title.text = getString(R.string.nav_radio)
        binding.header.title.setTextColor(requireActivity().getColor(R.color.white))
        setColorTint(binding.header.search, R.color.white)
        setColorTint(binding.header.micro, R.color.white)
        setUpRadioCarousel()

        binding.rcvMood.adapter = MoodAndActivityAdapter()
        binding.rcvMood.setOnTouchListener { _, _ -> false }
    }

    private fun setUpRadioCarousel() {
        val radioAdapter = RadioAdapter().apply { items = viewModel.getDemoRadioStations() }
        val layoutManager = ArcLayoutManager(requireContext())
        binding.rcvRadio.layoutManager = layoutManager
        binding.rcvRadio.adapter = radioAdapter
        // One item per swipe, like a ViewPager.
        PagerSnapHelper().attachToRecyclerView(binding.rcvRadio)

        val start = radioAdapter.initialPosition()
        layoutManager.scrollToPosition(start)
        radioAdapter.select(start)

        radioAdapter.onItemClick = { position ->
            if (position != layoutManager.centerPosition) {
                binding.rcvRadio.smoothScrollToPosition(position)
            }
        }
        binding.rcvRadio.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                if (newState == RecyclerView.SCROLL_STATE_IDLE) {
                    radioAdapter.select(layoutManager.centerPosition)
                }
            }
        })
    }

    override fun onClickView() {
        binding.header.search.setOnClickListener {
            findNavController().navigate(R.id.action_radioFragment_to_fragmentSearchSong)
        }
        binding.header.micro.setOnClickListener { voiceSearch.start() }
    }

    override fun getFragmentBinding(inflater: LayoutInflater) =
        FragmentRadioBinding.inflate(inflater)
}