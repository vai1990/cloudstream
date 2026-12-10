package com.example.data.catalog

import com.example.R
import com.example.data.model.CatalogSection
import com.example.data.model.EpisodeItem
import com.example.data.model.MediaItem
import com.example.data.model.MediaType
import com.example.data.model.StreamFormat
import com.example.data.model.StreamSource
import com.example.data.model.SubtitleTrack

class OpenCinemaProvider : CatalogProvider {
    override val id: String = "open_cinema"
    override val name: String = "Open Cinema Studio"
    override val description: String = "Creative Commons & open-source cinema films in multi-bitrate HLS, DASH, and HD MP4."
    override val badge: String = "BUILT-IN"
    override val isBuiltIn: Boolean = true

    private val items: List<MediaItem> = listOf(
        MediaItem(
            id = "oc_tears_of_steel",
            providerId = id,
            providerName = name,
            title = "Tears of Steel",
            tagline = "When memory becomes the final frontier.",
            description = "In an apocalyptic Amsterdam, a group of warriors and scientists gather at the Oude Kerk to stage a desperate technological experiment aimed at saving the world from destructive robots.",
            year = 2012,
            rating = 8.4,
            durationLabel = "12m 14s",
            contentRating = "PG-13",
            type = MediaType.MOVIE,
            genres = listOf("Sci-Fi", "Action", "Cyberpunk"),
            posterRes = R.drawable.img_poster_cyber_1796874129017,
            backdropRes = R.drawable.img_hero_cosmos_1796874126950,
            streams = listOf(
                StreamSource(
                    id = "tos_hls",
                    label = "Adaptive HLS (Multi-Bitrate)",
                    url = "https://demo.unified-streaming.com/k8s/features/stable/video/tears-of-steel/tears-of-steel.ism/.m3u8",
                    format = StreamFormat.HLS,
                    quality = "1080p HLS",
                    serverName = "Unified Streaming CDN"
                ),
                StreamSource(
                    id = "tos_mp4",
                    label = "Direct Progressive MP4",
                    url = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/TearsOfSteel.mp4",
                    format = StreamFormat.MP4,
                    quality = "720p MP4",
                    serverName = "Google Cloud Mirror"
                )
            ),
            subtitles = listOf(
                SubtitleTrack(
                    id = "tos_en",
                    label = "English (WebVTT)",
                    language = "en",
                    url = "https://raw.githubusercontent.com/brenopolanski/html5-video-webvtt-example/master/MIB2-subtitles-pt-BR.vtt"
                )
            ),
            isFeatured = true
        ),
        MediaItem(
            id = "oc_sintel",
            providerId = id,
            providerName = name,
            title = "Sintel",
            tagline = "A solitary journey across frozen peaks for a lost companion.",
            description = "A wandering young warrior named Sintel searches the vast wildlands for a baby dragon she befriended and named Scales, uncovering an unforgettable truth along her quest.",
            year = 2010,
            rating = 8.7,
            durationLabel = "14m 48s",
            contentRating = "PG",
            type = MediaType.MOVIE,
            genres = listOf("Animation", "Fantasy", "Adventure"),
            posterRes = R.drawable.img_poster_wild_1796874129235,
            backdropRes = R.drawable.img_hero_cosmos_1796874126950,
            streams = listOf(
                StreamSource(
                    id = "sintel_hls",
                    label = "Adaptive HLS Master",
                    url = "https://bitdash-a.akamaihd.net/content/sintel/hls/playlist.m3u8",
                    format = StreamFormat.HLS,
                    quality = "1080p HLS",
                    serverName = "Akamai Bitdash"
                ),
                StreamSource(
                    id = "sintel_mp4",
                    label = "Direct HD MP4",
                    url = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4",
                    format = StreamFormat.MP4,
                    quality = "1080p MP4",
                    serverName = "Google Cloud Mirror"
                )
            ),
            isFeatured = true
        ),
        MediaItem(
            id = "oc_big_buck_bunny",
            providerId = id,
            providerName = name,
            title = "Big Buck Bunny",
            tagline = "A gentle giant meets three mischievous forest bullies.",
            description = "In a lush sunlit forest, a large, peaceful rabbit tries to enjoy his morning until a trio of ruthless rodents push his patience too far, sparking an inventive woodland showdown.",
            year = 2008,
            rating = 8.2,
            durationLabel = "9m 56s",
            contentRating = "G",
            type = MediaType.MOVIE,
            genres = listOf("Animation", "Comedy", "Family"),
            posterRes = R.drawable.img_poster_wild_1796874129235,
            backdropRes = R.drawable.img_poster_wild_1796874129235,
            streams = listOf(
                StreamSource(
                    id = "bbb_hls",
                    label = "Mux Adaptive HLS",
                    url = "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8",
                    format = StreamFormat.HLS,
                    quality = "1080p HLS",
                    serverName = "Mux Edge"
                ),
                StreamSource(
                    id = "bbb_dash",
                    label = "Akamai MPEG-DASH 30fps",
                    url = "https://dash.akamaized.net/akamai/bbb_30fps/bbb_30fps.mpd",
                    format = StreamFormat.DASH,
                    quality = "1080p DASH",
                    serverName = "Akamai DASH"
                ),
                StreamSource(
                    id = "bbb_mp4",
                    label = "Direct MP4 Mirror",
                    url = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4",
                    format = StreamFormat.MP4,
                    quality = "720p MP4",
                    serverName = "Google Cloud Mirror"
                )
            )
        ),
        MediaItem(
            id = "oc_elephants_dream",
            providerId = id,
            providerName = name,
            title = "Elephants Dream",
            tagline = "Two travelers inside an endless biomechanical machine.",
            description = "Proog and Emo journey through the surreal, shifting gears of a colossal mechanical world where perception shapes reality itself.",
            year = 2006,
            rating = 7.9,
            durationLabel = "10m 53s",
            contentRating = "PG",
            type = MediaType.MOVIE,
            genres = listOf("Sci-Fi", "Surreal", "Animation"),
            posterRes = R.drawable.img_poster_cyber_1796874129017,
            backdropRes = R.drawable.img_hero_cosmos_1796874126950,
            streams = listOf(
                StreamSource(
                    id = "ed_mp4",
                    label = "Direct HD MP4",
                    url = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4",
                    format = StreamFormat.MP4,
                    quality = "720p MP4",
                    serverName = "Google Cloud Mirror"
                )
            )
        ),
        MediaItem(
            id = "oc_horizon_anthology",
            providerId = id,
            providerName = name,
            title = "Orbital Horizons",
            tagline = "An episodic showcase of adaptive cinema & visual storytelling.",
            description = "Four curated anthology episodes demonstrating seamless season navigation, automatic resume timestamps, and instant adaptive streaming across HLS, DASH, and MP4.",
            year = 2025,
            rating = 9.1,
            durationLabel = "4 Episodes",
            contentRating = "PG",
            type = MediaType.SERIES,
            genres = listOf("Documentary", "Sci-Fi", "Anthology"),
            posterRes = R.drawable.img_poster_orbit_1796874132353,
            backdropRes = R.drawable.img_hero_cosmos_1796874126950,
            episodes = listOf(
                EpisodeItem(
                    id = "oh_s1e1",
                    season = 1,
                    episodeNumber = 1,
                    title = "Signal Above the Aurora",
                    description = "High-altitude visual telemetry paired with adaptive HLS playback.",
                    durationLabel = "1m 00s",
                    thumbnailRes = R.drawable.img_poster_orbit_1796874132353,
                    streams = listOf(
                        StreamSource(
                            id = "oh_e1_mp4",
                            label = "HD Stream (MP4)",
                            url = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerEscapes.mp4",
                            format = StreamFormat.MP4,
                            quality = "1080p",
                            serverName = "Google Cloud CDN"
                        ),
                        StreamSource(
                            id = "oh_e1_hls",
                            label = "Adaptive HLS Backup",
                            url = "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8",
                            format = StreamFormat.HLS,
                            quality = "Adaptive",
                            serverName = "Mux Edge"
                        )
                    )
                ),
                EpisodeItem(
                    id = "oh_s1e2",
                    season = 1,
                    episodeNumber = 2,
                    title = "Ignition & Velocity",
                    description = "Fast-paced cinema test reel engineered for low-latency buffer starts.",
                    durationLabel = "1m 00s",
                    thumbnailRes = R.drawable.img_poster_cyber_1796874129017,
                    streams = listOf(
                        StreamSource(
                            id = "oh_e2_mp4",
                            label = "HD Stream (MP4)",
                            url = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4",
                            format = StreamFormat.MP4,
                            quality = "1080p",
                            serverName = "Google Cloud CDN"
                        )
                    )
                ),
                EpisodeItem(
                    id = "oh_s1e3",
                    season = 1,
                    episodeNumber = 3,
                    title = "Beyond the Canyon Ridge",
                    description = "Exploring expansive mountain roads and rugged terrain in crisp widescreen.",
                    durationLabel = "9m 54s",
                    thumbnailRes = R.drawable.img_hero_cosmos_1796874126950,
                    streams = listOf(
                        StreamSource(
                            id = "oh_e3_mp4",
                            label = "HD Stream (MP4)",
                            url = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/SubaruOutbackOnStreetAndDirt.mp4",
                            format = StreamFormat.MP4,
                            quality = "720p",
                            serverName = "Google Cloud CDN"
                        )
                    )
                ),
                EpisodeItem(
                    id = "oh_s1e4",
                    season = 1,
                    episodeNumber = 4,
                    title = "Midnight Joyride",
                    description = "Season finale featuring dynamic motion, vibrant lighting, and crisp audio.",
                    durationLabel = "1m 00s",
                    thumbnailRes = R.drawable.img_poster_wild_1796874129235,
                    streams = listOf(
                        StreamSource(
                            id = "oh_e4_mp4",
                            label = "HD Stream (MP4)",
                            url = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerJoyrides.mp4",
                            format = StreamFormat.MP4,
                            quality = "1080p",
                            serverName = "Google Cloud CDN"
                        )
                    )
                )
            ),
            isFeatured = true
        )
    )

