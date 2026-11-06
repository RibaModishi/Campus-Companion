package com.example.campus_companion_prog.data

import android.content.Context
import android.util.Log
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.campus_companion_prog.api.CreateFavouriteRequest
import com.example.campus_companion_prog.api.Favourite
import com.example.campus_companion_prog.api.RetrofitClient
import com.example.campus_companion_prog.api.SyncRequest
import com.example.campus_companion_prog.api.toApiError
import com.example.campus_companion_prog.data.local.AppDatabase
import com.example.campus_companion_prog.data.local.PendingSyncActionEntity
import com.example.campus_companion_prog.sync.FavouriteSyncWorker
import retrofit2.HttpException
import java.io.IOException

/**
 * Favourites with offline-first behaviour (Riba ownership).
 *
 * Network failures queue Room actions and schedule WorkManager sync when
 * connectivity returns (`NetworkType.CONNECTED`).
 *
 * References (IIE Harvard):
 * Android Developers. 2024. *Save data in a local database using Room*. [Online].
 * Available at: https://developer.android.com/training/data-storage/room
 * [Accessed: 6 November 2026].
 * Android Developers. 2023. *Schedule tasks with WorkManager*. [Online].
 * Available at: https://developer.android.com/topic/libraries/architecture/workmanager
 * [Accessed: 6 November 2026].
 * CodingWithMitch. 2019. *Room Persistence Library - Intro*. [Online video].
 * Available at: https://www.youtube.com/watch?v=Vsdt6ukcw0s
 * [Accessed: 6 November 2026].
 * Google Developers. 2020. *WorkManager: Easy, Deferred Background Work
 * (Android Dev Summit '19)*. [Online video].
 * Available at: https://www.youtube.com/watch?v=zhszywQt26A
 * [Accessed: 6 November 2026].
 */
class FavouriteOfflineRepository(private val context: Context) {

    private val dao = AppDatabase.get(context).pendingSyncDao()

    companion object {
        private const val TAG = "FavouriteOfflineRepo"
    }

    suspend fun saveFavourite(itemType: String, itemId: String): Result<Favourite> {
        return try {
            val fav = RetrofitClient.api.addFavourite(CreateFavouriteRequest(itemType, itemId))
            Result.success(fav)
        } catch (ex: IOException) {
            Log.w(TAG, "Offline — queueing SAVE $itemType/$itemId")
            queue("SAVE", itemType, itemId)
            scheduleSync()
            Result.failure(IllegalStateException("Saved offline — will sync when you reconnect."))
        } catch (ex: HttpException) {
            Result.failure(IllegalStateException(ex.toApiError()?.message ?: "Could not save (${ex.code()})"))
        } catch (ex: Exception) {
            Result.failure(IllegalStateException(ex.message ?: "Could not save item."))
        }
    }

    suspend fun queueRemove(itemType: String, itemId: String) {
        queue("REMOVE", itemType, itemId)
        scheduleSync()
    }

    suspend fun pendingCount(): Int = dao.count()

    suspend fun flushPending(): Result<Int> {
        val pending = dao.getAll()
        if (pending.isEmpty()) return Result.success(0)
        return try {
            val response = RetrofitClient.api.syncFavourites(
                SyncRequest(SyncActionMapper.toSyncActions(pending))
            )
            val successful = response.syncResults
                .filter { it.success }
                .map { Triple(it.action, it.itemType, it.itemId) }
            val completedIds = SyncActionMapper.completedEntityIds(pending, successful)
            if (completedIds.isNotEmpty()) dao.deleteByIds(completedIds)
            val completedCount = completedIds.size
            val pendingCount = pending.size - completedCount
            Log.i(TAG, "Synced $completedCount actions; $pendingCount remain queued")
            if (pendingCount > 0) {
                Result.failure(IllegalStateException("$pendingCount saved changes are still waiting to sync."))
            } else {
                Result.success(completedCount)
            }
        } catch (ex: Exception) {
            Log.e(TAG, "Sync failed", ex)
            Result.failure(ex)
        }
    }

    private suspend fun queue(action: String, itemType: String, itemId: String) {
        dao.insert(
            PendingSyncActionEntity(
                action = action,
                itemType = itemType,
                itemId = itemId,
                clientTimestamp = System.currentTimeMillis()
            )
        )
    }

    private fun scheduleSync() {
        val request = OneTimeWorkRequestBuilder<FavouriteSyncWorker>()
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            FavouriteSyncWorker.UNIQUE_NAME,
            ExistingWorkPolicy.KEEP,
            request
        )
        Log.i(TAG, "Scheduled FavouriteSyncWorker")
    }
}
