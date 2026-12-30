package com.example

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.text.style.TextOverflow
import com.example.ai.configureAppCheck
import com.example.sync.HourlySyncWorker
import com.example.ui.AiStudioViewModel
import com.example.ui.NewsViewModel
import com.example.ui.UiEvent
import com.example.ui.components.BrandMasthead
import com.example.ui.components.BrandSplashOverlay
import com.example.ui.screens.AiStudioScreen
import com.example.ui.screens.ArticleDetailScreen
import com.example.ui.screens.LiveWebScreen
import com.example.ui.screens.NewsFeedScreen
import com.example.ui.screens.SavedScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.VideosScreen
import kotlinx.coroutines.launch
import com.example.ui.theme.BrandRed
import com.example.ui.theme.BreakingNewsTheme
import com.example.ui.theme.PitchBlack
import com.example.ui.theme.PureWhite
import com.example.util.ShareHelper
import kotlinx.coroutines.delay

object Routes {
    const val FEED = "feed"
    const val VIDEOS = "videos"
    const val AI_STUDIO = "ai_studio"
    const val SAVED = "saved"
    const val LIVE_SITE = "live_site"
    const val SETTINGS = "settings"
    const val ARTICLE = "article/{articleId}"

    fun article(id: String) = "article/${Uri.encode(id)}"
}

private data class BottomTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val bottomTabs = listOf(
    BottomTab(
        route = Routes.FEED,
        labelRes = R.string.nav_feed,
        selectedIcon = Icons.Filled.Newspaper,
        unselectedIcon = Icons.Outlined.Newspaper,
        testTag = "nav_feed"
    ),
    BottomTab(
        route = Routes.VIDEOS,
        labelRes = R.string.nav_videos,
        selectedIcon = Icons.Filled.PlayCircle,
        unselectedIcon = Icons.Outlined.PlayCircle,
        testTag = "nav_videos"
    ),
    BottomTab(
        route = Routes.AI_STUDIO,
        labelRes = R.string.nav_ai_studio,
        selectedIcon = Icons.Filled.AutoAwesome,
        unselectedIcon = Icons.Outlined.AutoAwesome,
        testTag = "nav_ai_studio"
    ),
    BottomTab(
        route = Routes.SAVED,
        labelRes = R.string.nav_saved,
        selectedIcon = Icons.Filled.Bookmark,
        unselectedIcon = Icons.Outlined.BookmarkBorder,
        testTag = "nav_saved"
    ),
    BottomTab(
        route = Routes.LIVE_SITE,
        labelRes = R.string.nav_live,
        selectedIcon = Icons.Filled.Language,
        unselectedIcon = Icons.Outlined.Language,
        testTag = "nav_live"
    )
)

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
            val aiViewModel: AiStudioViewModel = viewModel(
                factory = AiStudioViewModel.Factory(
                    generator = container.postImageGenerator
                )
            )
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            BreakingNewsTheme(darkTheme = uiState.preferences.darkModeEnabled) {
                BreakingNewsRoot(viewModel = viewModel, aiViewModel = aiViewModel)
            }
        }
    }
}

