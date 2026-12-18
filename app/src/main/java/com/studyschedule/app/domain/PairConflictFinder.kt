package com.studyschedule.app.domain

import com.studyschedule.app.domain.model.PairEntry
import com.studyschedule.app.domain.model.WeekParity

/**
 * Находит пересечение сохраняемой пары с уже существующими парами.
 *
 * Пары конфликтуют, только если совпадают день недели, есть общая активная
 * чётность недель и интервалы времени пересекаются. Соприкасающиеся границы
 * (10:30 и 10:30) конфликтом не считаются.
 */
object PairConflictFinder {
    fun find(pairs: List<PairEntry>, candidate: PairEntry): PairEntry? =
        pairs.firstOrNull { it.id != candidate.id && conflicts(it, candidate) }

    fun conflicts(first: PairEntry, second: PairEntry): Boolean {
        if (first.dayOfWeek != second.dayOfWeek) return false
        if (!paritiesOverlap(first.weekParity, second.weekParity)) return false
        val firstStart = first.startTime.toLocalTimeOrNull() ?: return false
        val firstEnd = first.endTime.toLocalTimeOrNull() ?: return false
        val secondStart = second.startTime.toLocalTimeOrNull() ?: return false
        val secondEnd = second.endTime.toLocalTimeOrNull() ?: return false
        return firstStart < secondEnd && secondStart < firstEnd
    }

    private fun paritiesOverlap(first: WeekParity, second: WeekParity): Boolean =
        first == WeekParity.ALL ||
            second == WeekParity.ALL ||
            first == second
}
