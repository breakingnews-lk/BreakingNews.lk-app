package com.example.sync

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.BreakingNewsApp
import com.example.MainActivity
import com.example.R
import com.example.data.repository.SyncOutcome
import kotlinx.coroutines.flow.first

class HourlySyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? BreakingNewsApp ?: return Result.failure()
        val repo = app.container.newsRepository
        val prefs = repo.preferences.first()
        val trigger = inputData.getString(KEY_TRIGGER) ?: TRIGGER_AUTO_HOURLY

        if (trigger == TRIGGER_AUTO_HOURLY && !prefs.hourlySyncEnabled) {
            return Result.success()
        }

        return when (val outcome = repo.syncNow(trigger)) {
            is SyncOutcome.Success -> {
                if (prefs.notificationsEnabled && outcome.newItemsCount > 0 && trigger == TRIGGER_AUTO_HOURLY) {
                    postNewStoriesNotification(outcome.newItemsCount, outcome.latestTitle)
                }
                Result.success()
            }

            is SyncOutcome.Failure -> {
                if (runAttemptCount < 2) Result.retry() else Result.success()
            }
        }
    }

    private fun postNewStoriesNotification(newCount: Int, latestTitle: String?) {
        val canNotify = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        if (!canNotify) return

        ensureNotificationChannel(applicationContext)

        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            1001,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val bodyText = if (!latestTitle.isNullOrBlank()) {
            "$newCount new update(s): $latestTitle"
        } else {
            "$newCount new stories or videos synced from breakingnews.lk"
        }

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_breaking)
            .setColor(ContextCompat.getColor(applicationContext, R.color.brand_red))
            .setContentTitle(applicationContext.getString(R.string.notification_new_stories_title))
            .setContentText(bodyText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        NotificationManagerCompat.from(applicationContext).notify(NOTIFICATION_ID, notification)
    }

    companion object {
        const val CHANNEL_ID = "breakingnews_hourly_updates"
        const val NOTIFICATION_ID = 4100
        const val KEY_TRIGGER = "sync_trigger"
        const val TRIGGER_AUTO_HOURLY = "AUTO_HOURLY"
        const val TRIGGER_MANUAL = "MANUAL"

        fun ensureNotificationChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(NotificationManager::class.java) ?: return
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.notification_channel_name),
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = context.getString(R.string.notification_channel_description)
                    enableLights(true)
                    lightColor = ContextCompat.getColor(context, R.color.brand_red)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }
}
