package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.configureAppCheck
import com.example.sync.HourlySyncWorker
import com.example.ui.NewsViewModel
import com.example.ui.UiEvent
import com.example.ui.components.BrandSplashOverlay
import com.example.ui.screens.LiveWebScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.BrandRed
import com.example.ui.theme.BreakingNewsTheme
import com.example.ui.theme.PitchBlack
import com.example.ui.theme.PureWhite
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // CRITICAL: Configure Firebase App Check before setContent, ViewModels, or Firebase calls.
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        val container = (application as BreakingNewsApp).container

        setContent {
            val viewModel: NewsViewModel = viewModel(
                factory = NewsViewModel.Factory(
                    repository = container.newsRepository,
                    syncScheduler = container.syncScheduler
                )
            )
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            BreakingNewsTheme(darkTheme = uiState.preferences.darkModeEnabled) {
                BreakingNewsExeShellRoot(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun BreakingNewsExeShellRoot(
    viewModel: NewsViewModel
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showSettings by remember { mutableStateOf(false) }
    var showSplash by remember { mutableStateOf(true) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.setNotificationsEnabled(granted)
    }

    LaunchedEffect(Unit) {
        delay(650)
        showSplash = false
    }

    val toggleNotifications: () -> Unit = {
        val currentlyEnabled = uiState.preferences.notificationsEnabled
        val hasPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

        if (!currentlyEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasPermission) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.setNotificationsEnabled(!currentlyEnabled)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Keep the live breakingnews.lk WebView permanently mounted so closing Settings never reloads the site
        LiveWebScreen(
            hourlySyncEnabled = uiState.preferences.hourlySyncEnabled,
            notificationsEnabled = uiState.preferences.notificationsEnabled,
            onToggleHourlySync = viewModel::setHourlySyncEnabled,
            onToggleNotifications = toggleNotifications,
            onOpenSettings = { showSettings = true },
            onManualSync = {
                viewModel.syncFromWebsite(
                    trigger = HourlySyncWorker.TRIGGER_MANUAL,
                    showToast = false
                )
            },
            onAutoHourlyRefresh = {
                viewModel.syncFromWebsite(
                    trigger = HourlySyncWorker.TRIGGER_AUTO_HOURLY,
                    showToast = false
                )
            },
            onSiteVerified = {
                if (uiState.totalCount == 0 || uiState.syncError != null) {
                    viewModel.syncFromWebsite(
                        trigger = HourlySyncWorker.TRIGGER_MANUAL,
                        showToast = false
                    )
                }
            }
        )

        AnimatedVisibility(
            visible = showSettings,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            SettingsScreen(
                uiState = uiState,
                onBack = { showSettings = false },
                onToggleHourlySync = viewModel::setHourlySyncEnabled,
                onToggleWifiOnly = viewModel::setWifiOnlySync,
                onToggleNotifications = viewModel::setNotificationsEnabled,
                onToggleDarkMode = viewModel::setDarkModeEnabled,
                onSyncNow = { viewModel.syncFromWebsite(showToast = true) },
                onClearCache = viewModel::clearCachedFeed,
                onSaveDownloadLinks = viewModel::setDownloadLinks
            )
        }

        BrandSplashOverlay(visible = showSplash)
    }
}
