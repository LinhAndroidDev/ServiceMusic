package com.example.serviceandroid.data.radio

import com.example.serviceandroid.model.Song

/**
 * Clock-driven schedule for a live radio station.
 *
 * Nothing is stored on a server: every device derives the same program from the same inputs
 * (station id + the station's songs) and the same wall clock, so everyone listening to a station
 * hears the same song at the same second. The program is a fixed order that loops forever;
 * "now" is the time since [EPOCH_MS] taken modulo the length of one loop.
 *
 * Devices agree only while they see the same songs and have correct clocks.
 */
object LiveSchedule {

    /** 2024-01-01T00:00:00Z — any fixed instant works, it only has to be the same everywhere. */
    const val EPOCH_MS = 1_704_067_200_000L

    /**
     * The song on air at a moment: [startMs] is when it started (epoch millis) and
     * [offsetMs] how far into the song the moment is.
     */
    data class Slot(val index: Int, val song: Song, val startMs: Long, val offsetMs: Long)

    /**
     * Fixed order of [songs] for [stationId]. Songs without a known length are left out, since
     * they would break the timing. The order depends only on the ids, not on the input order.
     */
    fun program(stationId: String, songs: List<Song>): List<Song> =
        songs
            .filter { it.durationSec > 0 }
            .distinctBy { it.id }
            .sortedWith(compareBy<Song>({ hash("$stationId|${it.id}") }, { it.id }))

    /**
     * The slot on air at [nowMs], or null for an empty [program]. [epochMs] is when the first
     * loop started: [EPOCH_MS] for on-device programs, the server's start time for Supabase ones.
     */
    fun slotAt(program: List<Song>, nowMs: Long, epochMs: Long = EPOCH_MS): Slot? {
        if (program.isEmpty()) return null
        val loopMs = program.sumOf(::durationMs)
        if (loopMs <= 0) return null
        val position = Math.floorMod(nowMs - epochMs, loopMs)
        var start = 0L
        for ((index, song) in program.withIndex()) {
            val end = start + durationMs(song)
            if (position < end) {
                val offset = position - start
                return Slot(index, song, startMs = nowMs - offset, offsetMs = offset)
            }
            start = end
        }
        return null
    }

    /** [count] slots starting with [first], following the program around the loop. */
    fun upcoming(program: List<Song>, first: Slot, count: Int): List<Slot> {
        val slots = ArrayList<Slot>(count)
        var index = first.index
        var start = first.startMs
        repeat(count) {
            val song = program[index % program.size]
            slots += Slot(index % program.size, song, start, if (it == 0) first.offsetMs else 0L)
            start += durationMs(song)
            index++
        }
        return slots
    }

    fun durationMs(song: Song): Long = song.durationSec * 1000L

    /** FNV-1a, 64 bit: simple and identical on every device. */
    private fun hash(text: String): Long {
        var h = -3750763034362895579L
        for (byte in text.toByteArray(Charsets.UTF_8)) {
            h = (h xor (byte.toLong() and 0xff)) * 1099511628211L
        }
        return h
    }
}
