package com.example.campus_companion_prog.sync

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.campus_companion_prog.data.FavouriteOfflineRepository

/**
 * WorkManager worker that flushes the Room offline favourite queue (Riba).
 *
 * References (IIE Harvard):
 * Android Developers. 2023. *Schedule tasks with WorkManager*. [Online].
 * Available at: https://developer.android.com/topic/libraries/architecture/workmanager
 * [Accessed: 6 November 2026].
 * Google Developers. 2020. *WorkManager: Easy, Deferred Background Work
 * (Android Dev Summit '19)*. [Online video].
 * Available at: https://www.youtube.com/watch?v=zhszywQt26A
 * [Accessed: 6 November 2026].
 */
class FavouriteSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        Log.i(TAG, "Running offline favourite sync")
        return FavouriteOfflineRepository(applicationContext).flushPending()
            .fold(
                onSuccess = {
                    Log.i(TAG, "Sync complete ($it actions)")
                    Result.success()
                },
                onFailure = {
                    Log.w(TAG, "Sync retry later: ${it.message}")
                    Result.retry()
                }
            )
    }

    companion object {
        const val UNIQUE_NAME = "favourite_sync"
        private const val TAG = "FavouriteSyncWorker"
    }
}
