package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.NewsItemEntity
import com.example.data.local.NewsMediaType
import com.example.data.local.SyncLogEntity
import com.example.data.preferences.AppPreferences
import com.example.data.repository.NewsRepository
import com.example.data.repository.SyncOutcome
import com.example.sync.HourlySyncWorker
import com.example.sync.SyncScheduler
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class NewsUiState(
    val allItems: List<NewsItemEntity> = emptyList(),
    val filteredItems: List<NewsItemEntity> = emptyList(),
    val videoItems: List<NewsItemEntity> = emptyList(),
    val savedItems: List<NewsItemEntity> = emptyList(),
    val categories: List<String> = listOf("All", "Breaking", "Videos"),
    val selectedCategory: String = "All",
    val searchQuery: String = "",
    val isSearchActive: Boolean = false,
    val isSyncing: Boolean = false,
    val totalCount: Int = 0,
    val videoCount: Int = 0,
    val syncError: String? = null,
    val preferences: AppPreferences = AppPreferences(),
    val syncLogs: List<SyncLogEntity> = emptyList(),
    val hasCompletedInitialSync: Boolean = false
)

sealed class UiEvent {
    data class ShowMessage(val message: String) : UiEvent()
}

private data class FilterState(
    val selectedCategory: String,
    val searchQuery: String,
    val isSearchActive: Boolean,
    val isSyncing: Boolean,
    val syncError: String?,
    val hasCompletedInitialSync: Boolean
)

