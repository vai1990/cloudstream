package com.example.data.catalog

import com.example.data.local.BookmarkEntity
import com.example.data.local.CustomRepoEntity
import com.example.data.local.PlayerPreferences
import com.example.data.local.PlayerPreferencesStore
import com.example.data.local.StreamVaultDatabase
import com.example.data.local.UserProfileEntity
import com.example.data.local.WatchHistoryEntity
import com.example.data.model.CatalogProviderSummary
import com.example.data.model.CatalogSection
import com.example.data.model.MediaItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.util.UUID

data class CatalogSnapshot(
    val providers: List<CatalogProviderSummary>,
    val sections: List<CatalogSection>,
    val allItems: List<MediaItem>,
    val featuredItems: List<MediaItem>
)

class StreamVaultRepository(
    private val db: StreamVaultDatabase,
    private val prefsStore: PlayerPreferencesStore,
    private val jsonRepoFetcher: JsonRepoFetcher = JsonRepoFetcher()
) {
    private val builtInProviders: List<CatalogProvider> = listOf(
        OpenCinemaProvider(),
        AdaptiveStreamsProvider()
    )

    val profiles: Flow<List<UserProfileEntity>> = db.profileDao().observeProfiles()
    val preferences: Flow<PlayerPreferences> = prefsStore.preferences
    val customRepos: Flow<List<CustomRepoEntity>> = db.customRepoDao().observeRepos()

    val catalogSnapshot: Flow<CatalogSnapshot> = combine(
        db.customRepoDao().observeRepos(),
        prefsStore.preferences
    ) { customEntities, prefs ->
        val summaries = mutableListOf<CatalogProviderSummary>()
        val activeProviders = mutableListOf<CatalogProvider>()

        builtInProviders.forEach { provider ->
            val enabled = provider.id !in prefs.disabledBuiltInProviders
            summaries += CatalogProviderSummary(
                id = provider.id,
                name = provider.name,
                description = provider.description,
                badge = provider.badge,
                repoUrl = null,
                isBuiltIn = true,
                isEnabled = enabled,
                itemCount = provider.getAllItems().size
            )
            if (enabled) activeProviders += provider
        }

        customEntities.forEach { entity ->
            val parsedProvider = jsonRepoFetcher.toProvider(entity)
            summaries += CatalogProviderSummary(
                id = entity.id,
                name = entity.name,
                description = entity.description,
                badge = "JSON REPO",
                repoUrl = entity.url,
                isBuiltIn = false,
                isEnabled = entity.isEnabled,
                itemCount = parsedProvider?.getAllItems()?.size ?: entity.itemCount
            )
            if (entity.isEnabled && parsedProvider != null) {
                activeProviders += parsedProvider
            }
        }

        val allItems = activeProviders.flatMap { it.getAllItems() }
        val sections = activeProviders.flatMap { it.getHomeSections() }
        val featured = allItems.filter { it.isFeatured }.ifEmpty { allItems.take(3) }

        CatalogSnapshot(
            providers = summaries,
            sections = sections,
            allItems = allItems,
            featuredItems = featured
        )
    }

    suspend fun ensureDefaultProfiles() {
        if (db.profileDao().countProfiles() == 0) {
            db.profileDao().insertProfile(
                UserProfileEntity(name = "Main Cinema", avatarIndex = 0, accentIndex = 0, isKids = false)
            )
            db.profileDao().insertProfile(
                UserProfileEntity(name = "Family Room", avatarIndex = 1, accentIndex = 1, isKids = true)
            )
            db.profileDao().insertProfile(
                UserProfileEntity(name = "Guest", avatarIndex = 2, accentIndex = 2, isKids = false)
            )
        }
    }

    suspend fun createProfile(name: String, avatarIndex: Int, accentIndex: Int, isKids: Boolean): Long {
        return db.profileDao().insertProfile(
            UserProfileEntity(
                name = name.trim(),
                avatarIndex = avatarIndex,
                accentIndex = accentIndex,
                isKids = isKids
            )
        )
    }

    suspend fun deleteProfile(profileId: Long) {
        db.profileDao().deleteProfile(profileId)
    }

    suspend fun selectActiveProfile(profileId: Long?) {
        prefsStore.setActiveProfileId(profileId)
    }

    fun observeHistory(profileId: Long): Flow<List<WatchHistoryEntity>> =
        db.watchHistoryDao().observeHistory(profileId)

    fun observeBookmarks(profileId: Long): Flow<List<BookmarkEntity>> =
        db.bookmarkDao().observeBookmarks(profileId)

    suspend fun toggleBookmark(profileId: Long, mediaId: String) {
        if (db.bookmarkDao().isBookmarked(profileId, mediaId)) {
            db.bookmarkDao().removeBookmark(profileId, mediaId)
        } else {
            db.bookmarkDao().insertBookmark(BookmarkEntity(profileId = profileId, mediaId = mediaId))
        }
    }

    suspend fun saveWatchProgress(entry: WatchHistoryEntity) {
        db.watchHistoryDao().upsertProgress(entry)
    }

    suspend fun removeHistoryItem(profileId: Long, mediaId: String) {
        db.watchHistoryDao().removeHistoryItem(profileId, mediaId)
    }

    suspend fun clearHistory(profileId: Long) {
        db.watchHistoryDao().clearHistory(profileId)
    }

    suspend fun setProviderEnabled(providerId: String, isBuiltIn: Boolean, enabled: Boolean) {
        if (isBuiltIn) {
            prefsStore.setBuiltInProviderEnabled(providerId, enabled)
        } else {
            db.customRepoDao().setRepoEnabled(providerId, enabled)
        }
    }

    suspend fun addRemoteJsonRepo(url: String): Result<CustomRepoEntity> {
        return jsonRepoFetcher.fetchFromUrl(url).map { (manifest, rawJson) ->
            val entity = CustomRepoEntity(
                id = "repo_${UUID.randomUUID().toString().take(8)}",
                name = manifest.name,
                url = url.trim(),
                description = manifest.description,
                isEnabled = true,
                itemCount = manifest.items.size,
                cachedJson = rawJson,
                lastSyncedAt = System.currentTimeMillis()
            )
            db.customRepoDao().upsertRepo(entity)
            entity
        }
    }

    suspend fun importSampleJsonRepo(rawJson: String = JsonRepoFetcher.SAMPLE_JSON_CATALOG): Result<CustomRepoEntity> {
        return jsonRepoFetcher.parseJson(rawJson).map { manifest ->
            val entity = CustomRepoEntity(
                id = "repo_sample_${manifest.name.lowercase().replace(Regex("[^a-z0-9]"), "_").take(14)}",
                name = manifest.name,
                url = "local://declarative-sample-feed.json",
                description = manifest.description,
                isEnabled = true,
                itemCount = manifest.items.size,
                cachedJson = rawJson,
                lastSyncedAt = System.currentTimeMillis()
            )
            db.customRepoDao().upsertRepo(entity)
            entity
        }
    }

    suspend fun deleteCustomRepo(repoId: String) {
        db.customRepoDao().deleteRepo(repoId)
    }

    suspend fun setDefaultSpeed(speed: Float) = prefsStore.setDefaultSpeed(speed)
    suspend fun setAutoPlayNext(enabled: Boolean) = prefsStore.setAutoPlayNext(enabled)
    suspend fun setDefaultResizeMode(mode: Int) = prefsStore.setDefaultResizeMode(mode)
    suspend fun setSubtitlesEnabled(enabled: Boolean) = prefsStore.setSubtitlesEnabled(enabled)
}
