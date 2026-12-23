package com.example.serviceandroid.playback

import android.os.SystemClock
import com.example.serviceandroid.data.radio.RadioRemoteSource
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The time live radio runs on: the device clock corrected to the server's, so a phone whose
 * clock is a few minutes off still hears what everyone else hears.
 */
@Singleton
class LiveClock @Inject constructor(
    private val remote: RadioRemoteSource,
) {
    @Volatile
    private var offsetMs = 0L

    @Volatile
    private var syncedAtElapsedMs = Long.MIN_VALUE

    fun now(): Long = System.currentTimeMillis() + offsetMs

    /** Asks the server for its time unless that was done recently. Keeps the old offset on error. */
    suspend fun syncIfStale() {
        if (!remote.isConfigured) return
        val elapsed = SystemClock.elapsedRealtime()
        if (syncedAtElapsedMs != Long.MIN_VALUE && elapsed - syncedAtElapsedMs < RESYNC_MS) return
        val sentAt = System.currentTimeMillis()
        val serverMs = runCatching { remote.fetchServerTimeMs() }.getOrNull() ?: return
        val receivedAt = System.currentTimeMillis()
        // The server read its clock roughly half way through the round trip.
        offsetMs = serverMs - (sentAt + receivedAt) / 2
        syncedAtElapsedMs = SystemClock.elapsedRealtime()
    }

    private companion object {
        const val RESYNC_MS = 10 * 60_000L
    }
}
