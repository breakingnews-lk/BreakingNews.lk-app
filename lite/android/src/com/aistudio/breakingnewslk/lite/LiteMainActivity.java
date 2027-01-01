package com.aistudio.breakingnewslk.lite;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.webkit.CookieManager;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Locale;

public class LiteMainActivity extends Activity {

    private static final String HOME_URL = "https://breakingnews.lk/";
    private static final int REFRESH_INTERVAL_SECONDS = 3600;

    private static final int COLOR_BLACK = 0xFF0A0A0A;
    private static final int COLOR_SURFACE = 0xFF1A1A1A;
    private static final int COLOR_BORDER = 0xFF2E2E2E;
    private static final int COLOR_RED = 0xFFE02204;
    private static final int COLOR_CORAL = 0xFFF16648;
    private static final int COLOR_WHITE = 0xFFFFFFFF;
    private static final int COLOR_MUTED = 0xFFCCCCCC;
    private static final int COLOR_GRAY = 0xFF777777;

    private LinearLayout rootLayout;
    private LinearLayout toolbar;
    private ProgressBar progressBar;
    private FrameLayout contentFrame;
    private WebView webView;
    private LinearLayout errorOverlay;
    private FrameLayout fullscreenContainer;
    private View customVideoView;
    private WebChromeClient.CustomViewCallback customViewCallback;

    private TextView brandBtn;
    private TextView refreshBtn;
    private TextView langBtn;
    private TextView timerText;
    private View timerDot;
    private TextView backBtn;
    private TextView forwardBtn;
    private String selectedLang = "si";

    private final Handler handler = new Handler(Looper.getMainLooper());
    private int secondsLeft = REFRESH_INTERVAL_SECONDS;
    private boolean timerPaused = false;
    private boolean mainFrameError = false;

