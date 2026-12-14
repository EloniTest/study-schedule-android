package com.studyschedule.app.domain.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class WeekParity {
    ALL,
    ODD,
    EVEN,
}

@Serializable
enum class AssessmentKind {
    TEST,
    EXAM,
}

/**
 * Одна пара в недельном шаблоне.
 *
 * Время хранится строками в формате HH:mm, дата — yyyy-MM-dd. Это делает
 * JSON предсказуемым и не зависит от часового пояса устройства.
 */
@Serializable
data class PairEntry(
    val id: String,
    val discipline: String,
    val lessonType: String,
    /** 1 — понедельник, 7 — воскресенье. */
    val dayOfWeek: Int,
    val startTime: String,
    val endTime: String,
    val room: String,
    val teacher: String,
    val weekParity: WeekParity = WeekParity.ALL,
    val notifyEnabled: Boolean = true,
)

@Serializable
data class AssessmentEntry(
    val id: String,
    val kind: AssessmentKind,
    val discipline: String,
    val date: String,
    val time: String,
    val room: String,
    val teacher: String,
    val notifyEnabled: Boolean = true,
)

@Serializable
data class PracticeEntry(
    val id: String,
    val title: String,
    val discipline: String? = null,
    val startDate: String,
    val endDate: String,
    val place: String,
    val supervisor: String,
    val notifyEnabled: Boolean = true,
)

@Serializable
data class ScheduleDocument(
    val semesterStart: String = "",
    val semesterEnd: String? = null,
    val pairs: List<PairEntry> = emptyList(),
    val assessments: List<AssessmentEntry> = emptyList(),
    val practices: List<PracticeEntry> = emptyList(),
) {
    val isEmpty: Boolean
        get() = pairs.isEmpty() && assessments.isEmpty() && practices.isEmpty()
}

@Serializable
data class PublishedScheduleRow(
    val document: ScheduleDocument = ScheduleDocument(),
    val revision: Int = 0,
    @SerialName("published_at")
    val publishedAt: String? = null,
)

@Serializable
data class DraftScheduleRow(
    val document: ScheduleDocument = ScheduleDocument(),
    val revision: Int = 0,
    @SerialName("updated_at")
    val updatedAt: String? = null,
)

