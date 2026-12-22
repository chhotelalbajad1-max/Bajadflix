package com.example.ui.viewmodel

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.BajadCloudRepository
import com.example.data.firebase.CatalogOverrideDoc
import com.example.data.firebase.PlaybackPreferencesDoc
import com.example.data.firebase.WatchProgressDoc
import com.example.data.firebase.WatchlistEntryDoc
import com.example.data.local.UserPreferences
import com.example.data.model.ActivePlaybackRequest
import com.example.data.model.AdminDashboardStats
import com.example.data.model.Episode
import com.example.data.model.LibraryScanLog
import com.example.data.model.MediaItem
import com.example.data.model.MediaType
import com.example.data.model.ServerHealthState
import com.example.data.model.SubtitleTrack
import com.example.data.model.WatchProgress
import com.example.data.repository.BajadRepository
import com.example.data.repository.TmdbRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ContinueWatchingItem(
    val media: MediaItem,
    val progress: WatchProgress,
    val episode: Episode?
)

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class BajadViewModel(
    private val repository: BajadRepository,
    private val cloudRepository: BajadCloudRepository,
    val currentUserId: String,
    val currentUserName: String,
    val currentUserEmail: String,
    val currentUserPhotoUrl: String?
) : ViewModel() {

    private val tag = "BajadVM"
    private val tmdbRepository = TmdbRepository()

    val serverHealth: StateFlow<ServerHealthState> = repository.serverHealth

    private val _cloudError = MutableStateFlow<String?>(null)
    val cloudError: StateFlow<String?> = _cloudError.asStateFlow()

    private val _tmdbCatalog = MutableStateFlow<List<MediaItem>>(emptyList())
    private val _tmdbSearchCache = MutableStateFlow<Map<String, MediaItem>>(emptyMap())
    private val _tmdbDetailOverrides = MutableStateFlow<Map<String, MediaItem>>(emptyMap())

    private val _tmdbLive = MutableStateFlow(false)
    val tmdbLive: StateFlow<Boolean> = _tmdbLive.asStateFlow()

    private val _isTmdbLoading = MutableStateFlow(false)
    val isTmdbLoading: StateFlow<Boolean> = _isTmdbLoading.asStateFlow()

    // Base local catalog + real-time Firestore overrides layered per signed-in user
    private val cloudOverrides: StateFlow<List<CatalogOverrideDoc>> =
        cloudRepository.observeCatalogOverrides(currentUserId)
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val root = fsError ?: error
                Log.w(tag, "Error observing catalog overrides", root)
                _cloudError.value = root.message ?: "Cloud sync interrupted"
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allMedia: StateFlow<List<MediaItem>> = combine(
        repository.allMedia,
        _tmdbCatalog,
        _tmdbSearchCache,
        _tmdbDetailOverrides,
        cloudOverrides
    ) { localList, tmdbList, searchCache, detailMap, overrides ->
        val mergedById = LinkedHashMap<String, MediaItem>()
        // Put live TMDB trending items first so real posters lead the home experience.
        tmdbList.forEach { item ->
            mergedById[item.id] = detailMap[item.id] ?: item
        }
        // Keep local/SAF/seeded catalog items (and remote server items) available too.
        localList.forEach { item ->
            if (!mergedById.containsKey(item.id)) {
                mergedById[item.id] = item
            }
        }
        // Include cached TMDB search hits so DetailScreen resolves them instantly.
        searchCache.values.forEach { item ->
            if (!mergedById.containsKey(item.id)) {
                mergedById[item.id] = detailMap[item.id] ?: item
            }
        }
        val overrideMap = overrides.associateBy { it.mediaId }
        mergedById.values.map { item ->
            val ov = overrideMap[item.id] ?: return@map item
            item.copy(
                title = ov.title.ifBlank { item.title },
                synopsis = ov.synopsis.ifBlank { item.synopsis },
                releaseYear = ov.releaseYear.toInt().takeIf { it in 1888..2100 } ?: item.releaseYear,
                rating = ov.rating.coerceIn(0.0, 10.0),
                genres = ov.genresCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.ifEmpty { item.genres },
                isFeatured = ov.featured,
                isVisible = ov.visible
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val visibleMedia: StateFlow<List<MediaItem>> = allMedia
        .map { list -> list.filter { it.isVisible } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allEpisodes: StateFlow<List<Episode>> = repository.allEpisodes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allSubtitles: StateFlow<List<SubtitleTrack>> = repository.allSubtitles
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // Cloud-synced preferences
    private val cloudPreferences: StateFlow<PlaybackPreferencesDoc?> =
        cloudRepository.observePreferences(currentUserId)
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                Log.w(tag, "Error observing cloud preferences", fsError ?: error)
                emit(null)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val preferences: StateFlow<UserPreferences> = combine(
        repository.preferences,
        cloudPreferences
    ) { local, cloud ->
        if (cloud == null) local
        else UserPreferences(
            serverUrl = cloud.serverUrl.ifBlank { local.serverUrl },
            activeUserId = currentUserId,
            activeToken = "",
            preferredSubtitleLang = cloud.preferredSubtitleLang.ifBlank { local.preferredSubtitleLang },
            defaultPlaybackSpeed = cloud.defaultPlaybackSpeed.toFloat().coerceIn(0.5f, 2.0f),
            autoPlayNext = cloud.autoPlayNext
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UserPreferences(activeUserId = currentUserId))

    // Cloud-synced watch progress
    val progressList: StateFlow<List<WatchProgress>> =
        cloudRepository.observeProgress(currentUserId)
            .map { docs ->
                docs.map { doc ->
                    WatchProgress(
                        userId = currentUserId,
                        mediaId = doc.mediaId.ifBlank { doc.id },
                        episodeId = doc.episodeId,
                        positionMs = doc.positionMs,
                        durationMs = doc.durationMs.coerceAtLeast(1L),
                        updatedAt = (doc.updatedAt ?: doc.createdAt)?.toDate()?.time ?: 0L
                    )
                }.sortedByDescending { it.updatedAt }
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val root = fsError ?: error
                Log.w(tag, "Error observing progress", root)
                _cloudError.value = root.message ?: "Failed to sync watch progress"
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // Cloud-synced watchlist IDs
    val watchlistIds: StateFlow<Set<String>> =
        cloudRepository.observeWatchlist(currentUserId)
            .map { docs: List<WatchlistEntryDoc> ->
                docs.map { it.mediaId.ifBlank { it.id } }.toSet()
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val root = fsError ?: error
                Log.w(tag, "Error observing watchlist", root)
                _cloudError.value = root.message ?: "Failed to sync My List"
                emit(emptySet())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    val continueWatching: StateFlow<List<ContinueWatchingItem>> = combine(
        visibleMedia,
        progressList,
        allEpisodes
    ) { media, progress, episodes ->
        val mediaMap = media.associateBy { it.id }
        val epMap = episodes.associateBy { it.id }
        progress
            .filter { it.positionMs > 1_000L && it.fraction < 0.96f }
            .mapNotNull { prog ->
                val item = mediaMap[prog.mediaId] ?: return@mapNotNull null
                ContinueWatchingItem(item, prog, prog.episodeId?.let { epMap[it] })
            }
            .sortedByDescending { it.progress.updatedAt }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val availableGenres: StateFlow<List<String>> = visibleMedia
        .map { media -> listOf("All") + media.flatMap { it.genres }.distinct().sorted() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), listOf("All"))

    // Home filter
    private val _homeGenre = MutableStateFlow("All")
    val homeGenre: StateFlow<String> = _homeGenre.asStateFlow()

    // Search state with real debouncing
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchGenre = MutableStateFlow("All")
    val searchGenre: StateFlow<String> = _searchGenre.asStateFlow()

    private val _searchType = MutableStateFlow<MediaType?>(null)
    val searchType: StateFlow<MediaType?> = _searchType.asStateFlow()

    private val debouncedQuery = _searchQuery.debounce(300L).distinctUntilChanged()

    private val liveTmdbSearchResults: StateFlow<List<MediaItem>> = debouncedQuery
        .flatMapLatest { raw ->
            flow {
                val q = raw.trim()
                if (q.length < 2 || !tmdbRepository.isConfigured()) {
                    emit(emptyList())
                } else {
                    val result = tmdbRepository.searchCatalog(q)
                    val items = result.getOrDefault(emptyList())
                    if (items.isNotEmpty()) {
                        _tmdbSearchCache.value = _tmdbSearchCache.value + items.associateBy { it.id }
                    }
                    emit(items)
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val searchResults: StateFlow<List<MediaItem>> = combine(
        visibleMedia,
        liveTmdbSearchResults,
        debouncedQuery,
        _searchGenre,
        _searchType
    ) { media, tmdbHits, query, genre, type ->
        val q = query.trim().lowercase()
        val combined = LinkedHashMap<String, MediaItem>()
        tmdbHits.forEach { combined[it.id] = it }
        media.forEach { if (!combined.containsKey(it.id)) combined[it.id] = it }

        combined.values.filter { item ->
            val matchesType = type == null || item.type == type
            val matchesGenre = genre == "All" || item.genres.any { it.equals(genre, ignoreCase = true) }
            val matchesQuery = q.isEmpty() ||
                item.title.lowercase().contains(q) ||
                item.synopsis.lowercase().contains(q) ||
                item.director.lowercase().contains(q) ||
                item.genres.any { it.lowercase().contains(q) } ||
                item.cast.any { it.lowercase().contains(q) }
            matchesType && matchesGenre && matchesQuery
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminStats: StateFlow<AdminDashboardStats> = combine(
        allMedia,
        allEpisodes,
        allSubtitles
    ) { media, eps, subs ->
        repository.computeStats(media, eps, subs)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AdminDashboardStats(0, 0, 0, 0, 0))

    private val _scanLogs = MutableStateFlow<List<LibraryScanLog>>(emptyList())
    val scanLogs: StateFlow<List<LibraryScanLog>> = _scanLogs.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _activePlayback = MutableStateFlow<ActivePlaybackRequest?>(null)
    val activePlayback: StateFlow<ActivePlaybackRequest?> = _activePlayback.asStateFlow()

    init {
        viewModelScope.launch {
            repository.initialize()
            val profileRes = cloudRepository.ensureUserProfile(
                userId = currentUserId,
                displayName = currentUserName,
                email = currentUserEmail,
                photoUrl = currentUserPhotoUrl
            )
            profileRes.onFailure { _cloudError.value = it.message }
        }
        refreshTmdbCatalog()
    }

    fun refreshTmdbCatalog() {
        if (!tmdbRepository.isConfigured()) {
            _tmdbLive.value = false
            return
        }
        viewModelScope.launch {
            _isTmdbLoading.value = true
            tmdbRepository.fetchTrendingCatalog().fold(
                onSuccess = { items ->
                    _tmdbCatalog.value = items
                    _tmdbLive.value = true
                },
                onFailure = { err ->
                    _tmdbLive.value = false
                    Log.w(tag, "TMDB trending unavailable, keeping local catalog: ${err.message}")
                    _toastMessage.value = "TMDB unavailable — showing local library"
                }
            )
            _isTmdbLoading.value = false
        }
    }

    fun loadTmdbDetails(media: MediaItem) {
        if (media.tmdbId == null || _tmdbDetailOverrides.value.containsKey(media.id)) return
        viewModelScope.launch {
            tmdbRepository.enrichMediaDetail(media).onSuccess { enriched ->
                _tmdbDetailOverrides.value = _tmdbDetailOverrides.value + (media.id to enriched)
            }
        }
    }

    fun setHomeGenre(genre: String) {
        _homeGenre.value = genre
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSearchGenre(genre: String) {
        _searchGenre.value = genre
    }

    fun setSearchType(type: MediaType?) {
        _searchType.value = type
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun toggleWatchlist(mediaId: String) {
        viewModelScope.launch {
            val item = allMedia.value.firstOrNull { it.id == mediaId }
            val wasSaved = watchlistIds.value.contains(mediaId)
            val result = if (wasSaved) {
                cloudRepository.removeWatchlistItem(currentUserId, mediaId)
            } else {
                cloudRepository.addWatchlistItem(currentUserId, mediaId, item?.title ?: mediaId)
            }
            result.fold(
                onSuccess = { _toastMessage.value = if (wasSaved) "Removed from My List" else "Saved to My List (cloud synced)" },
                onFailure = { _toastMessage.value = it.message ?: "Failed to update My List" }
            )
        }
    }

    fun preparePlayback(media: MediaItem, episode: Episode? = null, forceRestart: Boolean = false) {
        val saved = progressList.value.firstOrNull {
            it.mediaId == media.id && (episode == null || it.episodeId == episode.id)
        }
        val startPos = if (forceRestart || saved == null || saved.fraction >= 0.96f) 0L else saved.positionMs
        _activePlayback.value = ActivePlaybackRequest(
            media = media,
            episode = episode,
            startPositionMs = startPos
        )
    }

    fun saveProgress(mediaId: String, episodeId: String?, positionMs: Long, durationMs: Long) {
        viewModelScope.launch {
            cloudRepository.saveProgress(currentUserId, mediaId, episodeId, positionMs, durationMs)
            repository.saveProgress(mediaId, episodeId, positionMs, durationMs)
        }
    }

    fun connectServer(url: String) {
        viewModelScope.launch {
            val state = repository.connectServer(url)
            val prefsNow = preferences.value
            cloudRepository.savePreferences(
                userId = currentUserId,
                subtitleLang = prefsNow.preferredSubtitleLang,
                playbackSpeed = prefsNow.defaultPlaybackSpeed,
                autoPlayNext = prefsNow.autoPlayNext,
                serverUrl = state.serverUrl
            )
            _toastMessage.value = state.statusMessage
        }
    }

    fun scanLocalFolder(treeUri: Uri) {
        viewModelScope.launch {
            _isScanning.value = true
            val (found, subs) = repository.scanLocalFolder(treeUri)
            _scanLogs.value = listOf(
                LibraryScanLog(
                    timestamp = System.currentTimeMillis(),
                    message = if (found > 0) "SAF scan indexed $found video(s) and paired $subs subtitle track(s)." else "No MP4/MKV/WebM files found in selected folder.",
                    mediaFound = found,
                    subtitlesPaired = subs
                )
            ) + _scanLogs.value
            _isScanning.value = false
            _toastMessage.value = "Indexed $found media item(s), $subs subtitle(s)"
        }
    }

    fun triggerLibraryRescan() {
        viewModelScope.launch {
            _isScanning.value = true
            val (found, subs) = repository.triggerLibraryRescan()
            _scanLogs.value = listOf(
                LibraryScanLog(
                    timestamp = System.currentTimeMillis(),
                    message = "Library integrity check complete: $found title(s), $subs subtitle track(s).",
                    mediaFound = found,
                    subtitlesPaired = subs
                )
            ) + _scanLogs.value
            _isScanning.value = false
            _toastMessage.value = "Library rescan finished ($found titles)"
        }
    }

    fun toggleMediaVisibility(item: MediaItem) {
        viewModelScope.launch {
            val next = !item.isVisible
            val result = cloudRepository.saveCatalogOverride(
                userId = currentUserId,
                mediaId = item.id,
                title = item.title,
                synopsis = item.synopsis,
                releaseYear = item.releaseYear,
                rating = item.rating,
                genresCsv = item.genres.joinToString(", "),
                featured = item.isFeatured,
                visible = next
            )
            result.fold(
                onSuccess = { _toastMessage.value = "${item.title}: ${if (next) "Visible" else "Hidden"} (synced)" },
                onFailure = { _toastMessage.value = it.message ?: "Failed to update visibility" }
            )
        }
    }

    fun updateMetadata(
        mediaId: String,
        title: String,
        synopsis: String,
        releaseYear: Int,
        rating: Double,
        genresCsv: String,
        isFeatured: Boolean
    ) {
        viewModelScope.launch {
            val existing = allMedia.value.firstOrNull { it.id == mediaId }
            val result = cloudRepository.saveCatalogOverride(
                userId = currentUserId,
                mediaId = mediaId,
                title = title,
                synopsis = synopsis,
                releaseYear = releaseYear,
                rating = rating,
                genresCsv = genresCsv,
                featured = isFeatured,
                visible = existing?.isVisible ?: true
            )
            result.fold(
                onSuccess = { _toastMessage.value = "Metadata saved to cloud" },
                onFailure = { _toastMessage.value = it.message ?: "Failed to save metadata" }
            )
        }
    }

    fun setPreferredSubtitleLang(lang: String) {
        viewModelScope.launch {
            repository.setPreferredSubtitleLang(lang)
            val p = preferences.value
            cloudRepository.savePreferences(currentUserId, lang, p.defaultPlaybackSpeed, p.autoPlayNext, p.serverUrl)
        }
    }

    fun setAutoPlayNext(enabled: Boolean) {
        viewModelScope.launch {
            repository.setAutoPlayNext(enabled)
            val p = preferences.value
            cloudRepository.savePreferences(currentUserId, p.preferredSubtitleLang, p.defaultPlaybackSpeed, enabled, p.serverUrl)
        }
    }

    class Factory(
        private val repository: BajadRepository,
        private val cloudRepository: BajadCloudRepository,
        private val currentUserId: String,
        private val currentUserName: String,
        private val currentUserEmail: String,
        private val currentUserPhotoUrl: String?
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return BajadViewModel(
                repository = repository,
                cloudRepository = cloudRepository,
                currentUserId = currentUserId,
                currentUserName = currentUserName,
                currentUserEmail = currentUserEmail,
                currentUserPhotoUrl = currentUserPhotoUrl
            ) as T
        }
    }
}
