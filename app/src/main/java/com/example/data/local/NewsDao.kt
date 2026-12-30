package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface NewsDao {
    @Query("SELECT * FROM news_items ORDER BY publishedAtMillis DESC, syncedAtMillis DESC")
    fun observeAll(): Flow<List<NewsItemEntity>>

    @Query("SELECT * FROM news_items WHERE mediaType = 'VIDEO' OR videoUrl IS NOT NULL OR videoEmbedUrl IS NOT NULL ORDER BY publishedAtMillis DESC")
    fun observeVideos(): Flow<List<NewsItemEntity>>

    @Query("SELECT * FROM news_items WHERE isBookmarked = 1 ORDER BY publishedAtMillis DESC")
    fun observeBookmarked(): Flow<List<NewsItemEntity>>

    @Query("SELECT * FROM news_items WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<NewsItemEntity?>

    @Query("SELECT id FROM news_items")
    suspend fun getAllIds(): List<String>

    @Query("SELECT id FROM news_items WHERE isBookmarked = 1")
    suspend fun getBookmarkedIds(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<NewsItemEntity>)

    @Query("UPDATE news_items SET isBookmarked = :bookmarked WHERE id = :id")
    suspend fun setBookmarked(id: String, bookmarked: Boolean)

    @Query("DELETE FROM news_items WHERE isBookmarked = 0")
    suspend fun clearNonBookmarked()

    @Query("SELECT COUNT(*) FROM news_items")
    fun observeTotalCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM news_items WHERE mediaType = 'VIDEO' OR videoUrl IS NOT NULL OR videoEmbedUrl IS NOT NULL")
    fun observeVideoCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSyncLog(log: SyncLogEntity)

    @Query("SELECT * FROM sync_logs ORDER BY timestampMillis DESC LIMIT 20")
    fun observeRecentLogs(): Flow<List<SyncLogEntity>>

    @Query("DELETE FROM sync_logs WHERE id NOT IN (SELECT id FROM sync_logs ORDER BY timestampMillis DESC LIMIT 40)")
    suspend fun pruneOldLogs()
}
