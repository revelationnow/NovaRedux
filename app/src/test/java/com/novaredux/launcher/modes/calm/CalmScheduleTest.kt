package com.novaredux.launcher.modes.calm

import java.time.DayOfWeek
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// Calm mode's schedules (#29). 30 November 2026 is a Monday.
class CalmScheduleTest {

    private val weekdays = CalmSchedule(DayOfWeek.entries.filter { it < DayOfWeek.SATURDAY }.toSet(), 540, 1020)
    private val fridayNight = CalmSchedule(setOf(DayOfWeek.FRIDAY), 1320, 420)
    private val sundays = CalmSchedule(setOf(DayOfWeek.SUNDAY), 0, 0)

    private fun at(day: Int, hour: Int, minute: Int = 0): LocalDateTime =
        LocalDateTime.of(2026, if (day > 30) 12 else 11, if (day > 30) day - 30 else day, hour, minute)

    @Test
    fun `a schedule is stored as its days and minutes, and read back`() {
        assertEquals("1,2,3,4,5@540-1020", weekdays.encode())
        assertEquals(weekdays, CalmSchedule.parse(weekdays.encode()))
        assertEquals(fridayNight, CalmSchedule.parse("5@1320-420"))
        assertNull(CalmSchedule.parse("not a schedule"))
        assertNull(CalmSchedule.parse("9@1-2"))
        assertEquals(listOf(weekdays, fridayNight), CalmSchedule.all(setOf("5@1320-420", "1,2,3,4,5@540-1020", "?")))
    }

    @Test
    fun `a day's stretch runs from its start up to its end`() {
        assertFalse(weekdays.activeAt(at(30, 8, 59)))
        assertTrue(weekdays.activeAt(at(30, 9)))
        assertTrue(weekdays.activeAt(at(30, 16, 59)))
        assertFalse(weekdays.activeAt(at(30, 17)))
        assertFalse(weekdays.activeAt(at(28, 10)))
    }

    @Test
    fun `a night's stretch runs past midnight into the next day`() {
        assertTrue(fridayNight.activeAt(at(27, 23)))
        assertTrue(fridayNight.activeAt(at(28, 6, 59)))
        assertFalse(fridayNight.activeAt(at(28, 7)))
        assertFalse(fridayNight.activeAt(at(26, 23)))
        assertFalse(fridayNight.activeAt(at(28, 23)))
    }

    @Test
    fun `the same start and end keep it on all day`() {
        assertTrue(sundays.activeAt(at(29, 13)))
        assertFalse(sundays.activeAt(at(30, 0)))
    }

    @Test
    fun `the next edge is the next time it turns on or off`() {
        assertEquals(at(30, 9), weekdays.nextEdge(at(30, 8)))
        assertEquals(at(30, 17), weekdays.nextEdge(at(30, 10)))
        assertEquals(at(30 + 7, 9), weekdays.nextEdge(at(27 + 7, 18)))
        assertEquals(at(28, 7), fridayNight.nextEdge(at(27, 23)))
        assertEquals(at(30, 0), sundays.nextEdge(at(29, 13)))
    }

    @Test
    fun `a stretch on now ends at its end`() {
        assertEquals(at(30, 17), weekdays.endOfStretch(at(30, 10)))
        assertEquals(at(28, 7), fridayNight.endOfStretch(at(27, 23)))
        assertNull(weekdays.endOfStretch(at(30, 18)))
    }
}
