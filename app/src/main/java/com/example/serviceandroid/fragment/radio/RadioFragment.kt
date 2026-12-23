package com.example.serviceandroid.fragment.radio

import android.annotation.SuppressLint
import android.graphics.drawable.Drawable
import android.graphics.drawable.TransitionDrawable
import android.view.LayoutInflater
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.PagerSnapHelper
import androidx.recyclerview.widget.RecyclerView
import coil.imageLoader
import coil.memory.MemoryCache
import coil.request.Disposable
import coil.request.ImageRequest
import com.example.serviceandroid.R
import com.example.serviceandroid.adapter.MoodAndActivityAdapter
import com.example.serviceandroid.adapter.RadioAdapter
import com.example.serviceandroid.base.BaseFragment
import com.example.serviceandroid.custom.ArcLayoutManager
import com.example.serviceandroid.custom.VoiceSearch
import com.example.serviceandroid.databinding.FragmentRadioBinding
import com.example.serviceandroid.fragment.music.MusicPlayerLauncher
import com.example.serviceandroid.model.Radio
import com.example.serviceandroid.utils.ExtensionFunctions.setColorTint
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class RadioFragment : BaseFragment<FragmentRadioBinding>() {

    private val viewModel by viewModels<RadioViewModel>()
    private val voiceSearch = VoiceSearch(this) { query ->
        findNavController().navigate(
            RadioFragmentDirections.actionRadioFragmentToFragmentSearchSong(query),
        )
    }

    private lateinit var radioAdapter: RadioAdapter
    private val moodAdapter = MoodAndActivityAdapter()
    private lateinit var radioLayoutManager: ArcLayoutManager
    private var headerStationId: String? = null
    /** True while the carousel moves because of the user, not because of the code. */
    private var userScrolling = false
    private var backgroundRequest: Disposable? = null

    @SuppressLint("ClickableViewAccessibility", "ResourceAsColor")
    override fun initView() {
        binding.header.title.text = getString(R.string.nav_radio)
        binding.header.title.setTextColor(requireActivity().getColor(R.color.white))
        setColorTint(binding.header.search, R.color.white)
        setColorTint(binding.header.micro, R.color.white)
        headerStationId = null
        userScrolling = false
        setUpRadioCarousel()
        observeViewModel()

        moodAdapter.onItemClick = { mood -> viewModel.onStationClicked(requireContext(), mood) }
        binding.rcvMood.adapter = moodAdapter
        binding.rcvMood.setOnTouchListener { _, _ -> false }
    }

    private fun setUpRadioCarousel() {
        radioAdapter = RadioAdapter()
        radioLayoutManager = ArcLayoutManager(requireContext())
        binding.rcvRadio.layoutManager = radioLayoutManager
        binding.rcvRadio.adapter = radioAdapter
        // One item per swipe, like a ViewPager.
        PagerSnapHelper().attachToRecyclerView(binding.rcvRadio)

        radioAdapter.onItemClick = { position ->
            if (position != radioLayoutManager.centerPosition) {
                userScrolling = true
                binding.rcvRadio.smoothScrollToPosition(position)
            } else {
                radioAdapter.stationAt(position)?.let {
                    viewModel.onStationClicked(requireContext(), it)
                }
            }
        }
        binding.rcvRadio.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                when (newState) {
                    RecyclerView.SCROLL_STATE_DRAGGING -> userScrolling = true
                    RecyclerView.SCROLL_STATE_IDLE -> {
                        val byUser = userScrolling
                        userScrolling = false
                        onCenterChanged(byUser)
                    }
                }
            }
        })
    }

    private fun observeViewModel() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.uiState.collect { state ->
                        binding.progressRadio.isVisible = state.isLoading
                        binding.tvRadioEmpty.isVisible = !state.isLoading && state.stations.isEmpty()
                        if (state.stations != radioAdapter.items) showStations(state.stations)
                    }
                }
                launch {
                    viewModel.moods.collect { moods ->
                        binding.tvMoodTitle.isVisible = moods.isNotEmpty()
                        binding.rcvMood.isVisible = moods.isNotEmpty()
                        moodAdapter.submitMoods(moods)
                        moodAdapter.setOnAir(viewModel.nowPlaying.value.stationId)
                    }
                }
                launch {
                    viewModel.nowPlaying.collect { nowPlaying ->
                        radioAdapter.setOnAir(nowPlaying.stationId, nowPlaying.isPlaying)
                        moodAdapter.setOnAir(nowPlaying.stationId)
                        bindNowPlaying()
                    }
                }
                launch {
                    viewModel.loadingStationId.collect {
                        radioAdapter.setLoadingStation(it)
                        moodAdapter.setLoading(it)
                    }
                }
                launch {
                    viewModel.events.collect { event ->
                        when (event) {
                            is RadioEvent.OpenPlayer -> MusicPlayerLauncher.open(
                                this@RadioFragment,
                                event.songId,
                                preservePlayback = true,
                            )
                            RadioEvent.PlayFailed -> Toast.makeText(
                                requireContext(),
                                R.string.radio_play_error,
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    }
                }
            }
        }
    }

    private fun showStations(stations: List<Radio>) {
        radioAdapter.submitStations(stations)
        if (stations.isEmpty()) return
        // Open on the station that is on air, if any.
        val onAirIndex = stations.indexOfFirst { it.id == viewModel.nowPlaying.value.stationId }
        val start = radioAdapter.initialPosition() + onAirIndex.coerceAtLeast(0)
        radioLayoutManager.scrollToPosition(start)
        radioAdapter.select(start)
        bindHeader(stations[onAirIndex.coerceAtLeast(0)])
    }

    /**
     * The carousel stopped. When the user moved it to another station, that station starts
     * playing what it has on air; opening the screen never starts playback by itself.
     */
    private fun onCenterChanged(byUser: Boolean) {
        val position = radioLayoutManager.centerPosition
        radioAdapter.select(position)
        val station = radioAdapter.stationAt(position) ?: return
        val changed = station.id != headerStationId
        bindHeader(station)
        if (byUser && changed) viewModel.onStationSwiped(requireContext(), station)
    }

    /** Shows [station]'s name, description and cover in the header, with a fade. */
    private fun bindHeader(station: Radio) {
        if (station.id == headerStationId) return
        // The first station after the view is (re)created is shown at once when it is cached.
        val firstBind = headerStationId == null
        headerStationId = station.id
        binding.tvStationName.fadeToText(station.name)
        binding.tvStationDescription.fadeToText(station.description)
        showBackground(station.coverUrl, preferCached = firstBind)
        bindNowPlaying()
    }

    /** "Now playing" line, shown only while the centered station is on air. */
    private fun bindNowPlaying() {
        val nowPlaying = viewModel.nowPlaying.value
        val song = nowPlaying.song
        val onAir = song != null && nowPlaying.stationId == headerStationId
        binding.tvNowPlaying.isVisible = onAir
        if (onAir && song != null) {
            binding.tvNowPlaying.text = getString(
                R.string.radio_now_playing,
                listOf(song.title, song.nameSinger).filter { it.isNotBlank() }.joinToString(" - "),
            )
        }
    }

    /**
     * Shows the station cover behind the header. With [preferCached] a cover already in memory
     * replaces the placeholder at once, so coming back to the screen does not fade in again;
     * otherwise it crossfades from what is shown now.
     */
    private fun showBackground(url: String, preferCached: Boolean) {
        if (url.isBlank()) return
        backgroundRequest?.dispose()
        val context = requireContext()
        // Own cache key: other screens cache small thumbnails of the same URL.
        val cacheKey = MemoryCache.Key(HEADER_CACHE_PREFIX + url)
        if (preferCached) {
            context.imageLoader.memoryCache?.get(cacheKey)?.let { cached ->
                binding.imgBackground.setImageBitmap(cached.bitmap)
                return
            }
        }
        val request = ImageRequest.Builder(context)
            .data(url)
            .memoryCacheKey(cacheKey)
            .size(resources.displayMetrics.widthPixels)
            .target { drawable -> binding.imgBackground.crossfadeTo(drawable) }
            .build()
        backgroundRequest = context.imageLoader.enqueue(request)
    }

    private fun ImageView.crossfadeTo(next: Drawable) {
        val current = drawable
        val previous = (current as? TransitionDrawable)?.getDrawable(1) ?: current
        if (previous == null) {
            setImageDrawable(next)
            return
        }
        val transition = TransitionDrawable(arrayOf(previous, next)).apply {
            isCrossFadeEnabled = true
        }
        setImageDrawable(transition)
        val duration = FADE_DURATION_MS * 2
        transition.startTransition(duration.toInt())
        // Layers of different aspect ratios are stretched while blended; keep the plain image after.
        postDelayed({ if (drawable === transition) setImageDrawable(next) }, duration)
    }

    private fun TextView.fadeToText(value: String) {
        animate().cancel()
        if (text.isNullOrEmpty()) {
            text = value
            alpha = 0f
            animate().alpha(1f).setDuration(FADE_DURATION_MS).start()
            return
        }
        animate().alpha(0f).setDuration(FADE_DURATION_MS).withEndAction {
            text = value
            animate().alpha(1f).setDuration(FADE_DURATION_MS).start()
        }.start()
    }

    override fun onDestroyView() {
        backgroundRequest?.dispose()
        backgroundRequest = null
        super.onDestroyView()
    }

    override fun onClickView() {
        binding.header.search.setOnClickListener {
            findNavController().navigate(R.id.action_radioFragment_to_fragmentSearchSong)
        }
        binding.header.micro.setOnClickListener { voiceSearch.start() }
        binding.btnSchedule.setOnClickListener {
            val station = radioAdapter.stationAt(radioLayoutManager.centerPosition)
                ?: return@setOnClickListener
            if (childFragmentManager.findFragmentByTag(BottomSheetRadioSchedule.TAG) == null) {
                BottomSheetRadioSchedule.newInstance(station)
                    .show(childFragmentManager, BottomSheetRadioSchedule.TAG)
            }
        }
        childFragmentManager.setFragmentResultListener(
            BottomSheetRadioSchedule.RESULT_PLAY_STATION,
            viewLifecycleOwner,
        ) { _, result ->
            @Suppress("DEPRECATION")
            val station = result.getParcelable<Radio>(BottomSheetRadioSchedule.ARG_STATION)
            if (station != null) viewModel.onStationClicked(requireContext(), station)
        }
    }

    override fun getFragmentBinding(inflater: LayoutInflater) =
        FragmentRadioBinding.inflate(inflater)

    private companion object {
        const val FADE_DURATION_MS = 150L
        const val HEADER_CACHE_PREFIX = "radio_header:"
    }
}