@Composable
private fun BreakingNewsRoot(
    viewModel: NewsViewModel,
    aiViewModel: AiStudioViewModel
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val snackbarScope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val aiState by aiViewModel.state.collectAsStateWithLifecycle()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Routes.FEED

    val showMainChrome = currentRoute in bottomTabs.map { it.route }
    var showSplash by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        delay(950)
        showSplash = false
    }

    // Foreground hourly refresh loop complements background WorkManager scheduling
    LaunchedEffect(uiState.preferences.hourlySyncEnabled) {
        while (uiState.preferences.hourlySyncEnabled) {
            delay(3_600_000L)
            viewModel.syncFromWebsite(trigger = HourlySyncWorker.TRIGGER_AUTO_HOURLY, showToast = false)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message)
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = PitchBlack,
                        contentColor = PureWhite,
                        actionColor = BrandRed
                    )
                }
            },
            topBar = {
                if (showMainChrome) {
                    BrandMasthead(
                        isSyncing = uiState.isSyncing,
                        onSearchClick = {
                            if (currentRoute != Routes.FEED) {
                                navController.navigate(Routes.FEED) {
                                    popUpTo(Routes.FEED) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                            viewModel.setSearchActive(!uiState.isSearchActive)
                        },
                        onSyncClick = {
                            viewModel.syncFromWebsite(
                                trigger = HourlySyncWorker.TRIGGER_MANUAL,
                                showToast = true
                            )
                        },
                        onSettingsClick = {
                            navController.navigate(Routes.SETTINGS)
                        }
                    )
                }
            },
            bottomBar = {
                if (showMainChrome) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        HorizontalDivider(thickness = 2.dp, color = BrandRed)
                        NavigationBar(
                            containerColor = PitchBlack,
                            contentColor = PureWhite
                        ) {
                            bottomTabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        if (!selected) {
                                            navController.navigate(tab.route) {
                                                popUpTo(Routes.FEED) { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.labelRes)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(tab.labelRes),
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = PureWhite,
                                        selectedTextColor = PureWhite,
                                        indicatorColor = BrandRed,
                                        unselectedIconColor = PureWhite.copy(alpha = 0.65f),
                                        unselectedTextColor = PureWhite.copy(alpha = 0.65f)
                                    ),
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            val contentModifier = if (showMainChrome) {
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            } else {
                Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            }

            NavHost(
                navController = navController,
                startDestination = Routes.FEED,
                modifier = contentModifier
            ) {
                composable(Routes.FEED) {
                    NewsFeedScreen(
                        uiState = uiState,
                        onSelectCategory = viewModel::selectCategory,
                        onSearchQueryChange = viewModel::updateSearchQuery,
                        onCloseSearch = { viewModel.setSearchActive(false) },
                        onSyncNow = { viewModel.syncFromWebsite(showToast = true) },
                        onOpenArticle = { item -> navController.navigate(Routes.article(item.id)) },
                        onShareArticle = { item -> ShareHelper.shareStory(context, item) },
                        onToggleBookmark = viewModel::toggleBookmark,
                        onOpenLiveSite = {
                            navController.navigate(Routes.LIVE_SITE) {
                                popUpTo(Routes.FEED) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }

                composable(Routes.VIDEOS) {
                    VideosScreen(
                        uiState = uiState,
                        onSyncNow = { viewModel.syncFromWebsite(showToast = true) },
                        onOpenArticle = { item -> navController.navigate(Routes.article(item.id)) },
                        onShareArticle = { item -> ShareHelper.shareStory(context, item) },
                        onToggleBookmark = viewModel::toggleBookmark,
                        onOpenLiveSite = {
                            navController.navigate(Routes.LIVE_SITE) {
                                popUpTo(Routes.FEED) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }

                composable(Routes.AI_STUDIO) {
                    val recentHeadlines = remember(uiState.allItems) {
                        uiState.allItems.take(6).map { it.title }
                    }
                    AiStudioScreen(
                        state = aiState,
                        recentHeadlines = recentHeadlines,
                        onPromptChange = aiViewModel::updatePrompt,
                        onSelectStyle = aiViewModel::selectStyle,
                        onToggleStampLogo = aiViewModel::setStampLogo,
                        onGenerateClick = aiViewModel::generateCover,
                        onSaveToGallery = aiViewModel::saveCurrentToGallery,
                        onShareBitmap = aiViewModel::shareCurrent,
                        onStatusConsumed = { message ->
                            snackbarScope.launch {
                                snackbarHostState.showSnackbar(message)
                            }
                        },
                        onClearStatus = aiViewModel::clearStatusMessage
                    )
                }

                composable(Routes.SAVED) {
                    SavedScreen(
                        uiState = uiState,
                        onOpenArticle = { item -> navController.navigate(Routes.article(item.id)) },
                        onShareArticle = { item -> ShareHelper.shareStory(context, item) },
                        onToggleBookmark = viewModel::toggleBookmark,
                        onBrowseNews = {
                            navController.navigate(Routes.FEED) {
                                popUpTo(Routes.FEED) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }

                composable(Routes.LIVE_SITE) {
                    LiveWebScreen(
                        onSiteVerified = {
                            if (uiState.totalCount == 0 || uiState.syncError != null) {
                                viewModel.syncFromWebsite(
                                    trigger = HourlySyncWorker.TRIGGER_MANUAL,
                                    showToast = true
                                )
                            }
                        }
                    )
                }

                composable(Routes.SETTINGS) {
                    SettingsScreen(
                        uiState = uiState,
                        onBack = { navController.popBackStack() },
                        onToggleHourlySync = viewModel::setHourlySyncEnabled,
                        onToggleWifiOnly = viewModel::setWifiOnlySync,
                        onToggleNotifications = viewModel::setNotificationsEnabled,
                        onToggleDarkMode = viewModel::setDarkModeEnabled,
                        onSyncNow = { viewModel.syncFromWebsite(showToast = true) },
                        onClearCache = viewModel::clearCachedFeed,
                        onSaveDownloadLinks = viewModel::setDownloadLinks
                    )
                }

                composable(
                    route = Routes.ARTICLE,
                    arguments = listOf(navArgument("articleId") { type = NavType.StringType })
                ) { entry ->
                    val rawId = entry.arguments?.getString("articleId").orEmpty()
                    val articleId = remember(rawId) { Uri.decode(rawId) }
                    val article by viewModel.observeArticle(articleId)
                        .collectAsStateWithLifecycle(initialValue = null)

                    ArticleDetailScreen(
                        item = article,
                        onBack = { navController.popBackStack() },
                        onToggleBookmark = viewModel::toggleBookmark,
                        onShare = { item -> ShareHelper.shareStory(context, item) },
                        onCreateAiCover = { item ->
                            aiViewModel.prefillPrompt(item.title)
                            navController.navigate(Routes.AI_STUDIO) {
                                popUpTo(Routes.FEED) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
            }
        }

        BrandSplashOverlay(visible = showSplash)
    }
}