    private final Runnable tickRunnable = new Runnable() {
        @Override
        public void run() {
            if (!timerPaused) {
                secondsLeft--;
                if (secondsLeft <= 0) {
                    secondsLeft = REFRESH_INTERVAL_SECONDS;
                    refreshPage();
                }
                updateTimerUi();
            }
            handler.postDelayed(this, 1000L);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Window window = getWindow();
        if (window != null) {
            window.setStatusBarColor(COLOR_BLACK);
            window.setNavigationBarColor(COLOR_BLACK);
            window.getDecorView().setBackgroundColor(COLOR_BLACK);
        }

        buildUi();
        setupWebView();
        setContentView(rootLayout);
        applySystemBarInsets();

        if (savedInstanceState != null) {
            webView.restoreState(savedInstanceState);
        } else {
            webView.loadUrl(HOME_URL);
        }

        updateTimerUi();
        handler.postDelayed(tickRunnable, 1000L);
    }

    private void buildUi() {
        rootLayout = new LinearLayout(this);
        rootLayout.setOrientation(LinearLayout.VERTICAL);
        rootLayout.setBackgroundColor(COLOR_BLACK);

        // Top toolbar
        toolbar = new LinearLayout(this);
        toolbar.setOrientation(LinearLayout.HORIZONTAL);
        toolbar.setGravity(Gravity.CENTER_VERTICAL);
        toolbar.setBackgroundColor(COLOR_BLACK);
        toolbar.setPadding(dp(8), dp(6), dp(8), dp(6));

        boolean wide = getResources().getConfiguration().screenWidthDp >= 560;
        boolean compact = getResources().getConfiguration().screenWidthDp < 400;

        // Brand home pill
        brandBtn = new TextView(this);
        brandBtn.setText(wide ? "BreakingNews.lk" : "BN.lk");
        brandBtn.setTextColor(COLOR_BLACK);
        brandBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, wide ? 14 : 12);
        brandBtn.setTypeface(Typeface.DEFAULT_BOLD);
        brandBtn.setSingleLine(true);
        brandBtn.setGravity(Gravity.CENTER);
        brandBtn.setMinimumHeight(dp(48));
        brandBtn.setPadding(dp(10), dp(6), dp(10), dp(6));
        brandBtn.setBackground(roundRect(COLOR_WHITE, COLOR_RED, dp(2), dp(6)));
        brandBtn.setContentDescription("BreakingNews.lk Home");
        brandBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                goHome();
            }
        });
        toolbar.addView(brandBtn, marginEnd(dp(4)));

        // Back button
        backBtn = makeIconButton("\u25C0", "Back");
        backBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (webView != null && webView.canGoBack()) {
                    webView.goBack();
                }
            }
        });
        toolbar.addView(backBtn, marginEnd(dp(4)));

        // Forward button
        forwardBtn = makeIconButton("\u25B6", "Forward");
        forwardBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (webView != null && webView.canGoForward()) {
                    webView.goForward();
                }
            }
        });
        toolbar.addView(forwardBtn, marginEnd(dp(4)));

        // REFRESH button
        refreshBtn = new TextView(this);
        refreshBtn.setText(compact ? "\u21BB" : "\u21BB REFRESH");
        refreshBtn.setTextColor(COLOR_WHITE);
        refreshBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, compact ? 15 : 12);
        refreshBtn.setTypeface(Typeface.DEFAULT_BOLD);
        refreshBtn.setSingleLine(true);
        refreshBtn.setGravity(Gravity.CENTER);
        refreshBtn.setMinimumWidth(dp(48));
        refreshBtn.setMinimumHeight(dp(48));
        refreshBtn.setPadding(dp(compact ? 10 : 12), dp(6), dp(compact ? 10 : 12), dp(6));
        refreshBtn.setBackground(roundRect(COLOR_RED, COLOR_RED, 0, dp(6)));
        refreshBtn.setContentDescription("Refresh page");
        refreshBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                refreshPage();
            }
        });
        toolbar.addView(refreshBtn, marginEnd(dp(4)));

        // Language / Translate cycle button (සිං -> EN -> த)
        langBtn = new TextView(this);
        langBtn.setText("\u0DC3\u0DD2\u0D82");
        langBtn.setTextColor(COLOR_WHITE);
        langBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        langBtn.setTypeface(Typeface.DEFAULT_BOLD);
        langBtn.setSingleLine(true);
        langBtn.setGravity(Gravity.CENTER);
        langBtn.setMinimumWidth(dp(48));
        langBtn.setMinimumHeight(dp(48));
        langBtn.setPadding(dp(8), dp(6), dp(8), dp(6));
        langBtn.setBackground(roundRect(COLOR_SURFACE, COLOR_BORDER, dp(1), dp(6)));
        langBtn.setContentDescription("Switch language: Sinhala, English, Tamil");
        langBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                cycleLanguage();
            }
        });
        toolbar.addView(langBtn, marginEnd(dp(4)));

        // Spacer
        View spacer = new View(this);
        toolbar.addView(spacer, new LinearLayout.LayoutParams(0, 1, 1f));

        // Countdown pill
        LinearLayout timerPill = new LinearLayout(this);
        timerPill.setOrientation(LinearLayout.HORIZONTAL);
        timerPill.setGravity(Gravity.CENTER_VERTICAL);
        timerPill.setMinimumHeight(dp(48));
        timerPill.setPadding(dp(10), dp(6), dp(10), dp(6));
        timerPill.setBackground(roundRect(COLOR_SURFACE, COLOR_BORDER, dp(1), dp(20)));
        timerPill.setContentDescription("Toggle hourly auto-refresh");
        timerPill.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                timerPaused = !timerPaused;
                updateTimerUi();
                Toast.makeText(
                        LiteMainActivity.this,
                        timerPaused ? "Auto-refresh paused" : "Auto-refresh resumed",
                        Toast.LENGTH_SHORT
                ).show();
            }
        });

        timerDot = new View(this);
        LinearLayout.LayoutParams dotParams = new LinearLayout.LayoutParams(dp(8), dp(8));
        dotParams.setMarginEnd(dp(6));
        timerPill.addView(timerDot, dotParams);

        timerText = new TextView(this);
        timerText.setTextColor(COLOR_WHITE);
        timerText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        timerText.setTypeface(Typeface.DEFAULT_BOLD);
        timerText.setSingleLine(true);
        timerText.setEllipsize(TextUtils.TruncateAt.END);
        timerPill.addView(timerText);

        toolbar.addView(timerPill);

        rootLayout.addView(toolbar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        // 3dp red bottom accent
        View accentLine = new View(this);
        accentLine.setBackgroundColor(COLOR_RED);
        rootLayout.addView(accentLine, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(3)
        ));

        // Thin loading bar
        progressBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progressBar.setMax(100);
        progressBar.setProgress(0);
        progressBar.setVisibility(View.GONE);
        if (progressBar.getProgressDrawable() != null) {
            progressBar.getProgressDrawable().setColorFilter(
                    COLOR_CORAL,
                    android.graphics.PorterDuff.Mode.SRC_IN
            );
        }
        rootLayout.addView(progressBar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(3)
        ));

        // Content container (WebView + offline error overlay + fullscreen video)
        contentFrame = new FrameLayout(this);
        contentFrame.setBackgroundColor(COLOR_BLACK);

        webView = new WebView(this);
        webView.setBackgroundColor(COLOR_BLACK);
        contentFrame.addView(webView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));

        buildErrorOverlay();
        contentFrame.addView(errorOverlay, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));

        fullscreenContainer = new FrameLayout(this);
        fullscreenContainer.setBackgroundColor(Color.BLACK);
        fullscreenContainer.setVisibility(View.GONE);
        contentFrame.addView(fullscreenContainer, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));

        rootLayout.addView(contentFrame, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
        ));
    }

    private void buildErrorOverlay() {
        errorOverlay = new LinearLayout(this);
        errorOverlay.setOrientation(LinearLayout.VERTICAL);
        errorOverlay.setGravity(Gravity.CENTER);
        errorOverlay.setBackgroundColor(COLOR_BLACK);
        errorOverlay.setPadding(dp(28), dp(28), dp(28), dp(28));
        errorOverlay.setVisibility(View.GONE);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        card.setPadding(dp(24), dp(24), dp(24), dp(24));
        card.setBackground(roundRect(COLOR_SURFACE, COLOR_RED, dp(2), dp(14)));

        TextView title = new TextView(this);
        title.setText("Can't reach BreakingNews.lk");
        title.setTextColor(COLOR_WHITE);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setGravity(Gravity.CENTER);
        card.addView(title);

        TextView msg = new TextView(this);
        msg.setText("Check your internet connection and tap Try Again.");
        msg.setTextColor(COLOR_MUTED);
        msg.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        msg.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams msgParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        msgParams.topMargin = dp(8);
        msgParams.bottomMargin = dp(18);
        card.addView(msg, msgParams);

        Button retryBtn = new Button(this);
        retryBtn.setText("TRY AGAIN");
        retryBtn.setTextColor(COLOR_WHITE);
        retryBtn.setTypeface(Typeface.DEFAULT_BOLD);
        retryBtn.setMinimumHeight(dp(48));
        retryBtn.setPadding(dp(22), dp(10), dp(22), dp(10));
        retryBtn.setBackground(roundRect(COLOR_RED, COLOR_RED, 0, dp(8)));
        retryBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                refreshPage();
            }
        });
        card.addView(retryBtn);

        errorOverlay.addView(card, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));
    }

    private void setupWebView() {
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        settings.setSupportZoom(true);
        settings.setBuiltInZoomControls(true);
        settings.setDisplayZoomControls(false);
        String ua = settings.getUserAgentString();
        if (ua != null) {
            settings.setUserAgentString(ua.replace("; wv", "").replaceAll("Version/\\d+\\.\\d+\\s*", "").trim());
        }

        CookieManager cookies = CookieManager.getInstance();
        cookies.setAcceptCookie(true);
        cookies.setAcceptThirdPartyCookies(webView, true);

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                if (request != null && !request.isForMainFrame()) return false;
                Uri uri = request.getUrl();
                if (uri == null) return false;
                String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
                String host = uri.getHost() == null ? "" : uri.getHost().toLowerCase(Locale.ROOT);

                boolean allowedHost = host.equals("breakingnews.lk")
                        || host.endsWith(".breakingnews.lk")
                        || host.matches("^translate\\.google(\\.[a-z]{2,3}){1,2}$")
                        || host.endsWith(".translate.google.com")
                        || host.endsWith(".translate.goog")
                        || host.equals("translate.googleapis.com")
                        || host.equals("translate-pa.googleapis.com")
                        || host.equals("gtranslate.io")
                        || host.endsWith(".gtranslate.io")
                        || host.equals("gtranslate.net")
                        || host.endsWith(".gtranslate.net")
                        || host.equals("weglot.com")
                        || host.endsWith(".weglot.com");

                if ("https".equals(scheme) && allowedHost) {
                    return false;
                }

                try {
                    Intent intent = new Intent(Intent.ACTION_VIEW, uri);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(intent);
                } catch (Exception ignored) {
                    Toast.makeText(LiteMainActivity.this, "No app available to open link", Toast.LENGTH_SHORT).show();
                }
                return true;
            }

            @Override
            public void onPageStarted(WebView view, String url, android.graphics.Bitmap favicon) {
                mainFrameError = false;
                errorOverlay.setVisibility(View.GONE);
                webView.setVisibility(View.VISIBLE);
                progressBar.setVisibility(View.VISIBLE);
                updateNavButtons();
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                progressBar.setVisibility(View.GONE);
                if (!mainFrameError) {
                    errorOverlay.setVisibility(View.GONE);
                    webView.setVisibility(View.VISIBLE);
                }
                CookieManager.getInstance().flush();
                updateNavButtons();
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                if (request != null && request.isForMainFrame()) {
                    mainFrameError = true;
                    progressBar.setVisibility(View.GONE);
                    errorOverlay.setVisibility(View.VISIBLE);
                }
            }
        });

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                progressBar.setProgress(newProgress);
                if (newProgress >= 100) {
                    progressBar.setVisibility(View.GONE);
                }
            }

            @Override
            public void onShowCustomView(View view, CustomViewCallback callback) {
                if (customVideoView != null) {
                    callback.onCustomViewHidden();
                    return;
                }
                customVideoView = view;
                customViewCallback = callback;
                toolbar.setVisibility(View.GONE);
                fullscreenContainer.addView(view, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                ));
                fullscreenContainer.setVisibility(View.VISIBLE);
                getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            }

            @Override
            public void onHideCustomView() {
                exitFullscreenVideo();
            }
        });
    }

    private void exitFullscreenVideo() {
        if (customVideoView == null) return;
        fullscreenContainer.removeView(customVideoView);
        fullscreenContainer.setVisibility(View.GONE);
        customVideoView = null;
        toolbar.setVisibility(View.VISIBLE);
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if (customViewCallback != null) {
            customViewCallback.onCustomViewHidden();
            customViewCallback = null;
        }
    }

    private void applySystemBarInsets() {
        rootLayout.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override
            public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                int left;
                int top;
                int right;
                int bottom;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    android.graphics.Insets sys = insets.getInsets(
                            WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout()
                    );
                    left = sys.left;
                    top = sys.top;
                    right = sys.right;
                    bottom = sys.bottom;
                } else {
                    left = insets.getSystemWindowInsetLeft();
                    top = insets.getSystemWindowInsetTop();
                    right = insets.getSystemWindowInsetRight();
                    bottom = insets.getSystemWindowInsetBottom();
                }
                v.setPadding(left, top, right, bottom);
                return insets;
            }
        });
    }

    private TextView makeIconButton(String glyph, String desc) {
        TextView btn = new TextView(this);
        btn.setText(glyph);
        btn.setTextColor(COLOR_WHITE);
        btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        btn.setGravity(Gravity.CENTER);
        btn.setMinimumWidth(dp(48));
        btn.setMinimumHeight(dp(48));
        btn.setBackground(roundRect(COLOR_SURFACE, COLOR_BORDER, dp(1), dp(6)));
        btn.setContentDescription(desc);
        return btn;
    }

    @Override
    public void onConfigurationChanged(android.content.res.Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        boolean wide = newConfig.screenWidthDp >= 560;
        boolean compact = newConfig.screenWidthDp < 400;
        if (brandBtn != null) {
            brandBtn.setText(wide ? "BreakingNews.lk" : "BN.lk");
            brandBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, wide ? 14 : 12);
        }
        if (refreshBtn != null) {
            refreshBtn.setText(compact ? "\u21BB" : "\u21BB REFRESH");
            refreshBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, compact ? 15 : 12);
            refreshBtn.setPadding(dp(compact ? 10 : 12), dp(6), dp(compact ? 10 : 12), dp(6));
        }
        updateTimerUi();
    }

    private void updateNavButtons() {
        boolean canBack = webView != null && webView.canGoBack();
        boolean canFwd = webView != null && webView.canGoForward();
        backBtn.setAlpha(canBack ? 1f : 0.4f);
        backBtn.setEnabled(canBack);
        forwardBtn.setAlpha(canFwd ? 1f : 0.4f);
        forwardBtn.setEnabled(canFwd);
    }

    private void updateTimerUi() {
        boolean wide = getResources().getConfiguration().screenWidthDp >= 560;
        int min = secondsLeft / 60;
        int sec = secondsLeft % 60;
        String formatted = String.format(Locale.US, "%02d:%02d", min, sec);

        if (timerPaused) {
            timerText.setText("PAUSED");
            timerDot.setBackground(roundRect(COLOR_GRAY, COLOR_GRAY, 0, dp(4)));
        } else {
            timerText.setText(wide ? ("NEXT REFRESH " + formatted) : formatted);
            timerDot.setBackground(roundRect(COLOR_RED, COLOR_RED, 0, dp(4)));
        }
    }

    private void refreshPage() {
        secondsLeft = REFRESH_INTERVAL_SECONDS;
        timerPaused = false;
        mainFrameError = false;
        errorOverlay.setVisibility(View.GONE);
        updateTimerUi();
        if (webView != null) {
            if (webView.getUrl() == null || webView.getUrl().isEmpty()) {
                webView.loadUrl(HOME_URL);
            } else {
                webView.reload();
            }
        }
    }

    private void cycleLanguage() {
        if ("si".equals(selectedLang)) {
            selectedLang = "en";
            langBtn.setText("EN");
            langBtn.setBackground(roundRect(COLOR_RED, COLOR_RED, 0, dp(6)));
            Toast.makeText(this, "Translating to English…", Toast.LENGTH_SHORT).show();
        } else if ("en".equals(selectedLang)) {
            selectedLang = "ta";
            langBtn.setText("\u0BA4");
            langBtn.setBackground(roundRect(COLOR_RED, COLOR_RED, 0, dp(6)));
            Toast.makeText(this, "Translating to Tamil…", Toast.LENGTH_SHORT).show();
        } else {
            selectedLang = "si";
            langBtn.setText("\u0DC3\u0DD2\u0D82");
            langBtn.setBackground(roundRect(COLOR_SURFACE, COLOR_BORDER, dp(1), dp(6)));
            Toast.makeText(this, "Original Sinhala", Toast.LENGTH_SHORT).show();
        }
        secondsLeft = REFRESH_INTERVAL_SECONDS;
        mainFrameError = false;
        errorOverlay.setVisibility(View.GONE);
        updateTimerUi();
        if (webView != null) {
            webView.loadUrl(buildTranslatedUrl(webView.getUrl(), selectedLang));
        }
    }

    private String buildTranslatedUrl(String currentUrl, String lang) {
        String base = (currentUrl != null && currentUrl.startsWith("http")) ? currentUrl : HOME_URL;
        try {
            Uri parsed = Uri.parse(base);
            String path = parsed.getEncodedPath();
            if (path == null || path.isEmpty()) path = "/";
            StringBuilder query = new StringBuilder();
            for (String key : parsed.getQueryParameterNames()) {
                if (key.startsWith("_x_tr_")) continue;
                for (String value : parsed.getQueryParameters(key)) {
                    if (query.length() > 0) query.append("&");
                    query.append(Uri.encode(key)).append("=").append(Uri.encode(value));
                }
            }
            if ("si".equals(lang)) {
                return "https://breakingnews.lk" + path + (query.length() > 0 ? "?" + query : "");
            }
            if (query.length() > 0) query.append("&");
            query.append("_x_tr_sl=si&_x_tr_tl=").append(lang).append("&_x_tr_hl=").append(lang).append("&_x_tr_pto=wapp");
            return "https://breakingnews-lk.translate.goog" + path + "?" + query;
        } catch (Exception ignored) {
            if ("si".equals(lang)) return HOME_URL;
            return "https://breakingnews-lk.translate.goog/?_x_tr_sl=si&_x_tr_tl=" + lang + "&_x_tr_hl=" + lang + "&_x_tr_pto=wapp";
        }
    }

    private void goHome() {
        secondsLeft = REFRESH_INTERVAL_SECONDS;
        mainFrameError = false;
        errorOverlay.setVisibility(View.GONE);
        updateTimerUi();
        if (webView != null) {
            webView.loadUrl(buildTranslatedUrl(HOME_URL, selectedLang));
        }
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getAction() == KeyEvent.ACTION_DOWN) {
            int code = event.getKeyCode();
            if (code == KeyEvent.KEYCODE_F5 || (event.isCtrlPressed() && code == KeyEvent.KEYCODE_R)) {
                refreshPage();
                return true;
            }
            if (event.isAltPressed() && code == KeyEvent.KEYCODE_DPAD_LEFT) {
                if (webView != null && webView.canGoBack()) {
                    webView.goBack();
                }
                return true;
            }
            if (event.isAltPressed() && code == KeyEvent.KEYCODE_DPAD_RIGHT) {
                if (webView != null && webView.canGoForward()) {
                    webView.goForward();
                }
                return true;
            }
            if (event.isCtrlPressed() && code == KeyEvent.KEYCODE_MOVE_HOME) {
                goHome();
                return true;
            }
        }
        return super.dispatchKeyEvent(event);
    }

    @Override
    public void onBackPressed() {
        if (customVideoView != null) {
            exitFullscreenVideo();
            return;
        }
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
            return;
        }
        super.onBackPressed();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (webView != null) {
            webView.saveState(outState);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (webView != null) {
            webView.onResume();
            webView.resumeTimers();
        }
        handler.removeCallbacks(tickRunnable);
        handler.postDelayed(tickRunnable, 1000L);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(tickRunnable);
        CookieManager.getInstance().flush();
        if (webView != null) {
            webView.onPause();
        }
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(tickRunnable);
        if (customVideoView != null) {
            exitFullscreenVideo();
        }
        if (webView != null) {
            ViewGroup parent = (ViewGroup) webView.getParent();
            if (parent != null) {
                parent.removeView(webView);
            }
            webView.destroy();
            webView = null;
        }
        super.onDestroy();
    }

    private int dp(int value) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                value,
                getResources().getDisplayMetrics()
        ));
    }

    private LinearLayout.LayoutParams marginEnd(int px) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        lp.setMarginEnd(px);
        return lp;
    }

    private GradientDrawable roundRect(int fillColor, int strokeColor, int strokePx, int radiusPx) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setCornerRadius(radiusPx);
        d.setColor(fillColor);
        if (strokePx > 0) {
            d.setStroke(strokePx, strokeColor);
        }
        return d;
    }
}
