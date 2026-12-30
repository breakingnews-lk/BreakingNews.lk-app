package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.local.SyncLogEntity
import com.example.ui.NewsUiState
import com.example.ui.components.BrandLogoBadge
import com.example.ui.theme.BrandRed
import com.example.ui.theme.PitchBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SinhalaFontFamily
import com.example.util.ShareHelper
import com.example.util.TimeUtils

@Composable
fun SettingsScreen(
    uiState: NewsUiState,
    onBack: () -> Unit,
    onToggleHourlySync: (Boolean) -> Unit,
    onToggleWifiOnly: (Boolean) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onToggleDarkMode: (Boolean) -> Unit,
    onSyncNow: () -> Unit,
    onClearCache: () -> Unit,
    onSaveDownloadLinks: (apkUrl: String, exeUrl: String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var showLinksDialog by remember { mutableStateOf(false) }

    var hasNotificationPermission by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted
        onToggleNotifications(granted)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
    ) {
        Surface(color = PitchBlack, shadowElevation = 4.dp) {
            Column(modifier = Modifier.statusBarsPadding()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                            tint = PureWhite
                        )
                    }
                    Text(
                        text = stringResource(R.string.settings_title).uppercase(),
                        style = MaterialTheme.typography.headlineMedium,
                        color = PureWhite,
                        fontSize = 19.sp,
                        modifier = Modifier.weight(1f)
                    )
                    BrandLogoBadge(
                        height = 20.dp,
                        pillPaddingHorizontal = 6.dp,
                        pillPaddingVertical = 2.dp,
                        modifier = Modifier.padding(end = 10.dp)
                    )
                }
                HorizontalDivider(thickness = 3.dp, color = BrandRed)
            }
        }

        val listState = rememberLazyListState()
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                state = listState,
                userScrollEnabled = true,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 840.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
            // Brand Identity Hero Card
            item(key = "brand_hero") {
                Surface(
                    color = PureWhite,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(2.dp, BrandRed),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.breakingnews_logo),
                            contentDescription = stringResource(R.string.logo_content_description),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(72.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.brand_tagline_si),
                            fontFamily = SinhalaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = PitchBlack,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Official hourly sync engine connected to breakingnews.lk",
                            style = MaterialTheme.typography.bodySmall,
                            color = BrandRed,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // Hourly Sync Status Summary
            item(key = "sync_stats") {
                Surface(
                    color = PitchBlack,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = stringResource(R.string.settings_sync_health).uppercase(),
                            style = MaterialTheme.typography.labelLarge,
                            color = BrandRed,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth()) {
                            StatCell(
                                label = stringResource(R.string.settings_cached_items),
                                value = uiState.totalCount.toString(),
                                modifier = Modifier.weight(1f)
                            )
                            StatCell(
                                label = stringResource(R.string.settings_cached_videos),
                                value = uiState.videoCount.toString(),
                                modifier = Modifier.weight(1f)
                            )
                            StatCell(
                                label = stringResource(R.string.settings_next_sync),
                                value = TimeUtils.formatNextHourlySync(
                                    uiState.preferences.lastSyncTimeMillis,
                                    uiState.preferences.hourlySyncEnabled
                                ),
                                modifier = Modifier.weight(1.2f)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = PureWhite.copy(alpha = 0.14f))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Last synced: ${TimeUtils.formatShortDate(uiState.preferences.lastSyncTimeMillis)}  •  Method: ${uiState.preferences.lastSyncSource.ifBlank { "WP REST / RSS / Web" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = PureWhite.copy(alpha = 0.8f)
                        )
                    }
                }
            }

            // Toggles
            item(key = "toggle_hourly") {
                SettingToggleCard(
                    icon = Icons.Filled.Schedule,
                    title = stringResource(R.string.settings_hourly_title),
                    subtitle = stringResource(R.string.settings_hourly_subtitle),
                    checked = uiState.preferences.hourlySyncEnabled,
                    onCheckedChange = onToggleHourlySync,
                    testTag = "toggle_hourly_sync"
                )
            }

            item(key = "toggle_wifi") {
                SettingToggleCard(
                    icon = Icons.Filled.Wifi,
                    title = stringResource(R.string.settings_wifi_only_title),
                    subtitle = stringResource(R.string.settings_wifi_only_subtitle),
                    checked = uiState.preferences.wifiOnlySync,
                    onCheckedChange = onToggleWifiOnly,
                    testTag = "toggle_wifi_only"
                )
            }

            item(key = "toggle_notifications") {
                SettingToggleCard(
                    icon = Icons.Filled.NotificationsActive,
                    title = stringResource(R.string.settings_notifications_title),
                    subtitle = if (hasNotificationPermission) {
                        stringResource(R.string.settings_notifications_subtitle)
                    } else {
                        stringResource(R.string.settings_permission_hint)
                    },
                    checked = uiState.preferences.notificationsEnabled && hasNotificationPermission,
                    onCheckedChange = { enable ->
                        if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            onToggleNotifications(enable)
                        }
                    },
                    testTag = "toggle_notifications"
                )
            }

            item(key = "toggle_dark") {
                SettingToggleCard(
                    icon = Icons.Filled.DarkMode,
                    title = stringResource(R.string.settings_dark_mode_title),
                    subtitle = stringResource(R.string.settings_dark_mode_subtitle),
                    checked = uiState.preferences.darkModeEnabled,
                    onCheckedChange = onToggleDarkMode,
                    testTag = "toggle_dark_mode"
                )
            }

            // App Downloads (APK & EXE) Card
            item(key = "app_downloads") {
                AppDownloadsCard(
                    apkUrl = uiState.preferences.apkDownloadUrl,
                    exeUrl = uiState.preferences.exeDownloadUrl,
                    onEditLinks = { showLinksDialog = true },
                    onTestLink = { url -> ShareHelper.openExternalUrl(context, url) },
                    onCopyLink = { label, url ->
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText(label, url))
                        Toast.makeText(context, "$label copied", Toast.LENGTH_SHORT).show()
                    },
                    onShareLink = { label, url ->
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, "$label — BreakingNews.lk\n$url")
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Share $label"))
                    }
                )
            }

            // Action Buttons
            item(key = "actions_row") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onSyncNow,
                        enabled = !uiState.isSyncing,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrandRed,
                            contentColor = PureWhite
                        ),
                        contentPadding = PaddingValues(vertical = 13.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_sync_now_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (uiState.isSyncing) "REFRESHING…" else "REFRESH NOW",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    OutlinedButton(
                        onClick = onClearCache,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        contentPadding = PaddingValues(vertical = 13.dp),
                        modifier = Modifier
                            .weight(0.9f)
                            .testTag("settings_clear_cache_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "CLEAR CACHE",
                            color = MaterialTheme.colorScheme.onBackground,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            // Hourly Sync Logs
            item(key = "logs_header") {
                Text(
                    text = stringResource(R.string.settings_sync_logs).uppercase(),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            if (uiState.syncLogs.isEmpty()) {
                item(key = "logs_empty") {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No hourly refresh records yet. Tap Refresh Now to run your first check.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            } else {
                items(uiState.syncLogs, key = { it.id }) { log ->
                    SyncLogRow(log = log)
                }
            }
        }
        }
    }

    if (showLinksDialog) {
        EditDownloadLinksDialog(
            initialApkUrl = uiState.preferences.apkDownloadUrl,
            initialExeUrl = uiState.preferences.exeDownloadUrl,
            onDismiss = { showLinksDialog = false },
            onSave = { apk, exe ->
                onSaveDownloadLinks(apk, exe)
                showLinksDialog = false
            }
        )
    }
}

@Composable
private fun StatCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            color = PureWhite,
            fontSize = 20.sp
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = PureWhite.copy(alpha = 0.72f),
            fontSize = 11.sp
        )
    }
}

