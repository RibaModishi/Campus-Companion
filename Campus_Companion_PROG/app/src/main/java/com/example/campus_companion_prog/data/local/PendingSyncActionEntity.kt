package com.example.campus_companion_prog.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room row for a favourite action that could not reach the API while offline (Riba).
 *
 * References (IIE Harvard):
 * Android Developers. 2024. *Define data using Room entities*. [Online].
 * Available at: https://developer.android.com/training/data-storage/room/defining-data
 * [Accessed: 6 November 2026].
 */
@Entity(tableName = "pending_sync_actions")
data class PendingSyncActionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val action: String, // SAVE | REMOVE
    val itemType: String, // LOCATION | EVENT
    val itemId: String,
    val clientTimestamp: Long
)
