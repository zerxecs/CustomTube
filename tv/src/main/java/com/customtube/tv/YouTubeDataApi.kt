package com.customtube.tv

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URLEncoder
import java.net.URL
import java.util.Locale
import java.security.MessageDigest

data class VideoComment(val author: String, val text: String, val likes: String, val publishedAt: String)

object YouTubeDataApi {
    private const val BASE = "https://www.googleapis.com/youtube/v3"
    private const val VIDEO_CACHE_TTL_MS = 5 * 60 * 1000L
    private const val COMMENT_CACHE_TTL_MS = 10 * 60 * 1000L
    private const val MAX_CACHE_ENTRIES = 24

    private data class CacheEntry<T>(val savedAt: Long, val value: T)
    private val videoCache = object : LinkedHashMap<String, CacheEntry<List<DemoVideo>>>(16, 0.75f, true) {}
    private val commentCache = object : LinkedHashMap<String, CacheEntry<List<VideoComment>>>(16, 0.75f, true) {}

    private fun cacheKey(vararg parts: String): String {
        val raw = parts.joinToString("|")
        return MessageDigest.getInstance("SHA-256")
            .digest(raw.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
    }

    private fun <T> cached(
        cache: LinkedHashMap<String, CacheEntry<T>>,
        key: String,
        ttl: Long
    ): T? = synchronized(cache) {
        val entry = cache[key] ?: return@synchronized null
        if (System.currentTimeMillis() - entry.savedAt > ttl) {
            cache.remove(key)
            null
        } else entry.value
    }

    private fun <T> store(
        cache: LinkedHashMap<String, CacheEntry<T>>,
        key: String,
        value: T
    ) = synchronized(cache) {
        cache[key] = CacheEntry(System.currentTimeMillis(), value)
        while (cache.size > MAX_CACHE_ENTRIES) {
            val oldest = cache.entries.iterator()
            if (oldest.hasNext()) {
                oldest.next()
                oldest.remove()
            } else break
        }
    }

    suspend fun load(apiKey: String, query: String = "", category: String = "All"): List<DemoVideo> = withContext(Dispatchers.IO) {
        val normalizedQuery = query.trim()
        val key = cacheKey(apiKey, normalizedQuery.lowercase(Locale.ROOT), category)
        cached(videoCache, key, VIDEO_CACHE_TTL_MS)?.let { return@withContext it }

        val categoryId = when (category) {
            "Technology" -> "28"
            "Gaming" -> "20"
            "Music" -> "10"
            "Education" -> "27"
            else -> ""
        }
        require(apiKey.isNotBlank()) { "Add a YouTube Data API key in the Owner Control Room to load live videos." }
        val ids = if (normalizedQuery.isBlank()) {
            val categoryParam = if (categoryId.isNotBlank()) "&videoCategoryId=$categoryId" else ""
            val response = get("$BASE/videos?part=snippet,contentDetails,statistics&chart=mostPopular&regionCode=PH&maxResults=25$categoryParam&key=${enc(apiKey)}")
            val items = response.getJSONArray("items")
            (0 until items.length()).map { items.getJSONObject(it) }
        } else {
            val categoryParam = if (categoryId.isNotBlank()) "&videoCategoryId=$categoryId" else ""
            val search = get("$BASE/search?part=snippet&type=video&maxResults=25&q=${enc(normalizedQuery)}$categoryParam&key=${enc(apiKey)}")
            val searchItems = search.getJSONArray("items")
            val videoIds = (0 until searchItems.length()).mapNotNull { i ->
                searchItems.getJSONObject(i).optJSONObject("id")?.optString("videoId")?.takeIf { it.isNotBlank() }
            }
            if (videoIds.isEmpty()) emptyList() else {
                val details = get("$BASE/videos?part=snippet,contentDetails,statistics&id=${enc(videoIds.joinToString(","))}&key=${enc(apiKey)}")
                val detailItems = details.getJSONArray("items")
                (0 until detailItems.length()).map { detailItems.getJSONObject(it) }
            }
        }
        val parsedVideos = ids.mapIndexedNotNull { index, item ->
            val snippet = item.optJSONObject("snippet") ?: return@mapIndexedNotNull null
            val videoId = item.optString("id").takeIf { it.isNotBlank() } ?: return@mapIndexedNotNull null
            val stats = item.optJSONObject("statistics")
            val thumbnails = snippet.optJSONObject("thumbnails")
            // Feed cards are small; prefer a lighter thumbnail and reserve maxres as fallback.
            val thumbnail = listOf("high", "medium", "default", "maxres").firstNotNullOfOrNull { key ->
                thumbnails?.optJSONObject(key)?.optString("url")?.takeIf { it.startsWith("https://") }
            }.orEmpty()
            val duration = item.optJSONObject("contentDetails")?.optString("duration").orEmpty()
            val color = listOf(0xFF315C83, 0xFF795548, 0xFF5B4389, 0xFF376B61, 0xFF3C6970)[index % 5]
            DemoVideo(
                id = videoId,
                title = snippet.optString("title", "Untitled video"),
                channel = snippet.optString("channelTitle", "YouTube creator"),
                description = snippet.optString("description"),
                views = formatViews(stats?.optString("viewCount").orEmpty()),
                age = snippet.optString("publishedAt").take(10),
                duration = formatDuration(duration),
                category = "YouTube",
                color = androidx.compose.ui.graphics.Color(color),
                videoId = videoId,
                thumbnailUrl = thumbnail
            )
        }
        store(videoCache, key, parsedVideos)
        parsedVideos
    }


    suspend fun loadComments(apiKey: String, videoId: String): List<VideoComment> = withContext(Dispatchers.IO) {
        require(apiKey.isNotBlank()) { "Connect your YouTube API key to load comments." }
        val key = cacheKey(apiKey, videoId)
        cached(commentCache, key, COMMENT_CACHE_TTL_MS)?.let { return@withContext it }
        val response = get("$BASE/commentThreads?part=snippet&videoId=${enc(videoId)}&maxResults=20&order=relevance&textFormat=plainText&key=${enc(apiKey)}")
        val items = response.optJSONArray("items") ?: return@withContext emptyList()
        val parsedComments = (0 until items.length()).mapNotNull { index ->
            val thread = items.optJSONObject(index) ?: return@mapNotNull null
            val snippet = thread.optJSONObject("snippet")?.optJSONObject("topLevelComment")?.optJSONObject("snippet")
                ?: return@mapNotNull null
            VideoComment(
                author = snippet.optString("authorDisplayName", "YouTube user"),
                text = snippet.optString("textDisplay").ifBlank { snippet.optString("textOriginal") },
                likes = snippet.optString("likeCount", "0"),
                publishedAt = snippet.optString("publishedAt").take(10)
            )
        }.filter { it.text.isNotBlank() }
        store(commentCache, key, parsedComments)
        parsedComments
    }

    private fun get(url: String): JSONObject {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10000
            readTimeout = 15000
            setRequestProperty("Accept", "application/json")
        }
        return try {
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream.bufferedReader().use { it.readText() }
            if (code !in 200..299) {
                val message = runCatching { JSONObject(body).optJSONObject("error")?.optString("message") }.getOrNull()
                throw IllegalStateException(message?.takeIf { it.isNotBlank() } ?: "YouTube API request failed (HTTP $code).")
            }
            JSONObject(body)
        } finally {
            connection.disconnect()
        }
    }

    private fun enc(value: String) = URLEncoder.encode(value, Charsets.UTF_8.name())

    private fun formatViews(raw: String): String {
        val count = raw.toLongOrNull() ?: return "Views unavailable"
        return when {
            count >= 1_000_000_000 -> String.format(Locale.US, "%.1fB views", count / 1_000_000_000.0)
            count >= 1_000_000 -> String.format(Locale.US, "%.1fM views", count / 1_000_000.0)
            count >= 1_000 -> String.format(Locale.US, "%.1fK views", count / 1_000.0)
            else -> "$count views"
        }
    }

    private fun formatDuration(raw: String): String {
        val match = Regex("PT(?:(\\d+)H)?(?:(\\d+)M)?(?:(\\d+)S)?").matchEntire(raw) ?: return ""
        val hours = match.groupValues[1].toIntOrNull() ?: 0
        val minutes = match.groupValues[2].toIntOrNull() ?: 0
        val seconds = match.groupValues[3].toIntOrNull() ?: 0
        return if (hours > 0) String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        else String.format(Locale.US, "%d:%02d", minutes, seconds)
    }
}