@Composable
private fun SettingToggleCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) BrandRed else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = PureWhite,
                    checkedTrackColor = BrandRed,
                    uncheckedThumbColor = PureWhite,
                    uncheckedTrackColor = PitchBlack.copy(alpha = 0.35f)
                ),
                modifier = Modifier.testTag(testTag)
            )
        }
    }
}

@Composable
private fun SyncLogRow(log: SyncLogEntity) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = if (log.success) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
                contentDescription = null,
                tint = if (log.success) BrandRed else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = log.trigger.replace("_", " "),
                        style = MaterialTheme.typography.labelLarge,
                        fontSize = 11.sp,
                        color = if (log.success) BrandRed else MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = TimeUtils.formatShortDate(log.timestampMillis),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = log.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun AppDownloadsCard(
    apkUrl: String,
    exeUrl: String,
    onEditLinks: () -> Unit,
    onTestLink: (String) -> Unit,
    onCopyLink: (String, String) -> Unit,
    onShareLink: (String, String) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.5.dp, BrandRed),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.Download,
                    contentDescription = null,
                    tint = BrandRed,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.settings_downloads_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = onEditLinks,
                    border = BorderStroke(1.dp, BrandRed),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("downloads_edit_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = null,
                        tint = BrandRed,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.settings_downloads_edit),
                        color = BrandRed,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }

            Text(
                text = stringResource(R.string.settings_downloads_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            DownloadLinkRow(
                label = stringResource(R.string.settings_downloads_apk_label),
                url = apkUrl,
                badgeText = "APK",
                testTagPrefix = "apk_link",
                onTest = { onTestLink(apkUrl) },
                onCopy = { onCopyLink("Android APK Link", apkUrl) },
                onShare = { onShareLink("BreakingNews.lk Android App (.apk)", apkUrl) }
            )

            DownloadLinkRow(
                label = stringResource(R.string.settings_downloads_exe_label),
                url = exeUrl,
                badgeText = "EXE",
                testTagPrefix = "exe_link",
                onTest = { onTestLink(exeUrl) },
                onCopy = { onCopyLink("Windows EXE Link", exeUrl) },
                onShare = { onShareLink("BreakingNews.lk Windows App (.exe)", exeUrl) }
            )
        }
    }
}

