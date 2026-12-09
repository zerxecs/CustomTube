package com.customtube.android

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URLEncoder
import java.net.URL
import java.util.Locale

data class VideoComment(val author: String, val text: String, val likes: String, val publishedAt: String)

object YouTubeDataApi {
    private const val BASE = "https://www.googleapis.com/youtube/v3"

    suspend fun load(apiKey: String, query: String = "", category: String = "All"): List<DemoVideo> = withContext(Dispatchers.IO) {
        val categoryId = when (category) {
            "Technology" -> "28"
            "Gaming" -> "20"
            "Music" -> "10"
            "Education" -> "27"
            else -> ""
        }
        require(apiKey.isNotBlank()) { "Add a YouTube Data API key in You settings to load live videos." }
        val ids = if (query.isBlank()) {
            val categoryParam = if (categoryId.isNotBlank()) "&videoCategoryId=$categoryId" else ""
            val response = get("$BASE/videos?part=snippet,contentDetails,statistics&chart=mostPopular&regionCode=PH&maxResults=25$categoryParam&key=${enc(apiKey)}")
            val items = response.getJSONArray("items")
            (0 until items.length()).map { items.getJSONObject(it) }
        } else {
            val categoryParam = if (categoryId.isNotBlank()) "&videoCategoryId=$categoryId" else ""
            val search = get("$BASE/search?part=snippet&type=video&maxResults=25&q=${enc(query)}$categoryParam&key=${enc(apiKey)}")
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
        ids.mapIndexedNotNull { index, item ->
            val snippet = item.optJSONObject("snippet") ?: return@mapIndexedNotNull null
            val videoId = item.optString("id").takeIf { it.isNotBlank() } ?: return@mapIndexedNotNull null
            val stats = item.optJSONObject("statistics")
            val thumbnails = snippet.optJSONObject("thumbnails")
            val thumbnail = listOf("maxres", "high", "medium", "default").firstNotNullOfOrNull { key ->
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
    }


    suspend fun loadComments(apiKey: String, videoId: String): List<VideoComment> = withContext(Dispatchers.IO) {
        require(apiKey.isNotBlank()) { "Connect your YouTube API key to load comments." }
        val response = get("$BASE/commentThreads?part=snippet&videoId=${enc(videoId)}&maxResults=20&order=relevance&textFormat=plainText&key=${enc(apiKey)}")
        val items = response.optJSONArray("items") ?: return@withContext emptyList()
        (0 until items.length()).mapNotNull { index ->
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
    }

    private fun get(url: String): JSONObject {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15000
            readTimeout = 20000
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