    override fun getAllItems(): List<MediaItem> = items

    override fun getHomeSections(): List<CatalogSection> = listOf(
        CatalogSection(
            id = "sec_open_cinema_trending",
            title = "Open Cinema Classics",
            subtitle = "Curated Creative Commons features in HLS, DASH & HD MP4",
            providerId = id,
            items = items
        )
    )
}

class AdaptiveStreamsProvider : CatalogProvider {
    override val id: String = "adaptive_streams"
    override val name: String = "Adaptive HLS & DASH Lab"
    override val description: String = "Reference multi-bitrate HLS (.m3u8) and MPEG-DASH (.mpd) broadcasts with closed captions."
    override val badge: String = "HLS / DASH"
    override val isBuiltIn: Boolean = true

    private val items: List<MediaItem> = listOf(
        MediaItem(
            id = "as_apple_bipbop",
            providerId = id,
            providerName = name,
            title = "Apple fMP4 Master Broadcast",
            tagline = "Multi-track HLS with embedded WebVTT captions & audio languages.",
            description = "Official Apple HLS fragmented MP4 reference stream featuring selectable adaptive bitrates, multiple audio renditions, and built-in subtitle tracks.",
            year = 2025,
            rating = 9.0,
            durationLabel = "30m 00s",
            contentRating = "G",
            type = MediaType.LIVE,
            genres = listOf("HLS", "Multi-Track", "Reference"),
            posterRes = R.drawable.img_poster_orbit_1796874132353,
            backdropRes = R.drawable.img_hero_cosmos_1796874126950,
            streams = listOf(
                StreamSource(
                    id = "apple_hls_master",
                    label = "fMP4 Adaptive HLS",
                    url = "https://devstreaming-cdn.apple.com/videos/streaming/examples/img_bipbop_adv_example_fmp4/master.m3u8",
                    format = StreamFormat.HLS,
                    quality = "Adaptive",
                    serverName = "Apple Dev CDN"
                )
            )
        ),
        MediaItem(
            id = "as_akamai_dash",
            providerId = id,
            providerName = name,
            title = "Akamai MPEG-DASH 30fps",
            tagline = "Dynamic Adaptive Streaming over HTTP (.mpd) reference feed.",
            description = "Multi-representation MPEG-DASH stream showcasing Media3 ExoPlayer's native DASH manifest parser and smooth bitrate adaptation.",
            year = 2024,
            rating = 8.6,
            durationLabel = "10m 34s",
            contentRating = "G",
            type = MediaType.LIVE,
            genres = listOf("DASH", "Adaptive", "Animation"),
            posterRes = R.drawable.img_poster_wild_1796874129235,
            backdropRes = R.drawable.img_poster_wild_1796874129235,
            streams = listOf(
                StreamSource(
                    id = "akamai_mpd",
                    label = "MPEG-DASH MPD",
                    url = "https://dash.akamaized.net/akamai/bbb_30fps/bbb_30fps.mpd",
                    format = StreamFormat.DASH,
                    quality = "1080p DASH",
                    serverName = "Akamai Edge"
                )
            )
        ),
        MediaItem(
            id = "as_mux_hls",
            providerId = id,
            providerName = name,
            title = "Mux Edge HLS Stream",
            tagline = "Ultra-fast global HLS playback testbed.",
            description = "Low-startup-latency HTTP Live Streaming broadcast delivered over Mux's global edge network for testing seek accuracy and track switching.",
            year = 2025,
            rating = 8.8,
            durationLabel = "9m 56s",
            contentRating = "G",
            type = MediaType.LIVE,
            genres = listOf("HLS", "Live", "Showcase"),
            posterRes = R.drawable.img_poster_cyber_1796874129017,
            backdropRes = R.drawable.img_hero_cosmos_1796874126950,
            streams = listOf(
                StreamSource(
                    id = "mux_m3u8",
                    label = "Mux HLS Master",
                    url = "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8",
                    format = StreamFormat.HLS,
                    quality = "Adaptive HLS",
                    serverName = "Mux Global"
                )
            )
        ),
        MediaItem(
            id = "as_road_chronicles",
            providerId = id,
            providerName = name,
            title = "Touring Drive Chronicles",
            tagline = "High-definition automotive cinema reel.",
            description = "Widescreen road-test documentary capturing sharp daylight dynamics, crisp engine acoustics, and smooth 1080p decoding.",
            year = 2023,
            rating = 8.1,
            durationLabel = "9m 54s",
            contentRating = "G",
            type = MediaType.MOVIE,
            genres = listOf("Documentary", "Automotive", "HD"),
            posterRes = R.drawable.img_poster_orbit_1796874132353,
            backdropRes = R.drawable.img_hero_cosmos_1796874126950,
            streams = listOf(
                StreamSource(
                    id = "gti_mp4",
                    label = "HD Progressive MP4",
                    url = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/VolkswagenGTIReview.mp4",
                    format = StreamFormat.MP4,
                    quality = "720p MP4",
                    serverName = "Google Cloud CDN"
                ),
                StreamSource(
                    id = "meltdowns_mp4",
                    label = "Short Clip Mirror",
                    url = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerMeltdowns.mp4",
                    format = StreamFormat.MP4,
                    quality = "1080p MP4",
                    serverName = "Google Cloud CDN"
                )
            )
        )
    )

    override fun getAllItems(): List<MediaItem> = items

    override fun getHomeSections(): List<CatalogSection> = listOf(
        CatalogSection(
            id = "sec_adaptive_hls_dash",
            title = "Adaptive HLS & DASH Streams",
            subtitle = "Multi-bitrate manifests with native Media3 ExoPlayer support",
            providerId = id,
            items = items
        )
    )
}
