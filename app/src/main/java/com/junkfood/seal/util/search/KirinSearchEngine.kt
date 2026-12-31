package com.junkfood.seal.util

import com.yausername.youtubedl_android.YoutubeDL
import java.io.IOException
import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

/**
 * Universal discovery for media handled by yt-dlp.
 *
 * A public web-search index discovers candidate pages. Each candidate is then resolved by the
 * installed yt-dlp runtime, so a card is shown only when an active yt-dlp extractor can read it.
 * Search itself never downloads media; selected URLs use KirinDL's existing download flow.
 *
 * yt-dlp extractors are not all search providers. Most accept a URL only, so universal discovery
 * and extractor support are deliberately separate steps.
 */
object KirinSearchEngine {
    data class SearchCandidate(
        val url: String,
        val title: String,
    )

    data class ResultItem(
        val id: String,
        val title: String,
        val url: String,
        val thumbnail: String?,
        val creator: String,
        val durationSeconds: Int?,
        val source: KirinSearchStore.SearchSource,
        val extractor: String,
        val viewCount: Long? = null,
        val uploadTimestamp: Long? = null,
    )

    private data class CacheEntry(
        val createdAt: Long,
        val items: List<ResultItem>,
    )

    private const val DEFAULT_LIMIT = 18
    private const val SEARCH_CANDIDATE_MULTIPLIER = 2
    private const val MAX_SEARCH_CANDIDATES = 36
    private const val MAX_RESOLVERS = 3
    private const val CACHE_TTL_MS = 5 * 60 * 1000L
    private const val MAX_CACHE_ENTRIES = 8
    private val cache = LinkedHashMap<String, CacheEntry>(MAX_CACHE_ENTRIES, 0.75f, true)
    private val searchClient =
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(14, TimeUnit.SECONDS)
            .writeTimeout(10, TimeUnit.SECONDS)
            .callTimeout(15, TimeUnit.SECONDS)
            .build()
    private val processLock = Any()
    private val activeProcessIds = ConcurrentHashMap.newKeySet<String>()

    @Volatile private var activeSearchCall: Call? = null

    suspend fun search(
        query: String,
        source: KirinSearchStore.SearchSource = KirinSearchStore.SearchSource.UNIVERSAL,
        limit: Int = DEFAULT_LIMIT,
        siteFilters: List<String> = emptyList(),
    ): Result<List<ResultItem>> =
        withContext(Dispatchers.IO) {
            try {
                val clean = query.trim()
                require(clean.isNotBlank()) { "Enter a search query" }

                if (looksLikeMediaUrl(clean)) {
                    return@withContext Result.failure(
                        IllegalArgumentException("This is a direct URL. Use Download to resolve it."),
                    )
                }

                val boundedLimit = limit.coerceIn(8, 30)
                val cleanSiteFilters = siteFilters.map(String::trim).filter(String::isNotBlank).distinct().sorted()
                val cacheKey = "${source.name}:${clean.lowercase()}:${cleanSiteFilters.joinToString(",")}:$boundedLimit"
                getCached(cacheKey)?.let { return@withContext Result.success(it) }

                val candidateLimit =
                    (boundedLimit * SEARCH_CANDIDATE_MULTIPLIER).coerceAtMost(MAX_SEARCH_CANDIDATES)
                val searchQuery = buildSearchQuery(clean, cleanSiteFilters)
                val candidates = fetchSearchCandidates(searchQuery, candidateLimit)
                if (candidates.isEmpty()) {
                    throw IOException(
                        "Universal search returned no public links. Try a different query or paste a media URL.",
                    )
                }

                val resolved = mutableListOf<ResultItem>()
                for (candidateBatch in candidates.chunked(MAX_RESOLVERS)) {
                    val batchResults =
                        coroutineScope {
                            candidateBatch
                                .map { candidate ->
                                    async(Dispatchers.IO) {
                                        try {
                                            resolveCandidate(candidate, source)
                                        } catch (cancelled: CancellationException) {
                                            throw cancelled
                                        } catch (_: Throwable) {
                                            emptyList()
                                        }
                                    }
                                }
                                .awaitAll()
                                .flatten()
                        }
                    if (appendUniqueSearchResults(resolved, batchResults, boundedLimit)) break
                }

                if (resolved.isEmpty()) {
                    throw IOException(
                        "Search found links, but yt-dlp could not resolve them with the installed extractors. Try another query or update yt-dlp.",
                    )
                }

                putCached(cacheKey, resolved)
                Result.success(resolved)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                Result.failure(error)
            }
        }

