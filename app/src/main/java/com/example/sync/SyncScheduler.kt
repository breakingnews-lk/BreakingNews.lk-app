package com.example.sync

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import java.util.concurrent.TimeUnit

class SyncScheduler(private val context: Context) {
    private val workManager: WorkManager
        get() = WorkManager.getInstance(context)

    fun configureHourlySync(enabled: Boolean, wifiOnly: Boolean) {
        if (!enabled) {
            workManager.cancelUniqueWork(UNIQUE_PERIODIC_WORK_NAME)
            return
        }

        val networkType = if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(networkType)
            .build()

        val request = PeriodicWorkRequestBuilder<HourlySyncWorker>(1, TimeUnit.HOURS)
            .setConstraints(constraints)
            .setInputData(workDataOf(HourlySyncWorker.KEY_TRIGGER to HourlySyncWorker.TRIGGER_AUTO_HOURLY))
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 5, TimeUnit.MINUTES)
            .addTag(TAG_HOURLY_SYNC)
            .build()

        workManager.enqueueUniquePeriodicWork(
            UNIQUE_PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun triggerOneTimeSync() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = OneTimeWorkRequestBuilder<HourlySyncWorker>()
            .setConstraints(constraints)
            .setInputData(workDataOf(HourlySyncWorker.KEY_TRIGGER to HourlySyncWorker.TRIGGER_MANUAL))
            .build()

        workManager.enqueueUniqueWork(
            UNIQUE_MANUAL_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    companion object {
        const val UNIQUE_PERIODIC_WORK_NAME = "breakingnews_lk_hourly_sync"
        const val UNIQUE_MANUAL_WORK_NAME = "breakingnews_lk_manual_sync"
        const val TAG_HOURLY_SYNC = "hourly_sync"
    }
}
