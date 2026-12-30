package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import com.example.R
import com.example.data.local.NewsItemEntity
import com.example.data.local.NewsMediaType
import com.example.ui.theme.BrandRed
import com.example.ui.theme.BrandRedCoral
import com.example.ui.theme.OswaldFontFamily
import com.example.ui.theme.PitchBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SinhalaFontFamily
import com.example.util.TimeUtils

/**
 * Full official breakingnews.lk logo badge that remains crisp on both white and black backgrounds.
 */
@Composable
fun BrandLogoBadge(
    modifier: Modifier = Modifier,
    height: Dp = 36.dp,
    pillPaddingHorizontal: Dp = 8.dp,
    pillPaddingVertical: Dp = 3.dp,
    elevateBorder: Boolean = false
) {
    Surface(
        modifier = modifier,
        color = PureWhite,
        shape = RoundedCornerShape(6.dp),
        border = if (elevateBorder) BorderStroke(1.dp, BrandRed.copy(alpha = 0.25f)) else null
    ) {
        Image(
            painter = painterResource(id = R.drawable.breakingnews_logo),
            contentDescription = stringResource(R.string.logo_content_description),
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .padding(horizontal = pillPaddingHorizontal, vertical = pillPaddingVertical)
                .height(height)
        )
    }
}

/**
 * Small crisp corner watermark logo slapped cleanly onto photos, thumbnails, and video players.
 */
@Composable
fun BrandWatermarkBadge(
    modifier: Modifier = Modifier,
    logoHeight: Dp = 18.dp
) {
    Surface(
        modifier = modifier,
        color = PureWhite.copy(alpha = 0.94f),
        shape = RoundedCornerShape(4.dp),
        shadowElevation = 2.dp
    ) {
        Image(
            painter = painterResource(id = R.drawable.breakingnews_logo),
            contentDescription = stringResource(R.string.logo_content_description),
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .padding(horizontal = 6.dp, vertical = 2.dp)
                .height(logoHeight)
        )
    }
}

/**
 * Bold editorial masthead pinned at the top of the app with the official logo,
 * search, manual sync spin button, and settings gear.
 */
