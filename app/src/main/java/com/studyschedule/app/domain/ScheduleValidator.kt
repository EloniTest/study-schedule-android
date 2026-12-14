package com.studyschedule.app.domain

import com.studyschedule.app.domain.model.AssessmentEntry
import com.studyschedule.app.domain.model.PairEntry
import com.studyschedule.app.domain.model.PracticeEntry
import com.studyschedule.app.domain.model.ScheduleDocument

object ScheduleValidator {
    fun validatePair(entry: PairEntry): String? = when {
        entry.discipline.isBlank() -> "Укажите дисциплину"
        entry.lessonType.isBlank() -> "Укажите вид занятия"
        entry.dayOfWeek !in 1..7 -> "Выберите день недели"
        entry.startTime.toLocalTimeOrNull() == null -> "Время начала в формате ЧЧ:ММ"
        entry.endTime.toLocalTimeOrNull() == null -> "Время окончания в формате ЧЧ:ММ"
        entry.startTime.toLocalTimeOrNull()!! >= entry.endTime.toLocalTimeOrNull()!! -> "Конец должен быть позже начала"
        entry.room.isBlank() -> "Укажите кабинет"
        entry.teacher.isBlank() -> "Укажите преподавателя"
        else -> null
    }

    fun validateAssessment(entry: AssessmentEntry): String? = when {
        entry.discipline.isBlank() -> "Укажите дисциплину"
        entry.date.toLocalDateOrNull() == null -> "Дата в формате ГГГГ-ММ-ДД"
        entry.time.toLocalTimeOrNull() == null -> "Время в формате ЧЧ:ММ"
        entry.room.isBlank() -> "Укажите кабинет"
        entry.teacher.isBlank() -> "Укажите преподавателя"
        else -> null
    }

    fun validatePractice(entry: PracticeEntry): String? = when {
        entry.title.isBlank() -> "Укажите название практики"
        entry.startDate.toLocalDateOrNull() == null -> "Дата начала в формате ГГГГ-ММ-ДД"
        entry.endDate.toLocalDateOrNull() == null -> "Дата окончания в формате ГГГГ-ММ-ДД"
        entry.startDate.toLocalDateOrNull()!! > entry.endDate.toLocalDateOrNull()!! ->
            "Дата окончания не может быть раньше даты начала"
        entry.place.isBlank() -> "Укажите место"
        entry.supervisor.isBlank() -> "Укажите руководителя"
        else -> null
    }

    fun validateDocument(document: ScheduleDocument): String? = when {
        document.semesterStart.toLocalDateOrNull() == null -> "Укажите дату начала семестра"
        document.semesterEnd != null &&
            document.semesterEnd.toLocalDateOrNull() == null -> "Дата окончания семестра в формате ГГГГ-ММ-ДД"
        document.semesterEnd != null &&
            document.semesterEnd.toLocalDateOrNull()!! < document.semesterStart.toLocalDateOrNull()!! ->
            "Семестр не может заканчиваться раньше начала"
        document.pairs.firstNotNullOfOrNull(::validatePair) != null -> "Проверьте поля пары"
        document.assessments.firstNotNullOfOrNull(::validateAssessment) != null -> "Проверьте поля зачёта или экзамена"
        document.practices.firstNotNullOfOrNull(::validatePractice) != null -> "Проверьте поля практики"
        else -> null
    }
}

