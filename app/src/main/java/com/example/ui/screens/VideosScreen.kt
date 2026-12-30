package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.NewsItemEntity
import com.example.ui.NewsUiState
import com.example.ui.components.BrandLogoBadge
import com.example.ui.components.BrandedEmptyState
import com.example.ui.components.VideoFeedCard
import com.example.ui.theme.BrandRed
import com.example.ui.theme.PitchBlack
import com.example.ui.theme.PureWhite
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideosScreen(
    uiState: NewsUiState,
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

    val canScrollDown by remember { derivedStateOf { listState.canScrollForward } }
    val canScrollUp by remember { derivedStateOf { listState.canScrollBackward } }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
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
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                LazyColumn(
                    state = listState,
                    userScrollEnabled = true,
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 840.dp)
                        .testTag("videos_list"),
                    contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item(key = "videos_header") {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            color = PitchBlack,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.5.dp, BrandRed)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PlayCircle,
                                    contentDescription = null,
                                    tint = BrandRed,
                                    modifier = Modifier.size(38.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "VIDEO DESK",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = PureWhite,
                                        fontSize = 20.sp
                                    )
                                    Text(
                                        text = "${uiState.videoItems.size} video report(s) • Auto-synced hourly",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = PureWhite.copy(alpha = 0.78f)
                                    )
                                }
                                BrandLogoBadge(
                                    height = 20.dp,
                                    pillPaddingHorizontal = 6.dp,
                                    pillPaddingVertical = 3.dp
                                )
                            }
                        }
                    }

                    if (uiState.videoItems.isEmpty()) {
                        item(key = "videos_empty") {
                            BrandedEmptyState(
                                title = stringResource(R.string.empty_videos_title),
                                subtitle = stringResource(R.string.empty_videos_subtitle),
                                primaryActionLabel = stringResource(R.string.action_sync_now),
                                onPrimaryAction = onSyncNow,
                                secondaryActionLabel = "Open Live Site",
                                onSecondaryAction = onOpenLiveSite,
                                isLoading = uiState.isSyncing
                            )
                        }
                    } else {
                        items(uiState.videoItems, key = { it.id }) { item ->
                            VideoFeedCard(
                                item = item,
                                onClick = { onOpenArticle(item) },
                                onShare = { onShareArticle(item) },
                                onToggleBookmark = { onToggleBookmark(item) }
                            )
                        }
                        item(key = "videos_footer") {
                            Spacer(modifier = Modifier.height(4.dp))
                            BrandFooterStamp(onOpenLiveSite = onOpenLiveSite)
                        }
                    }
                }
            }
        }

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
                        onClick = { scope.launch { listState.animateScrollToItem(0) } },
                        shape = CircleShape,
                        containerColor = PitchBlack,
                        contentColor = PureWhite
                    ) {
                        Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Scroll to top")
                    }
                }
                if (canScrollDown) {
                    FloatingActionButton(
                        onClick = {
                            scope.launch {
                                val next = (listState.firstVisibleItemIndex + 1)
                                    .coerceAtMost((listState.layoutInfo.totalItemsCount - 1).coerceAtLeast(0))
                                listState.animateScrollToItem(next)
                            }
                        },
                        shape = CircleShape,
                        containerColor = BrandRed,
                        contentColor = PureWhite
                    ) {
                        Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Scroll down")
                    }
                }
            }
        }
    }
}
