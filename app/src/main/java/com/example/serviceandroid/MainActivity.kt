package com.example.serviceandroid

import android.annotation.SuppressLint
import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.LayoutInflater
import android.view.MenuItem
import android.view.View
import android.view.animation.Animation
import android.view.animation.AnimationUtils
import android.widget.Toast
import androidx.activity.viewModels
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.NavHostFragment
import androidx.viewpager2.widget.ViewPager2
import com.example.serviceandroid.adapter.InformationSongAdapter
import com.example.serviceandroid.base.BaseActivity
import com.example.serviceandroid.custom.DialogConfirm
import com.example.serviceandroid.custom.showProfileAvatar
import com.example.serviceandroid.databinding.ActivityMainBinding
import com.example.serviceandroid.fragment.music.FragmentMusic
import com.example.serviceandroid.fragment.music.MusicPlayerLauncher
import com.example.serviceandroid.helper.Constants
import com.example.serviceandroid.model.Song
import com.example.serviceandroid.data.repository.SongRepository
import com.example.serviceandroid.playback.PlaybackUiState
import com.example.serviceandroid.playback.PlaybackViewModel
import com.example.serviceandroid.utils.NetworkMonitor
import com.example.serviceandroid.utils.NetworkUiState
import com.example.serviceandroid.utils.loadSongThumbnail
import com.example.serviceandroid.utils.moveTo
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import com.example.serviceandroid.data.auth.AuthRepository
import com.example.serviceandroid.data.auth.AuthUser
import com.example.serviceandroid.data.auth.GoogleSignInHelper
import com.example.serviceandroid.data.auth.GoogleSignInRequestResult
import com.example.serviceandroid.data.user.UserRepository
import com.example.serviceandroid.data.playlist.PlaylistMutationResult
import com.example.serviceandroid.data.playlist.PlaylistRepository
import com.example.serviceandroid.data.playlist.UserPlaylist
import com.example.serviceandroid.database.repository.FavouriteMutationResult
import com.example.serviceandroid.database.repository.FavouriteSongRepository

@AndroidEntryPoint
@Suppress("DEPRECATION")
class MainActivity : BaseActivity<ActivityMainBinding>() {

    private var doubleBackToExitPressedOnce = false
    private val playbackViewModel by viewModels<PlaybackViewModel>()

    @Inject
    lateinit var songRepository: SongRepository

    @Inject
    lateinit var networkMonitor: NetworkMonitor

    @Inject
    lateinit var authRepository: AuthRepository

    @Inject
    lateinit var userRepository: UserRepository

    @Inject
    lateinit var favouriteSongRepository: FavouriteSongRepository

    @Inject
    lateinit var playlistRepository: PlaylistRepository

    /** Avoid mini-player work every playback tick (reduces layout jank in FragmentMusic). */
    private var lastMiniPlayerSongId: String? = null
    private var lastMiniPlayerSeekSyncedMs: Int = Int.MIN_VALUE
    private var lastMiniPlayerSeekSequence: Long = -1L
    private lateinit var miniPlayerSongAdapter: InformationSongAdapter
    private var lastNetworkBannerVisible = false
    private var bannerHideAnimation: Animation? = null
    private var networkBannerAllowed = false
    private var hasCompletedStartupOfflineDelay = false
    private var isStartupOfflineDelayScheduled = false
    private val offlineBannerStartupHandler = Handler(Looper.getMainLooper())
    private var offlineBannerStartupRunnable: Runnable? = null

    companion object {
        const val MESSAGE_MAIN = "MESSAGE_MAIN"
        private const val TAG = "NetworkBanner"
        private const val MINI_SEEK_UI_THROTTLE_MS = 200
        private const val OFFLINE_BANNER_STARTUP_DELAY_MS = 2000L
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleOpenPlayerFromNotification(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleOpenPlayerFromNotification(intent)
    }

    override fun onStart() {
        super.onStart()
        playbackViewModel.bind(this)
    }

    override fun initView() {
        binding.bottomBar.showProfileAvatar(authRepository.currentUser())
        updateNetworkBannerPosition()
        observeNetworkState()
        registerMusicPlayerSheetCallbacks()

        lifecycleScope.launch(Dispatchers.IO) {
            if (songRepository.getTopPlaylist().isEmpty()) {
                songRepository.refreshTopPlaylist()
            }
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    playbackViewModel.playbackState.collect { state ->
                        applyPlaybackUi(state)
                    }
                }
                launch {
                    playbackViewModel.miniPlayerIsFavourite.collect { favourite ->
                        applyMiniPlayerFavouriteIcon(favourite)
                    }
                }
            }
        }

