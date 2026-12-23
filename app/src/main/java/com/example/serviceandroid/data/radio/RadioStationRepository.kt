package com.example.serviceandroid.data.radio

import android.content.Context
import android.util.Log
import com.example.serviceandroid.R
import com.example.serviceandroid.data.firestore.FirestoreMusicRepository
import com.example.serviceandroid.data.firestore.FirestoreSinger
import com.example.serviceandroid.data.firestore.FirestoreSong
import com.example.serviceandroid.model.Radio
import com.example.serviceandroid.model.RadioSource
import com.example.serviceandroid.model.Song
import com.example.serviceandroid.model.toDomainSong
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Radio stations. They come from Supabase when it is configured and reachable: the server fixes
 * each station's program there, so every device plays the same thing (see [RadioRemoteSource]).
 * Otherwise they are built on the device from the songs in Firestore: one "Top hits" station,
 * then one per category and one per singer that has enough songs, plus the moods.
 */
@Singleton
class RadioStationRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val firestore: FirestoreMusicRepository,
    private val remote: RadioRemoteSource,
) {

    @Volatile
    private var stationCache: List<Radio>? = null

    @Volatile
    private var remoteCache: List<RemoteStation>? = null

    @Volatile
    private var remoteLoadedAtMs = 0L

    /**
     * Stations from Supabase, reloaded at most every [REMOTE_CACHE_MS]. Null when Supabase is not
     * configured, or unreachable with nothing loaded before, so callers use the local stations.
     */
    private suspend fun remoteStations(forceRefresh: Boolean = false): List<RemoteStation>? {
        if (!remote.isConfigured) return null
        val now = System.currentTimeMillis()
        val cached = remoteCache
        if (!forceRefresh && cached != null && now - remoteLoadedAtMs < REMOTE_CACHE_MS) return cached
        val fetched = runCatching { remote.fetchStations() }
            .onFailure { Log.w(TAG, "Live radio schedule unavailable, using local stations", it) }
            .getOrNull()
        if (!fetched.isNullOrEmpty()) {
            remoteCache = fetched
            remoteLoadedAtMs = now
            return fetched
        }
        return cached
    }

    /** The program Supabase fixed for [station], or null when the station is not from Supabase. */
    suspend fun remoteProgram(station: Radio): RemoteStation? =
        remoteStations()?.firstOrNull { it.station.id == station.id }

    suspend fun getStations(forceRefresh: Boolean = false): List<Radio> {
        remoteStations(forceRefresh)?.let { list ->
            return list.filter { it.station.source != RadioSource.MOOD }.map { it.station }
        }
        if (!forceRefresh) stationCache?.let { return it }
        val stations = buildStations()
        if (stations.isNotEmpty()) stationCache = stations
        return stations
    }

    /** Playable songs of [station]. The order is not meaningful; see [LiveSchedule.program]. */
    suspend fun getSongs(station: Radio): List<Song> {
        val documents = when (station.source) {
            RadioSource.TOP -> firestore.getTopSongs(limit = SONGS_PER_STATION)
            RadioSource.CATEGORY -> firestore.getSongsByCategory(station.sourceId, SONGS_PER_STATION)
            RadioSource.SINGER -> firestore.getSongsBySinger(station.sourceId, SONGS_PER_STATION)
            RadioSource.MOOD -> RadioMood.fromId(station.sourceId)
                ?.let { mood -> loadPool().filter(mood::matches).take(SONGS_PER_STATION.toInt()) }
                .orEmpty()
        }
        return documents
            .filter { it.audioUrl.isNotBlank() }
            .distinctBy { it.id }
            .map { it.toDomainSong() }
    }

    @Volatile
    private var moodCache: List<Radio>? = null

    /**
     * Mood / activity stations. The catalog has no mood tags, so each mood picks songs by
     * title keywords, category and length (see [RadioMood]). Moods with too few songs are hidden.
     */
    suspend fun getMoodStations(): List<Radio> {
        remoteStations()?.let { list ->
            return list.filter { it.station.source == RadioSource.MOOD }.map { it.station }
        }
        moodCache?.let { return it }
        val pool = loadPool()
        val stations = RadioMood.entries.mapNotNull { mood ->
            val songs = pool.filter(mood::matches)
            if (songs.size < MIN_SONGS) return@mapNotNull null
            Radio(
                id = "mood_${mood.id}",
                name = context.getString(mood.nameRes),
                description = context.getString(mood.nameRes),
                source = RadioSource.MOOD,
                sourceId = mood.id,
                coverUrl = songs.first().thumbnailUrl,
                songCount = songs.size,
                sleepTimerMinutes = mood.sleepTimerMinutes,
            )
        }
        if (stations.isNotEmpty()) moodCache = stations
        return stations
    }

    /** Most viewed first. Reads are served from the Firestore cache after the first load. */
    private suspend fun loadPool(): List<FirestoreSong> = coroutineScope {
        val top = async { firestore.getTopSongs(limit = POOL_SIZE) }
        val latest = async { firestore.getLatestSongs(limit = POOL_SIZE) }
        (top.await() + latest.await())
            .filter { it.audioUrl.isNotBlank() }
            .distinctBy { it.id }
            .sortedByDescending { it.views }
    }

    private suspend fun buildStations(): List<Radio> = coroutineScope {
        val topDeferred = async { firestore.getTopSongs(limit = POOL_SIZE) }
        val latestDeferred = async { firestore.getLatestSongs(limit = POOL_SIZE) }
        val categoriesDeferred = async { firestore.getCategories() }
        val singersDeferred = async { firestore.getSingers() }

        val top = topDeferred.await().filter { it.audioUrl.isNotBlank() }
        // Most viewed first, so covers show each group's best known song.
        val pool = (top + latestDeferred.await())
            .filter { it.audioUrl.isNotBlank() }
            .distinctBy { it.id }
            .sortedByDescending { it.views }

        buildList {
            if (top.size >= MIN_SONGS) add(topStation(top))
            addAll(categoryStations(pool, categoriesDeferred.await().associate { it.id to it.name }))
            addAll(singerStations(pool, singersDeferred.await().associateBy { it.id }))
        }.take(MAX_STATIONS)
    }

    private fun topStation(top: List<FirestoreSong>) = Radio(
        id = "top",
        name = context.getString(R.string.radio_station_top_name),
        description = context.getString(R.string.radio_station_top_desc),
        source = RadioSource.TOP,
        coverUrl = top.first().thumbnailUrl,
        badgeUrl = top.getOrNull(1)?.thumbnailUrl.orEmpty(),
    )

    private fun categoryStations(
        pool: List<FirestoreSong>,
        categoryNames: Map<String, String>,
    ): List<Radio> = pool
        .filter { it.categoryId.isNotBlank() }
        .groupBy { it.categoryId }
        .filterValues { it.size >= MIN_SONGS }
        .entries
        .sortedByDescending { (_, songs) -> songs.sumOf { it.views } }
        .take(MAX_PER_SOURCE)
        .map { (categoryId, songs) ->
            val name = categoryNames[categoryId]
                ?: songs.first().categoryName.ifBlank { context.getString(R.string.nav_radio) }
            Radio(
                id = "category_$categoryId",
                name = name,
                description = context.getString(R.string.radio_station_category_desc, name),
                source = RadioSource.CATEGORY,
                sourceId = categoryId,
                coverUrl = songs.first().thumbnailUrl,
                badgeUrl = songs.getOrNull(1)?.thumbnailUrl.orEmpty(),
            )
        }

    private fun singerStations(
        pool: List<FirestoreSong>,
        singers: Map<String, FirestoreSinger>,
    ): List<Radio> = pool
        .flatMap { song -> song.displaySingerIds.map { it to song } }
        .groupBy({ it.first }, { it.second })
        .filterValues { it.size >= MIN_SONGS }
        .entries
        .sortedByDescending { (_, songs) -> songs.sumOf { it.views } }
        .take(MAX_PER_SOURCE)
        .mapNotNull { (singerId, songs) ->
            val singer = singers[singerId] ?: return@mapNotNull null
            Radio(
                id = "singer_$singerId",
                name = singer.name,
                description = context.getString(R.string.radio_station_singer_desc, singer.name),
                source = RadioSource.SINGER,
                sourceId = singerId,
                coverUrl = songs.first().thumbnailUrl,
                badgeUrl = singer.avatarUrl,
            )
        }

    private companion object {
        const val TAG = "RadioStationRepository"
        const val REMOTE_CACHE_MS = 10 * 60_000L
        const val POOL_SIZE = 100L
        const val SONGS_PER_STATION = 50L
        const val MIN_SONGS = 3
        const val MAX_PER_SOURCE = 6
        const val MAX_STATIONS = 12
    }
}
