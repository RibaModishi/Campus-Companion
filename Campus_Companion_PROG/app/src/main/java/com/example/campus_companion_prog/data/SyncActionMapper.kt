package com.example.campus_companion_prog.data

import com.example.campus_companion_prog.api.SyncAction
import com.example.campus_companion_prog.data.local.PendingSyncActionEntity

/**
 * Pure mapping between Room pending rows and API sync payloads (Riba).
 * Kept free of Android framework calls so unit tests run on the JVM.
 *
 * References (IIE Harvard):
 * Android Developers. 2024. *Save data in a local database using Room*. [Online].
 * Available at: https://developer.android.com/training/data-storage/room
 * [Accessed: 6 November 2026].
 */
object SyncActionMapper {

    fun toSyncActions(pending: List<PendingSyncActionEntity>): List<SyncAction> =
        pending.map {
            SyncAction(
                action = it.action,
                itemType = it.itemType,
                itemId = it.itemId,
                clientTimestamp = it.clientTimestamp
            )
        }

    fun completedEntityIds(
        pending: List<PendingSyncActionEntity>,
        successful: List<Triple<String, String, String>>
    ): List<Long> {
        // successful entries are (action, itemType, itemId)
        return pending.filter { row ->
            successful.any { (action, itemType, itemId) ->
                action.equals(row.action, ignoreCase = true) &&
                    itemType.equals(row.itemType, ignoreCase = true) &&
                    itemId == row.itemId
            }
        }.map { it.id }
    }
}
