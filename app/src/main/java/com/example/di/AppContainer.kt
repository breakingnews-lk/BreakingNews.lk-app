package com.example.di

import android.content.Context
import com.example.ai.PostImageGenerator
import com.example.data.local.AppDatabase
import com.example.data.preferences.PreferencesManager
import com.example.data.remote.BreakingNewsFetcher
import com.example.data.remote.WebViewSyncBridge
import com.example.data.repository.NewsRepository
import com.example.sync.SyncScheduler

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val database: AppDatabase by lazy { AppDatabase.getInstance(appContext) }
    val preferencesManager: PreferencesManager by lazy { PreferencesManager(appContext) }
    private val webViewSyncBridge: WebViewSyncBridge by lazy { WebViewSyncBridge(appContext) }
    private val fetcher: BreakingNewsFetcher by lazy { BreakingNewsFetcher(webViewSyncBridge) }
    val newsRepository: NewsRepository by lazy {
        NewsRepository(
            newsDao = database.newsDao(),
            fetcher = fetcher,
            preferencesManager = preferencesManager
        )
    }
    val syncScheduler: SyncScheduler by lazy { SyncScheduler(appContext) }
    val postImageGenerator: PostImageGenerator by lazy { PostImageGenerator(appContext) }
}
