package com.example.data.repository

import com.example.data.local.NewsDao
import com.example.data.local.NewsItemEntity
import com.example.data.local.SyncLogEntity
import com.example.data.preferences.AppPreferences
import com.example.data.preferences.PreferencesManager
import com.example.data.remote.BreakingNewsFetcher
import com.example.data.remote.FetchResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

sealed class SyncOutcome {
    data class Success(
        val fetchedCount: Int,
        val newItemsCount: Int,
        val latestTitle: String?,
        val sourceUsed: String
    ) : SyncOutcome()

    data class Failure(val message: String) : SyncOutcome()
}

class NewsRepository(
    private val newsDao: NewsDao,
    private val fetcher: BreakingNewsFetcher,
    private val preferencesManager: PreferencesManager
) {
    private val syncMutex = Mutex()

    val allNews: Flow<List<NewsItemEntity>> = newsDao.observeAll()
    val videoNews: Flow<List<NewsItemEntity>> = newsDao.observeVideos()
    val savedNews: Flow<List<NewsItemEntity>> = newsDao.observeBookmarked()
    val totalCount: Flow<Int> = newsDao.observeTotalCount()
    val videoCount: Flow<Int> = newsDao.observeVideoCount()
    val recentLogs: Flow<List<SyncLogEntity>> = newsDao.observeRecentLogs()
    val preferences: Flow<AppPreferences> = preferencesManager.preferencesFlow

    fun observeArticle(id: String): Flow<NewsItemEntity?> = newsDao.observeById(id)

    suspend fun syncNow(trigger: String): SyncOutcome = syncMutex.withLock {
        val now = System.currentTimeMillis()
        when (val result = fetcher.fetchLatest()) {
            is FetchResult.Success -> {
                val existingIds = newsDao.getAllIds().toSet()
                val bookmarkedIds = newsDao.getBookmarkedIds().toSet()
                val merged = result.items.map { item ->
                    item.copy(
                        isBookmarked = bookmarkedIds.contains(item.id),
                        syncedAtMillis = now
                    )
                }
                val newItems = merged.filterNot { existingIds.contains(it.id) }
                newsDao.upsertAll(merged)
                newsDao.insertSyncLog(
                    SyncLogEntity(
                        timestampMillis = now,
                        trigger = trigger,
                        success = true,
                        itemsFetched = merged.size,
                        newItemsAdded = newItems.size,
                        sourceUsed = result.sourceUsed,
                        message = if (newItems.isNotEmpty()) {
                            "Added ${newItems.size} new item(s) from ${result.sourceUsed}"
                        } else {
                            "Up to date (${merged.size} items checked)"
                        }
                    )
                )
                newsDao.pruneOldLogs()
                preferencesManager.recordSyncSuccess(now, result.sourceUsed, newItems.size)
                SyncOutcome.Success(
                    fetchedCount = merged.size,
                    newItemsCount = newItems.size,
                    latestTitle = newItems.firstOrNull()?.title ?: merged.firstOrNull()?.title,
                    sourceUsed = result.sourceUsed
                )
            }

            is FetchResult.Error -> {
                newsDao.insertSyncLog(
                    SyncLogEntity(
                        timestampMillis = now,
                        trigger = trigger,
                        success = false,
                        itemsFetched = 0,
                        newItemsAdded = 0,
                        sourceUsed = "None",
                        message = result.message
                    )
                )
                newsDao.pruneOldLogs()
                preferencesManager.recordSyncError(result.message)
                SyncOutcome.Failure(result.message)
            }
        }
    }

    suspend fun toggleBookmark(item: NewsItemEntity) {
        newsDao.setBookmarked(item.id, !item.isBookmarked)
    }

    suspend fun clearNonBookmarkedCache() {
        newsDao.clearNonBookmarked()
    }

    suspend fun setHourlySyncEnabled(enabled: Boolean) {
        preferencesManager.setHourlySyncEnabled(enabled)
    }

    suspend fun setWifiOnlySync(wifiOnly: Boolean) {
        preferencesManager.setWifiOnlySync(wifiOnly)
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        preferencesManager.setNotificationsEnabled(enabled)
    }

    suspend fun setDarkModeEnabled(dark: Boolean) {
        preferencesManager.setDarkModeEnabled(dark)
    }

    suspend fun setDownloadLinks(apkUrl: String, exeUrl: String) {
        preferencesManager.setDownloadLinks(apkUrl, exeUrl)
    }
}
