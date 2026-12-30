package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.example.data.local.NewsItemEntity

object ShareHelper {
    fun shareStory(context: Context, item: NewsItemEntity) {
        val shareText = buildString {
            appendLine(item.title)
            appendLine()
            if (item.excerpt.isNotBlank()) {
                appendLine(item.excerpt)
                appendLine()
            }
            appendLine("Read more on breakingnews.lk:")
            append(item.link)
            appendLine()
            append("— Shared via BreakingNews.lk | TRUTH MUST BE TOLD")
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, item.title)
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        context.startActivity(Intent.createChooser(intent, "Share via BreakingNews.lk"))
    }

    fun openExternalUrl(context: Context, rawUrl: String) {
        try {
            val safeUri = Uri.parse(rawUrl)
            val intent = Intent(Intent.ACTION_VIEW, safeUri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "No app available to open link", Toast.LENGTH_SHORT).show()
        }
    }
}