@Composable
fun BrandMasthead(
    isSyncing: Boolean,
    onSearchClick: () -> Unit,
    onSyncClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spinAngle = if (isSyncing) {
        val infinite = rememberInfiniteTransition(label = "sync_spin")
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(900, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "rotation"
        ).value
    } else {
        0f
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp
    ) {
        Column(modifier = Modifier.statusBarsPadding()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BrandLogoBadge(
                    height = 34.dp,
                    pillPaddingHorizontal = 6.dp,
                    pillPaddingVertical = 2.dp,
                    modifier = Modifier.testTag("masthead_logo")
                )

                Spacer(modifier = Modifier.weight(1f))

                IconButton(
                    onClick = onSearchClick,
                    modifier = Modifier.testTag("masthead_search_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = stringResource(R.string.action_search),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }

                IconButton(
                    onClick = onSyncClick,
                    modifier = Modifier.testTag("masthead_sync_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = stringResource(R.string.action_sync_now),
                        tint = if (isSyncing) BrandRed else MaterialTheme.colorScheme.onSurface,
                        modifier = if (isSyncing) Modifier.rotate(spinAngle) else Modifier
                    )
                }

                IconButton(
                    onClick = onSettingsClick,
                    modifier = Modifier.testTag("masthead_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = stringResource(R.string.action_settings),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            if (isSyncing) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp),
                    color = BrandRed,
                    trackColor = PitchBlack.copy(alpha = 0.2f)
                )
            } else {
                HorizontalDivider(thickness = 3.dp, color = BrandRed)
            }
        }
    }
}

/**
 * Iconic black-and-red scrolling breaking news ticker strip.
 */
@Composable
fun BreakingTickerStrip(
    headlines: List<String>,
    modifier: Modifier = Modifier
) {
    val tickerText = if (headlines.isNotEmpty()) {
        headlines.take(6).joinToString("   •   ")
    } else {
        stringResource(R.string.ticker_idle)
    }

    val pulseTransition = rememberInfiniteTransition(label = "live_dot")
    val dotAlpha by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(750),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot_alpha"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(PitchBlack)
            .padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .background(BrandRed)
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .alpha(dotAlpha)
                    .clip(CircleShape)
                    .background(PureWhite)
            )
            Text(
                text = stringResource(R.string.ticker_prefix),
                color = PureWhite,
                style = MaterialTheme.typography.labelLarge,
                fontSize = 11.sp
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Text(
            text = tickerText,
            color = PureWhite,
            style = MaterialTheme.typography.labelMedium,
            fontSize = 12.sp,
            maxLines = 1,
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
                .basicMarquee(iterations = Int.MAX_VALUE)
        )
    }
}

/**
 * Compact hourly auto-sync status banner placed at the top of the news feed.
 */
@Composable
fun HourlySyncBanner(
    hourlyEnabled: Boolean,
    lastSyncMillis: Long,
    isSyncing: Boolean,
    sourceUsed: String,
    onSyncNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lastText = if (lastSyncMillis > 0L) {
        "Updated ${TimeUtils.formatRelativeTime(lastSyncMillis)}"
    } else {
        stringResource(R.string.status_never_synced)
    }
    val nextText = TimeUtils.formatNextHourlySync(lastSyncMillis, hourlyEnabled)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(BrandRed.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Schedule,
                    contentDescription = null,
                    tint = BrandRed,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isSyncing) {
                        stringResource(R.string.status_syncing)
                    } else if (hourlyEnabled) {
                        "Hourly Sync Active • Next: $nextText"
                    } else {
                        stringResource(R.string.status_auto_sync_paused)
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (sourceUsed.isNotBlank()) "$lastText • $sourceUsed" else lastText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                shape = RoundedCornerShape(6.dp),
                color = PitchBlack,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(enabled = !isSyncing, onClick = onSyncNow)
                    .testTag("banner_sync_button")
            ) {
                Text(
                    text = if (isSyncing) "…" else "SYNC",
                    color = PureWhite,
                    style = MaterialTheme.typography.labelLarge,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
    }
}

/**
 * Branded media image wrapper that automatically falls back to a crisp red/white/black
 * BreakingNews.lk logo cover when an article lacks an image or is still loading.
 */
@Composable
fun BrandedMediaImage(
    imageUrl: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    showWatermark: Boolean = true,
    watermarkHeight: Dp = 17.dp
) {
    Box(modifier = modifier.background(PitchBlack)) {
        if (!imageUrl.isNullOrBlank()) {
            SubcomposeAsyncImage(
                model = imageUrl,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                loading = { BrandedCoverFallback(compact = watermarkHeight < 16.dp) },
                error = { BrandedCoverFallback(compact = watermarkHeight < 16.dp) }
            )
        } else {
            BrandedCoverFallback(compact = watermarkHeight < 16.dp)
        }

        if (showWatermark && !imageUrl.isNullOrBlank()) {
            BrandWatermarkBadge(
                logoHeight = watermarkHeight,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
            )
        }
    }
}

@Composable
fun BrandedCoverFallback(
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(PitchBlack, Color(0xFF1F0A07), BrandRed.copy(alpha = 0.85f))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        BrandLogoBadge(
            height = if (compact) 20.dp else 36.dp,
            pillPaddingHorizontal = if (compact) 6.dp else 12.dp,
            pillPaddingVertical = if (compact) 3.dp else 6.dp
        )
    }
}

/**
 * Prominent lead story hero card featuring the official BreakingNews.lk watermark badge.
 */
@Composable
fun NewsHeroCard(
    item: NewsItemEntity,
    onClick: () -> Unit,
    onShare: () -> Unit,
    onToggleBookmark: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isVideo = item.mediaType == NewsMediaType.VIDEO.name ||
        item.videoUrl != null ||
        item.videoEmbedUrl != null

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("hero_story_card"),
        shape = RoundedCornerShape(14.dp),
        color = PitchBlack,
        border = BorderStroke(1.5.dp, BrandRed)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9.5f)
            ) {
                BrandedMediaImage(
                    imageUrl = item.imageUrl,
                    contentDescription = item.title,
                    showWatermark = true,
                    watermarkHeight = 20.dp,
                    modifier = Modifier.fillMaxSize()
                )

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.2f),
                                    PitchBlack.copy(alpha = 0.92f)
                                )
                            )
                        )
                )

                // Top-right BREAKING / VIDEO badge
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isVideo) {
                        Surface(
                            color = PitchBlack.copy(alpha = 0.88f),
                            shape = RoundedCornerShape(4.dp),
                            border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PlayArrow,
                                    contentDescription = null,
                                    tint = BrandRedCoral,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = stringResource(R.string.badge_video),
                                    color = PureWhite,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }

                    if (item.isBreaking) {
                        Surface(
                            color = BrandRed,
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.badge_breaking),
                                color = PureWhite,
                                style = MaterialTheme.typography.labelLarge,
                                fontSize = 10.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                if (isVideo) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(BrandRed.copy(alpha = 0.92f))
                            .border(2.dp, PureWhite, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = stringResource(R.string.action_open_video),
                            tint = PureWhite,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = item.categoryName.uppercase(),
                        color = BrandRedCoral,
                        style = MaterialTheme.typography.labelLarge,
                        fontSize = 11.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = item.title,
                        color = PureWhite,
                        style = MaterialTheme.typography.titleLarge,
                        fontSize = 20.sp,
                        lineHeight = 25.sp,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PitchBlack)
                    .padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(id = R.drawable.breakingnews_plane_mark),
                    contentDescription = stringResource(R.string.plane_mark_content_description),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.height(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "${TimeUtils.formatRelativeTime(item.publishedAtMillis)}  •  breakingnews.lk",
                    color = PureWhite.copy(alpha = 0.8f),
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onToggleBookmark) {
                    Icon(
                        imageVector = if (item.isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = if (item.isBookmarked) {
                            stringResource(R.string.action_unbookmark)
                        } else {
                            stringResource(R.string.action_bookmark)
                        },
                        tint = if (item.isBookmarked) BrandRed else PureWhite
                    )
                }
                IconButton(onClick = onShare) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = stringResource(R.string.action_share),
                        tint = PureWhite
                    )
                }
            }
        }
    }
}

