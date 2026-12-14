package com.studyschedule.app.domain

import com.studyschedule.app.domain.model.LocalOverlay
import com.studyschedule.app.domain.model.PairEntry
import com.studyschedule.app.domain.model.ScheduleDocument
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScheduleMergerTest {
    private fun pair(id: String, room: String) = PairEntry(
        id = id,
        discipline = "Математика",
        lessonType = "Лекция",
        dayOfWeek = 1,
        startTime = "09:00",
        endTime = "10:30",
        room = room,
        teacher = "Иванов И. И.",
    )

    @Test
    fun changesOverridePublishedEntriesAndAddsLocalOnes() {
        val published = ScheduleDocument(
            semesterStart = "2026-09-07",
            pairs = listOf(pair("a", "101"), pair("b", "102")),
        )
        val overlay = LocalOverlay(
            modifiedPairs = listOf(pair("a", "Онлайн")),
            addedPairs = listOf(pair("c", "201")),
        )

        val result = ScheduleMerger.merge(published, overlay)

        assertEquals(listOf("c", "a", "b").sorted(), result.pairs.map { it.id }.sorted())
        assertEquals("Онлайн", result.pairs.first { it.id == "a" }.room)
    }

    @Test
    fun deletedPublishedEntryAndItsLocalOverrideDisappear() {
        val published = ScheduleDocument(
            semesterStart = "2026-09-07",
            pairs = listOf(pair("a", "101")),
        )
        val overlay = LocalOverlay(
            modifiedPairs = listOf(pair("a", "Онлайн")),
            deletedPairIds = setOf("a"),
        )

        val result = ScheduleMerger.merge(published, overlay)

        assertTrue(result.pairs.isEmpty())
    }

    @Test
    fun localOverrideOfOwnerDeletedEntryIsNotAddedBack() {
        val published = ScheduleDocument(semesterStart = "2026-09-07")
        val overlay = LocalOverlay(modifiedPairs = listOf(pair("a", "Онлайн")))

        val result = ScheduleMerger.merge(published, overlay)

        assertTrue(result.pairs.isEmpty())
    }
}

