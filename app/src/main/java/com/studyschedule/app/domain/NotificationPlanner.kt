package com.studyschedule.app.domain

import com.studyschedule.app.domain.model.AssessmentKind
import com.studyschedule.app.domain.model.ScheduleDocument
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

/**
 * Считает будущие локальные уведомления для окна в [windowDays] дней.
 *
 * Пары повторяются каждую неделю с учётом чётности. Зачёты, экзамены и
 * практика — события с конкретными датами. Всё время трактуется в МСК.
 */
object NotificationPlanner {
    private const val MAX_WINDOW_DAYS = 60

    fun plan(
        document: ScheduleDocument,
        settings: NotificationSettings,
        now: Instant,
        windowDays: Int = 30,
    ): List<NotificationTrigger> {
        if (!settings.enabled) return emptyList()
        val semesterStart = document.semesterStart.toLocalDateOrNull() ?: return emptyList()
        val semesterEnd = document.semesterEnd?.toLocalDateOrNull()
        val zone = ScheduleCalendar.MOSCOW_ZONE
        val today = now.atZone(zone).toLocalDate()
        val windowEndDate = today.plusDays(windowDays.coerceAtMost(MAX_WINDOW_DAYS).toLong())
        val windowEnd = windowEndDate.atTime(LocalTime.MAX).atZone(zone).toInstant()
        val practiceTime = settings.practiceReminderTime.toLocalTimeOrNull() ?: LocalTime.MIDNIGHT
        val result = mutableListOf<NotificationTrigger>()

        var date = today
        while (!date.isAfter(windowEndDate)) {
            document.pairs
                .filter { it.notifyEnabled }
                .filter { ScheduleCalendar.isPairActiveOn(it, date, semesterStart, semesterEnd) }
                .forEach { pair ->
                    val startTime = pair.startTime.toLocalTimeOrNull() ?: return@forEach
                    val endTime = pair.endTime.toLocalTimeOrNull() ?: return@forEach
                    val startAt = date.atTime(startTime).atZone(zone).toInstant()
                    val endAt = date.atTime(endTime).atZone(zone).toInstant()

                    val startTrigger = startAt.minus(Duration.ofMinutes(settings.pairLeadMinutes.toLong()))
                    if (startTrigger > now && startTrigger <= windowEnd) {
                        result += NotificationTrigger(
                            id = "${pair.id}:PAIR_START:${startAt.epochSecond}",
                            entryId = pair.id,
                            kind = NotificationKind.PAIR_START,
                            at = startTrigger,
                            title = "Скоро пара",
                            body = buildString {
                                append(pair.discipline)
                                append(" · ")
                                append(pair.lessonType)
                                append("\n")
                                append(startTime.toShortString())
                                append("–")
                                append(endTime.toShortString())
                                append(", каб. ")
                                append(pair.room)
                            },
                        )
                    }
                    if (endAt > now && endAt <= windowEnd) {
                        result += NotificationTrigger(
                            id = "${pair.id}:PAIR_END:${endAt.epochSecond}",
                            entryId = pair.id,
                            kind = NotificationKind.PAIR_END,
                            at = endAt,
                            title = "Пара закончилась",
                            body = "${pair.discipline} · ${pair.lessonType}",
                        )
                    }
                }
            date = date.plusDays(1)
        }

        document.assessments
            .filter { it.notifyEnabled }
            .forEach { assessment ->
                val day = assessment.date.toLocalDateOrNull() ?: return@forEach
                val time = assessment.time.toLocalTimeOrNull() ?: return@forEach
                val startAt = day.atTime(time).atZone(zone).toInstant()
                val triggerAt = startAt.minus(Duration.ofHours(settings.assessmentLeadHours.toLong()))
                if (triggerAt > now && triggerAt <= windowEnd) {
                    val kindName = when (assessment.kind) {
                        AssessmentKind.TEST -> "Зачёт"
                        AssessmentKind.EXAM -> "Экзамен"
                    }
                    result += NotificationTrigger(
                        id = "${assessment.id}:ASSESSMENT:${startAt.epochSecond}",
                        entryId = assessment.id,
                        kind = NotificationKind.ASSESSMENT,
                        at = triggerAt,
                        title = "$kindName через ${settings.assessmentLeadHours} ч",
                        body = buildString {
                            append(assessment.discipline)
                            append("\n")
                            append(day.format(RU_DATE_FORMAT))
                            append(" в ")
                            append(time.toShortString())
                            append(", каб. ")
                            append(assessment.room)
                        },
                    )
                }
            }

        document.practices
            .filter { it.notifyEnabled }
            .forEach { practice ->
                val startDate = practice.startDate.toLocalDateOrNull() ?: return@forEach
                val triggerAt = startDate
                    .minusDays(settings.practiceLeadDays.toLong())
                    .atTime(practiceTime)
                    .atZone(zone)
                    .toInstant()
                if (triggerAt > now && triggerAt <= windowEnd) {
                    result += NotificationTrigger(
                        id = "${practice.id}:PRACTICE:${startDate}",
                        entryId = practice.id,
                        kind = NotificationKind.PRACTICE,
                        at = triggerAt,
                        title = "Скоро практика",
                        body = buildString {
                            append(practice.title)
                            append("\n")
                            append(startDate.format(RU_DATE_FORMAT))
                            append("–")
                            append(practice.endDate.toLocalDateOrNull()?.format(RU_DATE_FORMAT) ?: practice.endDate)
                            append(", ")
                            append(practice.place)
                        },
                    )
                }
            }

        return result.sortedBy { it.at }
    }
}