        miniPlayerSongAdapter = InformationSongAdapter()
        miniPlayerSongAdapter.onClickView = {
            openMusicFromBottomPlay()
        }
        binding.viewPagerInfoSong.adapter = miniPlayerSongAdapter

        binding.viewPagerInfoSong.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                super.onPageSelected(position)
                val idx = playbackViewModel.playbackState.value.queueIndex
                if (idx != position && idx != -1) {
                    playbackViewModel.playSongAtIndex(this@MainActivity, position)
                }
            }
        })
    }

    private fun updateNetworkBannerPosition() {
        val bannerRoot = binding.networkBanner.root
        val lp = bannerRoot.layoutParams as ConstraintLayout.LayoutParams
        val gap = resources.getDimensionPixelSize(R.dimen.network_banner_bottom_gap)
        lp.bottomToBottom = ConstraintLayout.LayoutParams.UNSET
        lp.bottomToTop = if (binding.bottomPlay.isVisible) {
            R.id.bottomPlay
        } else {
            R.id.bottomBar
        }
        lp.bottomMargin = gap
        bannerRoot.layoutParams = lp
    }

    private fun observeNetworkState() {
        Log.d(TAG, "observeNetworkState: start collecting")
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                Log.d(TAG, "observeNetworkState: lifecycle STARTED, collect active")
                networkMonitor.state.collect { uiState ->
                    applyNetworkBanner(uiState)
                }
            }
        }
    }

    private fun applyNetworkBanner(uiState: NetworkUiState) {
        if (!networkBannerAllowed) {
            cancelOfflineBannerStartupDelay()
            hideNetworkBannerImmediately()
            return
        }

        if (shouldDelayInitialOfflineBanner(uiState)) {
            if (!isStartupOfflineDelayScheduled) {
                isStartupOfflineDelayScheduled = true
                hideNetworkBannerViewOnly()
                offlineBannerStartupRunnable = Runnable {
                    offlineBannerStartupRunnable = null
                    isStartupOfflineDelayScheduled = false
                    hasCompletedStartupOfflineDelay = true
                    if (networkBannerAllowed) {
                        applyNetworkBannerImmediate(networkMonitor.state.value)
                    }
                }.also { runnable ->
                    offlineBannerStartupHandler.postDelayed(runnable, OFFLINE_BANNER_STARTUP_DELAY_MS)
                }
            }
            return
        }

        if (isStartupOfflineDelayScheduled && uiState.isOnline) {
            cancelOfflineBannerStartupDelay()
            hasCompletedStartupOfflineDelay = true
        }

        applyNetworkBannerImmediate(uiState)
    }

    private fun shouldDelayInitialOfflineBanner(uiState: NetworkUiState): Boolean {
        return !hasCompletedStartupOfflineDelay &&
            !uiState.isOnline &&
            uiState.showBanner
    }

    private fun cancelOfflineBannerStartupDelay() {
        offlineBannerStartupRunnable?.let { offlineBannerStartupHandler.removeCallbacks(it) }
        offlineBannerStartupRunnable = null
        isStartupOfflineDelayScheduled = false
    }

    private fun applyNetworkBannerImmediate(uiState: NetworkUiState) {
        val banner = binding.networkBanner
        val root = banner.root
        val content = banner.bannerContent

        if (uiState.showBanner) {
            bannerHideAnimation?.cancel()
            root.clearAnimation()

            val isOnline = uiState.isOnline
            content.setBackgroundResource(
                if (isOnline) R.drawable.bg_network_banner_online else R.drawable.bg_network_banner_offline,
            )
            content.invalidateOutline()
            banner.iconContainer.setBackgroundResource(
                if (isOnline) R.drawable.bg_network_icon_online else R.drawable.bg_network_icon_offline,
            )
            banner.imgIcon.setImageResource(
                if (isOnline) R.drawable.ic_wifi_connected else R.drawable.ic_wifi_off,
            )
            banner.tvMessage.text = uiState.message
            banner.tvSubtitle.text = getString(
                if (isOnline) R.string.network_online_subtitle else R.string.network_offline_subtitle,
            )
            banner.btnOfflineDownloads.isVisible = !isOnline
            banner.btnOfflineDownloads.setOnClickListener {
                if (!isOnline) {
                    navigateToDownloadedSongs()
                }
            }
            updateNetworkBannerPosition()

            if (!lastNetworkBannerVisible) {
                root.isVisible = true
                root.startAnimation(AnimationUtils.loadAnimation(this, R.anim.network_banner_slide_in))
            }
        } else if (lastNetworkBannerVisible) {
            val slideOut = AnimationUtils.loadAnimation(this, R.anim.network_banner_slide_out)
            bannerHideAnimation = slideOut
            slideOut.setAnimationListener(object : Animation.AnimationListener {
                override fun onAnimationStart(animation: Animation?) = Unit

                override fun onAnimationEnd(animation: Animation?) {
                    if (!networkMonitor.state.value.showBanner) {
                        root.isVisible = false
                    }
                    bannerHideAnimation = null
                }

                override fun onAnimationRepeat(animation: Animation?) = Unit
            })
            root.startAnimation(slideOut)
        } else {
            root.isVisible = false
        }

        lastNetworkBannerVisible = uiState.showBanner
        Log.d(
            TAG,
            "applyNetworkBanner: isOnline=${uiState.isOnline} showBanner=${uiState.showBanner} " +
                "viewVisible=${root.isVisible} viewHeight=${root.height}",
        )
    }

    private fun hideNetworkBannerImmediately() {
        cancelOfflineBannerStartupDelay()
        hideNetworkBannerViewOnly()
    }

    private fun hideNetworkBannerViewOnly() {
        bannerHideAnimation?.cancel()
        binding.networkBanner.root.clearAnimation()
        binding.networkBanner.root.isVisible = false
        lastNetworkBannerVisible = false
    }

    private fun navigateToDownloadedSongs() {
        val navHostFragment =
            supportFragmentManager.findFragmentById(R.id.navHostFragment) as? NavHostFragment
                ?: return
        val navController = navHostFragment.navController
        if (navController.currentDestination?.id == R.id.downloadedSongsFragment) return
        runCatching {
            navController.navigate(R.id.downloadedSongsFragment)
        }
    }

    private fun registerMusicPlayerSheetCallbacks() {
        supportFragmentManager.registerFragmentLifecycleCallbacks(
            object : FragmentManager.FragmentLifecycleCallbacks() {
                override fun onFragmentStarted(fm: FragmentManager, f: Fragment) {
                    if (f is FragmentMusic) {
                        applyMusicPlayerChrome(playerOpen = true)
                    }
                }

                override fun onFragmentStopped(fm: FragmentManager, f: Fragment) {
                    if (f is FragmentMusic) {
                        applyMusicPlayerChrome(playerOpen = false)
                    }
                }
            },
            false,
        )
    }

    private fun isMusicPlayerOpen(): Boolean =
        MusicPlayerLauncher.find(supportFragmentManager)?.dialog?.isShowing == true

    private fun applyMusicPlayerChrome(playerOpen: Boolean) {
        updateNetworkBannerAllowedForChrome(playerOpen)
        if (playerOpen) {
            binding.bottomBar.isVisible = false
            binding.bottomPlay.visibility = View.GONE
            updateNetworkBannerPosition()
            return
        }
        val navHostFragment =
            supportFragmentManager.findFragmentById(R.id.navHostFragment) as? NavHostFragment
                ?: return
        val destinationId = navHostFragment.navController.currentDestination?.id ?: return
        updateNetworkBannerAllowed(destinationId)
        when (destinationId) {
            R.id.splashFragment,
            R.id.addArtistFragment,
            -> {
                binding.bottomBar.isVisible = false
                binding.bottomPlay.visibility = View.GONE
            }
            else -> {
                binding.bottomBar.isVisible = true
                applyBottomPlayVisibilityForDestination(destinationId)
            }
        }
        updateNetworkBannerPosition()
    }

    private fun updateNetworkBannerAllowedForChrome(playerOpen: Boolean) {
        if (playerOpen) {
            if (networkBannerAllowed) {
                networkBannerAllowed = false
                hideNetworkBannerImmediately()
            }
        }
    }

    private fun updateNetworkBannerAllowed(destinationId: Int) {
        val allowed = destinationId != R.id.splashFragment && !isMusicPlayerOpen()
        if (networkBannerAllowed == allowed) return
        networkBannerAllowed = allowed
        if (!allowed) {
            hideNetworkBannerImmediately()
        } else {
            applyNetworkBanner(networkMonitor.state.value)
        }
    }

    override fun onClickView() {
        val navHostFragment =
            supportFragmentManager.findFragmentById(R.id.navHostFragment) as NavHostFragment
        val navController = navHostFragment.navController

        navController.addOnDestinationChangedListener { _, destination, _ ->
            if (isMusicPlayerOpen()) {
                applyMusicPlayerChrome(playerOpen = true)
                return@addOnDestinationChangedListener
            }
            updateNetworkBannerAllowed(destination.id)
            when (destination.id) {
                R.id.splashFragment,
                R.id.addArtistFragment,
                -> {
                    binding.bottomBar.isVisible = false
                    binding.bottomPlay.visibility = View.GONE
                    updateNetworkBannerPosition()
                }

                else -> {
                    applyBottomPlayVisibilityForDestination(destination.id)
                    binding.bottomBar.isVisible = true
                    updateNetworkBannerPosition()
                }
            }
        }

        updateNetworkBannerAllowed(navController.currentDestination?.id ?: R.id.splashFragment)

        // Discover is the start tab; set it before the listener so it does not navigate.
        binding.bottomBar.selectedItemId = R.id.nav_discover
        val navigateToTab: (MenuItem) -> Unit = { item ->
            when (item.itemId) {
                R.id.nav_library -> navController.moveTo(R.id.libraryFragment)
                R.id.nav_discover -> navController.moveTo(R.id.homeFragment)
                R.id.nav_zingchart -> navController.moveTo(R.id.zingchartFragment)
                R.id.nav_radio -> navController.moveTo(R.id.radioFragment)
                R.id.nav_profile -> navController.moveTo(R.id.profileFragment)
            }
        }
        binding.bottomBar.setOnItemSelectedListener { item ->
            navigateToTab(item)
            true
        }
        // Tapping the current tab again returns to its root screen, as before.
        binding.bottomBar.setOnItemReselectedListener(navigateToTab)

        binding.startMusic.setOnClickListener {
            playbackViewModel.playFirstSong(this)
        }

        binding.play.setOnClickListener {
            val st = playbackViewModel.playbackState.value
            playbackViewModel.toggleBottomPlayPause(
                this,
                st.positionMs,
                st.durationMs,
                st.isPlaying
            )
        }

        binding.close.setOnClickListener {
            playbackViewModel.clear(this)
        }

        binding.bottomPlay.setOnClickListener {
            openMusicFromBottomPlay()
        }

        binding.favourite.setOnClickListener {
            val song = playbackViewModel.playbackState.value.currentSong ?: return@setOnClickListener
            if (playbackViewModel.miniPlayerIsFavourite.value) {
                DialogConfirm().apply {
                    title = song.title
                    onClickRemove = {
                        requestRemoveFavourite(song.id) {
                            Toast.makeText(
                                this@MainActivity,
                                this@MainActivity.getString(R.string.toast_removed_favourite),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }.show(supportFragmentManager, null)
            } else {
                requestAddFavourite(song)
            }
        }
    }

    private fun handleOpenPlayerFromNotification(intent: Intent?) {
        if (intent?.getBooleanExtra(Constants.EXTRA_OPEN_PLAYER_FROM_NOTIFICATION, false) != true) return
        val songId = intent.getStringExtra(Constants.EXTRA_NOTIFICATION_TARGET_SONG_ID).orEmpty()
        intent.removeExtra(Constants.EXTRA_OPEN_PLAYER_FROM_NOTIFICATION)
        intent.removeExtra(Constants.EXTRA_NOTIFICATION_TARGET_SONG_ID)
        val resolvedId = songId.takeIf { it.isNotBlank() }
            ?: playbackViewModel.playbackState.value.currentSong?.id
            ?: return
        binding.root.post {
            if (isMusicPlayerOpen()) return@post
            navigateToFragmentMusic(resolvedId, preservePlaybackWhenOpening = true)
        }
    }

    private fun navigateToFragmentMusic(songId: String, preservePlaybackWhenOpening: Boolean) {
        val song = playbackViewModel.getPlaylist().find { it.id == songId }
            ?: playbackViewModel.playbackState.value.currentSong
            ?: return
        if (preservePlaybackWhenOpening) {
            playbackViewModel.setPendingOpenFromMiniPlayer()
        }
        MusicPlayerLauncher.open(
            this,
            song.id,
            preservePlayback = preservePlaybackWhenOpening,
        )
    }

    private fun openMusicFromBottomPlay() {
        val song = playbackViewModel.playbackState.value.currentSong ?: return
        navigateToFragmentMusic(song.id, preservePlaybackWhenOpening = true)
    }

    private fun applyPlaybackUi(state: PlaybackUiState) {
        val navHostFragment =
            supportFragmentManager.findFragmentById(R.id.navHostFragment) as NavHostFragment
        val navController = navHostFragment.navController
        val destId = navController.currentDestination?.id
        val playerOpen = isMusicPlayerOpen()

        if (!playerOpen && destId != R.id.splashFragment && !hidesPlayerChrome(destId)) {
            applyBottomPlayVisibilityForDestination(destId ?: 0)
        }

        if (state.seekSequence != lastMiniPlayerSeekSequence) {
            lastMiniPlayerSeekSequence = state.seekSequence
            lastMiniPlayerSeekSyncedMs = Int.MIN_VALUE
        }

        state.currentSong?.let { song ->
            if (song.id != lastMiniPlayerSongId) {
                lastMiniPlayerSongId = song.id
                binding.avatar.loadSongThumbnail(song.thumbnailUrl)
                lastMiniPlayerSeekSyncedMs = Int.MIN_VALUE
            }
            syncMiniPlayerSongInfo(state)
        } ?: run {
            lastMiniPlayerSongId = null
            lastMiniPlayerSeekSyncedMs = Int.MIN_VALUE
        }

        val dur = state.durationMs.coerceAtLeast(0)
        binding.progressMusic.max = dur
        if (dur > 0) {
            val pos = state.positionMs.coerceIn(0, dur)
            val forceSeek =
                !state.isPlaying ||
                    lastMiniPlayerSeekSyncedMs == Int.MIN_VALUE ||
                    abs(pos - lastMiniPlayerSeekSyncedMs) >= MINI_SEEK_UI_THROTTLE_MS
            if (forceSeek) {
                lastMiniPlayerSeekSyncedMs = pos
                binding.progressMusic.progress = pos
            }
        }
        binding.play.setImageResource(
            if (state.isPlaying) R.drawable.pause else R.drawable.play
        )

        MusicPlayerLauncher.find(supportFragmentManager)?.onPlaybackStateChanged(state)
    }

    /**
     * Title/artist come from [InformationSongAdapter] (ViewPager pages).
     * Avatar comes from [PlaybackUiState.currentSong] directly.
     * When Home vs ZingChart refresh different playlists into [SongRepository],
     * the adapter must be re-synced or text at [queueIndex] no longer matches the playing track.
     */
    @SuppressLint("NotifyDataSetChanged")
    private fun syncMiniPlayerSongInfo(state: PlaybackUiState) {
        val song = state.currentSong ?: return
        val playlist = playbackViewModel.getPlaylist()
        if (playlist.isEmpty()) return

        val idx = state.queueIndex
        val adapterOutOfSync = miniPlayerSongAdapter.items.size != playlist.size ||
            idx !in miniPlayerSongAdapter.items.indices ||
            miniPlayerSongAdapter.items[idx].id != song.id

        if (adapterOutOfSync) {
            miniPlayerSongAdapter.items = playlist.toMutableList()
            miniPlayerSongAdapter.notifyDataSetChanged()
        }

        if (idx >= 0 && binding.viewPagerInfoSong.currentItem != idx) {
            binding.viewPagerInfoSong.setCurrentItem(idx, false)
        }
    }

    private fun applyMiniPlayerFavouriteIcon(favourite: Boolean) {
        if (favourite) {
            binding.favourite.setImageResource(R.drawable.ic_favourite_fill)
            binding.favourite.imageTintList =
                ColorStateList.valueOf(getColor(R.color.bg_pink))
        } else {
            binding.favourite.setImageResource(R.drawable.ic_favourite_thin)
            binding.favourite.imageTintList =
                ColorStateList.valueOf(getColor(R.color.text_black))
        }
    }

    private fun hidesPlayerChrome(destinationId: Int?): Boolean =
        destinationId == R.id.addArtistFragment

    private fun applyBottomPlayVisibilityForDestination(destinationId: Int) {
        if (isMusicPlayerOpen()) {
            binding.bottomPlay.visibility = View.GONE
            updateNetworkBannerPosition()
            return
        }
        val st = playbackViewModel.playbackState.value
        binding.bottomPlay.visibility =
            if (destinationId != R.id.splashFragment &&
                !hidesPlayerChrome(destinationId) &&
                st.hasActivePlayer
            ) {
                View.VISIBLE
            } else {
                View.GONE
            }
        updateNetworkBannerPosition()
    }

    fun requestAddFavourite(song: Song) {
        lifecycleScope.launch {
            when (val result = favouriteSongRepository.insertSong(song)) {
                FavouriteMutationResult.Success -> Toast.makeText(
                    this@MainActivity,
                    R.string.toast_added_favourite,
                    Toast.LENGTH_SHORT,
                ).show()
                FavouriteMutationResult.RequiresLogin -> showFavouriteLoginDialog(song)
                FavouriteMutationResult.Offline -> showFavouriteToast(R.string.favourite_offline)
                is FavouriteMutationResult.Failure ->
                    showFavouriteToast(result.message, R.string.favourite_operation_failed)
            }
        }
    }

    fun requestRemoveFavourite(songId: String, onSuccess: () -> Unit = {}) {
        lifecycleScope.launch {
            when (val result = favouriteSongRepository.deleteSongById(songId)) {
                FavouriteMutationResult.Success -> onSuccess()
                FavouriteMutationResult.RequiresLogin ->
                    showFavouriteToast(R.string.favourite_login_required)
                FavouriteMutationResult.Offline -> showFavouriteToast(R.string.favourite_offline)
                is FavouriteMutationResult.Failure ->
                    showFavouriteToast(result.message, R.string.favourite_operation_failed)
            }
        }
    }

    fun ensureSignedInForArtist(onReady: () -> Unit) {
        if (authRepository.currentUser() != null) {
            onReady()
            return
        }
        val loginTitle = getString(R.string.artist_login_title)
        val loginMessage = getString(R.string.artist_login_message)
        val loginConfirm = getString(R.string.favourite_login_action)
        val loginCancel = getString(R.string.favourite_login_later)
        DialogConfirm().apply {
            title = loginTitle
            message = loginMessage
            confirmText = loginConfirm
            cancelText = loginCancel
            onClickRemove = {
                signInWithGoogleThen(
                    offlineMessageRes = R.string.artist_offline,
                    onReady = onReady,
                )
            }
        }.show(supportFragmentManager, "artist_login")
    }

    fun ensureSignedInForPlaylist(onReady: () -> Unit) {
        if (authRepository.currentUser() != null) {
            onReady()
            return
        }
        val loginTitle = getString(R.string.playlist_login_title)
        val loginMessage = getString(R.string.playlist_login_message)
        val loginConfirm = getString(R.string.favourite_login_action)
        val loginCancel = getString(R.string.favourite_login_later)
        DialogConfirm().apply {
            title = loginTitle
            message = loginMessage
            confirmText = loginConfirm
            cancelText = loginCancel
            onClickRemove = {
                signInWithGoogleThen(
                    offlineMessageRes = R.string.playlist_offline,
                    onReady = onReady,
                )
            }
        }.show(supportFragmentManager, "playlist_login")
    }

    fun addSongToPlaylist(playlist: UserPlaylist, song: Song) {
        lifecycleScope.launch {
            showPlaylistMutation(
                playlistRepository.addSong(playlist.id, song, playlist.coverUrl),
                playlist.title,
            )
        }
    }

    fun createPlaylistAndAddSong(title: String, isPublic: Boolean, song: Song) {
        lifecycleScope.launch {
            when (val created = playlistRepository.createPlaylist(title, isPublic)) {
                is PlaylistMutationResult.Success -> showPlaylistMutation(
                    playlistRepository.addSong(created.playlistId, song),
                    title,
                )
                else -> showPlaylistMutation(created)
            }
        }
    }

    fun showPlaylistMutation(result: PlaylistMutationResult, playlistTitle: String? = null) {
        when (result) {
            is PlaylistMutationResult.Success -> Toast.makeText(
                this,
                if (playlistTitle.isNullOrBlank()) {
                    getString(R.string.playlist_created)
                } else {
                    getString(R.string.playlist_added, playlistTitle)
                },
                Toast.LENGTH_SHORT,
            ).show()
            PlaylistMutationResult.AlreadyExists -> Toast.makeText(
                this,
                R.string.playlist_already_added,
                Toast.LENGTH_SHORT,
            ).show()
            PlaylistMutationResult.RequiresLogin -> ensureSignedInForPlaylist {}
            PlaylistMutationResult.Offline -> showFavouriteToast(R.string.playlist_offline)
            is PlaylistMutationResult.Failure -> showFavouriteToast(
                result.message,
                R.string.playlist_operation_failed,
            )
        }
    }

    private fun showFavouriteLoginDialog(song: Song) {
        val loginTitle = getString(R.string.favourite_login_title)
        val loginMessage = getString(R.string.favourite_login_message)
        val loginConfirm = getString(R.string.favourite_login_action)
        val loginCancel = getString(R.string.favourite_login_later)
        DialogConfirm().apply {
            title = loginTitle
            message = loginMessage
            confirmText = loginConfirm
            cancelText = loginCancel
            onClickRemove = {
                signInWithGoogleThen(
                    offlineMessageRes = R.string.favourite_offline,
                    onReady = { requestAddFavourite(song) },
                )
            }
        }.show(supportFragmentManager, "favourite_login")
    }

    private fun signInWithGoogleThen(offlineMessageRes: Int, onReady: () -> Unit) {
        if (!networkMonitor.isOnlineNow()) {
            showFavouriteToast(offlineMessageRes)
            return
        }
        lifecycleScope.launch {
            when (val request = GoogleSignInHelper.requestIdToken(this@MainActivity)) {
                is GoogleSignInRequestResult.IdToken -> {
                    val user = runCatching {
                        authRepository.signInWithGoogle(request.value)
                    }.getOrElse {
                        showFavouriteToast(it.message.orEmpty(), R.string.auth_invalid_credential)
                        return@launch
                    }
                    runCatching { userRepository.upsertAfterLogin(user) }
                    updateProfileTabAvatar(user)
                    onReady()
                }
                is GoogleSignInRequestResult.Error -> showFavouriteToast(request.messageRes)
                GoogleSignInRequestResult.Cancelled -> Unit
            }
        }
    }

    private fun showFavouriteToast(messageRes: Int) {
        Toast.makeText(this, messageRes, Toast.LENGTH_LONG).show()
    }

    private fun showFavouriteToast(message: String, fallbackRes: Int) {
        Toast.makeText(
            this,
            message.ifBlank { getString(fallbackRes) },
            Toast.LENGTH_LONG,
        ).show()
    }

    internal fun updateProfileTabAvatar(user: AuthUser?) {
        binding.bottomBar.showProfileAvatar(user)
    }

    override fun onDestroy() {
        cancelOfflineBannerStartupDelay()
        if (isFinishing && !isChangingConfigurations) {
            playbackViewModel.unbind(this)
            val intent = Intent(this, com.example.serviceandroid.service.MusicService::class.java)
            stopService(intent)
        }
        super.onDestroy()
    }

    override fun getActivityBinding(inflater: LayoutInflater) =
        ActivityMainBinding.inflate(inflater)

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (isMusicPlayerOpen()) {
            MusicPlayerLauncher.find(supportFragmentManager)?.dismiss()
            return
        }

        val navHostFragment =
            supportFragmentManager.findFragmentById(R.id.navHostFragment) as NavHostFragment
        val navController = navHostFragment.navController

        when (navController.currentDestination?.id) {
            R.id.homeFragment, R.id.libraryFragment, R.id.zingchartFragment, R.id.radioFragment, R.id.profileFragment -> {
                if (doubleBackToExitPressedOnce) {
                    this.finish()
                    return
                }

                this.doubleBackToExitPressedOnce = true
                Toast.makeText(this, getString(R.string.press_back_again_to_exit), Toast.LENGTH_SHORT).show()

                Handler(Looper.getMainLooper()).postDelayed({
                    doubleBackToExitPressedOnce = false
                }, 2000)
            }

            R.id.splashFragment -> {}
            else -> super.onBackPressed()
        }
    }
}
