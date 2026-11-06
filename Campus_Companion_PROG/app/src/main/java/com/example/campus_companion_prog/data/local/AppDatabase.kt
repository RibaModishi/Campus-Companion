package com.example.campus_companion_prog.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Room database holding the offline favourite sync queue (Riba).
 *
 * References (IIE Harvard):
 * Android Developers. 2024. *Save data in a local database using Room*. [Online].
 * Available at: https://developer.android.com/training/data-storage/room
 * [Accessed: 6 November 2026].
 * CodingWithMitch. 2019. *Room Persistence Library - Intro*. [Online video].
 * Available at: https://www.youtube.com/watch?v=Vsdt6ukcw0s
 * [Accessed: 6 November 2026].
 */
@Database(entities = [PendingSyncActionEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun pendingSyncDao(): PendingSyncDao

    companion object {
        @Volatile private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "campus_companion.db"
                ).build().also { instance = it }
            }
    }
}
