package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class NewsMediaType {
    ARTICLE,
    VIDEO,
    POST
}

@Entity(tableName = "news_items")
data class NewsItemEntity(
    @PrimaryKey val id: String,
    val title: String,
    val excerpt: String,
    val contentHtml: String,
    val plainContent: String,
    val link: String,
    val imageUrl: String?,
    val authorName: String,
    val categoryName: String,
    val publishedAtMillis: Long,
    val mediaType: String,
    val videoUrl: String?,
    val videoEmbedUrl: String?,
    val sourceMethod: String,
    val isBreaking: Boolean,
    val isBookmarked: Boolean = false,
    val syncedAtMillis: Long = System.currentTimeMillis()
)
