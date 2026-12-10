/*
 * SPDX-License-Identifier: GPL-3.0-only
 */
package com.customtube.android

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.localization.ContentCountry
import org.schabi.newpipe.extractor.localization.Localization
import org.schabi.newpipe.extractor.stream.StreamInfo

internal data class ResolvedSubtitleTrack(
    val url: String,
    val mimeType: String,
    val languageTag: String,
    val label: String
)

internal data class ResolvedPlaybackStream(
    val url: String,
    val mimeType: String?,
    val qualityLabel: String,
    val subtitles: List<ResolvedSubtitleTrack> = emptyList()
)

/**
 * Resolves public YouTube video URLs through NewPipe Extractor.
 *
 * The Data API remains the source of feed/search metadata. This resolver is only
 * responsible for turning a selected video ID into a playable media URL/manifest.
 */
internal object NewPipeStreamResolver {
    const val USER_AGENT =
        "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    @Volatile
    private var initialized = false

    suspend fun resolve(videoId: String): ResolvedPlaybackStream = withContext(Dispatchers.IO) {
        resolveBlocking(videoId)
    }

    private fun resolveBlocking(videoId: String): ResolvedPlaybackStream {
        require(videoId.matches(Regex("[A-Za-z0-9_-]{11}"))) {
            "This item does not have a valid YouTube video ID."
        }
        initializeExtractor()

        val watchUrl = "https://www.youtube.com/watch?v=$videoId"
        val info = StreamInfo.getInfo(ServiceList.YouTube, watchUrl)

        // Prefer a progressive stream with both video and audio. It avoids separate-track
        // synchronization and is the simplest native Media3 path.
        val progressive = info.videoStreams
            .filter { !it.isVideoOnly() && it.isUrl() && it.content.startsWith("https://") }
            .maxByOrNull { stream ->
                Regex("(\\d+)").find(stream.resolution)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
            }

        if (progressive != null) {
            return ResolvedPlaybackStream(
                url = progressive.content,
                mimeType = null,
                qualityLabel = progressive.resolution.ifBlank { "Progressive stream" },
                subtitles = info.subtitles.mapNotNull { subtitle ->
                    val format = subtitle.format
                    val mime = format?.mimeType
                    val subtitleUrl = subtitle.content
                    if (!subtitle.isUrl() || mime !in setOf("text/vtt", "application/ttml+xml", "text/srt") ||
                        !subtitleUrl.startsWith("https://")) {
                        null
                    } else {
                        ResolvedSubtitleTrack(
                            url = subtitleUrl,
                            mimeType = mime,
                            languageTag = subtitle.languageTag,
                            label = subtitle.name?.takeIf { it.isNotBlank() } ?: subtitle.displayLanguageName
                        )
                    }
                }
            )
        }

        val hlsUrl = info.hlsUrl?.takeIf { it.startsWith("https://") }
        if (!hlsUrl.isNullOrBlank()) {
            return ResolvedPlaybackStream(
                url = hlsUrl,
                mimeType = "application/x-mpegURL",
                qualityLabel = "HLS adaptive"
            )
        }

        val dashUrl = info.dashMpdUrl?.takeIf { it.startsWith("https://") }
        if (!dashUrl.isNullOrBlank()) {
            return ResolvedPlaybackStream(
                url = dashUrl,
                mimeType = "application/dash+xml",
                qualityLabel = "DASH adaptive"
            )
        }

        throw IllegalStateException(
            "No compatible stream was returned. This video may require sign-in, a verification token, or a format not currently supported."
        )
    }

    private fun initializeExtractor() {
        if (initialized) return
        synchronized(this) {
            if (!initialized) {
                NewPipe.init(
                    CustomTubeExtractorDownloader(),
                    Localization("en", "PH"),
                    ContentCountry("PH")
                )
                initialized = true
            }
        }
    }
}
