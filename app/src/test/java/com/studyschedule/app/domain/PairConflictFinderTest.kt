package com.studyschedule.app.domain

import com.studyschedule.app.domain.model.PairEntry
import com.studyschedule.app.domain.model.WeekParity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PairConflictFinderTest {
    private fun pair(
        id: String = "candidate",
        day: Int = 1,
        start: String = "09:00",
        end: String = "10:30",
        parity: WeekParity = WeekParity.ALL,
    ) = PairEntry(
        id = id,
        discipline = "Математика",
        lessonType = "Лекция",
        dayOfWeek = day,
        startTime = start,
        endTime = end,
        room = "101",
        teacher = "Иванов И. И.",
        weekParity = parity,
    )

    @Test
    fun overlappingIntervalsOnSameDayConflict() {
        val existing = pair(id = "existing", start = "10:00", end = "11:30")
        val candidate = pair(start = "10:30", end = "12:00")

        assertEquals("existing", PairConflictFinder.find(listOf(existing), candidate)?.id)
        assertTrue(PairConflictFinder.conflicts(existing, candidate))
    }

    @Test
    fun touchingIntervalsDoNotConflict() {
        val first = pair(id = "first", start = "10:30", end = "12:00")
        val second = pair(id = "second", start = "12:00", end = "13:30")

        assertFalse(PairConflictFinder.conflicts(first, second))
        assertNull(PairConflictFinder.find(listOf(first), second))
    }

    @Test
    fun differentDaysDoNotConflict() {
        val first = pair(id = "first", day = 1)
        val second = pair(id = "second", day = 2)

        assertFalse(PairConflictFinder.conflicts(first, second))
    }

    @Test
    fun oddAndEvenPairsDoNotConflict() {
        val odd = pair(id = "odd", parity = WeekParity.ODD)
        val even = pair(id = "even", parity = WeekParity.EVEN)

        assertFalse(PairConflictFinder.conflicts(odd, even))
    }

    @Test
    fun everyWeekPairConflictsWithOddAndEvenPairs() {
        val all = pair(id = "all", parity = WeekParity.ALL)
        val odd = pair(id = "odd", parity = WeekParity.ODD)
        val even = pair(id = "even", parity = WeekParity.EVEN)

        assertTrue(PairConflictFinder.conflicts(all, odd))
        assertTrue(PairConflictFinder.conflicts(all, even))
        assertTrue(PairConflictFinder.conflicts(odd, all))
    }

    @Test
    fun editingPairDoesNotConflictWithItself() {
        val candidate = pair(id = "same")

        assertNull(PairConflictFinder.find(listOf(candidate), candidate))
    }
}
