package com.novaredux.launcher.modes.calm

import java.time.DayOfWeek
import java.time.LocalDateTime

// One stretch of Calm mode on a schedule (#29): the days it starts on, and
// the minutes into the day it starts and ends. An end before the start runs
// past midnight into the next day, as a night does; an end at the start
// keeps it on the whole of each day. Stored as "1,2,3,4,5@540-1020" (ISO
// day numbers, Monday 1).
data class CalmSchedule(val days: Set<DayOfWeek>, val start: Int, val end: Int) {

    fun encode(): String = days.sorted().joinToString(",") { it.value.toString() } + "@$start-$end"

    fun activeAt(now: LocalDateTime): Boolean {
        val minute = now.hour * MINUTES_PER_HOUR + now.minute
        val today = now.dayOfWeek
        return when {
            start == end -> today in days
            start < end -> today in days && minute >= start && minute < end
            else -> today in days && minute >= start || today.minus(1) in days && minute < end
        }
    }

    // When the stretch on now ends, as it would with nothing else on.
    fun endOfStretch(now: LocalDateTime): LocalDateTime? =
        if (activeAt(now)) edges(now).firstOrNull { !activeAt(it) } else null

    // The next time this turns on or off after `now`, within the week ahead.
    fun nextEdge(now: LocalDateTime): LocalDateTime? = edges(now).firstOrNull { activeAt(it) != activeAt(now) }

    // Every start, end and midnight in the eight days from `now` on, in order.
    private fun edges(now: LocalDateTime): List<LocalDateTime> {
        if (days.isEmpty()) return emptyList()
        val today = now.toLocalDate()
        return (0L..WEEK_AHEAD).flatMap { offset ->
            val day = today.plusDays(offset).atStartOfDay()
            listOf(day, day.plusMinutes(start.toLong()), day.plusMinutes(end.toLong()))
        }.filter { it.isAfter(now) }.distinct().sorted()
    }

    companion object {
        const val MINUTES_PER_HOUR = 60
        const val DAY_MINUTES = 24 * MINUTES_PER_HOUR
        private const val WEEK_AHEAD = 8L

        fun parse(raw: String): CalmSchedule? = runCatching {
            val (dayPart, timePart) = raw.split('@', limit = 2)
            val (start, end) = timePart.split('-', limit = 2).map { it.trim().toInt() }
            val days = dayPart.split(',').filter { it.isNotBlank() }.map { DayOfWeek.of(it.trim().toInt()) }
            CalmSchedule(days.toSet(), start.coerceIn(0, DAY_MINUTES - 1), end.coerceIn(0, DAY_MINUTES - 1))
        }.getOrNull()

        fun all(stored: Set<String>): List<CalmSchedule> = stored.mapNotNull(::parse).sortedBy { it.start }
    }
}
