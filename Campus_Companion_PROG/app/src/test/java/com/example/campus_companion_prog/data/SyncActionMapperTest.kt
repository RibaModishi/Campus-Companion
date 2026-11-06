package com.example.campus_companion_prog.data

import com.example.campus_companion_prog.data.local.PendingSyncActionEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for offline sync payload mapping (Riba).
 *
 * References (IIE Harvard):
 * Android Developers. 2024. *Save data in a local database using Room*. [Online].
 * Available at: https://developer.android.com/training/data-storage/room
 * [Accessed: 6 November 2026].
 */
class SyncActionMapperTest {

    @Test
    fun mapsPendingRowsToApiActions() {
        val pending = listOf(
            PendingSyncActionEntity(
                id = 1,
                action = "SAVE",
                itemType = "EVENT",
                itemId = "e1",
                clientTimestamp = 100L
            ),
            PendingSyncActionEntity(
                id = 2,
                action = "REMOVE",
                itemType = "LOCATION",
                itemId = "l1",
                clientTimestamp = 200L
            )
        )

        val actions = SyncActionMapper.toSyncActions(pending)
        assertEquals(2, actions.size)
        assertEquals("SAVE", actions[0].action)
        assertEquals("EVENT", actions[0].itemType)
        assertEquals("e1", actions[0].itemId)
        assertEquals(100L, actions[0].clientTimestamp)
        assertEquals("REMOVE", actions[1].action)
    }

    @Test
    fun completedIdsMatchSuccessfulResultsCaseInsensitive() {
        val pending = listOf(
            PendingSyncActionEntity(1, "SAVE", "EVENT", "e1", 1L),
            PendingSyncActionEntity(2, "REMOVE", "LOCATION", "l9", 2L)
        )
        val successful = listOf(Triple("save", "event", "e1"))
        val ids = SyncActionMapper.completedEntityIds(pending, successful)
        assertEquals(listOf(1L), ids)
    }

    @Test
    fun noCompletedIdsWhenNothingSucceeded() {
        val pending = listOf(
            PendingSyncActionEntity(3, "SAVE", "EVENT", "e2", 3L)
        )
        assertTrue(SyncActionMapper.completedEntityIds(pending, emptyList()).isEmpty())
    }
}
