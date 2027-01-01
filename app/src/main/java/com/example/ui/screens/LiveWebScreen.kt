package com.example.ui.screens

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.net.Uri
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.ui.components.BrandedEmptyState
import com.example.ui.theme.BrandRed
import com.example.ui.theme.BrandRedCoral
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.NewsroomCharcoal
import com.example.ui.theme.PitchBlack
import com.example.ui.theme.PureWhite
import com.example.util.ShareHelper
import kotlinx.coroutines.delay

private const val HOUR_MILLIS = 60L * 60L * 1000L

private fun isBreakingNewsHost(rawUrl: String): Boolean {
    return try {
        val host = Uri.parse(rawUrl).host?.lowercase().orEmpty()
        host == "breakingnews.lk" || host.endsWith(".breakingnews.lk")
    } catch (_: Exception) {
        false
    }
}

private val TRANSLATE_GOOGLE_HOST_REGEX = Regex("^translate\\.google(\\.[a-z]{2,3}){1,2}$")

private fun isInAppAllowedHost(rawUrl: String): Boolean {
    return try {
        val host = Uri.parse(rawUrl).host?.lowercase().orEmpty()
        host == "breakingnews.lk" ||
            host.endsWith(".breakingnews.lk") ||
            TRANSLATE_GOOGLE_HOST_REGEX.matches(host) ||
            host.endsWith(".translate.google.com") ||
            host.endsWith(".translate.goog") ||
            host == "translate.googleapis.com" ||
            host == "translate-pa.googleapis.com" ||
            host == "gtranslate.io" ||
            host.endsWith(".gtranslate.io") ||
            host == "gtranslate.net" ||
            host.endsWith(".gtranslate.net") ||
            host == "weglot.com" ||
            host.endsWith(".weglot.com")
    } catch (_: Exception) {
        false
    }
}

private fun buildTranslatedUrl(currentUrl: String, targetLang: String, fallbackHomeUrl: String): String {
    val base = if (currentUrl.startsWith("https://") || currentUrl.startsWith("http://")) {
        currentUrl
    } else {
        fallbackHomeUrl
    }
    return try {
        val parsed = Uri.parse(base)
        val path = parsed.encodedPath.orEmpty().ifEmpty { "/" }
        val keptParams = mutableListOf<String>()
        parsed.queryParameterNames.forEach { key ->
            if (!key.startsWith("_x_tr_")) {
                parsed.getQueryParameters(key).forEach { value ->
                    keptParams.add("${Uri.encode(key)}=${Uri.encode(value)}")
                }
            }
        }
        if (targetLang == "si") {
            val query = if (keptParams.isNotEmpty()) "?${keptParams.joinToString("&")}" else ""
            "https://breakingnews.lk$path$query"
        } else {
            keptParams.add("_x_tr_sl=si")
            keptParams.add("_x_tr_tl=$targetLang")
            keptParams.add("_x_tr_hl=$targetLang")
            keptParams.add("_x_tr_pto=wapp")
            "https://breakingnews-lk.translate.goog$path?${keptParams.joinToString("&")}"
        }
    } catch (_: Exception) {
        if (targetLang == "si") {
            fallbackHomeUrl
        } else {
            "https://breakingnews-lk.translate.goog/?_x_tr_sl=si&_x_tr_tl=$targetLang&_x_tr_hl=$targetLang&_x_tr_pto=wapp"
        }
    }
}

