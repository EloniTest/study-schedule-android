package com.studyschedule.app.domain

import com.studyschedule.app.domain.model.AssessmentEntry
import com.studyschedule.app.domain.model.LocalOverlay
import com.studyschedule.app.domain.model.PairEntry
import com.studyschedule.app.domain.model.PracticeEntry

/**
 * Чистые операции над личной копией. Их легко проверять тестами, а
 * ViewModel не занимается деталями слияния.
 */
object LocalCopyEditor {
    fun upsertPair(overlay: LocalOverlay, entry: PairEntry, isNew: Boolean): LocalOverlay {
        if (isNew) {
            return overlay.copy(
                addedPairs = overlay.addedPairs + entry,
                deletedPairIds = overlay.deletedPairIds - entry.id,
            )
        }
        return if (overlay.addedPairs.any { it.id == entry.id }) {
            overlay.copy(
                addedPairs = overlay.addedPairs.map { if (it.id == entry.id) entry else it },
            )
        } else {
            overlay.copy(
                modifiedPairs = overlay.modifiedPairs.filterNot { it.id == entry.id } + entry,
                deletedPairIds = overlay.deletedPairIds - entry.id,
            )
        }
    }

    fun deletePair(overlay: LocalOverlay, id: String): LocalOverlay {
        if (overlay.addedPairs.any { it.id == id }) {
            return overlay.copy(
                addedPairs = overlay.addedPairs.filterNot { it.id == id },
                modifiedPairs = overlay.modifiedPairs.filterNot { it.id == id },
            )
        }
        return overlay.copy(
            modifiedPairs = overlay.modifiedPairs.filterNot { it.id == id },
            deletedPairIds = overlay.deletedPairIds + id,
        )
    }

    fun upsertAssessment(
        overlay: LocalOverlay,
        entry: AssessmentEntry,
        isNew: Boolean,
    ): LocalOverlay {
        if (isNew) {
            return overlay.copy(
                addedAssessments = overlay.addedAssessments + entry,
                deletedAssessmentIds = overlay.deletedAssessmentIds - entry.id,
            )
        }
        return if (overlay.addedAssessments.any { it.id == entry.id }) {
            overlay.copy(
                addedAssessments = overlay.addedAssessments.map { if (it.id == entry.id) entry else it },
            )
        } else {
            overlay.copy(
                modifiedAssessments = overlay.modifiedAssessments.filterNot { it.id == entry.id } + entry,
                deletedAssessmentIds = overlay.deletedAssessmentIds - entry.id,
            )
        }
    }

    fun deleteAssessment(overlay: LocalOverlay, id: String): LocalOverlay {
        if (overlay.addedAssessments.any { it.id == id }) {
            return overlay.copy(
                addedAssessments = overlay.addedAssessments.filterNot { it.id == id },
                modifiedAssessments = overlay.modifiedAssessments.filterNot { it.id == id },
            )
        }
        return overlay.copy(
            modifiedAssessments = overlay.modifiedAssessments.filterNot { it.id == id },
            deletedAssessmentIds = overlay.deletedAssessmentIds + id,
        )
    }

    fun upsertPractice(
        overlay: LocalOverlay,
        entry: PracticeEntry,
        isNew: Boolean,
    ): LocalOverlay {
        if (isNew) {
            return overlay.copy(
                addedPractices = overlay.addedPractices + entry,
                deletedPracticeIds = overlay.deletedPracticeIds - entry.id,
            )
        }
        return if (overlay.addedPractices.any { it.id == entry.id }) {
            overlay.copy(
                addedPractices = overlay.addedPractices.map { if (it.id == entry.id) entry else it },
            )
        } else {
            overlay.copy(
                modifiedPractices = overlay.modifiedPractices.filterNot { it.id == entry.id } + entry,
                deletedPracticeIds = overlay.deletedPracticeIds - entry.id,
            )
        }
    }

    fun deletePractice(overlay: LocalOverlay, id: String): LocalOverlay {
        if (overlay.addedPractices.any { it.id == id }) {
            return overlay.copy(
                addedPractices = overlay.addedPractices.filterNot { it.id == id },
                modifiedPractices = overlay.modifiedPractices.filterNot { it.id == id },
            )
        }
        return overlay.copy(
            modifiedPractices = overlay.modifiedPractices.filterNot { it.id == id },
            deletedPracticeIds = overlay.deletedPracticeIds + id,
        )
    }
}

