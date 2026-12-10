package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.catalog.CatalogSnapshot
import com.example.data.catalog.StreamVaultRepository
import com.example.data.local.PlayerPreferences
import com.example.data.local.PlayerPreferencesStore
import com.example.data.local.StreamVaultDatabase
import com.example.data.local.UserProfileEntity
import com.example.data.local.WatchHistoryEntity
import com.example.data.model.EpisodeItem
import com.example.data.model.MediaItem
import com.example.data.model.MediaType
import com.example.data.model.PlaybackRequest
import com.example.data.model.StreamFormat
import com.example.data.model.StreamSource
import com.example.data.model.SubtitleTrack
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class StreamVaultUiState(
    val profiles: List<UserProfileEntity> = emptyList(),
    val activeProfile: UserProfileEntity? = null,
    val catalog: CatalogSnapshot = CatalogSnapshot(emptyList(), emptyList(), emptyList(), emptyList()),
    val watchHistory: List<WatchHistoryEntity> = emptyList(),
    val bookmarkedIds: Set<String> = emptySet(),
    val preferences: PlayerPreferences = PlayerPreferences(),
    val selectedProviderFilter: String? = null,
    val searchQuery: String = "",
    val searchTypeFilter: MediaType? = null,
    val isImportingRepo: Boolean = false,
    val statusBanner: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class StreamVaultViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = StreamVaultRepository(
        db = StreamVaultDatabase.getInstance(application),
        prefsStore = PlayerPreferencesStore(application)
    )

    private val _selectedProviderFilter = MutableStateFlow<String?>(null)
    private val _searchQuery = MutableStateFlow("")
    private val _searchTypeFilter = MutableStateFlow<MediaType?>(null)
    private val _isImportingRepo = MutableStateFlow(false)
    private val _statusBanner = MutableStateFlow<String?>(null)
    private val _activePlayback = MutableStateFlow<PlaybackRequest?>(null)
    val activePlayback: StateFlow<PlaybackRequest?> = _activePlayback.asStateFlow()

    private val activeProfileIdFlow = repository.preferences.flatMapLatest { prefs ->
        flowOf(prefs.activeProfileId)
    }

    private val historyFlow = activeProfileIdFlow.flatMapLatest { profileId ->
        if (profileId == null) flowOf(emptyList()) else repository.observeHistory(profileId)
    }

    private val bookmarksFlow = activeProfileIdFlow.flatMapLatest { profileId ->
        if (profileId == null) flowOf(emptyList()) else repository.observeBookmarks(profileId)
    }

    val uiState: StateFlow<StreamVaultUiState> = combine(
        combine(
            repository.profiles,
            repository.preferences,
            repository.catalogSnapshot,
            historyFlow,
            bookmarksFlow
        ) { profiles, prefs, catalog, history, bookmarks ->
            val activeProfile = profiles.firstOrNull { it.id == prefs.activeProfileId }
            StreamVaultUiState(
                profiles = profiles,
                activeProfile = activeProfile,
                catalog = catalog,
                watchHistory = history,
                bookmarkedIds = bookmarks.map { it.mediaId }.toSet(),
                preferences = prefs
            )
        },
        _selectedProviderFilter,
        _searchQuery,
        _searchTypeFilter,
        combine(_isImportingRepo, _statusBanner) { importing, banner -> importing to banner }
    ) { base, providerFilter, query, typeFilter, (importing, banner) ->
        base.copy(
            selectedProviderFilter = providerFilter,
            searchQuery = query,
            searchTypeFilter = typeFilter,
            isImportingRepo = importing,
            statusBanner = banner
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = StreamVaultUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureDefaultProfiles()
        }
    }

    fun selectProfile(profileId: Long) {
        viewModelScope.launch {
            repository.selectActiveProfile(profileId)
        }
    }

    fun switchProfile() {
        viewModelScope.launch {
            repository.selectActiveProfile(null)
        }
    }

    fun createProfile(name: String, avatarIndex: Int, accentIndex: Int, isKids: Boolean) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val newId = repository.createProfile(name, avatarIndex, accentIndex, isKids)
            repository.selectActiveProfile(newId)
        }
    }

    fun deleteProfile(profileId: Long) {
        viewModelScope.launch {
            repository.deleteProfile(profileId)
            if (uiState.value.activeProfile?.id == profileId) {
                repository.selectActiveProfile(null)
            }
        }
    }

    fun setProviderFilter(providerId: String?) {
        _selectedProviderFilter.value = providerId
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSearchTypeFilter(type: MediaType?) {
        _searchTypeFilter.value = type
    }

    fun toggleBookmark(mediaId: String) {
        val profileId = uiState.value.activeProfile?.id ?: return
        viewModelScope.launch {
            repository.toggleBookmark(profileId, mediaId)
        }
    }

    fun removeHistoryItem(mediaId: String) {
        val profileId = uiState.value.activeProfile?.id ?: return
        viewModelScope.launch {
            repository.removeHistoryItem(profileId, mediaId)
        }
    }

    fun clearHistory() {
        val profileId = uiState.value.activeProfile?.id ?: return
        viewModelScope.launch {
            repository.clearHistory(profileId)
        }
    }

    fun prepareMediaPlayback(
        item: MediaItem,
        episode: EpisodeItem? = null,
        selectedSourceIndex: Int = 0
    ): PlaybackRequest? {
        val sources = episode?.streams ?: item.primaryStreams
        if (sources.isEmpty()) return null
        val orderedSources = if (selectedSourceIndex in sources.indices) {
            listOf(sources[selectedSourceIndex]) + sources.filterIndexed { i, _ -> i != selectedSourceIndex }
        } else {
            sources
        }
        val historyEntry = uiState.value.watchHistory.firstOrNull {
            it.mediaId == item.id && (episode == null || it.episodeId == episode.id)
        }
        val resumeMs = if (historyEntry != null && historyEntry.progressFraction < 0.95f) {
            historyEntry.positionMs
        } else {
            0L
        }
        val request = PlaybackRequest(
            mediaId = item.id,
            episodeId = episode?.id,
            title = if (episode != null) "${item.title} • S${episode.season}E${episode.episodeNumber}" else item.title,
            subtitle = episode?.title ?: item.providerName,
            streams = orderedSources,
            subtitles = episode?.subtitles.orEmpty().ifEmpty { item.subtitles },
            startPositionMs = resumeMs,
            posterRes = episode?.thumbnailRes ?: item.posterRes,
            posterUrl = episode?.thumbnailUrl ?: item.posterUrl
        )
        _activePlayback.value = request
        return request
    }

    fun prepareHistoryResume(entry: WatchHistoryEntity): PlaybackRequest {
        val catalogItem = uiState.value.catalog.allItems.firstOrNull { it.id == entry.mediaId }
        if (catalogItem != null) {
            val ep = catalogItem.episodes.firstOrNull { it.id == entry.episodeId }
            prepareMediaPlayback(catalogItem, ep)?.let { return it }
        }
        val request = PlaybackRequest(
            mediaId = entry.mediaId,
            episodeId = entry.episodeId,
            title = entry.title,
            subtitle = entry.subtitle,
            streams = listOf(
                StreamSource(
                    id = "resume_${entry.mediaId}",
                    label = entry.streamFormat,
                    url = entry.streamUrl,
                    format = StreamFormat.inferFromUrl(entry.streamUrl),
                    quality = entry.streamFormat,
                    serverName = "Saved Stream"
                )
            ),
            startPositionMs = if (entry.progressFraction < 0.95f) entry.positionMs else 0L,
            posterRes = entry.posterRes,
            posterUrl = entry.posterUrl
        )
        _activePlayback.value = request
        return request
    }

    fun prepareDirectStream(
        title: String,
        streamUrl: String,
        subtitleUrl: String? = null
    ): PlaybackRequest {
        val cleanUrl = streamUrl.trim()
        val format = StreamFormat.inferFromUrl(cleanUrl)
        val subs = if (!subtitleUrl.isNullOrBlank()) {
            listOf(
                SubtitleTrack(
                    id = "direct_sub",
                    label = "External Subtitles",
                    language = "en",
                    url = subtitleUrl.trim()
                )
            )
        } else emptyList()
        val request = PlaybackRequest(
            mediaId = "direct_${cleanUrl.hashCode()}",
            title = title.ifBlank { "Direct ${format.badge} Stream" },
            subtitle = cleanUrl,
            streams = listOf(
                StreamSource(
                    id = "direct_src",
                    label = "${format.badge} Direct Stream",
                    url = cleanUrl,
                    format = format,
                    quality = format.badge,
                    serverName = "Direct URL"
                )
            ),
            subtitles = subs,
            posterRes = R.drawable.img_hero_cosmos_1796874126950
        )
        _activePlayback.value = request
        return request
    }

    fun savePlaybackProgress(
        request: PlaybackRequest,
        activeStream: StreamSource,
        positionMs: Long,
        durationMs: Long
    ) {
        val profileId = uiState.value.activeProfile?.id ?: return
        if (positionMs < 1500L && durationMs <= 0L) return
        viewModelScope.launch {
            repository.saveWatchProgress(
                WatchHistoryEntity(
                    profileId = profileId,
                    mediaId = request.mediaId,
                    episodeId = request.episodeId,
                    title = request.title,
                    subtitle = request.subtitle,
                    posterRes = request.posterRes,
                    posterUrl = request.posterUrl,
                    streamUrl = activeStream.url,
                    streamFormat = activeStream.format.badge,
                    positionMs = positionMs.coerceAtLeast(0L),
                    durationMs = durationMs.coerceAtLeast(0L),
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    fun findNextEpisode(current: PlaybackRequest): PlaybackRequest? {
        val media = uiState.value.catalog.allItems.firstOrNull { it.id == current.mediaId } ?: return null
        val epId = current.episodeId ?: return null
        val idx = media.episodes.indexOfFirst { it.id == epId }
        if (idx == -1 || idx + 1 >= media.episodes.size) return null
        return prepareMediaPlayback(media, media.episodes[idx + 1])
    }

    fun setProviderEnabled(providerId: String, isBuiltIn: Boolean, enabled: Boolean) {
        viewModelScope.launch {
            repository.setProviderEnabled(providerId, isBuiltIn, enabled)
        }
    }

    fun addRemoteJsonRepo(url: String) {
        if (url.isBlank()) {
            _statusBanner.value = "Enter a valid HTTP/HTTPS JSON repository URL."
            return
        }
        viewModelScope.launch {
            _isImportingRepo.value = true
            val result = repository.addRemoteJsonRepo(url)
            _isImportingRepo.value = false
            _statusBanner.value = result.fold(
                onSuccess = { "Added '${it.name}' (${it.itemCount} streams)" },
                onFailure = { "Import failed: ${it.message ?: "Invalid JSON feed"}" }
            )
        }
    }

    fun importSampleJsonRepo() {
        viewModelScope.launch {
            _isImportingRepo.value = true
            val result = repository.importSampleJsonRepo()
            _isImportingRepo.value = false
            _statusBanner.value = result.fold(
                onSuccess = { "Installed sample feed '${it.name}' (${it.itemCount} items)" },
                onFailure = { "Sample import failed: ${it.message}" }
            )
        }
    }

    fun deleteCustomRepo(repoId: String) {
        viewModelScope.launch {
            repository.deleteCustomRepo(repoId)
            _statusBanner.value = "Removed custom catalog repository."
        }
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun setDefaultSpeed(speed: Float) = viewModelScope.launch { repository.setDefaultSpeed(speed) }
    fun setAutoPlayNext(enabled: Boolean) = viewModelScope.launch { repository.setAutoPlayNext(enabled) }
    fun setDefaultResizeMode(mode: Int) = viewModelScope.launch { repository.setDefaultResizeMode(mode) }
    fun setSubtitlesEnabled(enabled: Boolean) = viewModelScope.launch { repository.setSubtitlesEnabled(enabled) }

    fun handleIncomingUri(uri: Uri): Boolean {
        return when {
            uri.scheme == "streamvault" && uri.host == "play" -> {
                val url = uri.getQueryParameter("url") ?: return false
                val title = uri.getQueryParameter("title") ?: "Deep Link Stream"
                val sub = uri.getQueryParameter("sub")
                prepareDirectStream(title, url, sub)
                true
            }
            uri.scheme == "streamvault" && uri.host == "repo" -> {
                val url = uri.getQueryParameter("url") ?: return false
                addRemoteJsonRepo(url)
                false
            }
            uri.scheme in listOf("http", "https", "content") -> {
                prepareDirectStream(uri.lastPathSegment ?: "External Video", uri.toString())
                true
            }
            else -> false
        }
    }
}
