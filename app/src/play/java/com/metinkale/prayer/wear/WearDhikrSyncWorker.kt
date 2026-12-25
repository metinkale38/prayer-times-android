package com.metinkale.prayer.wear

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.metinkale.prayer.CrashReporter
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class WearDhikrSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            if (!WearPhoneSupport.isWatchSyncAvailable(applicationContext)) {
                return@withContext Result.success()
            }
            WearDhikrDataLayer.pushPhoneState(applicationContext)
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (e.isWearApiUnavailable()) {
                Result.success()
            } else {
                CrashReporter.recordException(e, "wear-dhikr-sync")
                Result.retry()
            }
        }
    }
}
