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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.NewsItemEntity
import com.example.ui.NewsUiState
import com.example.ui.components.BrandLogoBadge
import com.example.ui.components.BrandedEmptyState
import com.example.ui.components.NewsListCard
import com.example.ui.theme.BrandRed
import com.example.ui.theme.PitchBlack
import com.example.ui.theme.PureWhite

@Composable
fun SavedScreen(
    uiState: NewsUiState,
    onOpenArticle: (NewsItemEntity) -> Unit,
    onShareArticle: (NewsItemEntity) -> Unit,
    onToggleBookmark: (NewsItemEntity) -> Unit,
    onBrowseNews: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            userScrollEnabled = true,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "saved_header") {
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
                            imageVector = Icons.Filled.Bookmark,
                            contentDescription = null,
                            tint = BrandRed,
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "SAVED LIBRARY",
                                style = MaterialTheme.typography.headlineMedium,
                                color = PureWhite,
                                fontSize = 20.sp
                            )
                            Text(
                                text = "${uiState.savedItems.size} bookmarked offline",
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

            if (uiState.savedItems.isEmpty()) {
                item(key = "saved_empty") {
                    BrandedEmptyState(
                        title = stringResource(R.string.empty_saved_title),
                        subtitle = stringResource(R.string.empty_saved_subtitle),
                        primaryActionLabel = "Browse News",
                        onPrimaryAction = onBrowseNews
                    )
                }
            } else {
                items(uiState.savedItems, key = { it.id }) { item ->
                    NewsListCard(
                        item = item,
                        onClick = { onOpenArticle(item) },
                        onShare = { onShareArticle(item) },
                        onToggleBookmark = { onToggleBookmark(item) }
                    )
                }
            }
        }
    }
}
