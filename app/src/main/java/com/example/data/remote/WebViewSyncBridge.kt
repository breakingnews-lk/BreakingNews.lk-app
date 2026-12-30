package com.example.data.remote

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject

data class WebViewPayload(
    val wpJson: String? = null,
    val rssXml: String? = null,
    val homeHtml: String? = null,
    val finalUrl: String? = null,
    val error: String? = null
)

/**
 * Resolves breakingnews.lk's hosting JavaScript browser check using a real Android WebView
 * and extracts the WordPress REST JSON, RSS feed, or rendered homepage DOM while persisting
 * the verified session cookies in CookieManager for subsequent hourly background syncs.
 */
class WebViewSyncBridge(private val context: Context) {

    val defaultUserAgent: String by lazy {
        try {
            WebSettings.getDefaultUserAgent(context)
        } catch (_: Exception) {
            "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
        }
    }

    fun getCookiesFor(url: String): String? {
        return try {
            CookieManager.getInstance().getCookie(url)?.takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    suspend fun fetchViaVerifiedWebView(targetUrl: String = "https://breakingnews.lk/"): WebViewPayload {
        return withTimeoutOrNull(32_000L) {
            val result = CompletableDeferred<WebViewPayload>()
            var webView: WebView? = null
            val mainHandler = Handler(Looper.getMainLooper())
            var pendingPoll: Runnable? = null
            var extractionStarted = false
            var pollCount = 0

            val cleanupOnMain: () -> Unit = {
                mainHandler.post {
                    pendingPoll?.let { mainHandler.removeCallbacks(it) }
                    pendingPoll = null
                    try {
                        CookieManager.getInstance().flush()
                    } catch (_: Exception) {
                    }
                    try {
                        webView?.stopLoading()
                        webView?.removeJavascriptInterface("BNBridge")
                        webView?.destroy()
                    } catch (_: Exception) {
                    }
                    webView = null
                }
            }

            try {
                withContext(Dispatchers.Main.immediate) {
                    val cookieManager = CookieManager.getInstance()
                    cookieManager.setAcceptCookie(true)

                    val wv = WebView(context.applicationContext)
                    webView = wv
                    cookieManager.setAcceptThirdPartyCookies(wv, true)

                    wv.settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        databaseEnabled = true
                        loadsImagesAutomatically = false
                        blockNetworkImage = true
                        cacheMode = WebSettings.LOAD_DEFAULT
                        userAgentString = defaultUserAgent
                        javaScriptCanOpenWindowsAutomatically = false
                    }

                    wv.addJavascriptInterface(
                        object {
                            @JavascriptInterface
                            fun onPayload(rawJson: String) {
                                if (result.isCompleted) return
                                try {
                                    val obj = JSONObject(rawJson)
                                    val wp = obj.optString("wpJson").takeIf { it.isNotBlank() }
                                    val rss = obj.optString("rssXml").takeIf { it.isNotBlank() }
                                    val html = obj.optString("homeHtml").takeIf { it.isNotBlank() }
                                    val url = obj.optString("url").takeIf { it.isNotBlank() }
                                    result.complete(
                                        WebViewPayload(
                                            wpJson = wp,
                                            rssXml = rss,
                                            homeHtml = html,
                                            finalUrl = url
                                        )
                                    )
                                } catch (e: Exception) {
                                    result.complete(WebViewPayload(error = e.message ?: "Parse error"))
                                }
                            }
                        },
                        "BNBridge"
                    )

                    fun scheduleChallengePoll() {
                        if (result.isCompleted || extractionStarted) return
                        val task = Runnable {
                            if (result.isCompleted || extractionStarted || webView == null) return@Runnable
                            pollCount++
                            try {
                                wv.evaluateJavascript(CHECK_READY_JS) { value ->
                                    val ready = value?.contains("READY") == true
                                    if (ready && !extractionStarted) {
                                        extractionStarted = true
                                        try {
                                            CookieManager.getInstance().flush()
                                        } catch (_: Exception) {
                                        }
                                        try {
                                            wv.evaluateJavascript(EXTRACT_PAYLOAD_JS, null)
                                        } catch (_: Exception) {
                                            if (!result.isCompleted) {
                                                result.complete(WebViewPayload(error = "WebView script interrupted"))
                                            }
                                        }
                                    } else if (pollCount < 28) {
                                        scheduleChallengePoll()
                                    } else if (!result.isCompleted) {
                                        result.complete(
                                            WebViewPayload(error = "Site security check timed out")
                                        )
                                    }
                                }
                            } catch (_: Exception) {
                                if (!result.isCompleted) {
                                    result.complete(WebViewPayload(error = "WebView closed during verification"))
                                }
                            }
                        }
                        pendingPoll = task
                        mainHandler.postDelayed(task, 850L)
                    }

                    wv.webChromeClient = WebChromeClient()
                    wv.webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            if (pollCount == 0) {
                                scheduleChallengePoll()
                            }
                        }

                        override fun onReceivedError(
                            view: WebView?,
                            errorCode: Int,
                            description: String?,
                            failingUrl: String?
                        ) {
                            if (failingUrl == targetUrl && !result.isCompleted && pollCount > 4) {
                                result.complete(
                                    WebViewPayload(error = description ?: "Network error $errorCode")
                                )
                            }
                        }
                    }

                    wv.loadUrl(targetUrl)
                }

                result.await()
            } catch (e: Exception) {
                WebViewPayload(error = e.message ?: "WebView bridge unavailable")
            } finally {
                cleanupOnMain()
            }
        } ?: WebViewPayload(error = "Timed out waiting for breakingnews.lk verification")
    }

    companion object {
        private val CHECK_READY_JS = """
            (function() {
              try {
                var title = (document.title || '').toLowerCase();
                var text = (document.body ? document.body.innerText : '').toLowerCase();
                var isChallenge = title.indexOf('one moment') !== -1 ||
                                  title.indexOf('just a moment') !== -1 ||
                                  title.indexOf('checking your browser') !== -1 ||
                                  text.indexOf('one moment, please') !== -1 ||
                                  !!document.getElementById('ynw9calm0d6u');
                var hasBody = document.body && document.body.innerHTML.length > 800;
                return (!isChallenge && hasBody) ? 'READY' : 'WAIT';
              } catch (e) {
                return 'WAIT';
              }
            })();
        """.trimIndent()

        private val EXTRACT_PAYLOAD_JS = """
            (async function() {
              var out = { wpJson: '', rssXml: '', homeHtml: '', url: location.href };
              try {
                var wpResp = await fetch('/wp-json/wp/v2/posts?_embed=1&per_page=30', { credentials: 'include' });
                if (wpResp.ok) {
                  var wpText = await wpResp.text();
                  if (wpText && wpText.trim().charAt(0) === '[') {
                    out.wpJson = wpText;
                  }
                }
              } catch (e) {}
              if (!out.wpJson) {
                try {
                  var rssResp = await fetch('/feed/', { credentials: 'include' });
                  if (rssResp.ok) {
                    var rssText = await rssResp.text();
                    if (rssText && (rssText.indexOf('<rss') !== -1 || rssText.indexOf('<feed') !== -1)) {
                      out.rssXml = rssText;
                    }
                  }
                } catch (e) {}
              }
              try {
                out.homeHtml = document.documentElement ? document.documentElement.outerHTML : '';
              } catch (e) {}
              try {
                BNBridge.onPayload(JSON.stringify(out));
              } catch (e) {}
            })();
        """.trimIndent()
    }
}