private fun formatCountdown(remainingMs: Long): String {
    val totalSec = (remainingMs.coerceAtLeast(0L) / 1000L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return "%02d:%02d".format(mins, secs)
}

@SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
@Composable
fun LiveWebScreen(
    initialUrl: String = stringResource(R.string.source_live_url),
    hourlySyncEnabled: Boolean = true,
    notificationsEnabled: Boolean = true,
    onToggleHourlySync: (Boolean) -> Unit = {},
    onToggleNotifications: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onManualSync: () -> Unit = {},
    onAutoHourlyRefresh: () -> Unit = {},
    onSiteVerified: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var hasLoadError by remember { mutableStateOf(false) }
    var currentUrl by remember { mutableStateOf(initialUrl) }
    var selectedLang by remember { mutableStateOf("si") }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }
    var notifiedVerified by remember { mutableStateOf(false) }
    var nextRefreshAt by remember { mutableLongStateOf(System.currentTimeMillis() + HOUR_MILLIS) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    // Fullscreen HTML5 video state matching Electron's enter/leave-html-full-screen
    var fullscreenView by remember { mutableStateOf<View?>(null) }
    var fullscreenCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }

    val applyTranslation: (String) -> Unit = { lang ->
        selectedLang = lang
        nextRefreshAt = System.currentTimeMillis() + HOUR_MILLIS
        hasLoadError = false
        isLoading = true
        val target = buildTranslatedUrl(currentUrl, lang, initialUrl)
        currentUrl = target
        webViewRef?.loadUrl(target)
    }

    val triggerRefresh: (Boolean) -> Unit = { isAuto ->
        nextRefreshAt = System.currentTimeMillis() + HOUR_MILLIS
        hasLoadError = false
        isLoading = true
        val view = webViewRef
        if (view != null) {
            val activeUrl = view.url.orEmpty()
            if (activeUrl.startsWith("http")) {
                view.reload()
            } else {
                view.loadUrl(buildTranslatedUrl(initialUrl, selectedLang, initialUrl))
            }
        }
        if (isAuto) {
            onAutoHourlyRefresh()
        } else {
            onManualSync()
        }
    }

    val goHome: () -> Unit = {
        nextRefreshAt = System.currentTimeMillis() + HOUR_MILLIS
        hasLoadError = false
        isLoading = true
        val homeTarget = buildTranslatedUrl(initialUrl, selectedLang, initialUrl)
        currentUrl = homeTarget
        webViewRef?.loadUrl(homeTarget)
    }

    val scrollTop: () -> Unit = {
        webViewRef?.evaluateJavascript(
            "window.scrollTo({ top: 0, behavior: 'smooth' });",
            null
        )
    }

    val scrollDown: () -> Unit = {
        webViewRef?.evaluateJavascript(
            "window.scrollBy({ top: Math.round(window.innerHeight * 0.78), behavior: 'smooth' });",
            null
        )
    }

    // Live 1-second countdown matching desktop/main.js
    LaunchedEffect(hourlySyncEnabled) {
        if (hourlySyncEnabled) {
            nextRefreshAt = System.currentTimeMillis() + HOUR_MILLIS
        }
        while (true) {
            val current = System.currentTimeMillis()
            nowMillis = current
            if (hourlySyncEnabled && current >= nextRefreshAt) {
                triggerRefresh(true)
            }
            delay(1_000L)
        }
    }

    val exitFullscreen: () -> Unit = {
        fullscreenCallback?.onCustomViewHidden()
        fullscreenCallback = null
        fullscreenView = null
    }

    BackHandler(enabled = fullscreenView != null || canGoBack) {
        if (fullscreenView != null) {
            exitFullscreen()
        } else {
            webViewRef?.goBack()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            try {
                fullscreenCallback?.onCustomViewHidden()
                webViewRef?.stopLoading()
                webViewRef?.destroy()
            } catch (_: Exception) {
            }
            webViewRef = null
        }
    }

    val countdownText = if (hourlySyncEnabled) {
        formatCountdown(nextRefreshAt - nowMillis)
    } else {
        stringResource(R.string.exe_hourly_paused)
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(PitchBlack)
    ) {
        val isWide = maxWidth >= 760.dp

        Column(modifier = Modifier.fillMaxSize()) {
            // Pitch-black EXE-style top toolbar with 3dp red bottom accent border
            Surface(
                color = PitchBlack,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.statusBarsPadding()) {
                    if (isWide) {
                        WideDesktopToolbar(
                            canGoBack = canGoBack,
                            canGoForward = canGoForward,
                            hourlySyncEnabled = hourlySyncEnabled,
                            notificationsEnabled = notificationsEnabled,
                            countdownText = countdownText,
                            selectedLang = selectedLang,
                            onSelectLang = applyTranslation,
                            onHome = goHome,
                            onBack = { webViewRef?.goBack() },
                            onForward = { webViewRef?.goForward() },
                            onSync = { triggerRefresh(false) },
                            onScrollTop = scrollTop,
                            onScrollDown = scrollDown,
                            onToggleHourly = { onToggleHourlySync(!hourlySyncEnabled) },
                            onToggleNotifications = onToggleNotifications,
                            onOpenSettings = onOpenSettings,
                            onOpenExternal = { ShareHelper.openExternalUrl(context, currentUrl) }
                        )
                    } else {
                        CompactPhoneToolbar(
                            hourlySyncEnabled = hourlySyncEnabled,
                            countdownText = countdownText,
                            onHome = goHome,
                            onToggleHourly = { onToggleHourlySync(!hourlySyncEnabled) },
                            onSync = { triggerRefresh(false) },
                            onOpenSettings = onOpenSettings
                        )
                    }

                    // 3dp signature red border + animated coral loading bar (exact desktop/shell.html feel)
                    ExeLoadingBorder(isLoading = isLoading)
                }
            }

            // Full-bleed persistent live breakingnews.lk WebView
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(PureWhite)
                    .then(if (isWide) Modifier.navigationBarsPadding() else Modifier)
            ) {
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            isVerticalScrollBarEnabled = true
                            isHorizontalScrollBarEnabled = false
                            isNestedScrollingEnabled = true
                            overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS

                            setOnTouchListener { view, _ ->
                                view.parent?.requestDisallowInterceptTouchEvent(true)
                                false
                            }

                            // Chromebook & laptop keyboard shortcuts matching desktop/main.js
                            isFocusable = true
                            isFocusableInTouchMode = true
                            setOnKeyListener { view, keyCode, event ->
                                if (event.action != KeyEvent.ACTION_DOWN) return@setOnKeyListener false
                                when {
                                    keyCode == KeyEvent.KEYCODE_F5 ||
                                        (event.isCtrlPressed && keyCode == KeyEvent.KEYCODE_R) -> {
                                        triggerRefresh(false)
                                        true
                                    }
                                    event.isAltPressed && keyCode == KeyEvent.KEYCODE_DPAD_LEFT && canGoBack -> {
                                        (view as? WebView)?.goBack()
                                        true
                                    }
                                    event.isAltPressed && keyCode == KeyEvent.KEYCODE_DPAD_RIGHT && canGoForward -> {
                                        (view as? WebView)?.goForward()
                                        true
                                    }
                                    event.isCtrlPressed && keyCode == KeyEvent.KEYCODE_MOVE_HOME -> {
                                        scrollTop()
                                        true
                                    }
                                    else -> false
                                }
                            }

                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.databaseEnabled = true
                            settings.cacheMode = WebSettings.LOAD_DEFAULT
                            settings.mediaPlaybackRequiresUserGesture = false
                            settings.loadWithOverviewMode = true
                            settings.useWideViewPort = true
                            settings.setSupportZoom(true)
                            settings.builtInZoomControls = true
                            settings.displayZoomControls = false
                            // Strip '; wv' so Google Translate scripts treat this as standard mobile Chrome
                            settings.userAgentString = settings.userAgentString
                                .replace("; wv", "")
                                .replace(Regex("Version/\\d+\\.\\d+\\s*"), "")
                                .trim()

                            try {
                                CookieManager.getInstance().setAcceptCookie(true)
                                CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                            } catch (_: Exception) {
                            }

                            webChromeClient = object : WebChromeClient() {
                                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                    isLoading = newProgress < 100
                                }

                                override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                                    if (view == null) return
                                    fullscreenView = view
                                    fullscreenCallback = callback
                                }

                                override fun onHideCustomView() {
                                    fullscreenView = null
                                    fullscreenCallback = null
                                }
                            }

                            webViewClient = object : WebViewClient() {
                                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                    isLoading = true
                                    hasLoadError = false
                                    url?.let { currentUrl = it }
                                    canGoBack = view?.canGoBack() == true
                                    canGoForward = view?.canGoForward() == true
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    isLoading = false
                                    url?.let { currentUrl = it }
                                    canGoBack = view?.canGoBack() == true
                                    canGoForward = view?.canGoForward() == true
                                    val title = view?.title.orEmpty().lowercase()
                                    val verified = url != null &&
                                        isInAppAllowedHost(url) &&
                                        title.isNotBlank() &&
                                        !title.contains("one moment") &&
                                        !title.contains("just a moment")
                                    if (verified) {
                                        try {
                                            CookieManager.getInstance().flush()
                                        } catch (_: Exception) {
                                        }
                                        if (!notifiedVerified) {
                                            notifiedVerified = true
                                            onSiteVerified?.invoke()
                                        }
                                    }
                                }

                                override fun onReceivedError(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                    error: WebResourceError?
                                ) {
                                    if (request?.isForMainFrame == true) {
                                        isLoading = false
                                        hasLoadError = true
                                    }
                                }

                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): Boolean {
                                    // Never hijack embedded iframes (e.g., Google Translate widgets)
                                    if (request != null && !request.isForMainFrame) return false
                                    val target = request?.url?.toString().orEmpty()
                                    if (target.isBlank()) return false
                                    // Keep breakingnews.lk & translation services in-app; open other links externally
                                    return if ((target.startsWith("https://") || target.startsWith("http://")) && isInAppAllowedHost(target)) {
                                        false
                                    } else {
                                        ShareHelper.openExternalUrl(ctx, target)
                                        true
                                    }
                                }
                            }

                            loadUrl(initialUrl)
                            webViewRef = this
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )

                if (hasLoadError) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background),
                        contentAlignment = Alignment.Center
                    ) {
                        BrandedEmptyState(
                            title = stringResource(R.string.exe_offline_title),
                            subtitle = stringResource(R.string.exe_offline_subtitle),
                            primaryActionLabel = stringResource(R.string.exe_sync_button),
                            onPrimaryAction = { triggerRefresh(false) },
                            secondaryActionLabel = stringResource(R.string.action_open_browser),
                            onSecondaryAction = { ShareHelper.openExternalUrl(context, currentUrl) }
                        )
                    }
                }
            }

            // On phones, keep the EXE navigation buttons in a sleek pitch-black bottom dock for easy thumb reach
            if (!isWide) {
                Surface(
                    color = PitchBlack,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.navigationBarsPadding()) {
                        HorizontalDivider(thickness = 2.dp, color = BrandRed)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { webViewRef?.goBack() },
                                enabled = canGoBack,
                                modifier = Modifier.testTag("web_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = stringResource(R.string.action_back),
                                    tint = if (canGoBack) PureWhite else PureWhite.copy(alpha = 0.3f)
                                )
                            }

                            IconButton(
                                onClick = { webViewRef?.goForward() },
                                enabled = canGoForward,
                                modifier = Modifier.testTag("web_forward_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = stringResource(R.string.exe_forward),
                                    tint = if (canGoForward) PureWhite else PureWhite.copy(alpha = 0.3f)
                                )
                            }

                            IconButton(
                                onClick = goHome,
                                modifier = Modifier.testTag("web_home_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Home,
                                    contentDescription = stringResource(R.string.exe_home),
                                    tint = BrandRed
                                )
                            }

                            IconButton(
                                onClick = scrollTop,
                                modifier = Modifier.testTag("web_scroll_top_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.KeyboardArrowUp,
                                    contentDescription = stringResource(R.string.exe_top),
                                    tint = PureWhite
                                )
                            }

                            IconButton(
                                onClick = scrollDown,
                                modifier = Modifier.testTag("web_scroll_down_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.KeyboardArrowDown,
                                    contentDescription = stringResource(R.string.exe_down),
                                    tint = PureWhite
                                )
                            }

                            TranslateMenuButton(
                                selectedLang = selectedLang,
                                onSelectLang = applyTranslation
                            )

                            IconButton(
                                onClick = { ShareHelper.openExternalUrl(context, currentUrl) },
                                modifier = Modifier.testTag("web_external_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.OpenInBrowser,
                                    contentDescription = stringResource(R.string.action_open_browser),
                                    tint = PureWhite
                                )
                            }
                        }
                    }
                }
            }
        }

        // Fullscreen video overlay
        fullscreenView?.let { customView ->
            AndroidView(
                factory = { ctx ->
                    FrameLayout(ctx).apply {
                        setBackgroundColor(android.graphics.Color.BLACK)
                        (customView.parent as? ViewGroup)?.removeView(customView)
                        addView(
                            customView,
                            FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            )
        }
    }
}

@Composable
private fun CompactPhoneToolbar(
    hourlySyncEnabled: Boolean,
    countdownText: String,
    onHome: () -> Unit,
    onToggleHourly: () -> Unit,
    onSync: () -> Unit,
    onOpenSettings: () -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val ultraNarrow = maxWidth < 340.dp
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .padding(start = if (ultraNarrow) 6.dp else 10.dp, end = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (ultraNarrow) 3.dp else 6.dp)
        ) {
            ExeLogoPill(
                onClick = onHome,
                logoHeight = if (ultraNarrow) 18.dp else 22.dp,
                modifier = Modifier.testTag("exe_logo_home_button")
            )

            Spacer(modifier = Modifier.weight(1f))

        ExeSyncPill(
            hourlySyncEnabled = hourlySyncEnabled,
            label = countdownText,
            onClick = onToggleHourly,
            modifier = Modifier.testTag("exe_hourly_pill")
        )

        Surface(
            shape = RoundedCornerShape(8.dp),
            color = BrandRed,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onSync)
                .testTag("web_refresh_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = stringResource(R.string.action_refresh),
                    tint = PureWhite,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.testTag("masthead_settings_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = stringResource(R.string.action_settings),
                    tint = PureWhite
                )
            }
        }
    }
}

