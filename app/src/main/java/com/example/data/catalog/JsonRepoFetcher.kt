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
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class JsonRepoManifestDto(
    val name: String,
    val description: String = "Community declarative JSON media catalog",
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
                    "Repository URL must start with http:// or https://"
                }
                val request = Request.Builder()
                    .url(cleanUrl)
                    .header("Accept", "application/json")
                    .build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        error("HTTP ${response.code}: Unable to fetch JSON repository")
                    }
                    val body = response.body?.string().orEmpty()
                    if (body.isBlank()) error("Empty response from repository URL")
                    val parsed = adapter.fromJson(body) ?: error("Invalid JSON catalog format")
                    require(parsed.items.isNotEmpty()) { "Catalog JSON contains zero media items" }
                    parsed to body
                }
            }
        }

    fun parseJson(rawJson: String): Result<JsonRepoManifestDto> = runCatching {
        val parsed = adapter.fromJson(rawJson) ?: error("Invalid JSON catalog format")
        require(parsed.items.isNotEmpty()) { "Catalog JSON contains zero media items" }
        parsed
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
                description = dto.description.ifBlank { "Declarative JSON repository stream." },
                year = dto.year,
                rating = dto.rating,
                durationLabel = dto.duration,
                type = mediaType,
                genres = dto.genres.ifEmpty { listOf("Custom Repo", fmt.badge) },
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
            override val badge: String = "JSON REPO"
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