class NewsViewModel(
    private val repository: NewsRepository,
    private val syncScheduler: SyncScheduler
) : ViewModel() {

    private val selectedCategory = MutableStateFlow("All")
    private val searchQuery = MutableStateFlow("")
    private val isSearchActive = MutableStateFlow(false)
    private val isSyncing = MutableStateFlow(false)
    private val syncError = MutableStateFlow<String?>(null)
    private val hasCompletedInitialSync = MutableStateFlow(false)

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    private val queryFilterFlow = combine(
        selectedCategory,
        searchQuery,
        isSearchActive
    ) { category, query, active -> Triple(category, query, active) }

    private val syncStatusFlow = combine(
        isSyncing,
        syncError,
        hasCompletedInitialSync
    ) { syncing, error, initialDone -> Triple(syncing, error, initialDone) }

    private val filterFlow = combine(queryFilterFlow, syncStatusFlow) { q, s ->
        FilterState(
            selectedCategory = q.first,
            searchQuery = q.second,
            isSearchActive = q.third,
            isSyncing = s.first,
            syncError = s.second,
            hasCompletedInitialSync = s.third
        )
    }

    private val mediaListsFlow = combine(
        repository.allNews,
        repository.videoNews,
        repository.savedNews
    ) { all, videos, saved -> Triple(all, videos, saved) }

    private val metaFlow = combine(
        repository.preferences,
        repository.recentLogs,
        filterFlow
    ) { prefs, logs, filter -> Triple(prefs, logs, filter) }

    val uiState: StateFlow<NewsUiState> = combine(
        mediaListsFlow,
        metaFlow
    ) { lists, meta ->
        val all = lists.first
        val videos = lists.second
        val saved = lists.third
        val prefs = meta.first
        val logs = meta.second
        val filter = meta.third

        val dynamicCategories = buildList {
            add("All")
            add("Breaking")
            add("Videos")
            all.map { it.categoryName.trim() }
                .filter { it.isNotBlank() && !it.equals("News", true) && !it.equals("Videos", true) && !it.equals("Breaking", true) }
                .distinctBy { it.lowercase() }
                .take(8)
                .forEach { add(it) }
        }

        val q = filter.searchQuery.trim().lowercase()
        val filtered = all.filter { item ->
            val categoryMatch = when (filter.selectedCategory) {
                "All" -> true
                "Breaking" -> item.isBreaking
                "Videos" -> item.mediaType == NewsMediaType.VIDEO.name || item.videoUrl != null || item.videoEmbedUrl != null
                else -> item.categoryName.equals(filter.selectedCategory, ignoreCase = true)
            }
            val queryMatch = q.isEmpty() ||
                item.title.lowercase().contains(q) ||
                item.excerpt.lowercase().contains(q) ||
                item.categoryName.lowercase().contains(q) ||
                item.authorName.lowercase().contains(q)
            categoryMatch && queryMatch
        }

        NewsUiState(
            allItems = all,
            filteredItems = filtered,
            videoItems = videos,
            savedItems = saved,
            categories = dynamicCategories,
            selectedCategory = filter.selectedCategory,
            searchQuery = filter.searchQuery,
            isSearchActive = filter.isSearchActive,
            isSyncing = filter.isSyncing,
            totalCount = all.size,
            videoCount = videos.size,
            syncError = filter.syncError ?: prefs.lastSyncError,
            preferences = prefs,
            syncLogs = logs,
            hasCompletedInitialSync = filter.hasCompletedInitialSync
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = NewsUiState()
    )

    init {
        syncFromWebsite(trigger = "LAUNCH", showToast = false)
    }

    fun observeArticle(id: String) = repository.observeArticle(id)

    fun selectCategory(category: String) {
        selectedCategory.value = category
    }

    fun updateSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun setSearchActive(active: Boolean) {
        isSearchActive.value = active
        if (!active) searchQuery.value = ""
    }

    fun syncFromWebsite(
        trigger: String = HourlySyncWorker.TRIGGER_MANUAL,
        showToast: Boolean = true
    ) {
        if (isSyncing.value) return
        viewModelScope.launch {
            isSyncing.value = true
            syncError.value = null
            when (val result = repository.syncNow(trigger)) {
                is SyncOutcome.Success -> {
                    if (showToast) {
                        val msg = if (result.newItemsCount > 0) {
                            "Synced ${result.newItemsCount} new update(s) from breakingnews.lk"
                        } else {
                            "breakingnews.lk is up to date (${result.fetchedCount} checked)"
                        }
                        _events.emit(UiEvent.ShowMessage(msg))
                    }
                }

                is SyncOutcome.Failure -> {
                    syncError.value = result.message
                    if (showToast) {
                        _events.emit(UiEvent.ShowMessage("Sync failed — showing cached stories"))
                    }
                }
            }
            isSyncing.value = false
            hasCompletedInitialSync.value = true
        }
    }

    fun toggleBookmark(item: NewsItemEntity) {
        viewModelScope.launch {
            repository.toggleBookmark(item)
            val msg = if (item.isBookmarked) "Removed from Saved" else "Saved for offline reading"
            _events.emit(UiEvent.ShowMessage(msg))
        }
    }

    fun setHourlySyncEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setHourlySyncEnabled(enabled)
            val wifiOnly = uiState.value.preferences.wifiOnlySync
            syncScheduler.configureHourlySync(enabled = enabled, wifiOnly = wifiOnly)
            _events.emit(
                UiEvent.ShowMessage(
                    if (enabled) "Hourly auto-sync enabled (every 60 min)" else "Hourly auto-sync paused"
                )
            )
        }
    }

    fun setWifiOnlySync(wifiOnly: Boolean) {
        viewModelScope.launch {
            repository.setWifiOnlySync(wifiOnly)
            val enabled = uiState.value.preferences.hourlySyncEnabled
            syncScheduler.configureHourlySync(enabled = enabled, wifiOnly = wifiOnly)
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setNotificationsEnabled(enabled)
        }
    }

    fun setDarkModeEnabled(dark: Boolean) {
        viewModelScope.launch {
            repository.setDarkModeEnabled(dark)
        }
    }

    fun setDownloadLinks(apkUrl: String, exeUrl: String) {
        viewModelScope.launch {
            repository.setDownloadLinks(apkUrl.trim(), exeUrl.trim())
            _events.emit(UiEvent.ShowMessage("App download links saved"))
        }
    }

    fun clearCachedFeed() {
        viewModelScope.launch {
            repository.clearNonBookmarkedCache()
            _events.emit(UiEvent.ShowMessage("Cleared cached feed. Saved stories kept."))
        }
    }

    class Factory(
        private val repository: NewsRepository,
        private val syncScheduler: SyncScheduler
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return NewsViewModel(repository, syncScheduler) as T
        }
    }
}
