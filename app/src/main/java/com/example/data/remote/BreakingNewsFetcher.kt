package com.example.data.remote

import com.example.data.local.NewsItemEntity
import com.example.data.local.NewsMediaType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.parser.Parser
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

sealed class FetchResult {
    data class Success(
        val items: List<NewsItemEntity>,
        val sourceUsed: String
    ) : FetchResult()

    data class Error(val message: String) : FetchResult()
}

class BreakingNewsFetcher(
    private val webViewBridge: WebViewSyncBridge? = null,
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()
) {
    companion object {
        private const val DEFAULT_UA =
            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

        private val WP_ENDPOINTS = listOf(
            "https://breakingnews.lk/wp-json/wp/v2/posts?_embed=1&per_page=30",
            "https://www.breakingnews.lk/wp-json/wp/v2/posts?_embed=1&per_page=30"
        )
        private val RSS_ENDPOINTS = listOf(
            "https://breakingnews.lk/feed/",
            "https://www.breakingnews.lk/feed/",
            "https://breakingnews.lk/rss/"
        )
        private val HTML_ENDPOINTS = listOf(
            "https://breakingnews.lk/",
            "https://www.breakingnews.lk/"
        )

        private val YOUTUBE_REGEX = Regex(
            "(?:youtube\\.com/(?:watch\\?v=|embed/|shorts/|live/)|youtu\\.be/)([A-Za-z0-9_-]{6,})"
        )
        private val BREAKING_KEYWORDS = listOf(
            "breaking", "urgent", "alert", "just in", "live", "විශේෂ", "උණුසුම්", "හදිසි"
        )
        private val VIDEO_KEYWORDS = listOf(
            "video", "videos", "watch", "clip", "youtube", "වීඩියෝ"
        )
        private val IGNORED_PATH_SEGMENTS = listOf(
            "/category/", "/tag/", "/author/", "/page/", "/wp-content/",
            "/wp-json/", "/feed", "/privacy", "/terms", "/contact", "/about",
            "/login", "/register", "/search", "/#"
        )
    }

    suspend fun fetchLatest(): FetchResult = withContext(Dispatchers.IO) {
        val failures = mutableListOf<String>()
        var sawChallenge = false

        // 1) Fast direct attempt (reuses verified CookieManager cookies when present)
        for (endpoint in WP_ENDPOINTS) {
            try {
                val body = httpGet(endpoint)
                if (body != null) {
                    if (isJsChallengePage(body)) {
                        sawChallenge = true
                        break
                    }
                    if (body.trimStart().startsWith("[")) {
                        val items = parseWordPressJson(body, endpoint)
                        if (items.isNotEmpty()) {
                            return@withContext FetchResult.Success(items, "WordPress REST API")
                        }
                    }
                }
            } catch (e: Exception) {
                failures.add("WP API: ${e.message ?: "unavailable"}")
            }
        }

        if (!sawChallenge) {
            for (endpoint in RSS_ENDPOINTS) {
                try {
                    val body = httpGet(endpoint)
                    if (body != null) {
                        if (isJsChallengePage(body)) {
                            sawChallenge = true
                            break
                        }
                        if (body.contains("<rss", true) || body.contains("<feed", true)) {
                            val items = parseRssOrAtom(body)
                            if (items.isNotEmpty()) {
                                return@withContext FetchResult.Success(items, "RSS Live Feed")
                            }
                        }
                    }
                } catch (e: Exception) {
                    failures.add("RSS: ${e.message ?: "unavailable"}")
                }
            }
        }

        if (!sawChallenge) {
            for (endpoint in HTML_ENDPOINTS) {
                try {
                    val body = httpGet(endpoint)
                    if (body != null) {
                        if (isJsChallengePage(body)) {
                            sawChallenge = true
                            break
                        }
                        if (body.contains("<html", true)) {
                            val items = parseHtmlFrontPage(body, endpoint)
                            if (items.isNotEmpty()) {
                                return@withContext FetchResult.Success(items, "Live Web Extraction")
                            }
                        }
                    }
                } catch (e: Exception) {
                    failures.add("Web: ${e.message ?: "unavailable"}")
                }
            }
        }

        // 2) If breakingnews.lk returned its JS verification wall (or fast sync found no stories),
        //    complete the real browser check inside Android's WebView and pull live content directly.
        if (webViewBridge != null) {
            val wvPayload = webViewBridge.fetchViaVerifiedWebView("https://breakingnews.lk/")

            wvPayload.wpJson?.let { json ->
                try {
                    val items = parseWordPressJson(json, "https://breakingnews.lk/wp-json/wp/v2/posts")
                    if (items.isNotEmpty()) {
                        return@withContext FetchResult.Success(items, "Verified WP API")
                    }
                } catch (e: Exception) {
                    failures.add("WV JSON: ${e.message ?: "parse error"}")
                }
            }

            wvPayload.rssXml?.let { xml ->
                try {
                    val items = parseRssOrAtom(xml)
                    if (items.isNotEmpty()) {
                        return@withContext FetchResult.Success(items, "Verified RSS Feed")
                    }
                } catch (e: Exception) {
                    failures.add("WV RSS: ${e.message ?: "parse error"}")
                }
            }

            wvPayload.homeHtml?.let { html ->
                if (!isJsChallengePage(html)) {
                    try {
                        val base = wvPayload.finalUrl ?: "https://breakingnews.lk/"
                        val items = parseHtmlFrontPage(html, base)
                        if (items.isNotEmpty()) {
                            return@withContext FetchResult.Success(items, "Verified Live Web")
                        } else {
                            failures.add("Verified page loaded but no article links matched")
                        }
                    } catch (e: Exception) {
                        failures.add("WV HTML: ${e.message ?: "parse error"}")
                    }
                } else {
                    failures.add("Hosting browser check did not clear yet")
                }
            }

            wvPayload.error?.let { err ->
                failures.add("Browser sync: $err")
            }
        }

        val reason = failures.joinToString(" • ").ifBlank {
            if (sawChallenge) "Security check active on breakingnews.lk" else "No readable stories returned"
        }
        FetchResult.Error(reason)
    }

    private fun isJsChallengePage(body: String): Boolean {
        val sample = body.take(4000).lowercase(Locale.ROOT)
        return sample.contains("one moment, please") ||
            sample.contains("just a moment...") ||
            sample.contains("checking your browser") ||
            sample.contains("ynw9calm0d6u")
    }

    private fun httpGet(url: String): String? {
        val userAgent = webViewBridge?.defaultUserAgent ?: DEFAULT_UA
        val cookies = webViewBridge?.getCookiesFor(url)
        val builder = Request.Builder()
            .url(url)
            .header("User-Agent", userAgent)
            .header("Accept", "application/json, application/rss+xml, application/xml, text/html;q=0.9, */*;q=0.8")
            .header("Accept-Language", "en-US,en;q=0.9,si;q=0.8")
            .header("Referer", "https://breakingnews.lk/")

        if (!cookies.isNullOrBlank()) {
            builder.header("Cookie", cookies)
        }

        client.newCall(builder.build()).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("HTTP ${response.code}")
            }
            return response.body?.string()
        }
    }

    private fun parseWordPressJson(raw: String, sourceEndpoint: String): List<NewsItemEntity> {
        val array = JSONArray(raw)
        val results = mutableListOf<NewsItemEntity>()
        val now = System.currentTimeMillis()

        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val wpId = obj.optLong("id", -1L)
            val link = ensureHttps(obj.optString("link").trim())
            val titleHtml = obj.optJSONObject("title")?.optString("rendered").orEmpty()
            val title = cleanText(titleHtml)
            if (title.isBlank() || link.isBlank()) continue

            val excerptHtml = obj.optJSONObject("excerpt")?.optString("rendered").orEmpty()
            val contentHtml = obj.optJSONObject("content")?.optString("rendered").orEmpty()
            val combinedHtml = if (contentHtml.isNotBlank()) contentHtml else excerptHtml
            val plainContent = extractReadableParagraphs(combinedHtml)
            val excerpt = cleanText(excerptHtml).ifBlank {
                plainContent.take(180).let { if (it.length >= 180) "$it…" else it }
            }

            val embedded = obj.optJSONObject("_embedded")
            val imageUrl = extractWpFeaturedImage(embedded) ?: extractFirstImage(combinedHtml)
            val authorName = extractWpAuthor(embedded)
            val categoryName = extractWpCategory(embedded)
            val format = obj.optString("format").lowercase(Locale.ROOT)
            val dateStr = obj.optString("date_gmt").ifBlank { obj.optString("date") }
            val publishedAt = parseDateMillis(dateStr, now - (i * 60_000L))

            val (videoUrl, embedUrl) = extractVideoUrls(combinedHtml, link)
            val isVideo = format == "video" ||
                videoUrl != null ||
                embedUrl != null ||
                VIDEO_KEYWORDS.any { categoryName.lowercase(Locale.ROOT).contains(it) }

            val isBreaking = i < 3 ||
                BREAKING_KEYWORDS.any {
                    title.lowercase(Locale.ROOT).contains(it) ||
                        categoryName.lowercase(Locale.ROOT).contains(it)
                }

            val mediaType = when {
                isVideo -> NewsMediaType.VIDEO.name
                plainContent.length < 220 -> NewsMediaType.POST.name
                else -> NewsMediaType.ARTICLE.name
            }

            val id = if (wpId > 0L) "wp_$wpId" else stableId(link)

            results.add(
                NewsItemEntity(
                    id = id,
                    title = title,
                    excerpt = excerpt,
                    contentHtml = sanitizeHtml(combinedHtml, imageUrl),
                    plainContent = plainContent.ifBlank { excerpt },
                    link = link,
                    imageUrl = imageUrl,
                    authorName = authorName,
                    categoryName = categoryName,
                    publishedAtMillis = publishedAt,
                    mediaType = mediaType,
                    videoUrl = videoUrl,
                    videoEmbedUrl = embedUrl,
                    sourceMethod = if (sourceEndpoint.contains("www.")) "WP API (www)" else "WP API",
                    isBreaking = isBreaking,
                    syncedAtMillis = now
                )
            )
        }
        return results
    }

    private fun extractWpFeaturedImage(embedded: JSONObject?): String? {
        val mediaArr = embedded?.optJSONArray("wp:featuredmedia") ?: return null
        val media = mediaArr.optJSONObject(0) ?: return null
        val sizes = media.optJSONObject("media_details")?.optJSONObject("sizes")
        val large = sizes?.optJSONObject("large")?.optString("source_url")
        val mediumLarge = sizes?.optJSONObject("medium_large")?.optString("source_url")
        val full = media.optString("source_url")
        val chosen = listOfNotNull(large, mediumLarge, full).firstOrNull { it.isNotBlank() }
        return chosen?.let { ensureHttps(it) }
    }

    private fun extractWpAuthor(embedded: JSONObject?): String {
        val authorArr = embedded?.optJSONArray("author") ?: return "BreakingNews.lk Desk"
        val name = authorArr.optJSONObject(0)?.optString("name").orEmpty().trim()
        return name.ifBlank { "BreakingNews.lk Desk" }
    }

    private fun extractWpCategory(embedded: JSONObject?): String {
        val termGroups = embedded?.optJSONArray("wp:term") ?: return "News"
        val firstGroup = termGroups.optJSONArray(0) ?: return "News"
        val catName = firstGroup.optJSONObject(0)?.optString("name").orEmpty().trim()
        return cleanText(catName).ifBlank { "News" }
    }

    private fun parseRssOrAtom(xml: String): List<NewsItemEntity> {
        val doc = Jsoup.parse(xml, "", Parser.xmlParser())
        val elements = doc.select("item").ifEmpty { doc.select("entry") }
        val results = mutableListOf<NewsItemEntity>()
        val now = System.currentTimeMillis()

        elements.take(35).forEachIndexed { index, el ->
            val title = cleanText(el.selectFirst("title")?.text().orEmpty())
            val linkEl = el.selectFirst("link")
            val rawLink = linkEl?.text()?.trim()?.ifBlank { linkEl.attr("href") }.orEmpty()
            val link = ensureHttps(rawLink)
            if (title.isBlank() || link.isBlank()) return@forEachIndexed

            val contentEncoded = el.selectFirst("content|encoded")?.text().orEmpty()
            val description = el.selectFirst("description, summary, content")?.text().orEmpty()
            val html = contentEncoded.ifBlank { description }
            val plainContent = extractReadableParagraphs(html)
            val excerpt = cleanText(description).ifBlank { plainContent.take(180) }

            val mediaThumb = el.selectFirst("media|content, media|thumbnail, enclosure")
            val enclosureUrl = mediaThumb?.attr("url")?.takeIf { it.isNotBlank() }?.let { ensureHttps(it) }
            val enclosureType = mediaThumb?.attr("type").orEmpty().lowercase(Locale.ROOT)
            val imageUrl = if (enclosureUrl != null && !enclosureType.startsWith("video")) {
                enclosureUrl
            } else {
                extractFirstImage(html)
            }

            val (embeddedVideo, embeddedPlayer) = extractVideoUrls(html, link)
            val directVideo = if (enclosureType.startsWith("video") && enclosureUrl != null) {
                enclosureUrl
            } else {
                embeddedVideo
            }

            val categoryName = cleanText(
                el.selectFirst("category")?.text().orEmpty().ifBlank {
                    el.selectFirst("category")?.attr("term").orEmpty()
                }
            ).ifBlank { "News" }

            val authorName = cleanText(
                el.selectFirst("dc|creator, author name, author")?.text().orEmpty()
            ).ifBlank { "BreakingNews.lk Desk" }

            val dateStr = el.selectFirst("pubDate, published, updated")?.text().orEmpty()
            val publishedAt = parseDateMillis(dateStr, now - (index * 60_000L))

            val isVideo = directVideo != null ||
                embeddedPlayer != null ||
                VIDEO_KEYWORDS.any {
                    categoryName.lowercase(Locale.ROOT).contains(it) ||
                        title.lowercase(Locale.ROOT).contains(it)
                }

            val isBreaking = index < 3 ||
                BREAKING_KEYWORDS.any { title.lowercase(Locale.ROOT).contains(it) }

            results.add(
                NewsItemEntity(
                    id = stableId(link),
                    title = title,
                    excerpt = excerpt.take(220),
                    contentHtml = sanitizeHtml(html, imageUrl),
                    plainContent = plainContent.ifBlank { excerpt },
                    link = link,
                    imageUrl = imageUrl,
                    authorName = authorName,
                    categoryName = categoryName,
                    publishedAtMillis = publishedAt,
                    mediaType = if (isVideo) NewsMediaType.VIDEO.name else NewsMediaType.ARTICLE.name,
                    videoUrl = directVideo,
                    videoEmbedUrl = embeddedPlayer,
                    sourceMethod = "RSS Feed",
                    isBreaking = isBreaking,
                    syncedAtMillis = now
                )
            )
        }
        return results
    }

    fun parseHtmlFrontPage(html: String, baseUrl: String): List<NewsItemEntity> {
        val doc: Document = Jsoup.parse(html, baseUrl)
        val seenLinks = mutableSetOf<String>()
        val results = mutableListOf<NewsItemEntity>()
        val now = System.currentTimeMillis()

        // First try structured article/post containers
        val containers = doc.select("article, .post, .entry, .news-item, .card, .td_module_wrap, .item-inner")
        for (el in containers) {
            val anchor = el.selectFirst("h1 a, h2 a, h3 a, h4 a, a[rel=bookmark], a[href]") ?: continue
            val link = ensureHttps(anchor.absUrl("href").ifBlank { anchor.attr("href") })
            if (!isArticleLink(link, baseUrl) || !seenLinks.add(link)) continue

            val title = cleanText(anchor.text().ifBlank { anchor.attr("title") }.ifBlank {
                el.selectFirst("h1, h2, h3, h4")?.text().orEmpty()
            })
            if (title.length < 8) continue

            val img = el.selectFirst("img")
            val imageUrl = extractImgUrl(img)
            val excerpt = cleanText(el.selectFirst("p, .excerpt, .entry-summary, .td-excerpt")?.text().orEmpty())
            val (videoUrl, embedUrl) = extractVideoUrls(el.outerHtml(), link)
            val isVideo = videoUrl != null || embedUrl != null ||
                link.contains("/video", true) ||
                VIDEO_KEYWORDS.any { title.lowercase(Locale.ROOT).contains(it) }

            val idx = results.size
            results.add(
                NewsItemEntity(
                    id = stableId(link),
                    title = title,
                    excerpt = excerpt.ifBlank { "Published on breakingnews.lk — open to read the full report." },
                    contentHtml = sanitizeHtml(el.outerHtml(), imageUrl),
                    plainContent = excerpt.ifBlank { title },
                    link = link,
                    imageUrl = imageUrl,
                    authorName = "BreakingNews.lk Desk",
                    categoryName = if (isVideo) "Videos" else "Headlines",
                    publishedAtMillis = now - (idx * 120_000L),
                    mediaType = if (isVideo) NewsMediaType.VIDEO.name else NewsMediaType.POST.name,
                    videoUrl = videoUrl,
                    videoEmbedUrl = embedUrl,
                    sourceMethod = "Live Web",
                    isBreaking = idx < 3,
                    syncedAtMillis = now
                )
            )
            if (results.size >= 30) break
        }

        // Broad heading-link fallback for custom themes without <article> tags
        if (results.isEmpty()) {
            for (anchor in doc.select("h1 a[href], h2 a[href], h3 a[href], h4 a[href], a[href]")) {
                val link = ensureHttps(anchor.absUrl("href").ifBlank { anchor.attr("href") })
                if (!isArticleLink(link, baseUrl) || !seenLinks.add(link)) continue

                val title = cleanText(anchor.text().ifBlank { anchor.attr("title") })
                if (title.length < 14 || title.length > 260) continue

                val parent = anchor.parent()
                val img = anchor.selectFirst("img") ?: parent?.selectFirst("img") ?: parent?.parent()?.selectFirst("img")
                val imageUrl = extractImgUrl(img)
                val (videoUrl, embedUrl) = extractVideoUrls(parent?.outerHtml().orEmpty(), link)
                val isVideo = videoUrl != null || embedUrl != null || link.contains("/video", true)

                val idx = results.size
                results.add(
                    NewsItemEntity(
                        id = stableId(link),
                        title = title,
                        excerpt = "Latest report from breakingnews.lk — tap to read the full story.",
                        contentHtml = "",
                        plainContent = title,
                        link = link,
                        imageUrl = imageUrl,
                        authorName = "BreakingNews.lk Desk",
                        categoryName = if (isVideo) "Videos" else "News",
                        publishedAtMillis = now - (idx * 120_000L),
                        mediaType = if (isVideo) NewsMediaType.VIDEO.name else NewsMediaType.POST.name,
                        videoUrl = videoUrl,
                        videoEmbedUrl = embedUrl,
                        sourceMethod = "Live Web",
                        isBreaking = idx < 3,
                        syncedAtMillis = now
                    )
                )
                if (results.size >= 30) break
            }
        }

        return results
    }

    private fun isArticleLink(link: String, baseUrl: String): Boolean {
        if (link.isBlank()) return false
        val lower = link.lowercase(Locale.ROOT)
        if (!lower.contains("breakingnews.lk")) return false
        val cleanBase = baseUrl.trimEnd('/').lowercase(Locale.ROOT)
        val cleanLink = lower.trimEnd('/')
        if (cleanLink == cleanBase || cleanLink == "https://breakingnews.lk" || cleanLink == "https://www.breakingnews.lk") {
            return false
        }
        if (IGNORED_PATH_SEGMENTS.any { lower.contains(it) }) return false
        return true
    }

    private fun extractImgUrl(img: org.jsoup.nodes.Element?): String? {
        if (img == null) return null
        val candidates = listOf(
            img.absUrl("data-lazy-src"),
            img.absUrl("data-src"),
            img.absUrl("src"),
            img.attr("data-srcset").substringBefore(" ").substringBefore(","),
            img.attr("srcset").substringBefore(" ").substringBefore(",")
        )
        return candidates
            .firstOrNull { it.startsWith("http") && !it.startsWith("data:") }
            ?.let { ensureHttps(it) }
    }

    private fun extractFirstImage(html: String): String? {
        if (html.isBlank()) return null
        val doc = Jsoup.parseBodyFragment(html)
        return extractImgUrl(doc.selectFirst("img"))
    }

    private fun extractVideoUrls(html: String, fallbackLink: String): Pair<String?, String?> {
        val doc = Jsoup.parseBodyFragment(html)

        doc.select("video source[src], video[src]").forEach { el ->
            val src = el.attr("src").trim()
            if (src.startsWith("http")) {
                val safe = ensureHttps(src)
                return safe to safe
            }
        }

        doc.select("iframe[src]").forEach { el ->
            val src = el.attr("src").trim()
            val normalized = when {
                src.startsWith("//") -> "https:$src"
                src.startsWith("http") -> ensureHttps(src)
                else -> ""
            }
            if (normalized.isNotBlank()) {
                val ytMatch = YOUTUBE_REGEX.find(normalized)
                if (ytMatch != null) {
                    val videoId = ytMatch.groupValues[1]
                    return "https://www.youtube.com/watch?v=$videoId" to
                        "https://www.youtube.com/embed/$videoId?playsinline=1&rel=0"
                }
                if (normalized.contains("player.vimeo.com") ||
                    normalized.contains("facebook.com/plugins/video") ||
                    normalized.contains("dailymotion.com")
                ) {
                    return normalized to normalized
                }
            }
        }

        val textToScan = "$html $fallbackLink"
        val ytMatch = YOUTUBE_REGEX.find(textToScan)
        if (ytMatch != null) {
            val videoId = ytMatch.groupValues[1]
            return "https://www.youtube.com/watch?v=$videoId" to
                "https://www.youtube.com/embed/$videoId?playsinline=1&rel=0"
        }

        return null to null
    }

    private fun sanitizeHtml(rawHtml: String, heroImage: String?): String {
        if (rawHtml.isBlank()) return ""
        val doc = Jsoup.parseBodyFragment(rawHtml)
        doc.select("script, style, noscript, form, .sharedaddy, .jp-relatedposts").remove()
        if (!heroImage.isNullOrBlank()) {
            doc.selectFirst("img")?.let { firstImg ->
                val src = firstImg.attr("src")
                val filename = heroImage.substringAfterLast("/").substringBefore("?")
                if (src == heroImage || (filename.isNotBlank() && src.contains(filename))) {
                    firstImg.remove()
                }
            }
        }
        return doc.body().html()
    }

    private fun extractReadableParagraphs(rawHtml: String): String {
        if (rawHtml.isBlank()) return ""
        val doc = Jsoup.parseBodyFragment(rawHtml)
        doc.select("script, style, noscript, iframe, figure figcaption").remove()
        val paragraphs = doc.select("p, li, h2, h3")
            .map { cleanText(it.text()) }
            .filter { it.isNotBlank() }
        return if (paragraphs.isNotEmpty()) {
            paragraphs.joinToString("\n\n")
        } else {
            cleanText(doc.body().text())
        }
    }

    private fun cleanText(input: String): String {
        return Jsoup.parse(input).text()
            .replace('\u00A0', ' ')
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun ensureHttps(url: String): String {
        val trimmed = url.trim()
        return when {
            trimmed.startsWith("http://") -> "https://" + trimmed.removePrefix("http://")
            trimmed.startsWith("//") -> "https:$trimmed"
            else -> trimmed
        }
    }

    private fun parseDateMillis(dateStr: String, fallback: Long): Long {
        if (dateStr.isBlank()) return fallback
        val formats = listOf(
            "yyyy-MM-dd'T'HH:mm:ss",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "EEE, dd MMM yyyy HH:mm:ss Z",
            "EEE, dd MMM yyyy HH:mm:ss zzz",
            "yyyy-MM-dd HH:mm:ss"
        )
        for (pattern in formats) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                    isLenient = true
                }
                val parsed = sdf.parse(dateStr.trim().substringBefore("."))
                if (parsed != null) return parsed.time
            } catch (_: Exception) {
                // try next pattern
            }
        }
        return fallback
    }

    private fun stableId(link: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(link.lowercase(Locale.ROOT).toByteArray(Charsets.UTF_8))
        return "bn_" + digest.take(8).joinToString("") { "%02x".format(it) }
    }
}
