package com.example.serviceandroid.service

import android.annotation.SuppressLint
import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Binder
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import android.util.Log
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.example.serviceandroid.MainActivity
import com.example.serviceandroid.R
import com.example.serviceandroid.data.firestore.FirestoreMusicRepository
import com.example.serviceandroid.data.recent.RecentHistoryRepository
import com.example.serviceandroid.data.repository.SongRepository
import com.example.serviceandroid.database.repository.DownloadedSongRepository
import com.example.serviceandroid.helper.Constants
import com.example.serviceandroid.helper.MyApplication
import com.example.serviceandroid.model.Action
import com.example.serviceandroid.model.Repeat
import com.example.serviceandroid.model.Song
import com.example.serviceandroid.playback.LiveClock
import com.example.serviceandroid.playback.LiveProgram
import com.example.serviceandroid.playback.LiveRadioState
import com.example.serviceandroid.playback.PlaybackStateHolder
import com.example.serviceandroid.playback.PlaybackUiState
import com.example.serviceandroid.playback.SleepTimerOption
import com.example.serviceandroid.playback.SleepTimerState
import com.example.serviceandroid.utils.SharePreferenceRepository
import com.example.serviceandroid.utils.loadSongThumbnailBitmap
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext

@Suppress("DEPRECATION")
@AndroidEntryPoint
class MusicService : Service() {

    @Inject
    lateinit var playbackStateHolder: PlaybackStateHolder

    @Inject
    lateinit var songRepository: SongRepository

    @Inject
    lateinit var liveRadioState: LiveRadioState

    @Inject
    lateinit var liveClock: LiveClock

    @Inject
    lateinit var prefs: SharePreferenceRepository

    @Inject
    lateinit var firestoreMusicRepository: FirestoreMusicRepository

    @Inject
    lateinit var downloadedSongRepository: DownloadedSongRepository

    @Inject
    lateinit var recentHistoryRepository: RecentHistoryRepository

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var prepareGeneration = 0

    private val binder = MusicBinder()
    private val handler = Handler(Looper.getMainLooper())
    private var exoPlayer: ExoPlayer? = null
    private var mediaSession: MediaSessionCompat? = null
    private var index: Int = -1
    private var tickPosted = false
    private var msSinceNotificationRefresh: Long = 0
    private var snapshotTickCounter: Int = 0
    private var lastSeekPositionMs: Int = -1
    private var lastSeekElapsedMs: Long = 0L

    private var pendingStartPositionMs: Int = 0
    private var pendingAutoStart: Boolean = true
    private var liveCorrectionPending: Boolean = false
    private var pendingSong: Song? = null
    private var pendingGeneration: Int = 0
    private var viewsIncrementedForSongId: String? = null
    private var playbackNeedsReprepare = false
    private val sleepTimerRunnable = Runnable { onSleepTimerExpired() }

    /** Frequent position updates for UI (lyrics); notification refreshed at [NOTIFICATION_REFRESH_MS]. */
    private val tickIntervalMs = 80L
    private val notificationRefreshMs = 1000L

