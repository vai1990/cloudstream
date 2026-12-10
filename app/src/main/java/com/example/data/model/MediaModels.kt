package com.example.data.model

import androidx.annotation.DrawableRes

enum class MediaType(val label: String) {
    MOVIE("Movie"),
    SERIES("Series"),
    LIVE("Live Stream")
}

enum class StreamFormat(val mimeType: String, val badge: String) {
    HLS("application/x-mpegURL", "HLS"),
    DASH("application/dash+xml", "DASH"),
    MP4("video/mp4", "MP4");

    companion object {
        fun inferFromUrl(url: String): StreamFormat {
            val lower = url.lowercase()
            return when {
                lower.contains(".m3u8") || lower.contains("hls") -> HLS
                lower.contains(".mpd") || lower.contains("dash") -> DASH
                else -> MP4
            }
        }
    }
}

data class StreamSource(
    val id: String,
    val label: String,
    val url: String,
    val format: StreamFormat = StreamFormat.inferFromUrl(url),
    val quality: String = "HD",
    val serverName: String = "Direct CDN"
)

data class SubtitleTrack(
    val id: String,
    val label: String,
    val language: String,
    val url: String,
    val mimeType: String = "text/vtt"
)

data class EpisodeItem(
    val id: String,
    val season: Int,
    val episodeNumber: Int,
    val title: String,
    val description: String,
    val durationLabel: String,
    @DrawableRes val thumbnailRes: Int? = null,
    val thumbnailUrl: String? = null,
    val streams: List<StreamSource>,
    val subtitles: List<SubtitleTrack> = emptyList()
)

data class MediaItem(
    val id: String,
    val providerId: String,
    val providerName: String,
    val title: String,
    val tagline: String,
    val description: String,
    val year: Int,
    val rating: Double,
    val durationLabel: String,
    val contentRating: String = "PG",
    val type: MediaType,
    val genres: List<String>,
    @DrawableRes val posterRes: Int? = null,
    @DrawableRes val backdropRes: Int? = null,
    val posterUrl: String? = null,
    val backdropUrl: String? = null,
    val streams: List<StreamSource> = emptyList(),
    val subtitles: List<SubtitleTrack> = emptyList(),
    val episodes: List<EpisodeItem> = emptyList(),
    val isFeatured: Boolean = false
) {
    val primaryStreams: List<StreamSource>
        get() = if (streams.isNotEmpty()) streams else episodes.firstOrNull()?.streams.orEmpty()

    val primaryFormatBadge: String
        get() = primaryStreams.firstOrNull()?.format?.badge ?: "HD"
}

data class CatalogSection(
    val id: String,
    val title: String,
    val subtitle: String,
    val providerId: String,
    val items: List<MediaItem>
)

data class CatalogProviderSummary(
    val id: String,
    val name: String,
    val description: String,
    val badge: String,
    val repoUrl: String?,
    val isBuiltIn: Boolean,
    val isEnabled: Boolean,
    val itemCount: Int
)

data class PlaybackRequest(
    val mediaId: String,
    val episodeId: String? = null,
    val title: String,
    val subtitle: String,
    val streams: List<StreamSource>,
    val subtitles: List<SubtitleTrack> = emptyList(),
    val startPositionMs: Long = 0L,
    @DrawableRes val posterRes: Int? = null,
    val posterUrl: String? = null
)
