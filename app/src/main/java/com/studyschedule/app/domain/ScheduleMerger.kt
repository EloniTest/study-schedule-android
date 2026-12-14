package com.studyschedule.app.domain

import com.studyschedule.app.domain.model.LocalOverlay
import com.studyschedule.app.domain.model.ScheduleDocument

/**
 * Накладывает личные правки зрителя на свежее опубликованное расписание.
 *
 * Изменённые записи имеют приоритет над опубликованными, добавленные
 * существуют только локально, удалённые скрываются. Если владелец удалил
 * запись, локальная правка к ней больше не применяется: в результате её нет.
 */
object ScheduleMerger {
    fun merge(
        published: ScheduleDocument,
        overlay: LocalOverlay,
    ): ScheduleDocument {
        val modifiedPairs = overlay.modifiedPairs.associateBy { it.id }
        val deletedPairs = overlay.deletedPairIds
        val pairs = published.pairs
            .filterNot { it.id in deletedPairs }
            .map { modifiedPairs[it.id] ?: it } +
            overlay.addedPairs.filterNot { it.id in deletedPairs }

        val modifiedAssessments = overlay.modifiedAssessments.associateBy { it.id }
        val deletedAssessments = overlay.deletedAssessmentIds
        val assessments = published.assessments
            .filterNot { it.id in deletedAssessments }
            .map { modifiedAssessments[it.id] ?: it } +
            overlay.addedAssessments.filterNot { it.id in deletedAssessments }

        val modifiedPractices = overlay.modifiedPractices.associateBy { it.id }
        val deletedPractices = overlay.deletedPracticeIds
        val practices = published.practices
            .filterNot { it.id in deletedPractices }
            .map { modifiedPractices[it.id] ?: it } +
            overlay.addedPractices.filterNot { it.id in deletedPractices }

        return published.copy(
            pairs = pairs,
            assessments = assessments,
            practices = practices,
        )
    }
}