/**
 * Editorial list card with sharp logo-branded thumbnail, category tag, excerpt,
 * and bookmark/share controls meeting 48dp touch targets.
 */
@Composable
fun NewsListCard(
    item: NewsItemEntity,
    onClick: () -> Unit,
    onShare: () -> Unit,
    onToggleBookmark: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isVideo = item.mediaType == NewsMediaType.VIDEO.name ||
        item.videoUrl != null ||
        item.videoEmbedUrl != null

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag("news_item_card"),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 112.dp, height = 90.dp)
                        .clip(RoundedCornerShape(8.dp))
                ) {
                    BrandedMediaImage(
                        imageUrl = item.imageUrl,
                        contentDescription = item.title,
                        showWatermark = true,
                        watermarkHeight = 12.dp,
                        modifier = Modifier.fillMaxSize()
                    )

                    if (isVideo) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(BrandRed.copy(alpha = 0.92f))
                                .border(1.5.dp, PureWhite, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = stringResource(R.string.action_open_video),
                                tint = PureWhite,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = if (item.isBreaking) BrandRed else PitchBlack,
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = if (isVideo) "VIDEO" else item.categoryName.uppercase().take(16),
                                color = PureWhite,
                                style = MaterialTheme.typography.labelLarge,
                                fontSize = 9.sp,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }

                        Text(
                            text = TimeUtils.formatRelativeTime(item.publishedAtMillis),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }

                    Spacer(modifier = Modifier.height(5.dp))

                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontSize = 15.sp,
                        lineHeight = 20.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(id = R.drawable.breakingnews_plane_mark),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.height(12.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "breakingnews.lk  •  ${item.authorName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onToggleBookmark) {
                    Icon(
                        imageVector = if (item.isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = if (item.isBookmarked) {
                            stringResource(R.string.action_unbookmark)
                        } else {
                            stringResource(R.string.action_bookmark)
                        },
                        tint = if (item.isBookmarked) BrandRed else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(onClick = onShare) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = stringResource(R.string.action_share),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

/**
 * Full-width cinematic video card used in the Videos tab.
 */
@Composable
fun VideoFeedCard(
    item: NewsItemEntity,
    onClick: () -> Unit,
    onShare: () -> Unit,
    onToggleBookmark: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("video_item_card"),
        shape = RoundedCornerShape(14.dp),
        color = PitchBlack,
        border = BorderStroke(1.dp, BrandRed.copy(alpha = 0.7f))
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
            ) {
                BrandedMediaImage(
                    imageUrl = item.imageUrl,
                    contentDescription = item.title,
                    showWatermark = true,
                    watermarkHeight = 20.dp,
                    modifier = Modifier.fillMaxSize()
                )

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.25f))
                )

                Surface(
                    color = BrandRed,
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.badge_video),
                        color = PureWhite,
                        style = MaterialTheme.typography.labelLarge,
                        fontSize = 10.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(60.dp)
                        .clip(CircleShape)
                        .background(BrandRed.copy(alpha = 0.94f))
                        .border(2.5.dp, PureWhite, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = stringResource(R.string.action_open_video),
                        tint = PureWhite,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }

            Column(modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 6.dp)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = PureWhite,
                    fontSize = 17.sp,
                    lineHeight = 22.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = R.drawable.breakingnews_plane_mark),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.height(13.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${TimeUtils.formatRelativeTime(item.publishedAtMillis)}  •  ${item.categoryName}",
                        color = PureWhite.copy(alpha = 0.78f),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onToggleBookmark) {
                        Icon(
                            imageVector = if (item.isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = stringResource(R.string.action_bookmark),
                            tint = if (item.isBookmarked) BrandRed else PureWhite
                        )
                    }
                    IconButton(onClick = onShare) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = stringResource(R.string.action_share),
                            tint = PureWhite
                        )
                    }
                }
            }
        }
    }
}

