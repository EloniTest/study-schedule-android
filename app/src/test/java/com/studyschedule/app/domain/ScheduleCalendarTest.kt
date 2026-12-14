package com.studyschedule.app.domain

import com.studyschedule.app.domain.model.PairEntry
import com.studyschedule.app.domain.model.WeekParity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ScheduleCalendarTest {
    private val semesterStart = LocalDate.of(2026, 9, 7)

    @Test
    fun firstWeekIsOddAndNextWeekIsEven() {
        assertEquals(WeekParity.ODD, ScheduleCalendar.weekParity(semesterStart, LocalDate.of(2026, 9, 7)))
        assertEquals(WeekParity.EVEN, ScheduleCalendar.weekParity(semesterStart, LocalDate.of(2026, 9, 14)))
        assertEquals(WeekParity.ODD, ScheduleCalendar.weekParity(semesterStart, LocalDate.of(2026, 9, 21)))
    }

    @Test
    fun midWeekSemesterStartStillUsesItsMonday() {
        val start = LocalDate.of(2026, 9, 9) // среда
        assertEquals(WeekParity.ODD, ScheduleCalendar.weekParity(start, LocalDate.of(2026, 9, 7)))
        assertEquals(WeekParity.EVEN, ScheduleCalendar.weekParity(start, LocalDate.of(2026, 9, 14)))
    }

    @Test
    fun pairRespectsDayAndParity() {
        val pair = PairEntry(
            id = "1",
            discipline = "Математика",
            lessonType = "Лекция",
            dayOfWeek = 1,
            startTime = "09:00",
            endTime = "10:30",
            room = "101",
            teacher = "Иванов И. И.",
            weekParity = WeekParity.ODD,
        )
        assertTrue(
            ScheduleCalendar.isPairActiveOn(
                pair,
                LocalDate.of(2026, 9, 7),
                semesterStart,
                null,
            ),
        )
        assertFalse(
            ScheduleCalendar.isPairActiveOn(
                pair,
                LocalDate.of(2026, 9, 14),
                semesterStart,
                null,
            ),
        )
    }
}

