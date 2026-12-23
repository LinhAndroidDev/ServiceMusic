package com.example.serviceandroid.data.radio

import com.example.serviceandroid.BuildConfig
import com.example.serviceandroid.model.Radio
import com.example.serviceandroid.model.RadioSource
import com.example.serviceandroid.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.OffsetDateTime
import javax.inject.Inject
import javax.inject.Singleton

/** A station read from Supabase, with the program every device plays in the same order. */
data class RemoteStation(
    val station: Radio,
    val songs: List<Song>,
    /** When songs[0] of the first loop started (epoch millis, server time). */
    val programStartedAtMs: Long,
)

/**
 * Reads the live radio schedule from Supabase (table `radio_stations`, function `server_time`;
 * see supabase/migrations). Uses only the public key, which can read and nothing else.
 */
@Singleton
class RadioRemoteSource @Inject constructor() {

    private val baseUrl = BuildConfig.SUPABASE_URL.trimEnd('/')
    private val apiKey = BuildConfig.SUPABASE_ANON_KEY

    val isConfigured: Boolean get() = baseUrl.isNotBlank() && apiKey.isNotBlank()

    suspend fun fetchStations(): List<RemoteStation> = withContext(Dispatchers.IO) {
        val body = request("GET", "rest/v1/radio_stations?select=*&order=sort_order.asc")
        val rows = JSONArray(body)
        (0 until rows.length()).mapNotNull { parseStation(rows.getJSONObject(it)) }
    }

    /** The server's current time in epoch millis. */
    suspend fun fetchServerTimeMs(): Long = withContext(Dispatchers.IO) {
        // PostgREST returns the timestamptz as a JSON string, e.g. "2026-12-24T10:20:30.12+00:00".
        val body = request("POST", "rest/v1/rpc/server_time", "{}").trim()
        parseTimestamp(body.trim('"'))
    }

    private fun request(method: String, path: String, json: String? = null): String {
        check(isConfigured) { "Supabase is not configured" }
        val connection = (URL("$baseUrl/$path").openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            setRequestProperty("apikey", apiKey)
            // Legacy anon keys are JWTs and also go in Authorization; sb_publishable_ keys must not.
            if (apiKey.startsWith("eyJ")) setRequestProperty("Authorization", "Bearer $apiKey")
            setRequestProperty("Accept", "application/json")
            if (json != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                outputStream.use { it.write(json.toByteArray()) }
            }
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) {
                val error = connection.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                error("Supabase $method $path failed: $code $error")
            }
            return connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    private fun parseStation(row: JSONObject): RemoteStation? {
        val source = runCatching { RadioSource.valueOf(row.getString("source")) }.getOrNull()
            ?: return null
        val songsJson = row.optJSONArray("songs") ?: return null
        val songs = (0 until songsJson.length()).map { parseSong(songsJson.getJSONObject(it)) }
        val station = Radio(
            id = row.getString("id"),
            name = row.optString("name"),
            description = row.optString("description"),
            source = source,
            sourceId = row.optString("source_id"),
            coverUrl = row.optString("cover_url"),
            badgeUrl = row.optString("badge_url"),
            songCount = songs.size,
            sleepTimerMinutes = row.optInt("sleep_timer_minutes"),
        )
        val startedAt = runCatching { parseTimestamp(row.getString("program_started_at")) }
            .getOrNull() ?: return null
        return RemoteStation(station, songs, startedAt)
    }

    private fun parseSong(json: JSONObject) = Song(
        id = json.optString("id"),
        title = json.optString("title"),
        nameSinger = json.optString("nameSinger"),
        thumbnailUrl = json.optString("thumbnailUrl"),
        audioUrl = json.optString("audioUrl"),
        lyricUrl = json.optString("lyricUrl"),
        durationSec = json.optLong("durationSec"),
        categoryId = json.optString("categoryId"),
        categoryName = json.optString("categoryName"),
        views = json.optLong("views"),
    )

    private fun parseTimestamp(value: String): Long =
        OffsetDateTime.parse(value.replace(' ', 'T')).toInstant().toEpochMilli()

    private companion object {
        const val TIMEOUT_MS = 10_000
    }
}