@Composable
private fun DownloadLinkRow(
    label: String,
    url: String,
    badgeText: String,
    testTagPrefix: String,
    onTest: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit
) {
    val configured = url.isNotBlank()
    Surface(
        color = MaterialTheme.colorScheme.background,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = if (badgeText == "APK") BrandRed else PitchBlack,
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = badgeText,
                        color = PureWhite,
                        style = MaterialTheme.typography.labelLarge,
                        fontSize = 10.sp,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            Text(
                text = if (configured) url else stringResource(R.string.settings_downloads_not_set),
                style = MaterialTheme.typography.bodySmall,
                color = if (configured) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2
            )

            if (configured) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onTest,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrandRed,
                            contentColor = PureWhite
                        ),
                        contentPadding = PaddingValues(vertical = 8.dp, horizontal = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("${testTagPrefix}_test_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.OpenInBrowser,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.settings_downloads_test), style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = onCopy,
                        contentPadding = PaddingValues(vertical = 8.dp, horizontal = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("${testTagPrefix}_copy_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.settings_downloads_copy), style = MaterialTheme.typography.labelMedium)
                    }
                    IconButton(
                        onClick = onShare,
                        modifier = Modifier.testTag("${testTagPrefix}_share_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = stringResource(R.string.settings_downloads_share),
                            tint = BrandRed
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EditDownloadLinksDialog(
    initialApkUrl: String,
    initialExeUrl: String,
    onDismiss: () -> Unit,
    onSave: (apkUrl: String, exeUrl: String) -> Unit
) {
    var apkInput by remember { mutableStateOf(initialApkUrl) }
    var exeInput by remember { mutableStateOf(initialExeUrl) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Set APK & EXE Links",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Paste your HTTPS direct-download links from GitHub Releases or breakingnews.lk.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = apkInput,
                    onValueChange = {
                        apkInput = it
                        errorMessage = null
                    },
                    label = { Text(stringResource(R.string.settings_downloads_apk_label), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    placeholder = { Text("https://.../app.apk", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BrandRed,
                        focusedLabelColor = BrandRed
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_apk_url_input")
                )
                OutlinedTextField(
                    value = exeInput,
                    onValueChange = {
                        exeInput = it
                        errorMessage = null
                    },
                    label = { Text(stringResource(R.string.settings_downloads_exe_label), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    placeholder = { Text("https://.../app.exe", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BrandRed,
                        focusedLabelColor = BrandRed
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_exe_url_input")
                )
                if (errorMessage != null) {
                    Text(
                        text = errorMessage.orEmpty(),
                        color = BrandRed,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val apk = apkInput.trim()
                    val exe = exeInput.trim()
                    val invalidApk = apk.isNotEmpty() && !apk.startsWith("https://")
                    val invalidExe = exe.isNotEmpty() && !exe.startsWith("https://")
                    if (invalidApk || invalidExe) {
                        errorMessage = "Please enter valid https:// links (or leave blank)."
                    } else {
                        onSave(apk, exe)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = BrandRed, contentColor = PureWhite),
                modifier = Modifier.testTag("dialog_save_links_button")
            ) {
                Text("SAVE")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCEL")
            }
        }
    )
}
