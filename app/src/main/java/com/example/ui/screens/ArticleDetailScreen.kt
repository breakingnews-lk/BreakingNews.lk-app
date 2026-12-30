package com.example.ui.screens

import android.annotation.SuppressLint
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.data.local.NewsItemEntity
import com.example.ui.components.BrandLogoBadge
import com.example.ui.components.BrandWatermarkBadge
import com.example.ui.components.BrandedMediaImage
import com.example.ui.theme.BrandRed
import com.example.ui.theme.BrandRedCoral
import com.example.ui.theme.PitchBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SinhalaFontFamily
import com.example.util.ShareHelper
import com.example.util.TimeUtils

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun ArticleDetailScreen(
    item: NewsItemEntity?,
    onBack: () -> Unit,
    onToggleBookmark: (NewsItemEntity) -> Unit,
    onShare: (NewsItemEntity) -> Unit,
    onCreateAiCover: ((NewsItemEntity) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
    ) {
        // Branded top bar
        Surface(
            color = PitchBlack,
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.statusBarsPadding()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("article_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                            tint = PureWhite
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    BrandLogoBadge(
                        height = 24.dp,
                        pillPaddingHorizontal = 8.dp,
                        pillPaddingVertical = 3.dp
                    )

                    Spacer(modifier = Modifier.weight(1f))

                    if (item != null) {
                        IconButton(
                            onClick = { onToggleBookmark(item) },
                            modifier = Modifier.testTag("article_bookmark_button")
                        ) {
                            Icon(
                                imageVector = if (item.isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = stringResource(R.string.action_bookmark),
                                tint = if (item.isBookmarked) BrandRed else PureWhite
                            )
                        }
                        IconButton(
                            onClick = { onShare(item) },
                            modifier = Modifier.testTag("article_share_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = stringResource(R.string.action_share),
                                tint = PureWhite
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.width(48.dp))
                    }
                }
                HorizontalDivider(thickness = 3.dp, color = BrandRed)
            }
        }

        if (item == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "Story not found in cache.",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            return@Column
        }

        val hasEmbedVideo = !item.videoEmbedUrl.isNullOrBlank() || !item.videoUrl.isNullOrBlank()

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 840.dp)
                    .verticalScroll(rememberScrollState())
            ) {
            if (hasEmbedVideo) {
                EmbeddedVideoSection(
                    embedUrl = item.videoEmbedUrl ?: item.videoUrl.orEmpty(),
                    externalVideoUrl = item.videoUrl ?: item.link,
                    thumbnailUrl = item.imageUrl,
                    title = item.title
                )
            } else {
                BrandedMediaImage(
                    imageUrl = item.imageUrl,
                    contentDescription = item.title,
                    showWatermark = true,
                    watermarkHeight = 22.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 10f)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 18.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (item.isBreaking) {
                        Surface(color = BrandRed, shape = RoundedCornerShape(4.dp)) {
                            Text(
                                text = stringResource(R.string.badge_breaking),
                                color = PureWhite,
                                style = MaterialTheme.typography.labelLarge,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Surface(color = PitchBlack, shape = RoundedCornerShape(4.dp)) {
                        Text(
                            text = item.categoryName.uppercase(),
                            color = PureWhite,
                            style = MaterialTheme.typography.labelLarge,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }

                    if (hasEmbedVideo) {
                        Surface(
                            color = BrandRed.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.article_video_attached).uppercase(),
                                color = BrandRed,
                                style = MaterialTheme.typography.labelLarge,
                                fontSize = 10.sp,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = item.title,
                    style = MaterialTheme.typography.headlineLarge,
                    fontFamily = MaterialTheme.typography.titleLarge.fontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 23.sp,
                    lineHeight = 31.sp,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Byline & verified sync bar
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.breakingnews_plane_mark),
                            contentDescription = stringResource(R.string.plane_mark_content_description),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.height(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.authorName,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${TimeUtils.formatShortDate(item.publishedAtMillis)}  •  ${item.sourceMethod}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            color = BrandRed.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(5.dp)
                        ) {
                            Text(
                                text = "VERIFIED",
                                color = BrandRed,
                                style = MaterialTheme.typography.labelLarge,
                                fontSize = 10.sp,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                val paragraphs = remember(item.plainContent, item.excerpt) {
                    val base = item.plainContent.ifBlank { item.excerpt }
                    base.split("\n\n").map { it.trim() }.filter { it.isNotBlank() }
                }

                paragraphs.forEach { para ->
                    Text(
                        text = para,
                        style = MaterialTheme.typography.bodyLarge,
                        fontSize = 16.sp,
                        lineHeight = 27.sp,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(bottom = 14.dp)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { ShareHelper.openExternalUrl(context, item.link) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrandRed,
                            contentColor = PureWhite
                        ),
                        contentPadding = PaddingValues(vertical = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("article_open_original_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.OpenInBrowser,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "ORIGINAL POST",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    OutlinedButton(
                        onClick = { onShare(item) },
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.onBackground),
                        contentPadding = PaddingValues(vertical = 12.dp),
                        modifier = Modifier
                            .weight(0.7f)
                            .testTag("article_share_cta_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "SHARE",
                            color = MaterialTheme.colorScheme.onBackground,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                if (onCreateAiCover != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = { onCreateAiCover(item) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PitchBlack,
                            contentColor = PureWhite
                        ),
                        border = BorderStroke(1.dp, BrandRed),
                        contentPadding = PaddingValues(vertical = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("article_ai_cover_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = BrandRedCoral,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.action_ai_cover) + " — GENERATE 16:9 POST IMAGE",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Footer Stamp Card
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = PitchBlack,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, BrandRed)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        BrandLogoBadge(
                            height = 30.dp,
                            pillPaddingHorizontal = 10.dp,
                            pillPaddingVertical = 5.dp
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = stringResource(R.string.brand_tagline_si),
                            fontFamily = SinhalaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = PureWhite,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = stringResource(R.string.article_republished_badge),
                            style = MaterialTheme.typography.bodySmall,
                            color = BrandRedCoral,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun EmbeddedVideoSection(
    embedUrl: String,
    externalVideoUrl: String,
    thumbnailUrl: String?,
    title: String
) {
    val context = LocalContext.current
    var playInline by remember { mutableStateOf(true) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            try {
                webViewRef?.stopLoading()
                webViewRef?.destroy()
            } catch (_: Exception) {
            }
            webViewRef = null
        }
    }

    Column {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(PitchBlack)
        ) {
            if (playInline && embedUrl.startsWith("https://")) {
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.mediaPlaybackRequiresUserGesture = false
                            settings.loadWithOverviewMode = true
                            settings.useWideViewPort = true
                            webChromeClient = WebChromeClient()
                            webViewClient = WebViewClient()
                            loadUrl(embedUrl)
                            webViewRef = this
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                BrandedMediaImage(
                    imageUrl = thumbnailUrl,
                    contentDescription = title,
                    showWatermark = false,
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable { playInline = true }
                )
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = stringResource(R.string.action_open_video),
                    tint = PureWhite,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(64.dp)
                )
            }

            BrandWatermarkBadge(
                logoHeight = 18.dp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(PitchBlack)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "VIDEO PLAYER  •  breakingnews.lk",
                style = MaterialTheme.typography.labelLarge,
                fontSize = 10.sp,
                color = PureWhite.copy(alpha = 0.8f),
                modifier = Modifier.weight(1f)
            )
            Surface(
                color = BrandRed,
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier.clickable {
                    ShareHelper.openExternalUrl(context, externalVideoUrl)
                }
            ) {
                Text(
                    text = stringResource(R.string.video_fallback_label).uppercase(),
                    color = PureWhite,
                    style = MaterialTheme.typography.labelLarge,
                    fontSize = 10.sp,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}
