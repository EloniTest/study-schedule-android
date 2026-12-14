package com.studyschedule.app.domain

import com.studyschedule.app.domain.model.LocalOverlay
import com.studyschedule.app.domain.model.PairEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalCopyEditorTest {
    private fun pair(id: String, room: String = "101") = PairEntry(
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
    fun newEntryGoesToAdded() {
        val overlay = LocalCopyEditor.upsertPair(LocalOverlay(), pair("new"), isNew = true)

        assertEquals(listOf("new"), overlay.addedPairs.map { it.id })
        assertTrue(overlay.modifiedPairs.isEmpty())
    }

    @Test
    fun editingPublishedEntryCreatesOverride() {
        val overlay = LocalCopyEditor.upsertPair(LocalOverlay(), pair("published", "Онлайн"), isNew = false)

        assertEquals("Онлайн", overlay.modifiedPairs.single().room)
        assertTrue(overlay.addedPairs.isEmpty())
    }

    @Test
    fun editingLocalAddedEntryStaysInAdded() {
        val afterAdd = LocalCopyEditor.upsertPair(LocalOverlay(), pair("local"), isNew = true)
        val afterEdit = LocalCopyEditor.upsertPair(afterAdd, pair("local", "202"), isNew = false)

        assertEquals("202", afterEdit.addedPairs.single().room)
        assertTrue(afterEdit.modifiedPairs.isEmpty())
    }

    @Test
    fun deletingPublishedEntryCreatesDeletionMarker() {
        val overlay = LocalCopyEditor.deletePair(LocalOverlay(), "published")

        assertEquals(setOf("published"), overlay.deletedPairIds)
    }

    @Test
    fun deletingLocalAddedEntryRemovesItWithoutDeletionMarker() {
        val afterAdd = LocalCopyEditor.upsertPair(LocalOverlay(), pair("local"), isNew = true)
        val afterDelete = LocalCopyEditor.deletePair(afterAdd, "local")

        assertTrue(afterDelete.isEmpty)
    }
}