    internal fun appendUniqueSearchResults(
        target: MutableList<ResultItem>,
        batch: List<ResultItem>,
        limit: Int,
    ): Boolean {
        if (limit <= 0) return true

        val knownUrls = target.mapTo(mutableSetOf()) { it.url }
        for (item in batch) {
            if (knownUrls.add(item.url)) target.add(item)
            if (target.size >= limit) return true
        }
        return target.size >= limit
    }

    internal fun buildSearchQuery(query: String, siteFilters: List<String>): String {
        val validDomains =
            siteFilters
                .map { it.trim().lowercase() }
                .filter { domain ->
                    domain.matches(Regex("[a-z0-9.-]+")) &&
                        domain.contains('.') &&
                        !domain.startsWith('.') &&
                        !domain.endsWith('.') &&
                        ".." !in domain
                }
                .distinct()
        if (validDomains.isEmpty()) return query.trim()

        val siteQuery = validDomains.joinToString(" OR ") { "site:$it" }
        return "($siteQuery) ${query.trim()}"
    }

    private fun fetchSearchCandidates(query: String, limit: Int): List<SearchCandidate> {
        val encoded = URLEncoder.encode(query, StandardCharsets.UTF_8.toString())
        val endpoints =
            listOf(
                "https://html.duckduckgo.com/html/?q=$encoded",
                "https://lite.duckduckgo.com/lite/?q=$encoded",
            )

        var lastError: IOException? = null
        for (endpoint in endpoints) {
            val request =
                Request.Builder()
                    .url(endpoint)
                    .header(
                        "User-Agent",
                        "Mozilla/5.0 (Linux; Android 10) AppleWebKit/537.36 " +
                            "(KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36",
                    )
                    .header("Accept", "text/html,application/xhtml+xml")
                    .header("Accept-Language", "en-US,en;q=0.9")
                    .build()
            val call = searchClient.newCall(request)
            synchronized(processLock) {
                activeSearchCall?.cancel()
                activeSearchCall = call
            }

            val html =
                try {
                    call.execute().use { response ->
                        if (!response.isSuccessful) {
                            throw IOException("Universal search service returned HTTP ${response.code}")
                        }
                        response.body?.string().orEmpty()
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: IOException) {
                    lastError = error
                    ""
                } finally {
                    synchronized(processLock) {
                        if (activeSearchCall === call) activeSearchCall = null
                    }
                }

            val candidates = parseSearchCandidates(html, limit)
            if (candidates.isNotEmpty()) return candidates
        }
        lastError?.let { throw it }
        return emptyList()
    }

    private fun resolveCandidate(
        candidate: SearchCandidate,
        source: KirinSearchStore.SearchSource,
    ): List<ResultItem> {
        val processId = "kirin-universal-${UUID.randomUUID()}"
        activeProcessIds.add(processId)
        val raw =
            try {
                DownloadUtil.fetchSearchMetadata(candidate.url, processId).getOrThrow().trim()
            } finally {
                activeProcessIds.remove(processId)
            }
        if (raw.isBlank()) return emptyList()

        val root = runCatching { JSONObject(raw) }.getOrNull() ?: return emptyList()
        val entries = root.optJSONArray("entries")
        if (entries != null) {
            return buildList {
                    for (index in 0 until entries.length()) {
                        val entry = entries.optJSONObject(index) ?: continue
                        parseEntry(entry, candidate, source)?.let(::add)
                    }
                }
                .distinctBy { it.url }
        }

        return listOfNotNull(parseEntry(root, candidate, source))
    }

    private fun parseEntry(
        entry: JSONObject,
        candidate: SearchCandidate,
        source: KirinSearchStore.SearchSource,
    ): ResultItem? {
        val url =
            sequenceOf(
                    entry.optString("webpage_url"),
                    entry.optString("original_url"),
                    entry.optString("url"),
                    candidate.url,
                )
                .firstOrNull { looksLikeMediaUrl(it) }
                ?: return null

        val title =
            sequenceOf(entry.optString("title"), entry.optString("fulltitle"), candidate.title)
                .firstOrNull { it.isNotBlank() }
                .orEmpty()
        if (title.isBlank()) return null

        val creator =
            sequenceOf(
                    entry.optString("creator"),
                    entry.optString("channel"),
                    entry.optString("uploader"),
                    entry.optString("artist"),
                    entry.optString("album_artist"),
                    entry.optString("uploader_id"),
                )
                .firstOrNull { it.isNotBlank() }
                .orEmpty()

        val thumbnails = entry.optJSONArray("thumbnails")
        val thumbnail =
            entry.optString("thumbnail").takeIf { looksLikeMediaUrl(it) }
                ?: thumbnails?.let { values ->
                    (values.length() - 1 downTo 0)
                        .firstNotNullOfOrNull { index ->
                            values.optJSONObject(index)
                                ?.optString("url")
                                ?.takeIf { looksLikeMediaUrl(it) }
                        }
                }

        val duration =
            if (entry.has("duration") && !entry.isNull("duration")) {
                entry.optDouble("duration").takeIf { !it.isNaN() && it >= 0.0 }?.toInt()
            } else {
                null
            }
        val extractor =
            sequenceOf(entry.optString("extractor_key"), entry.optString("extractor"))
                .firstOrNull { it.isNotBlank() }
                ?: runCatching { URI(url).host?.removePrefix("www.") }.getOrNull()
                ?: "yt-dlp"

        val viewCount =
            if (entry.has("view_count") && !entry.isNull("view_count")) {
                entry.optLong("view_count").takeIf { it >= 0L }
            } else {
                null
            }
        val uploadTimestamp =
            when {
                entry.has("timestamp") && !entry.isNull("timestamp") ->
                    entry.optLong("timestamp").takeIf { it > 0L }
                entry.optString("upload_date").length == 8 ->
                    runCatching {
                            val date = entry.optString("upload_date")
                            java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.US)
                                .parse(date)
                                ?.time
                                ?.div(1000L)
                        }
                        .getOrNull()
                else -> null
            }

        return ResultItem(
            id = entry.optString("id").ifBlank { url },
            title = cleanText(title),
            url = url,
            thumbnail = thumbnail,
            creator = cleanText(creator),
            durationSeconds = duration,
            source = source,
            extractor = extractor,
            viewCount = viewCount,
            uploadTimestamp = uploadTimestamp,
        )
    }

