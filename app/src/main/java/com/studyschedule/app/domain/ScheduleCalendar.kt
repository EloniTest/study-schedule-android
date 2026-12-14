package com.studyschedule.app.domain

import com.studyschedule.app.domain.model.PairEntry
import com.studyschedule.app.domain.model.ScheduleDocument
import com.studyschedule.app.domain.model.WeekParity
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

/**
 * Календарные правила расписания.
 *
 * Неделя — с понедельника по воскресенье. Первая неделя семестра — это неделя,
 * содержащая дату начала семестра. Она считается нечётной.
 */
object ScheduleCalendar {
    val MOSCOW_ZONE: ZoneId = ZoneId.of("Europe/Moscow")

    fun mondayOf(date: LocalDate): LocalDate =
        date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    fun weekParity(semesterStart: LocalDate, date: LocalDate): WeekParity {
        val weeks = ChronoUnit.WEEKS.between(mondayOf(semesterStart), mondayOf(date))
        return if (weeks % 2 == 0L) WeekParity.ODD else WeekParity.EVEN
    }

    fun weekNumber(semesterStart: LocalDate, date: LocalDate): Int =
        (ChronoUnit.WEEKS.between(mondayOf(semesterStart), mondayOf(date)) + 1).toInt()

    fun isPairActiveOn(
        pair: PairEntry,
        date: LocalDate,
        semesterStart: LocalDate,
        semesterEnd: LocalDate?,
    ): Boolean {
        if (date < semesterStart) return false
        if (semesterEnd != null && date > semesterEnd) return false
        if (pair.dayOfWeek != date.dayOfWeek.value) return false
        val parity = weekParity(semesterStart, date)
        return pair.weekParity == WeekParity.ALL || pair.weekParity == parity
    }

    fun semesterStart(document: ScheduleDocument): LocalDate? =
        document.semesterStart.toLocalDateOrNull()

    fun semesterEnd(document: ScheduleDocument): LocalDate? =
        document.semesterEnd?.toLocalDateOrNull()
}