@Composable
private fun TranslateMenuButton(
    selectedLang: String,
    onSelectLang: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val active = selectedLang != "si"
    Box {
        IconButton(
            onClick = { expanded = true },
            modifier = Modifier.testTag("web_translate_button")
        ) {
            Icon(
                imageVector = Icons.Filled.Translate,
                contentDescription = "Translate page",
                tint = if (active) BrandRedCoral else PureWhite
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            DropdownMenuItem(
                text = { Text(if (selectedLang == "si") "✓ සිංහල (Original)" else "සිංහල (Original)") },
                onClick = {
                    expanded = false
                    onSelectLang("si")
                }
            )
            DropdownMenuItem(
                text = { Text(if (selectedLang == "en") "✓ English" else "English") },
                onClick = {
                    expanded = false
                    onSelectLang("en")
                }
            )
            DropdownMenuItem(
                text = { Text(if (selectedLang == "ta") "✓ தமிழ் (Tamil)" else "தமிழ் (Tamil)") },
                onClick = {
                    expanded = false
                    onSelectLang("ta")
                }
            )
        }
    }
}

@Composable
private fun WideDesktopToolbar(
    canGoBack: Boolean,
    canGoForward: Boolean,
    hourlySyncEnabled: Boolean,
    notificationsEnabled: Boolean,
    countdownText: String,
    selectedLang: String,
    onSelectLang: (String) -> Unit,
    onHome: () -> Unit,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onSync: () -> Unit,
    onScrollTop: () -> Unit,
    onScrollDown: () -> Unit,
    onToggleHourly: () -> Unit,
    onToggleNotifications: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenExternal: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(60.dp)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        ExeLogoPill(
            onClick = onHome,
            logoHeight = 26.dp,
            modifier = Modifier.testTag("exe_logo_home_button")
        )

        IconButton(
            onClick = onBack,
            enabled = canGoBack,
            modifier = Modifier.testTag("web_back_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.action_back),
                tint = if (canGoBack) PureWhite else PureWhite.copy(alpha = 0.35f)
            )
        }

        IconButton(
            onClick = onForward,
            enabled = canGoForward,
            modifier = Modifier.testTag("web_forward_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = stringResource(R.string.exe_forward),
                tint = if (canGoForward) PureWhite else PureWhite.copy(alpha = 0.35f)
            )
        }

        Button(
            onClick = onSync,
            shape = RoundedCornerShape(6.dp),
            colors = ButtonDefaults.buttonColors(containerColor = BrandRed, contentColor = PureWhite),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            modifier = Modifier.testTag("web_refresh_button")
        ) {
            Icon(
                imageVector = Icons.Filled.Refresh,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = stringResource(R.string.exe_sync_button),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }

        ExeOutlineButton(
            label = stringResource(R.string.exe_top),
            icon = Icons.Filled.KeyboardArrowUp,
            onClick = onScrollTop,
            modifier = Modifier.testTag("web_scroll_top_button")
        )

        ExeOutlineButton(
            label = stringResource(R.string.exe_down),
            icon = Icons.Filled.KeyboardArrowDown,
            onClick = onScrollDown,
            modifier = Modifier.testTag("web_scroll_down_button")
        )

        Spacer(modifier = Modifier.weight(1f))

        ExeSyncPill(
            hourlySyncEnabled = hourlySyncEnabled,
            label = if (hourlySyncEnabled) {
                "${stringResource(R.string.exe_next_sync_prefix)} $countdownText"
            } else {
                stringResource(R.string.exe_hourly_paused)
            },
            onClick = onToggleHourly,
            modifier = Modifier.testTag("exe_hourly_pill")
        )

        TranslateMenuButton(
            selectedLang = selectedLang,
            onSelectLang = onSelectLang
        )

        IconButton(
            onClick = onToggleNotifications,
            modifier = Modifier.testTag("exe_notifications_button")
        ) {
            Icon(
                imageVector = if (notificationsEnabled) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsOff,
                contentDescription = stringResource(R.string.exe_notifications_toggle),
                tint = if (notificationsEnabled) BrandRed else PureWhite.copy(alpha = 0.6f)
            )
        }

        IconButton(
            onClick = onOpenSettings,
            modifier = Modifier.testTag("masthead_settings_button")
        ) {
            Icon(
                imageVector = Icons.Filled.Settings,
                contentDescription = stringResource(R.string.action_settings),
                tint = PureWhite
            )
        }

        IconButton(
            onClick = onOpenExternal,
            modifier = Modifier.testTag("web_external_button")
        ) {
            Icon(
                imageVector = Icons.Filled.OpenInBrowser,
                contentDescription = stringResource(R.string.action_open_browser),
                tint = PureWhite
            )
        }
    }
}

@Composable
private fun ExeLogoPill(
    onClick: () -> Unit,
    logoHeight: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier
) {
    Surface(
        color = PureWhite,
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.5.dp, BrandRed),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
    ) {
        Image(
            painter = painterResource(id = R.drawable.breakingnews_logo),
            contentDescription = stringResource(R.string.logo_content_description),
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .padding(horizontal = 8.dp, vertical = 4.dp)
                .height(logoHeight)
        )
    }
}

