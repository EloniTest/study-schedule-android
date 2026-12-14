package com.studyschedule.app.domain

import com.studyschedule.app.domain.model.AssessmentEntry
import com.studyschedule.app.domain.model.AssessmentKind
import com.studyschedule.app.domain.model.PairEntry
import com.studyschedule.app.domain.model.PracticeEntry
import com.studyschedule.app.domain.model.ScheduleDocument
import com.studyschedule.app.domain.model.WeekParity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class NotificationPlannerTest {
    private val zone = ScheduleCalendar.MOSCOW_ZONE
    private val now = LocalDate.of(2026, 9, 6)
        .atTime(LocalTime.NOON)
        .atZone(zone)
        .toInstant()

    private fun instant(date: String, time: String): Instant =
        LocalDate.parse(date).atTime(LocalTime.parse(time)).atZone(zone).toInstant()

    @Test
    fun plansPairStartAndEndForActiveWeek() {
        val document = ScheduleDocument(
            semesterStart = "2026-09-07",
            pairs = listOf(
                PairEntry(
                    id = "p1",
                    discipline = "Математика",
                    lessonType = "Лекция",
                    dayOfWeek = 1,
                    startTime = "09:00",
                    endTime = "10:30",
                    room = "101",
                    teacher = "Иванов И. И.",
                    weekParity = WeekParity.ODD,
                ),
            ),
        )

        val triggers = NotificationPlanner.plan(document, NotificationSettings(), now, windowDays = 2)

        assertEquals(2, triggers.size)
        assertEquals(instant("2026-09-07", "08:45"), triggers[0].at)
        assertEquals(instant("2026-09-07", "10:30"), triggers[1].at)
    }

    @Test
    fun skipsPairOnWrongParity() {
        val document = ScheduleDocument(
            semesterStart = "2026-09-07",
            pairs = listOf(
                PairEntry(
                    id = "p1",
                    discipline = "Математика",
                    lessonType = "Лекция",
                    dayOfWeek = 1,
                    startTime = "09:00",
                    endTime = "10:30",
                    room = "101",
                    teacher = "Иванов И. И.",
                    weekParity = WeekParity.EVEN,
                ),
            ),
        )

        val triggers = NotificationPlanner.plan(document, NotificationSettings(), now, windowDays = 7)

        assertTrue(triggers.isEmpty())
    }

    @Test
    fun plansAssessmentThreeHoursBefore() {
        val document = ScheduleDocument(
            semesterStart = "2026-09-07",
            assessments = listOf(
                AssessmentEntry(
                    id = "a1",
                    kind = AssessmentKind.EXAM,
                    discipline = "Физика",
                    date = "2026-09-10",
                    time = "10:00",
                    room = "202",
                    teacher = "Петров П. П.",
                ),
            ),
        )

        val triggers = NotificationPlanner.plan(document, NotificationSettings(), now)

        assertEquals(1, triggers.size)
        assertEquals(instant("2026-09-10", "07:00"), triggers.single().at)
    }

    @Test
    fun plansPracticeTwoDaysBeforeAtMoscowMidnight() {
        val document = ScheduleDocument(
            semesterStart = "2026-09-07",
            practices = listOf(
                PracticeEntry(
                    id = "pr1",
                    title = "Учебная практика",
                    startDate = "2026-09-20",
                    endDate = "2026-09-25",
                    place = "Кафедра",
                    supervisor = "Сидоров С. С.",
                ),
            ),
        )

        val triggers = NotificationPlanner.plan(document, NotificationSettings(), now)

        assertEquals(1, triggers.size)
        assertEquals(instant("2026-09-18", "00:00"), triggers.single().at)
    }
}
