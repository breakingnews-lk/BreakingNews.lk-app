package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "breakingnews_prefs")

data class AppPreferences(
    val hourlySyncEnabled: Boolean = true,
    val wifiOnlySync: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val darkModeEnabled: Boolean = false,
    val lastSyncTimeMillis: Long = 0L,
    val lastSyncSource: String = "",
    val lastSyncError: String? = null,
    val lastSyncAddedCount: Int = 0,
    val apkDownloadUrl: String = "",
    val exeDownloadUrl: String = ""
)

class PreferencesManager(private val context: Context) {
    private object Keys {
        val HOURLY_SYNC_ENABLED = booleanPreferencesKey("hourly_sync_enabled")
        val WIFI_ONLY_SYNC = booleanPreferencesKey("wifi_only_sync")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val DARK_MODE_ENABLED = booleanPreferencesKey("dark_mode_enabled")
        val LAST_SYNC_TIME = longPreferencesKey("last_sync_time")
        val LAST_SYNC_SOURCE = stringPreferencesKey("last_sync_source")
        val LAST_SYNC_ERROR = stringPreferencesKey("last_sync_error")
        val LAST_SYNC_ADDED_COUNT = intPreferencesKey("last_sync_added_count")
        val APK_DOWNLOAD_URL = stringPreferencesKey("apk_download_url")
        val EXE_DOWNLOAD_URL = stringPreferencesKey("exe_download_url")
    }

    val preferencesFlow: Flow<AppPreferences> = context.dataStore.data.map { prefs ->
        AppPreferences(
            hourlySyncEnabled = prefs[Keys.HOURLY_SYNC_ENABLED] ?: true,
            wifiOnlySync = prefs[Keys.WIFI_ONLY_SYNC] ?: false,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            darkModeEnabled = prefs[Keys.DARK_MODE_ENABLED] ?: false,
            lastSyncTimeMillis = prefs[Keys.LAST_SYNC_TIME] ?: 0L,
            lastSyncSource = prefs[Keys.LAST_SYNC_SOURCE] ?: "",
            lastSyncError = prefs[Keys.LAST_SYNC_ERROR]?.takeIf { it.isNotBlank() },
            lastSyncAddedCount = prefs[Keys.LAST_SYNC_ADDED_COUNT] ?: 0,
            apkDownloadUrl = prefs[Keys.APK_DOWNLOAD_URL] ?: "",
            exeDownloadUrl = prefs[Keys.EXE_DOWNLOAD_URL] ?: ""
        )
    }

    suspend fun setHourlySyncEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HOURLY_SYNC_ENABLED] = enabled }
    }

    suspend fun setWifiOnlySync(wifiOnly: Boolean) {
        context.dataStore.edit { it[Keys.WIFI_ONLY_SYNC] = wifiOnly }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setDarkModeEnabled(dark: Boolean) {
        context.dataStore.edit { it[Keys.DARK_MODE_ENABLED] = dark }
    }

    suspend fun recordSyncSuccess(timestampMillis: Long, source: String, addedCount: Int) {
        context.dataStore.edit {
            it[Keys.LAST_SYNC_TIME] = timestampMillis
            it[Keys.LAST_SYNC_SOURCE] = source
            it[Keys.LAST_SYNC_ERROR] = ""
            it[Keys.LAST_SYNC_ADDED_COUNT] = addedCount
        }
    }

    suspend fun recordSyncError(errorMessage: String) {
        context.dataStore.edit {
            it[Keys.LAST_SYNC_ERROR] = errorMessage
        }
    }

    suspend fun setDownloadLinks(apkUrl: String, exeUrl: String) {
        context.dataStore.edit {
            it[Keys.APK_DOWNLOAD_URL] = apkUrl.trim()
            it[Keys.EXE_DOWNLOAD_URL] = exeUrl.trim()
        }
    }
}