@Composable
private fun ExeOutlineButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = NewsroomCharcoal,
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, DarkBorder),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = PureWhite,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                color = PureWhite,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ExeSyncPill(
    hourlySyncEnabled: Boolean,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dotAlpha = if (hourlySyncEnabled) {
        val infinite = rememberInfiniteTransition(label = "exe_sync_dot")
        infinite.animateFloat(
            initialValue = 1f,
            targetValue = 0.28f,
            animationSpec = infiniteRepeatable(
                animation = tween(800, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "dot_alpha"
        ).value
    } else {
        1f
    }

    Surface(
        color = NewsroomCharcoal,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, DarkBorder),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .alpha(dotAlpha)
                    .clip(CircleShape)
                    .background(if (hourlySyncEnabled) BrandRed else Color.Gray)
            )
            Text(
                text = label,
                color = PureWhite,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.3.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ExeLoadingBorder(isLoading: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(3.dp)
            .background(BrandRed)
    ) {
        if (isLoading) {
            val infinite = rememberInfiniteTransition(label = "exe_loading_bar")
            val progress by infinite.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(1100, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "bar_offset"
            )
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val barWidth = maxWidth * 0.35f
                val offsetX = (maxWidth + barWidth) * progress - barWidth
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(barWidth)
                        .graphicsLayer { translationX = offsetX.toPx() }
                        .background(BrandRedCoral)
                )
            }
        }
    }
}
