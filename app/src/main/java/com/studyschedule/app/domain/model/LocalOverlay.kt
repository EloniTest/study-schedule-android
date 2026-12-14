package com.studyschedule.app.domain.model

import kotlinx.serialization.Serializable

/**
 * Личные правки зрителя поверх опубликованного расписания.
 *
 * Хранятся отдельно от опубликованного JSON и никогда не отправляются на сервер.
 * Изменённые записи применяются только к существующим записям опубликованного
 * расписания; если владелец удалил запись, соответствующая правка просто
 * перестаёт отображаться.
 */
@Serializable
data class LocalOverlay(
    val modifiedPairs: List<PairEntry> = emptyList(),
    val addedPairs: List<PairEntry> = emptyList(),
    val deletedPairIds: Set<String> = emptySet(),
    val modifiedAssessments: List<AssessmentEntry> = emptyList(),
    val addedAssessments: List<AssessmentEntry> = emptyList(),
    val deletedAssessmentIds: Set<String> = emptySet(),
    val modifiedPractices: List<PracticeEntry> = emptyList(),
    val addedPractices: List<PracticeEntry> = emptyList(),
    val deletedPracticeIds: Set<String> = emptySet(),
) {
    val isEmpty: Boolean
        get() = modifiedPairs.isEmpty() &&
            addedPairs.isEmpty() &&
            deletedPairIds.isEmpty() &&
            modifiedAssessments.isEmpty() &&
            addedAssessments.isEmpty() &&
            deletedAssessmentIds.isEmpty() &&
            modifiedPractices.isEmpty() &&
            addedPractices.isEmpty() &&
            deletedPracticeIds.isEmpty()
}

