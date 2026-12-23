package com.example.serviceandroid.data.radio

import com.example.serviceandroid.model.Song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveScheduleTest {

    private fun song(id: String, durationSec: Long) = Song(
        id = id, title = id, nameSinger = "", thumbnailUrl = "", audioUrl = "x",
        durationSec = durationSec,
    )

    private val songs = listOf(song("a", 100), song("b", 200), song("c", 300), song("d", 0))

    @Test
    fun programIgnoresInputOrderAndSongsWithoutDuration() {
        val one = LiveSchedule.program("station", songs)
        val two = LiveSchedule.program("station", songs.reversed())
        assertEquals(one.map { it.id }, two.map { it.id })
        assertEquals(setOf("a", "b", "c"), one.map { it.id }.toSet())
    }

    @Test
    fun programOrderDiffersBetweenStations() {
        val many = (1..30).map { song("s$it", 100) }
        val x = LiveSchedule.program("x", many).map { it.id }
        val y = LiveSchedule.program("y", many).map { it.id }
        assertTrue(x != y)
    }

    @Test
    fun slotAtFindsSongAndOffset() {
        val program = listOf(song("a", 100), song("b", 200))
        val base = LiveSchedule.EPOCH_MS
        // 150 s after the epoch: 50 s into the second song.
        val slot = LiveSchedule.slotAt(program, base + 150_000)
        assertNotNull(slot)
        assertEquals("b", slot!!.song.id)
        assertEquals(50_000L, slot.offsetMs)
        assertEquals(base + 100_000, slot.startMs)
    }

    @Test
    fun slotAtLoopsAroundAndHandlesBoundaries() {
        val program = listOf(song("a", 100), song("b", 200))
        val base = LiveSchedule.EPOCH_MS
        assertEquals("a", LiveSchedule.slotAt(program, base + 300_000)!!.song.id)
        assertEquals("b", LiveSchedule.slotAt(program, base + 100_000)!!.song.id)
        assertEquals(0L, LiveSchedule.slotAt(program, base + 100_000)!!.offsetMs)
        assertEquals("b", LiveSchedule.slotAt(program, base + 299_999)!!.song.id)
        // Before the epoch still works.
        assertEquals("b", LiveSchedule.slotAt(program, base - 1)!!.song.id)
    }

    @Test
    fun twoDevicesAgreeAtTheSameInstant() {
        val a = LiveSchedule.program("st", songs)
        val b = LiveSchedule.program("st", songs.shuffled())
        val now = 1_800_000_000_123L
        assertEquals(LiveSchedule.slotAt(a, now), LiveSchedule.slotAt(b, now))
    }

    @Test
    fun upcomingFollowsTheLoop() {
        val program = listOf(song("a", 100), song("b", 200))
        val first = LiveSchedule.slotAt(program, LiveSchedule.EPOCH_MS + 150_000)!!
        val next = LiveSchedule.upcoming(program, first, 3)
        assertEquals(listOf("b", "a", "b"), next.map { it.song.id })
        assertEquals(first.startMs + 200_000, next[1].startMs)
        assertEquals(50_000L, next[0].offsetMs)
        assertEquals(0L, next[1].offsetMs)
    }

    @Test
    fun slotAtUsesTheGivenProgramStart() {
        // A Supabase program starts at its own time instead of EPOCH_MS.
        val program = listOf(song("a", 100), song("b", 200))
        val start = 1_900_000_000_000L
        val slot = LiveSchedule.slotAt(program, start + 120_000, epochMs = start)!!
        assertEquals("b", slot.song.id)
        assertEquals(20_000L, slot.offsetMs)
        assertEquals(start + 100_000, slot.startMs)
        // Same program, same instant, same start → same answer on every device.
        assertEquals(slot, LiveSchedule.slotAt(program.toList(), start + 120_000, start))
    }

    @Test
    fun emptyProgramHasNoSlot() {
        assertEquals(null, LiveSchedule.slotAt(emptyList(), 0))
    }
}
