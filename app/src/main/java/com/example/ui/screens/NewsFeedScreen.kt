package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.NewsItemEntity
import com.example.ui.NewsUiState
import com.example.ui.components.BrandLogoBadge
import com.example.ui.components.BrandedEmptyState
import com.example.ui.components.BreakingTickerStrip
import com.example.ui.components.HourlySyncBanner
import com.example.ui.components.NewsHeroCard
import com.example.ui.components.NewsListCard
import com.example.ui.theme.BrandRed
import com.example.ui.theme.PitchBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SinhalaFontFamily
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewsFeedScreen(
    uiState: NewsUiState,
    onSelectCategory: (String) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onCloseSearch: () -> Unit,
    onSyncNow: () -> Unit,
    onOpenArticle: (NewsItemEntity) -> Unit,
    onShareArticle: (NewsItemEntity) -> Unit,
    onToggleBookmark: (NewsItemEntity) -> Unit,
    onOpenLiveSite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val refreshState = rememberPullToRefreshState()
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val canScrollDown by remember {
        derivedStateOf { listState.canScrollForward }
    }
    val canScrollUp by remember {
        derivedStateOf { listState.canScrollBackward }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        BreakingTickerStrip(
            headlines = uiState.allItems.filter { it.isBreaking }.ifEmpty { uiState.allItems }.map { it.title }
        )

        AnimatedVisibility(visible = uiState.isSearchActive) {
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text(stringResource(R.string.search_placeholder)) },
                singleLine = true,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        tint = BrandRed
                    )
                },
                trailingIcon = {
                    IconButton(onClick = onCloseSearch) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.action_clear_search)
                        )
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = BrandRed,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .testTag("search_input")
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            PullToRefreshBox(
                isRefreshing = uiState.isSyncing,
                onRefresh = onSyncNow,
                state = refreshState,
                indicator = {
                    PullToRefreshDefaults.Indicator(
                        state = refreshState,
                        isRefreshing = uiState.isSyncing,
                        modifier = Modifier.align(Alignment.TopCenter),
                        color = BrandRed,
                        containerColor = PureWhite
                    )
                },
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    LazyColumn(
                        state = listState,
                        userScrollEnabled = true,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 840.dp)
                            .testTag("news_feed_list"),
                        contentPadding = PaddingValues(bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item(key = "hourly_banner") {
                            HourlySyncBanner(
                                hourlyEnabled = uiState.preferences.hourlySyncEnabled,
                                lastSyncMillis = uiState.preferences.lastSyncTimeMillis,
                                isSyncing = uiState.isSyncing,
                                sourceUsed = uiState.preferences.lastSyncSource,
                                onSyncNow = onSyncNow
                            )
                        }

                        item(key = "category_chips") {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(uiState.categories, key = { it }) { category ->
                                    val selected = category == uiState.selectedCategory
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onSelectCategory(category) },
                                        label = {
                                            Text(
                                                text = category.uppercase(),
                                                style = MaterialTheme.typography.labelLarge,
                                                fontSize = 11.sp
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = BrandRed,
                                            selectedLabelColor = PureWhite,
                                            containerColor = MaterialTheme.colorScheme.surface,
                                            labelColor = MaterialTheme.colorScheme.onSurface
                                        ),
                                        border = FilterChipDefaults.filterChipBorder(
                                            enabled = true,
                                            selected = selected,
                                            borderColor = MaterialTheme.colorScheme.outline,
                                            selectedBorderColor = BrandRed
                                        ),
                                        modifier = Modifier.testTag("category_chip_${category.lowercase()}")
                                    )
                                }
                            }
                        }

                        if (uiState.syncError != null && uiState.allItems.isNotEmpty()) {
                            item(key = "error_banner") {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp),
                                    color = PitchBlack,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, BrandRed)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.WifiOff,
                                            contentDescription = null,
                                            tint = BrandRed,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Showing cached stories",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = PureWhite
                                            )
                                            Text(
                                                text = uiState.syncError,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = PureWhite.copy(alpha = 0.72f),
                                                maxLines = 2
                                            )
                                        }
                                        Text(
                                            text = "RETRY",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = BrandRed,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .clickable(onClick = onSyncNow)
                                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (uiState.filteredItems.isEmpty()) {
                            item(key = "empty_feed") {
                                when {
                                    uiState.isSyncing && uiState.allItems.isEmpty() -> {
                                        BrandedEmptyState(
                                            title = "SYNCING BREAKINGNEWS.LK",
                                            subtitle = "Pulling the latest headlines, posts, and videos directly from breakingnews.lk…",
                                            isLoading = true
                                        )
                                    }

                                    uiState.searchQuery.isNotBlank() -> {
                                        BrandedEmptyState(
                                            title = stringResource(R.string.empty_search_title),
                                            subtitle = stringResource(R.string.empty_search_subtitle),
                                            primaryActionLabel = stringResource(R.string.action_clear_search),
                                            onPrimaryAction = onCloseSearch
                                        )
                                    }

                                    uiState.syncError != null -> {
                                        BrandedEmptyState(
                                            title = stringResource(R.string.error_sync_prefix),
                                            subtitle = uiState.syncError + "\n\nYou can retry the live sync or browse breakingnews.lk directly in the Live Site tab.",
                                            primaryActionLabel = stringResource(R.string.action_retry),
                                            onPrimaryAction = onSyncNow,
                                            secondaryActionLabel = stringResource(R.string.action_open_browser),
                                            onSecondaryAction = onOpenLiveSite
                                        )
                                    }

                                    else -> {
                                        BrandedEmptyState(
                                            title = stringResource(R.string.empty_feed_title),
                                            subtitle = stringResource(R.string.empty_feed_subtitle),
                                            primaryActionLabel = stringResource(R.string.action_sync_now),
                                            onPrimaryAction = onSyncNow,
                                            secondaryActionLabel = "Open Live Site",
                                            onSecondaryAction = onOpenLiveSite
                                        )
                                    }
                                }
                            }
                        } else {
                            val heroItem = uiState.filteredItems.first()
                            item(key = "hero_${heroItem.id}") {
                                NewsHeroCard(
                                    item = heroItem,
                                    onClick = { onOpenArticle(heroItem) },
                                    onShare = { onShareArticle(heroItem) },
                                    onToggleBookmark = { onToggleBookmark(heroItem) }
                                )
                            }

                            val rest = uiState.filteredItems.drop(1)
                            if (rest.isNotEmpty()) {
                                item(key = "section_latest_header") {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(4.dp)
                                                .height(18.dp)
                                                .background(BrandRed)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "LATEST FROM BREAKINGNEWS.LK",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onBackground,
                                            letterSpacing = 1.sp
                                        )
                                        Spacer(modifier = Modifier.weight(1f))
                                        Text(
                                            text = "${uiState.filteredItems.size} items",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                itemsIndexed(rest, key = { _, item -> item.id }) { _, item ->
                                    NewsListCard(
                                        item = item,
                                        onClick = { onOpenArticle(item) },
                                        onShare = { onShareArticle(item) },
                                        onToggleBookmark = { onToggleBookmark(item) }
                                    )
                                }
                            }
                        }

                        item(key = "brand_footer") {
                            BrandFooterStamp(onOpenLiveSite = onOpenLiveSite)
                        }
                    }
                }
            }

            // Floating scroll helper buttons for effortless scrolling on phones & desktop emulators
            if (canScrollDown || canScrollUp) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (canScrollUp) {
                        SmallFloatingActionButton(
                            onClick = {
                                scope.launch { listState.animateScrollToItem(0) }
                            },
                            shape = CircleShape,
                            containerColor = PitchBlack,
                            contentColor = PureWhite,
                            modifier = Modifier.testTag("feed_scroll_top_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.KeyboardArrowUp,
                                contentDescription = "Scroll to top"
                            )
                        }
                    }

                    if (canScrollDown) {
                        FloatingActionButton(
                            onClick = {
                                scope.launch {
                                    val total = listState.layoutInfo.totalItemsCount
                                    val next = (listState.firstVisibleItemIndex + 2).coerceAtMost((total - 1).coerceAtLeast(0))
                                    listState.animateScrollToItem(next)
                                }
                            },
                            shape = CircleShape,
                            containerColor = BrandRed,
                            contentColor = PureWhite,
                            modifier = Modifier.testTag("feed_scroll_down_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.KeyboardArrowDown,
                                contentDescription = "Scroll down"
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BrandFooterStamp(
    onOpenLiveSite: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        color = PitchBlack,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, BrandRed)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            BrandLogoBadge(
                height = 38.dp,
                pillPaddingHorizontal = 12.dp,
                pillPaddingVertical = 6.dp
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.brand_tagline_si),
                fontFamily = SinhalaFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = PureWhite,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.brand_tagline_en),
                style = MaterialTheme.typography.labelLarge,
                color = BrandRed,
                letterSpacing = 1.6.sp
            )
            Spacer(modifier = Modifier.height(14.dp))
            Surface(
                color = BrandRed,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onOpenLiveSite)
                    .testTag("footer_live_site_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Language,
                        contentDescription = null,
                        tint = PureWhite,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "BROWSE BREAKINGNEWS.LK",
                        color = PureWhite,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}
