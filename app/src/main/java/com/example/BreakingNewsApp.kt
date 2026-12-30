package com.example

import android.app.Application
import com.example.di.AppContainer
import com.example.sync.HourlySyncWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BreakingNewsApp : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        HourlySyncWorker.ensureNotificationChannel(this)

        appScope.launch {
            val prefs = container.preferencesManager.preferencesFlow.first()
            container.syncScheduler.configureHourlySync(
                enabled = prefs.hourlySyncEnabled,
                wifiOnly = prefs.wifiOnlySync
            )
        }
    }
}