    fun looksLikeMediaUrl(text: String): Boolean {
        val uri = runCatching { URI(text.trim()) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase()
        return (scheme == "http" || scheme == "https") && !uri.host.isNullOrBlank()
    }

    /**
     * Keeps direct video pages out of Global Feed's collection detection.
     * Also recognizes direct media files and streaming manifests from any host.
     */
    fun looksLikeDirectVideoUrl(text: String): Boolean {
        val uri = runCatching { URI(text.trim()) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase()
        if (scheme != "http" && scheme != "https") return false

        val host = uri.host?.lowercase()?.removePrefix("www.") ?: return false
        val path = uri.path.orEmpty().lowercase()
        val extension = path.substringAfterLast('/').substringAfterLast('.', "")

        return when {
            host == "youtu.be" -> true
            (host == "youtube.com" || host.endsWith(".youtube.com")) &&
                (path == "/watch" || path.startsWith("/shorts/") || path.startsWith("/live/")) -> true
            (host == "bilibili.com" || host.endsWith(".bilibili.com")) &&
                path.startsWith("/video/") -> true
            extension in DIRECT_VIDEO_EXTENSIONS -> true
            else -> false
        }
    }

    private val DIRECT_VIDEO_EXTENSIONS =
        setOf(
            "mp4",
            "m4v",
            "mkv",
            "webm",
            "mov",
            "avi",
            "flv",
            "wmv",
            "mpeg",
            "mpg",
            "3gp",
            "m3u8",
            "mpd",
            "ts",
        )

    @Synchronized
    private fun getCached(key: String): List<ResultItem>? {
        pruneCacheLocked()
        val entry = cache[key] ?: return null
        if (System.currentTimeMillis() - entry.createdAt > CACHE_TTL_MS) {
            cache.remove(key)
            return null
        }
        return entry.items
    }

    @Synchronized
    private fun putCached(key: String, items: List<ResultItem>) {
        pruneCacheLocked()
        cache[key] = CacheEntry(System.currentTimeMillis(), items)
        while (cache.size > MAX_CACHE_ENTRIES) {
            val oldestKey = cache.entries.firstOrNull()?.key ?: break
            cache.remove(oldestKey)
        }
    }

    private fun pruneCacheLocked(now: Long = System.currentTimeMillis()) {
        val expired = cache.filterValues { entry -> now - entry.createdAt > CACHE_TTL_MS }.keys.toList()
        expired.forEach(cache::remove)
    }

    /** Stops the current universal search only; download queue tasks are not affected. */
    fun cancelActiveSearch() {
        val (processIds, searchCall) =
            synchronized(processLock) {
                val ids = activeProcessIds.toList()
                val call = activeSearchCall
                activeSearchCall = null
                ids to call
            }
        searchCall?.cancel()
        processIds.forEach { processId ->
            runCatching { YoutubeDL.destroyProcessById(processId) }
        }
    }

    internal fun parseSearchCandidates(
        html: String,
        limit: Int,
    ): List<SearchCandidate> {
        if (limit <= 0 || html.isBlank()) return emptyList()

        val anchorPattern = Regex("""(?is)<a\b([^>]*)>(.*?)</a\s*>""")
        val attributePattern = Regex("""(?is)\b([a-z_:][-a-z0-9_:.]*)\s*=\s*["']([^"']*)["']""")
        val candidates = LinkedHashMap<String, SearchCandidate>()

        for (match in anchorPattern.findAll(html)) {
            val attributes =
                attributePattern.findAll(match.groupValues[1])
                    .associate { it.groupValues[1].lowercase() to it.groupValues[2] }
            val classes = attributes["class"].orEmpty().split(Regex("\\s+"))
            if (classes.none { it == "result__a" || it == "result-link" }) continue

            val url = normalizeSearchResultUrl(attributes["href"].orEmpty()) ?: continue
            val title = cleanText(match.groupValues[2])
            if (title.isBlank()) continue

            candidates.putIfAbsent(url, SearchCandidate(url, title))
            if (candidates.size >= limit) break
        }
        return candidates.values.toList()
    }

    internal fun normalizeSearchResultUrl(rawUrl: String): String? {
        val decoded = decodeHtmlEntities(rawUrl.trim())
        if (decoded.isBlank()) return null

        val absolute =
            when {
                decoded.startsWith("//") -> "https:$decoded"
                decoded.startsWith("/") -> "https://duckduckgo.com$decoded"
                else -> decoded
            }
        val sourceUri = runCatching { URI(absolute) }.getOrNull() ?: return null
        val sourceHost = sourceUri.host?.lowercase().orEmpty()
        val isDuckDuckGoHost =
            sourceHost == "duckduckgo.com" || sourceHost.endsWith(".duckduckgo.com")
        val target =
            if (isDuckDuckGoHost) {
                queryParameter(sourceUri, "uddg") ?: return null
            } else {
                absolute
            }

        val uri = runCatching { URI(target) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase()
        if (scheme != "http" && scheme != "https") return null
        val host = uri.host?.lowercase().orEmpty()
        if (host.isBlank()) return null
        if (host == "duckduckgo.com" || host.endsWith(".duckduckgo.com")) return null
        if (host == "localhost" || host == "127.0.0.1" || host == "0.0.0.0") return null

        return runCatching {
                URI(
                        scheme,
                        uri.userInfo,
                        uri.host,
                        uri.port,
                        uri.path,
                        uri.query,
                        null,
                    )
                    .toASCIIString()
            }
            .getOrNull()
    }

    private fun queryParameter(uri: URI, name: String): String? =
        uri.rawQuery
            ?.split('&')
            ?.firstNotNullOfOrNull { parameter ->
                val separator = parameter.indexOf('=')
                val key =
                    URLDecoder.decode(
                        if (separator >= 0) parameter.substring(0, separator) else parameter,
                        StandardCharsets.UTF_8.toString(),
                    )
                if (key != name) {
                    null
                } else {
                    URLDecoder.decode(
                        if (separator >= 0) parameter.substring(separator + 1) else "",
                        StandardCharsets.UTF_8.toString(),
                    )
                }
            }

    private fun cleanText(value: String): String =
        decodeHtmlEntities(value)
            .replace(Regex("(?is)<[^>]*>"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

    private fun decodeHtmlEntities(value: String): String =
        value
            .replace("&amp;", "&", ignoreCase = true)
            .replace("&quot;", "\"", ignoreCase = true)
            .replace("&#39;", "'", ignoreCase = true)
            .replace("&#x27;", "'", ignoreCase = true)
            .replace("&lt;", "<", ignoreCase = true)
            .replace("&gt;", ">", ignoreCase = true)
            .replace("&nbsp;", " ", ignoreCase = true)
}