    private val playerListener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            when (playbackState) {
                Player.STATE_READY -> onPlayerReady()
                Player.STATE_ENDED -> onTrackCompleted()
            }
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            playbackStateHolder.update { it.copy(isPlaying = isPlaying) }
            updateMediaSessionPlaybackState()
            if (isPlaying) {
                startProgressTicker()
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            Log.e(
                TAG,
                "ExoPlayer error code=${error.errorCode} message=${error.message}",
                error,
            )
            playbackNeedsReprepare = true
            stopProgressTicker()
            val player = exoPlayer
            val pos = player?.currentPosition?.toInt()?.coerceAtLeast(0)
                ?: playbackStateHolder.state.value.positionMs
            playbackStateHolder.update { st ->
                st.copy(
                    isPlaying = false,
                    positionMs = pos.coerceAtLeast(st.positionMs),
                )
            }
            updateMediaSessionPlaybackState()
            refreshNotification()
        }
    }

    private val tickRunnable = object : Runnable {
        override fun run() {
            if (!tickPosted) return
            val player = exoPlayer
            val dur = playerDurationMs(player)
            if (player != null && dur > 0) {
                val pos = player.currentPosition.toInt()
                playbackStateHolder.update { st ->
                    st.copy(
                        positionMs = pos,
                        durationMs = dur,
                        isPlaying = player.isPlaying,
                        hasActivePlayer = true,
                    )
                }
                if (player.isPlaying) {
                    msSinceNotificationRefresh += tickIntervalMs
                    if (msSinceNotificationRefresh >= notificationRefreshMs) {
                        msSinceNotificationRefresh = 0L
                        refreshNotification()
                    }
                }
                snapshotTickCounter++
                if (snapshotTickCounter >= SNAPSHOT_TICKS_INTERVAL) {
                    snapshotTickCounter = 0
                    persistPlaybackSnapshot()
                }
            }
            if (tickPosted) {
                handler.postDelayed(this, tickIntervalMs)
            }
        }
    }

    /** System / MediaStyle routes transport controls here when a session token is attached. */
    private val mediaSessionCallback = object : MediaSessionCompat.Callback() {
        override fun onPlay() {
            handler.post { resumeInternal() }
        }

        override fun onPause() {
            handler.post { pauseInternal() }
        }

        override fun onSkipToNext() {
            handler.post { nextInternal() }
        }

        override fun onSkipToPrevious() {
            handler.post { previousInternal() }
        }

        override fun onSeekTo(pos: Long) {
            val positionMs = pos
                .coerceIn(0L, Int.MAX_VALUE.toLong())
                .toInt()
            handler.post { seekToInternal(positionMs) }
        }
    }

    inner class MusicBinder : Binder() {
        fun playSong(song: Song, startPositionMs: Int = 0) =
            playSongInternal(song, startPositionMs)
        fun pause() = pauseInternal()
        fun resume() = resumeInternal()
        fun next() = nextInternal()
        fun previous() = previousInternal()
        fun clear() = clearInternal()
        fun seekTo(positionMs: Int) = seekToInternal(positionMs)
        fun syncRepeatFromPrefs() = applyRepeatFromPrefs()
        fun setSleepTimer(option: SleepTimerOption, durationMs: Long? = null) =
            setSleepTimerInternal(option, durationMs)
        fun cancelSleepTimer() = cancelSleepTimerInternal()
        fun toggleShuffle() = toggleShuffleInternal()
    }

    private fun ensureMediaSession(): MediaSessionCompat {
        if (mediaSession == null) {
            mediaSession = MediaSessionCompat(this, "MusicSession").apply {
                setFlags(
                    MediaSessionCompat.FLAG_HANDLES_MEDIA_BUTTONS or
                        MediaSessionCompat.FLAG_HANDLES_TRANSPORT_CONTROLS
                )
                setCallback(mediaSessionCallback)
                isActive = true
            }
        }
        return mediaSession!!
    }

    private fun ensureExoPlayer(): ExoPlayer {
        exoPlayer?.let { return it }
        return ExoPlayer.Builder(this).build().also { player ->
            player.addListener(playerListener)
            exoPlayer = player
        }
    }

    override fun onCreate() {
        super.onCreate()
        ensureMediaSession()
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null) {
            if (!restorePlaybackFromPersistedState()) {
                stopSelf()
            }
            return START_STICKY
        }

        readReceiverAction(intent)?.let {
            handleAction(it)
            return START_STICKY
        }

        if (intent.hasExtra(Constants.EXTRA_SEEK_POSITION_MS)) {
            seekToInternal(intent.getIntExtra(Constants.EXTRA_SEEK_POSITION_MS, 0))
            return START_STICKY
        }

        if (intent.getBooleanExtra(Constants.EXTRA_SLEEP_TIMER_CANCEL, false)) {
            cancelSleepTimerInternal()
            return START_STICKY
        }

        val sleepOptionName = intent.getStringExtra(Constants.EXTRA_SLEEP_TIMER_OPTION)
        if (!sleepOptionName.isNullOrBlank()) {
            val option = runCatching { SleepTimerOption.valueOf(sleepOptionName) }.getOrNull()
            if (option != null) {
                val durationMs = intent.getLongExtra(Constants.EXTRA_SLEEP_TIMER_DURATION_MS, -1L)
                    .takeIf { it > 0L }
                setSleepTimerInternal(option, durationMs)
            }
            return START_STICKY
        }

        @Suppress("DEPRECATION")
        val startSong = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Constants.EXTRA_START_SONG, Song::class.java)
        } else {
            intent.getParcelableExtra(Constants.EXTRA_START_SONG)
        }
        if (startSong != null) {
            playSongInternal(
                startSong,
                intent.getIntExtra(Constants.EXTRA_START_POSITION_MS, 0).coerceAtLeast(0),
            )
        }
        return START_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        clearInternal()
        super.onTaskRemoved(rootIntent)
    }

    private fun readReceiverAction(intent: Intent): Action? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getSerializableExtra(Constants.RECEIVER_ACTION_MUSIC, Action::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getSerializableExtra(Constants.RECEIVER_ACTION_MUSIC) as? Action
        }
    }

    private fun handleAction(action: Action) {
        when (action) {
            Action.ACTION_PAUSE -> pauseInternal()
            Action.ACTION_RESUME -> resumeInternal()
            Action.ACTION_NEXT -> nextInternal()
            Action.ACTION_PREVIOUS -> previousInternal()
            Action.ACTION_CLEAR -> clearInternal()
            Action.ACTION_START -> resumeInternal()
            Action.ACTION_SYNC_REPEAT -> applyRepeatFromPrefs()
            Action.ACTION_TOGGLE_SHUFFLE -> toggleShuffleInternal()
            Action.ACTION_FINISH -> { /* reserved */ }
        }
    }

    private fun startProgressTicker() {
        if (tickPosted) return
        msSinceNotificationRefresh = 0L
        snapshotTickCounter = 0
        tickPosted = true
        handler.post(tickRunnable)
    }

    private fun stopProgressTicker() {
        tickPosted = false
        msSinceNotificationRefresh = 0L
        handler.removeCallbacks(tickRunnable)
    }

    private fun applyRepeatFromPrefs() {
        applyRepeatMode()
        refreshNotification()
    }

    private fun applyRepeatMode() {
        val player = exoPlayer ?: return
        // A live station never repeats one song: the clock decides what plays next.
        player.repeatMode = if (liveRadioState.program.value == null &&
            prefs.getTypeRepeat() == Repeat.REPEAT_ONE
        ) {
            Player.REPEAT_MODE_ONE
        } else {
            Player.REPEAT_MODE_OFF
        }
    }

    /** Where [song] is on the live clock right now, or null if it is not the song on air. */
    private fun liveOffsetMsFor(song: Song): Int? {
        val live = liveRadioState.program.value ?: return null
        val slot = live.slotAt(liveClock.now()) ?: return null
        return if (slot.song.id == song.id) slot.offsetMs.toInt() else null
    }

    private fun isInLiveSync(live: LiveProgram, player: ExoPlayer): Boolean {
        val slot = live.slotAt(liveClock.now()) ?: return true
        val current = currentSongOrNull() ?: return false
        return slot.song.id == current.id &&
            kotlin.math.abs(player.currentPosition - slot.offsetMs) < LIVE_DRIFT_MS
    }

    /**
     * Plays whatever the clock says is on air. If the file that just ended was a little shorter
     * than its scheduled length the clock still points at it, so move on to the next song.
     */
    private fun resyncLive(live: LiveProgram, finishedSongId: String?) {
        val slot = live.slotAt(liveClock.now()) ?: return
        if (finishedSongId != null && slot.song.id == finishedSongId) {
            val next = live.songs[(slot.index + 1) % live.songs.size]
            playSongInternal(next, 0)
            return
        }
        playSongInternal(slot.song, slot.offsetMs.toInt())
    }

    fun playSongInternal(song: Song, startPositionMs: Int = 0) {
        ensureMediaSession()
        stopProgressTicker()
        playbackNeedsReprepare = false

        var resolvedIndex = songRepository.indexOf(song)
        if (resolvedIndex < 0) {
            resolvedIndex = songRepository.ensureQueueForSongId(song.id)
        }
        val resolved = if (resolvedIndex >= 0) {
            index = resolvedIndex
            songRepository.getSong(resolvedIndex)
        } else {
            // Song not in any known playlist — play the requested item as a one-song queue.
            songRepository.setPlaybackQueue(listOf(song))
            index = 0
            song
        }
        val estimatedDurationMs = (resolved.durationSec * 1000L).toInt().coerceAtLeast(0)

        playbackStateHolder.update {
            PlaybackUiState(
                currentSong = resolved,
                queueIndex = index,
                isPlaying = false,
                positionMs = startPositionMs,
                durationMs = estimatedDurationMs,
                hasActivePlayer = true,
                isShuffleEnabled = songRepository.isShuffleEnabled(),
            )
        }
        updateMediaSessionPlaybackState()
        showForegroundWithPlaceholder(resolved)
        startStreaming(resolved, startPositionMs = startPositionMs, autoStart = true)
    }

    private fun toggleShuffleInternal() {
        if (liveRadioState.program.value != null) return
        ensureActiveSessionOrRestore()
        val songId = currentSongOrNull()?.id.orEmpty()
        val enabled = !songRepository.isShuffleEnabled()
        val newIndex = songRepository.setShuffleEnabled(enabled, songId)
        if (newIndex >= 0) {
            index = newIndex
        }
        playbackStateHolder.update {
            it.copy(
                queueIndex = if (newIndex >= 0) newIndex else it.queueIndex,
                isShuffleEnabled = songRepository.isShuffleEnabled(),
            )
        }
    }

    private fun startStreaming(resolved: Song, startPositionMs: Int, autoStart: Boolean) {
        val playableUri = resolvePlayableUri(resolved)
        if (playableUri.isNullOrBlank()) {
            Log.e(TAG, "Missing audio for song ${resolved.id}")
            return
        }
        playbackNeedsReprepare = false
        val generation = ++prepareGeneration
        pendingGeneration = generation
        liveCorrectionPending = true
        pendingSong = resolved
        pendingStartPositionMs = startPositionMs
        pendingAutoStart = autoStart

        val player = ensureExoPlayer()
        try {
            player.stop()
            player.setMediaItem(MediaItem.fromUri(playableUri))
            player.prepare()
        } catch (e: Exception) {
            Log.e(TAG, "ExoPlayer prepare failed url=$playableUri", e)
            playbackNeedsReprepare = true
            playbackStateHolder.update { it.copy(isPlaying = false) }
        }
    }

    private fun resolvePlayableUri(song: Song): String? {
        return runBlocking {
            withContext(Dispatchers.IO) {
                downloadedSongRepository.resolveLocalPlayableUri(song.id)
                    ?: song.audioUrl.takeIf { it.isNotBlank() }
            }
        }
    }

    private fun onPlayerReady() {
        val player = exoPlayer ?: return
        if (pendingGeneration != prepareGeneration) return

        val resolved = pendingSong ?: playbackStateHolder.state.value.currentSong ?: return
        playbackNeedsReprepare = false
        applyRepeatMode()

        // Preparing the stream takes time; a live station starts where the clock says it is now.
        // Only on the first READY of a prepare: every seek makes the player report READY again.
        val startMs = if (liveCorrectionPending) {
            liveOffsetMsFor(resolved) ?: pendingStartPositionMs
        } else {
            pendingStartPositionMs
        }
        liveCorrectionPending = false
        val dur = playerDurationMs(player)
        val safePos = if (dur > 0) {
            startMs.coerceIn(0, dur)
        } else {
            startMs.coerceAtLeast(0)
        }
        if (safePos > 0) {
            player.seekTo(safePos.toLong())
        }

        val shouldPlay = pendingAutoStart
        pendingAutoStart = false
        pendingStartPositionMs = 0

        if (shouldPlay) {
            player.play()
        }

        playbackStateHolder.update {
            PlaybackUiState(
                currentSong = resolved,
                queueIndex = index,
                isPlaying = shouldPlay && player.isPlaying,
                positionMs = player.currentPosition.toInt().coerceAtLeast(safePos),
                durationMs = dur,
                hasActivePlayer = true,
                isShuffleEnabled = songRepository.isShuffleEnabled(),
            )
        }
        updateMediaSessionPlaybackState()
        refreshNotificationAsync(resolved)
        persistPlaybackSnapshot()

        if (shouldPlay && viewsIncrementedForSongId != resolved.id) {
            viewsIncrementedForSongId = resolved.id
            serviceScope.launch {
                runCatching { firestoreMusicRepository.incrementViews(resolved.id) }
                runCatching { recentHistoryRepository.recordSong(resolved) }
            }
            startProgressTicker()
        }
    }

    private fun playerDurationMs(player: ExoPlayer?): Int {
        val raw = player?.duration ?: C.TIME_UNSET
        if (raw == C.TIME_UNSET || raw < 0) {
            return playbackStateHolder.state.value.durationMs.coerceAtLeast(0)
        }
        return raw.toInt()
    }

    private fun showForegroundWithPlaceholder(song: Song) {
        startForegroundTyped(buildNotification(song, null).build())
    }

    private fun refreshNotificationAsync(song: Song) {
        serviceScope.launch {
            val bitmap = loadThumbnailBitmap(song.thumbnailUrl)
            if (playbackStateHolder.state.value.currentSong?.id == song.id) {
                startForegroundTyped(buildNotification(song, bitmap).build())
            }
        }
    }

    private suspend fun loadThumbnailBitmap(url: String): Bitmap? =
        loadSongThumbnailBitmap(applicationContext, url)

    private fun onTrackCompleted() {
        val player = exoPlayer ?: return
        if (playbackStateHolder.sleepTimer.value.stopAtEndOfTrack) {
            cancelSleepTimerCallbacks()
            playbackStateHolder.resetSleepTimer()
            player.seekTo(0)
            pauseInternal()
            playbackStateHolder.update { it.copy(positionMs = 0) }
            Toast.makeText(this, R.string.sleep_timer_expired, Toast.LENGTH_SHORT).show()
            return
        }
        liveRadioState.program.value?.let { live ->
            resyncLive(live, finishedSongId = currentSongOrNull()?.id)
            return
        }
        if (player.repeatMode == Player.REPEAT_MODE_ONE) return
        if (index < songRepository.lastIndex()) {
            index++
            playSongInternal(songRepository.getSong(index))
        } else if (prefs.getTypeRepeat() == Repeat.REPEAT_ALL) {
            index = 0
            playSongInternal(songRepository.getSong(0))
        } else {
            stopAtEndOfQueue()
        }
    }

    private fun pauseInternal() {
        exoPlayer?.pause()
        playbackStateHolder.update { it.copy(isPlaying = false) }
        updateMediaSessionPlaybackState()
        stopProgressTicker()
        exoPlayer?.let {
            refreshNotification()
            persistPlaybackSnapshot()
        }
    }

    private fun resumeInternal() {
        if (exoPlayer == null && !restorePlaybackFromPersistedState()) {
            return
        }
        val player = exoPlayer ?: return
        val song = currentSongOrNull() ?: return

        // Coming back to a live station means rejoining the broadcast, not where we paused.
        liveRadioState.program.value?.let { live ->
            if (!isInLiveSync(live, player)) {
                resyncLive(live, finishedSongId = null)
                return
            }
        }

        if (needsPlayerReprepare(player)) {
            val playerPos = player.currentPosition.toInt()
            val pos = if (playerPos > 0) {
                playerPos
            } else {
                playbackStateHolder.state.value.positionMs
            }
            reprepareAndPlay(song, pos, autoStart = true)
            return
        }

        if (!player.isPlaying) {
            player.play()
        }
        if (player.isPlaying) {
            playbackStateHolder.update { it.copy(isPlaying = true) }
            updateMediaSessionPlaybackState()
            refreshNotification()
            persistPlaybackSnapshot()
            startProgressTicker()
        }
    }

    private fun hasActivePlaybackSession(): Boolean {
        return index >= 0 || playbackStateHolder.state.value.hasActivePlayer
    }

    private fun needsPlayerReprepare(player: ExoPlayer): Boolean {
        if (!hasActivePlaybackSession()) return false
        return playbackNeedsReprepare ||
            player.playerError != null ||
            player.playbackState == Player.STATE_IDLE
    }

    private fun currentSongOrNull(): Song? {
        playbackStateHolder.state.value.currentSong?.let { return it }
        if (index < 0 || !songRepository.isLoaded()) return null
        return runCatching { songRepository.getSong(index) }.getOrNull()
    }

    private fun reprepareAndPlay(resolved: Song, startPositionMs: Int, autoStart: Boolean) {
        Log.d(
            TAG,
            "reprepareAndPlay: song=${resolved.id} pos=$startPositionMs autoStart=$autoStart",
        )
        startStreaming(resolved, startPositionMs, autoStart)
    }

    private fun nextInternal() {
        if (liveRadioState.program.value != null) return
        ensureActiveSessionOrRestore()
        if (index < 0) return
        if (index < songRepository.lastIndex()) {
            index++
        } else if (prefs.getTypeRepeat() == Repeat.REPEAT_ALL) {
            index = 0
        } else {
            cancelNextAtEnd()
            return
        }
        playSongInternal(songRepository.getSong(index))
    }

    private fun previousInternal() {
        if (liveRadioState.program.value != null) return
        ensureActiveSessionOrRestore()
        if (index < 0) return
        if (index > 0) {
            index--
        } else {
            index = songRepository.lastIndex()
        }
        playSongInternal(songRepository.getSong(index))
    }

    private fun ensureActiveSessionOrRestore() {
        if (index < 0 || exoPlayer == null) {
            restorePlaybackFromPersistedState()
        }
    }

    private fun cancelNextAtEnd() {
        stopAtEndOfQueue()
    }

    private fun stopAtEndOfQueue() {
        pendingAutoStart = false
        exoPlayer?.seekTo(0)
        pauseInternal()
        playbackStateHolder.update { it.copy(positionMs = 0) }
    }

    private fun seekToInternal(positionMs: Int) {
        if (liveRadioState.program.value != null) return
        val player = exoPlayer ?: return
        val song = currentSongOrNull() ?: return
        val dur = playerDurationMs(player)
        val safe = if (dur > 0) positionMs.coerceIn(0, dur) else positionMs.coerceAtLeast(0)
        val now = SystemClock.elapsedRealtime()
        if (safe == lastSeekPositionMs && now - lastSeekElapsedMs < SEEK_DEBOUNCE_MS) {
            return
        }
        lastSeekPositionMs = safe
        lastSeekElapsedMs = now

        if (needsPlayerReprepare(player)) {
            reprepareAndPlay(song, safe, autoStart = false)
            playbackStateHolder.update {
                it.copy(
                    positionMs = safe,
                    seekSequence = it.seekSequence + 1L,
                )
            }
            updateMediaSessionPlaybackState()
            refreshNotification()
            persistPlaybackSnapshot()
            return
        }

        player.seekTo(safe.toLong())
        playbackStateHolder.update {
            it.copy(
                positionMs = safe,
                seekSequence = it.seekSequence + 1L,
            )
        }
        updateMediaSessionPlaybackState()
        refreshNotification()
        persistPlaybackSnapshot()
    }

    private fun clearInternal() {
        tearDownServicePlayback()
        stopSelf()
    }

    private fun setSleepTimerInternal(option: SleepTimerOption, durationMs: Long?) {
        cancelSleepTimerCallbacks()
        when (option) {
            SleepTimerOption.END_OF_TRACK -> {
                playbackStateHolder.updateSleepTimer(
                    SleepTimerState(
                        option = option,
                        stopAtEndOfTrack = true,
                    ),
                )
            }
            else -> {
                val duration = durationMs ?: option.presetDurationMs() ?: return
                if (duration < MIN_SLEEP_TIMER_DURATION_MS) return
                val endsAt = SystemClock.elapsedRealtime() + duration
                playbackStateHolder.updateSleepTimer(
                    SleepTimerState(
                        option = option,
                        endsAtElapsedRealtime = endsAt,
                    ),
                )
                handler.postDelayed(sleepTimerRunnable, duration)
            }
        }
    }

    private fun cancelSleepTimerInternal() {
        cancelSleepTimerCallbacks()
        playbackStateHolder.resetSleepTimer()
    }

    private fun cancelSleepTimerCallbacks() {
        handler.removeCallbacks(sleepTimerRunnable)
    }

    private fun onSleepTimerExpired() {
        cancelSleepTimerCallbacks()
        playbackStateHolder.resetSleepTimer()
        pauseInternal()
        Toast.makeText(this, R.string.sleep_timer_expired, Toast.LENGTH_SHORT).show()
    }

    private fun tearDownServicePlayback() {
        cancelSleepTimerCallbacks()
        stopProgressTicker()
        playbackNeedsReprepare = false
        prepareGeneration++
        exoPlayer?.run {
            stop()
            clearMediaItems()
            removeListener(playerListener)
            release()
        }
        exoPlayer = null
        index = -1
        viewsIncrementedForSongId = null
        clearPersistedPlayback()
        playbackStateHolder.reset()
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(true)
            }
        } catch (_: IllegalStateException) {
        }
    }

    private fun updateMediaSessionPlaybackState() {
        val player = exoPlayer
        val playing = player?.isPlaying == true
        val pos = player?.currentPosition ?: 0L
        val speed = if (playing) 1f else 0f
        val state = if (playing) PlaybackStateCompat.STATE_PLAYING else PlaybackStateCompat.STATE_PAUSED
        val session = ensureMediaSession()
        session.setPlaybackState(
            PlaybackStateCompat.Builder()
                .setActions(
                    PlaybackStateCompat.ACTION_PLAY or
                        PlaybackStateCompat.ACTION_PAUSE or
                        PlaybackStateCompat.ACTION_SKIP_TO_NEXT or
                        PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS or
                        PlaybackStateCompat.ACTION_SEEK_TO
                )
                .setState(state, pos, speed)
                .build()
        )
    }

    private fun updateMediaSessionMetadata(
        song: Song,
        durationMs: Int,
        artwork: Bitmap?,
    ) {
        val metadata = MediaMetadataCompat.Builder()
            .putString(MediaMetadataCompat.METADATA_KEY_MEDIA_ID, song.id)
            .putString(MediaMetadataCompat.METADATA_KEY_TITLE, song.title)
            .putString(MediaMetadataCompat.METADATA_KEY_ARTIST, song.nameSinger)
            .putLong(
                MediaMetadataCompat.METADATA_KEY_DURATION,
                durationMs.coerceAtLeast(0).toLong(),
            )
            .apply {
                artwork?.let {
                    putBitmap(MediaMetadataCompat.METADATA_KEY_ALBUM_ART, it)
                    putBitmap(MediaMetadataCompat.METADATA_KEY_DISPLAY_ICON, it)
                }
            }
            .build()
        ensureMediaSession().setMetadata(metadata)
    }

    @SuppressLint("ForegroundServiceType")
    private fun buildNotification(song: Song, bitmap: Bitmap?): NotificationCompat.Builder {
        val largeIcon = bitmap ?: BitmapFactory.decodeResource(resources, R.drawable.ic_circle)
        val session = ensureMediaSession()
        val openPlayer = openPlayerContentPendingIntent(song)
        session.setSessionActivity(openPlayer)

        val player = exoPlayer
        val duration = playerDurationMs(player)
        val position = if (duration > 0) {
            (player?.currentPosition ?: 0L).toInt().coerceIn(0, duration)
        } else {
            0
        }
        updateMediaSessionMetadata(song, duration, largeIcon)

        val builder = NotificationCompat.Builder(this, MyApplication.CHANNEL_ID)
            .setSmallIcon(R.drawable.music)
            .setSubText(getString(R.string.app_name))
            .setContentTitle(song.title)
            .setContentText(getString(R.string.mini_player_singer_format, song.nameSinger))
            .setLargeIcon(largeIcon)
            .setContentIntent(openPlayer)
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setShowWhen(false)
            .setOnlyAlertOnce(true)
            .setStyle(
                androidx.media.app.NotificationCompat.MediaStyle()
                    .setShowActionsInCompactView(0, 1, 2)
                    .setMediaSession(session.sessionToken)
            )

        if (player != null && player.isPlaying) {
            builder
                .addAction(
                    R.drawable.skip_previous,
                    getString(R.string.notification_action_previous),
                    pending(Action.ACTION_PREVIOUS),
                )
                .addAction(
                    R.drawable.pause,
                    getString(R.string.notification_action_pause),
                    pending(Action.ACTION_PAUSE),
                )
                .addAction(
                    R.drawable.skip_next,
                    getString(R.string.notification_action_next),
                    pending(Action.ACTION_NEXT),
                )
        } else {
            builder
                .addAction(
                    R.drawable.skip_previous,
                    getString(R.string.notification_action_previous),
                    pending(Action.ACTION_PREVIOUS),
                )
                .addAction(
                    R.drawable.play,
                    getString(R.string.notification_action_play),
                    pending(Action.ACTION_RESUME),
                )
                .addAction(
                    R.drawable.skip_next,
                    getString(R.string.notification_action_next),
                    pending(Action.ACTION_NEXT),
                )
        }
        if (duration > 0) {
            builder.setProgress(duration, position, false)
        }
        return builder
    }

    private fun refreshNotification() {
        val song = playbackStateHolder.state.value.currentSong ?: return
        refreshNotificationAsync(song)
    }

    @SuppressLint("ForegroundServiceType")
    private fun startForegroundTyped(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun restorePlaybackFromPersistedState(): Boolean {
        val sp = getSharedPreferences(PREF_RESTORE, Context.MODE_PRIVATE)
        if (!sp.getBoolean(KEY_ACTIVE, false)) {
            return false
        }
        val idx = sp.getInt(KEY_QUEUE_INDEX, -1)
        val posMs = sp.getInt(KEY_POSITION_MS, 0)
        val wasPlaying = sp.getBoolean(KEY_WAS_PLAYING, false)
        if (!songRepository.isLoaded()) {
            runBlocking { songRepository.refreshPlaylist() }
        }
        if (!songRepository.isLoaded() || idx < 0 || idx > songRepository.lastIndex()) {
            clearPersistedPlayback()
            return false
        }
        ensureMediaSession()
        index = idx
        val resolved = songRepository.getSong(index)
        val estimatedDurationMs = (resolved.durationSec * 1000L).toInt().coerceAtLeast(0)
        playbackStateHolder.update {
            PlaybackUiState(
                currentSong = resolved,
                queueIndex = index,
                isPlaying = false,
                positionMs = posMs.coerceAtLeast(0),
                durationMs = estimatedDurationMs,
                hasActivePlayer = true,
                isShuffleEnabled = songRepository.isShuffleEnabled(),
            )
        }
        updateMediaSessionPlaybackState()
        showForegroundWithPlaceholder(resolved)
        startStreaming(resolved, startPositionMs = posMs, autoStart = wasPlaying)
        return true
    }

    private fun persistPlaybackSnapshot() {
        val player = exoPlayer ?: return
        if (index < 0 || index > songRepository.lastIndex()) return
        val dur = playerDurationMs(player)
        val pos = if (dur > 0) {
            player.currentPosition.toInt().coerceIn(0, dur)
        } else {
            player.currentPosition.toInt().coerceAtLeast(0)
        }
        getSharedPreferences(PREF_RESTORE, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_ACTIVE, true)
            .putInt(KEY_QUEUE_INDEX, index)
            .putInt(KEY_POSITION_MS, pos)
            .putBoolean(KEY_WAS_PLAYING, player.isPlaying)
            .apply()
    }

    private fun clearPersistedPlayback() {
        getSharedPreferences(PREF_RESTORE, Context.MODE_PRIVATE).edit().clear().apply()
    }

    private fun openPlayerContentPendingIntent(song: Song): PendingIntent {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(Constants.EXTRA_OPEN_PLAYER_FROM_NOTIFICATION, true)
            putExtra(Constants.EXTRA_NOTIFICATION_TARGET_SONG_ID, song.id)
        }
        return PendingIntent.getActivity(
            this,
            REQUEST_CODE_OPEN_PLAYER_FROM_NOTIFICATION,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun pending(action: Action): PendingIntent {
        val intent = Intent(this, MusicService::class.java).apply {
            putExtra(Constants.RECEIVER_ACTION_MUSIC, action)
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getForegroundService(
            applicationContext,
            action.ordinal,
            intent,
            flags
        )
    }

    override fun onDestroy() {
        tearDownServicePlayback()
        mediaSession?.setCallback(null)
        mediaSession?.release()
        mediaSession = null
        super.onDestroy()
    }

    companion object {
        private const val NOTIFICATION_ID = 1
        private const val PREF_RESTORE = "music_playback_restore"
        private const val KEY_ACTIVE = "active"
        private const val KEY_QUEUE_INDEX = "queue_index"
        private const val KEY_POSITION_MS = "position_ms"
        private const val KEY_WAS_PLAYING = "was_playing"
        private const val SNAPSHOT_TICKS_INTERVAL = 25
        private const val REQUEST_CODE_OPEN_PLAYER_FROM_NOTIFICATION = 3100
        private const val TAG = "MusicService"
        private const val SEEK_DEBOUNCE_MS = 80L

        /** A live listener further than this from the clock is brought back in step. */
        private const val LIVE_DRIFT_MS = 2_500L
        private const val MIN_SLEEP_TIMER_DURATION_MS = 60_000L
    }
}
