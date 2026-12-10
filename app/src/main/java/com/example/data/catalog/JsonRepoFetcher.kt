package com.example.data.catalog

import com.example.R
import com.example.data.local.CustomRepoEntity
import com.example.data.model.CatalogSection
import com.example.data.model.MediaItem
import com.example.data.model.MediaType
import com.example.data.model.StreamFormat
import com.example.data.model.StreamSource
import com.example.data.model.SubtitleTrack
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class JsonRepoManifestDto(
    val name: String,
    val description: String = "Declarative media catalog feed",
    val items: List<JsonMediaItemDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class JsonMediaItemDto(
    val id: String,
    val title: String,
    val tagline: String = "",
    val description: String = "",
    val year: Int = 2025,
    val rating: Double = 8.0,
    val duration: String = "HD",
    val type: String = "movie",
    val genres: List<String> = emptyList(),
    val posterUrl: String? = null,
    val streamUrl: String,
    val subtitleUrl: String? = null
)

class JsonRepoFetcher {
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val adapter = moshi.adapter(JsonRepoManifestDto::class.java)

    suspend fun fetchFromUrl(url: String): Result<Pair<JsonRepoManifestDto, String>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val cleanUrl = url.trim()
                require(cleanUrl.startsWith("http://") || cleanUrl.startsWith("https://")) {
                    "URL must start with http:// or https://"
                }
                val request = Request.Builder()
                    .url(cleanUrl)
                    .header("Accept", "application/json, audio/x-mpegurl, application/vnd.apple.mpegurl, text/plain, */*")
                    .header("User-Agent", "StreamVault/1.0")
                    .build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        error("HTTP ${response.code}: Unable to reach feed URL")
                    }
                    val body = response.body?.string().orEmpty()
                    if (body.isBlank()) error("Empty response from URL")
                    val manifest = parseFeedBody(body, cleanUrl).getOrThrow()
                    val normalizedJson = adapter.toJson(manifest)
                    manifest to normalizedJson
                }
            }
        }

    fun parseJson(rawText: String, sourceUrl: String = ""): Result<JsonRepoManifestDto> =
        parseFeedBody(rawText, sourceUrl)

    fun parseFeedBody(rawText: String, sourceUrl: String = ""): Result<JsonRepoManifestDto> = runCatching {
        val trimmed = rawText.trim()
        require(trimmed.isNotEmpty()) { "Feed content is empty." }

        // 1. M3U / M3U8 playlist detection
        if (trimmed.startsWith("#EXTM3U", ignoreCase = true) || trimmed.contains("#EXTINF:")) {
            return@runCatching parseM3uPlaylist(trimmed, sourceUrl)
        }

        // 2. JSON object detection (including CloudStream repo.json detection & flexible schemas)
        if (trimmed.startsWith("{")) {
            val root = JSONObject(trimmed)

            // Detect CloudStream binary plugin repository manifests (repo.json with pluginLists)
            if (root.has("pluginLists") && !root.has("items") && !root.has("streams") && !root.has("channels")) {
                val repoName = root.optString("name", "CloudStream Repository")
                error(
                    "'$repoName' uses CloudStream compiled .cs3 (.dex) plugins. " +
                        "StreamVault cannot dynamically execute external .cs3/.dex binaries for Android security & Google Play policy compliance. " +
                        "Use a declarative JSON media catalog or an M3U/M3U8 playlist URL instead."
                )
            }

            val name = root.optString("name")
                .ifBlank { root.optString("title") }
                .ifBlank { deriveNameFromUrl(sourceUrl) }
            val description = root.optString("description")
                .ifBlank { "Declarative JSON catalog feed" }

            val array = root.optJSONArray("items")
                ?: root.optJSONArray("streams")
                ?: root.optJSONArray("channels")
                ?: root.optJSONArray("movies")
                ?: root.optJSONArray("videos")
                ?: root.optJSONArray("entries")
                ?: error("JSON must contain an 'items', 'streams', 'channels', or 'videos' array with playable stream URLs.")

            val parsedItems = parseJsonItemsArray(array)
            require(parsedItems.isNotEmpty()) {
                "No playable stream URLs (http/https) were found in this JSON catalog."
            }
            return@runCatching JsonRepoManifestDto(
                name = name,
                description = description,
                items = parsedItems
            )
        }

        // 3. Top-level JSON array detection (also detects CloudStream plugins.json)
        if (trimmed.startsWith("[")) {
            val array = JSONArray(trimmed)
            if (isCloudStreamPluginArray(array)) {
                error(
                    "This URL is a CloudStream plugins.json list pointing to compiled .cs3 (.dex) code packages. " +
                        "StreamVault blocks dynamic .dex execution for security compliance. Use a JSON media catalog or M3U/M3U8 playlist instead."
                )
            }
            val parsedItems = parseJsonItemsArray(array)
            require(parsedItems.isNotEmpty()) {
                "No playable media stream URLs were found in this JSON array."
            }
            return@runCatching JsonRepoManifestDto(
                name = deriveNameFromUrl(sourceUrl),
                description = "Imported JSON stream feed (${parsedItems.size} items)",
                items = parsedItems
            )
        }

        error("Unsupported format. Provide a declarative JSON catalog or an M3U/M3U8 playlist URL.")
    }

    private fun isCloudStreamPluginArray(array: JSONArray): Boolean {
        if (array.length() == 0) return false
        var cs3Count = 0
        val sampleSize = minOf(array.length(), 5)
        for (i in 0 until sampleSize) {
            val obj = array.optJSONObject(i) ?: continue
            val url = obj.optString("url").lowercase()
            if (url.endsWith(".cs3") || obj.has("internalName") && obj.has("apiVersion")) {
                cs3Count++
            }
        }
        return cs3Count > 0
    }

    private fun parseJsonItemsArray(array: JSONArray): List<JsonMediaItemDto> {
        val result = mutableListOf<JsonMediaItemDto>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val streamUrl = firstNonBlank(
                obj.optString("streamUrl"),
                obj.optString("stream_url"),
                obj.optString("videoUrl"),
                obj.optString("video_url"),
                obj.optString("src"),
                obj.optString("url")
            )
            if (!isPlayableHttpUrl(streamUrl) || streamUrl.lowercase().endsWith(".cs3")) continue

            val title = firstNonBlank(
                obj.optString("title"),
                obj.optString("name"),
                "Stream #${i + 1}"
            )
            val id = obj.optString("id").ifBlank { "item_${i}_${title.hashCode()}" }
            val poster = firstNonBlank(
                obj.optString("posterUrl"),
                obj.optString("poster_url"),
                obj.optString("poster"),
                obj.optString("logo"),
                obj.optString("thumbnail"),
                obj.optString("iconUrl")
            ).ifBlank { null }
            val subtitle = firstNonBlank(
                obj.optString("subtitleUrl"),
                obj.optString("subtitle_url"),
                obj.optString("subtitles")
            ).ifBlank { null }

            val genres = mutableListOf<String>()
            val genresJson = obj.optJSONArray("genres") ?: obj.optJSONArray("categories")
            if (genresJson != null) {
                for (g in 0 until genresJson.length()) {
                    val v = genresJson.optString(g).trim()
                    if (v.isNotEmpty()) genres += v
                }
            } else {
                val singleGroup = firstNonBlank(obj.optString("group"), obj.optString("category"))
                if (singleGroup.isNotBlank()) genres += singleGroup
            }

            result += JsonMediaItemDto(
                id = id,
                title = title,
                tagline = obj.optString("tagline"),
                description = obj.optString("description"),
                year = obj.optInt("year", 2025),
                rating = obj.optDouble("rating", 8.0),
                duration = obj.optString("duration").ifBlank { StreamFormat.inferFromUrl(streamUrl).badge },
                type = obj.optString("type").ifBlank {
                    if (streamUrl.lowercase().contains(".m3u8")) "live" else "movie"
                },
                genres = genres,
                posterUrl = poster,
                streamUrl = streamUrl,
                subtitleUrl = subtitle
            )
        }
        return result
    }

    private fun parseM3uPlaylist(content: String, sourceUrl: String): JsonRepoManifestDto {
        val lines = content.lines()
        val items = mutableListOf<JsonMediaItemDto>()
        var pendingTitle = ""
        var pendingLogo: String? = null
        var pendingGroup: String? = null

        val logoRegex = Regex("""tvg-logo="([^"]+)"""")
        val groupRegex = Regex("""group-title="([^"]+)"""")

        for (rawLine in lines) {
            val line = rawLine.trim()
            if (line.isEmpty()) continue
            if (line.startsWith("#EXTINF", ignoreCase = true)) {
                pendingLogo = logoRegex.find(line)?.groupValues?.getOrNull(1)?.takeIf { it.startsWith("http") }
                pendingGroup = groupRegex.find(line)?.groupValues?.getOrNull(1)?.takeIf { it.isNotBlank() }
                val commaIdx = line.lastIndexOf(',')
                pendingTitle = if (commaIdx >= 0 && commaIdx + 1 < line.length) {
                    line.substring(commaIdx + 1).trim()
                } else {
                    "Live Channel"
                }
            } else if (!line.startsWith("#") && isPlayableHttpUrl(line)) {
                val idx = items.size + 1
                val title = pendingTitle.ifBlank { "Channel $idx" }
                val fmt = StreamFormat.inferFromUrl(line)
                items += JsonMediaItemDto(
                    id = "m3u_${idx}_${line.hashCode()}",
                    title = title,
                    tagline = pendingGroup ?: "M3U Playlist Stream",
                    description = "Imported from M3U playlist (${fmt.badge}).",
                    year = 2025,
                    rating = 8.0,
                    duration = if (fmt == StreamFormat.HLS) "LIVE" else fmt.badge,
                    type = if (fmt == StreamFormat.HLS) "live" else "movie",
                    genres = listOfNotNull(pendingGroup, fmt.badge),
                    posterUrl = pendingLogo,
                    streamUrl = line
                )
                pendingTitle = ""
                pendingLogo = null
                pendingGroup = null
                if (items.size >= 150) break // Cap per playlist for smooth UI & Room storage
            }
        }

        require(items.isNotEmpty()) { "M3U playlist contains no playable HTTP/HTTPS stream URLs." }
        return JsonRepoManifestDto(
            name = deriveNameFromUrl(sourceUrl, fallback = "M3U Playlist"),
            description = "M3U/M3U8 playlist feed (${items.size} streams)",
            items = items
        )
    }

    private fun isPlayableHttpUrl(url: String): Boolean {
        val lower = url.trim().lowercase()
        return lower.startsWith("http://") || lower.startsWith("https://")
    }

    private fun firstNonBlank(vararg values: String): String {
        return values.firstOrNull { it.isNotBlank() }?.trim().orEmpty()
    }

    private fun deriveNameFromUrl(url: String, fallback: String = "Custom Catalog"): String {
        if (url.isBlank()) return fallback
        val segment = url.substringAfterLast('/').substringBefore('?').substringBeforeLast('.')
        return segment.replace('-', ' ').replace('_', ' ').trim()
            .replaceFirstChar { it.uppercase() }
            .ifBlank { fallback }
    }

    fun toProvider(entity: CustomRepoEntity): CatalogProvider? {
        val parsed = runCatching { adapter.fromJson(entity.cachedJson) }.getOrNull() ?: return null
        val fallbackPosters = listOf(
            R.drawable.img_poster_cyber_1796874129017,
            R.drawable.img_poster_wild_1796874129235,
            R.drawable.img_poster_orbit_1796874132353
        )
        val mapped = parsed.items.mapIndexed { index, dto ->
            val mediaType = when (dto.type.lowercase()) {
                "series" -> MediaType.SERIES
                "live" -> MediaType.LIVE
                else -> MediaType.MOVIE
            }
            val fmt = StreamFormat.inferFromUrl(dto.streamUrl)
            MediaItem(
                id = "${entity.id}_${dto.id}",
                providerId = entity.id,
                providerName = entity.name,
                title = dto.title,
                tagline = dto.tagline.ifBlank { "From ${entity.name}" },
                description = dto.description.ifBlank { "Declarative repository stream." },
                year = dto.year,
                rating = dto.rating,
                durationLabel = dto.duration,
                type = mediaType,
                genres = dto.genres.ifEmpty { listOf("Custom Feed", fmt.badge) },
                posterRes = if (dto.posterUrl.isNullOrBlank()) fallbackPosters[index % fallbackPosters.size] else null,
                backdropRes = R.drawable.img_hero_cosmos_1796874126950,
                posterUrl = dto.posterUrl,
                streams = listOf(
                    StreamSource(
                        id = "${dto.id}_src",
                        label = "${fmt.badge} Stream",
                        url = dto.streamUrl,
                        format = fmt,
                        quality = fmt.badge,
                        serverName = entity.name
                    )
                ),
                subtitles = if (!dto.subtitleUrl.isNullOrBlank()) {
                    listOf(
                        SubtitleTrack(
                            id = "${dto.id}_sub",
                            label = "External Subtitles",
                            language = "en",
                            url = dto.subtitleUrl
                        )
                    )
                } else emptyList()
            )
        }

        return object : CatalogProvider {
            override val id: String = entity.id
            override val name: String = entity.name
            override val description: String = entity.description
            override val badge: String = if (entity.url.lowercase().contains(".m3u")) "M3U" else "JSON REPO"
            override val isBuiltIn: Boolean = false
            override fun getAllItems(): List<MediaItem> = mapped
            override fun getHomeSections(): List<CatalogSection> = listOf(
                CatalogSection(
                    id = "sec_${entity.id}",
                    title = entity.name,
                    subtitle = entity.description,
                    providerId = entity.id,
                    items = mapped
                )
            )
        }
    }

    companion object {
        const val SAMPLE_JSON_CATALOG: String = """{
  "name": "Indie Sci-Fi Feed",
  "description": "Declarative sample JSON repository with open test streams",
  "items": [
    {
      "id": "indie_fun",
      "title": "Neon Velocity",
      "tagline": "High-contrast kinetic showcase reel",
      "description": "Imported via StreamVault's declarative JSON repository parser without executing external code.",
      "year": 2025,
      "rating": 8.5,
      "duration": "1m 00s",
      "type": "movie",
      "genres": ["Sci-Fi", "Short", "JSON Repo"],
      "streamUrl": "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerFun.mp4"
    },
    {
      "id": "indie_bullrun",
      "title": "Desert Rally Live",
      "tagline": "Dust, speed, and desert horizons",
      "description": "Open cinema rally footage streamed directly from a declarative JSON catalog feed.",
      "year": 2024,
      "rating": 8.3,
      "duration": "1m 00s",
      "type": "movie",
      "genres": ["Action", "Documentary", "JSON Repo"],
      "streamUrl": "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/WeAreGoingOnBullrun.mp4"
    }
  ]
}"""
    }
}