/**
 * Branded empty / error state with logo emblem and clear action button.
 */
@Composable
fun BrandedEmptyState(
    title: String,
    subtitle: String,
    primaryActionLabel: String? = null,
    onPrimaryAction: (() -> Unit)? = null,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null,
    isLoading: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        BrandLogoBadge(
            height = 46.dp,
            pillPaddingHorizontal = 14.dp,
            pillPaddingVertical = 8.dp,
            elevateBorder = true
        )

        Spacer(modifier = Modifier.height(18.dp))

        if (isLoading) {
            CircularProgressIndicator(
                color = BrandRed,
                strokeWidth = 3.dp,
                modifier = Modifier.size(34.dp)
            )
            Spacer(modifier = Modifier.height(14.dp))
        }

        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            fontFamily = OswaldFontFamily,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        if (primaryActionLabel != null && onPrimaryAction != null) {
            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = onPrimaryAction,
                colors = ButtonDefaults.buttonColors(
                    containerColor = BrandRed,
                    contentColor = PureWhite
                ),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                modifier = Modifier.testTag("empty_primary_button")
            ) {
                Text(
                    text = primaryActionLabel.uppercase(),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        if (secondaryActionLabel != null && onSecondaryAction != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                color = PitchBlack,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onSecondaryAction)
                    .testTag("empty_secondary_button")
            ) {
                Text(
                    text = secondaryActionLabel.uppercase(),
                    color = PureWhite,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                )
            }
        }
    }
}

/**
 * High-impact branded launch splash overlay displaying the full BreakingNews.lk logo.
 */
@Composable
fun BrandSplashOverlay(
    visible: Boolean,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        exit = fadeOut(animationSpec = tween(350)),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(PureWhite),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 28.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.breakingnews_logo),
                    contentDescription = stringResource(R.string.logo_content_description),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                )
                Spacer(modifier = Modifier.height(22.dp))
                Box(
                    modifier = Modifier
                        .width(140.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(PitchBlack)
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = stringResource(R.string.brand_tagline_si),
                    fontFamily = SinhalaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = BrandRed,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.status_auto_sync_hourly).uppercase(),
                    style = MaterialTheme.typography.labelLarge,
                    color = PitchBlack,
                    letterSpacing = 1.4.sp
                )
            }
        }
    }
}
