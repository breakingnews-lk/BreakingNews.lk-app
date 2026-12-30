package com.example.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

object TimeUtils {
    fun formatRelativeTime(timestampMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        if (timestampMillis <= 0L) return "Not synced yet"
        val diff = (nowMillis - timestampMillis).coerceAtLeast(0L)
        val minutes = TimeUnit.MILLISECONDS.toMinutes(diff)
        val hours = TimeUnit.MILLISECONDS.toHours(diff)
        val days = TimeUnit.MILLISECONDS.toDays(diff)

        return when {
            minutes < 1 -> "Just now"
            minutes < 60 -> "${minutes}m ago"
            hours < 24 -> "${hours}h ago"
            days < 7 -> "${days}d ago"
            else -> formatShortDate(timestampMillis)
        }
    }

    fun formatShortDate(timestampMillis: Long): String {
        if (timestampMillis <= 0L) return "—"
        return SimpleDateFormat("MMM d, h:mm a", Locale.US).format(Date(timestampMillis))
    }

    fun formatClockTime(timestampMillis: Long): String {
        if (timestampMillis <= 0L) return "—"
        return SimpleDateFormat("h:mm a", Locale.US).format(Date(timestampMillis))
    }

    fun formatNextHourlySync(lastSyncMillis: Long, enabled: Boolean, nowMillis: Long = System.currentTimeMillis()): String {
        if (!enabled) return "Paused"
        if (lastSyncMillis <= 0L) return "Queued now"
        val nextAt = lastSyncMillis + TimeUnit.HOURS.toMillis(1)
        val remainingMinutes = TimeUnit.MILLISECONDS.toMinutes(nextAt - nowMillis)
        return when {
            remainingMinutes <= 0L -> "Due now"
            remainingMinutes == 1L -> "In 1 min"
            remainingMinutes < 60L -> "In $remainingMinutes min"
            else -> "In 1 hr"
        }
    }
}
