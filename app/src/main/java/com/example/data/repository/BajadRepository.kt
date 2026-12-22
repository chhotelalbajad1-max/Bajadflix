package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.data.local.BajadFlixDatabase
import com.example.data.local.EpisodeEntity
import com.example.data.local.MediaEntity
import com.example.data.local.MediaScanner
import com.example.data.local.PasswordHasher
import com.example.data.local.PreferencesStore
import com.example.data.local.SampleCatalogSeeder
import com.example.data.local.SubtitleTrackEntity
import com.example.data.local.UserEntity
import com.example.data.local.UserPreferences
import com.example.data.local.WatchProgressEntity
import com.example.data.local.WatchlistEntity
import com.example.data.model.AdminDashboardStats
import com.example.data.model.Episode
import com.example.data.model.MediaItem
import com.example.data.model.MediaType
import com.example.data.model.ServerHealthState
import com.example.data.model.SubtitleTrack
import com.example.data.model.UserRole
import com.example.data.model.UserSession
import com.example.data.model.WatchProgress
import com.example.data.remote.AdminPatchMediaDto
import com.example.data.remote.AuthRequestDto
import com.example.data.remote.BajadFlixApi
import com.example.data.remote.ProgressDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID

sealed class AuthResult {
    data class Success(val session: UserSession) : AuthResult()
    data class Error(val message: String) : AuthResult()
}

class BajadRepository(
    private val context: Context,
    private val db: BajadFlixDatabase,
    private val prefs: PreferencesStore
) {
    private val mediaDao = db.mediaDao()
    private val userDataDao = db.userDataDao()

    private val _session = MutableStateFlow<UserSession?>(null)
    val session: StateFlow<UserSession?> = _session.asStateFlow()

    private val _serverHealth = MutableStateFlow(ServerHealthState())
    val serverHealth: StateFlow<ServerHealthState> = _serverHealth.asStateFlow()

    private val _hasLocalAdmin = MutableStateFlow(false)
    val hasLocalAdmin: StateFlow<Boolean> = _hasLocalAdmin.asStateFlow()

    val preferences: Flow<UserPreferences> = prefs.preferences

    val allMedia: Flow<List<MediaItem>> = mediaDao.observeAllMedia().map { list ->
        list.map { it.toDomain() }
    }

    val visibleMedia: Flow<List<MediaItem>> = mediaDao.observeVisibleMedia().map { list ->
        list.map { it.toDomain() }
    }

    val allEpisodes: Flow<List<Episode>> = mediaDao.observeAllEpisodes().map { list ->
        list.map { it.toDomain() }
    }

    val allSubtitles: Flow<List<SubtitleTrack>> = mediaDao.observeAllSubtitles().map { list ->
        list.map { it.toDomain() }
    }

    fun observeEpisodes(mediaId: String): Flow<List<Episode>> =
        mediaDao.observeEpisodesForMedia(mediaId).map { list -> list.map { it.toDomain() } }

    fun observeSubtitles(mediaId: String): Flow<List<SubtitleTrack>> =
        mediaDao.observeSubtitlesForMedia(mediaId).map { list -> list.map { it.toDomain() } }

    fun observeProgress(userId: String): Flow<List<WatchProgress>> =
        userDataDao.observeProgress(userId).map { list -> list.map { it.toDomain() } }

    fun observeWatchlistIds(userId: String): Flow<Set<String>> =
        userDataDao.observeWatchlist(userId).map { list -> list.map { it.mediaId }.toSet() }

    suspend fun initialize() = withContext(Dispatchers.IO) {
        if (mediaDao.countMedia() == 0) {
            mediaDao.upsertMedia(SampleCatalogSeeder.sampleMedia())
            mediaDao.upsertEpisodes(SampleCatalogSeeder.sampleEpisodes())
            mediaDao.upsertSubtitles(SampleCatalogSeeder.sampleSubtitles())
            SampleCatalogSeeder.sampleSeedProgress().forEach { userDataDao.upsertProgress(it) }
        }
        _hasLocalAdmin.value = userDataDao.countAdmins() > 0

        val currentPrefs = prefs.preferences.first()
        if (currentPrefs.activeUserId != "guest") {
            val savedUser = userDataDao.findUserById(currentPrefs.activeUserId)
            if (savedUser != null) {
                _session.value = UserSession(
                    id = savedUser.id,
                    displayName = savedUser.displayName,
                    email = savedUser.email,
                    role = if (savedUser.role == "ADMIN") UserRole.ADMIN else UserRole.USER,
                    token = currentPrefs.activeToken
                )
            }
        }
        if (currentPrefs.serverUrl.isNotBlank()) {
            connectServer(currentPrefs.serverUrl)
        }
    }

    suspend fun connectServer(rawUrl: String): ServerHealthState = withContext(Dispatchers.IO) {
        val clean = rawUrl.trim().trimEnd('/')
        if (clean.isEmpty()) {
            prefs.setServerUrl("")
            val state = ServerHealthState("", false, "Using local library")
            _serverHealth.value = state
            return@withContext state
        }
        if (!BajadFlixApi.isValidServerUrl(clean)) {
            val state = ServerHealthState(clean, false, "URL must start with http:// or https://")
            _serverHealth.value = state
            return@withContext state
        }

        val state = try {
            val api = BajadFlixApi.create(clean)
            val health = api.getHealth()
            prefs.setServerUrl(clean)
            // Pull remote catalog into local cache
            runCatching {
                val catalog = api.getCatalog(page = 1)
                if (catalog.items.isNotEmpty()) {
                    val mapped = catalog.items.mapIndexed { i, dto ->
                        val artworks = listOf("solaris", "monsoon", "vermilion", "circuit")
                        MediaEntity(
                            id = dto.id,
                            title = dto.title.uppercase(),
                            type = dto.type.uppercase(),
                            releaseYear = dto.releaseYear,
                            runtimeMinutes = dto.runtimeMinutes,
                            rating = dto.rating,
                            maturityRating = dto.maturityRating,
                            genresCsv = dto.genres.joinToString(","),
                            synopsis = dto.synopsis,
                            castCsv = dto.cast.joinToString(","),
                            director = dto.director,
                            videoUrl = "$clean/api/stream/${dto.id}",
                            trailerUrl = "$clean/api/stream/${dto.id}",
                            codecLabel = dto.codecLabel,
                            resolutionLabel = dto.resolutionLabel,
                            isFeatured = dto.isFeatured,
                            isVisible = dto.isVisible,
                            sourceKind = "REMOTE_SERVER",
                            localFileUri = null,
                            artworkKey = artworks[i % artworks.size],
                            accentHex = 0xFFE50914,
                            audioTracksCsv = "Default",
                            qualityOptionsCsv = "Auto,1080p,720p",
                            filePathHint = dto.filePathHint
                        )
                    }
                    mediaDao.upsertMedia(mapped)
                }
            }
            ServerHealthState(
                serverUrl = clean,
                isConnected = true,
                statusMessage = "Connected (${health.mediaCount ?: 0} items)",
                version = health.version
            )
        } catch (e: Exception) {
            ServerHealthState(
                serverUrl = clean,
                isConnected = false,
                statusMessage = "Unreachable — using local cache"
            )
        }
        _serverHealth.value = state
        state
    }

    suspend fun signIn(email: String, password: String): AuthResult = withContext(Dispatchers.IO) {
        val cleanEmail = email.trim().lowercase()
        if (cleanEmail.isEmpty() || password.length < 4) {
            return@withContext AuthResult.Error("Enter a valid email and password.")
        }

        val health = _serverHealth.value
        if (health.isConnected && health.serverUrl.isNotBlank()) {
            val remote = runCatching {
                BajadFlixApi.create(health.serverUrl).login(AuthRequestDto(cleanEmail, password))
            }.getOrNull()
            if (remote != null) {
                val userRole = if (remote.user.role.equals("admin", ignoreCase = true)) UserRole.ADMIN else UserRole.USER
                val session = UserSession(
                    id = remote.user.id,
                    displayName = remote.user.displayName,
                    email = remote.user.email,
                    role = userRole,
                    token = remote.token,
                    isRemote = true
                )
                _session.value = session
                prefs.setActiveSession(session.id, session.token)
                return@withContext AuthResult.Success(session)
            }
        }

        val local = userDataDao.findUserByEmail(cleanEmail)
            ?: return@withContext AuthResult.Error("No account found for that email.")

        if (!PasswordHasher.verifyPassword(password, local.passwordHash)) {
            return@withContext AuthResult.Error("Incorrect password.")
        }

        val session = UserSession(
            id = local.id,
            displayName = local.displayName,
            email = local.email,
            role = if (local.role == "ADMIN") UserRole.ADMIN else UserRole.USER,
            token = "local-${UUID.randomUUID()}"
        )
        _session.value = session
        prefs.setActiveSession(session.id, session.token)
        AuthResult.Success(session)
    }

    /** Public signup strictly assigns USER role — no public signup for admin roles. */
    suspend fun register(displayName: String, email: String, password: String): AuthResult = withContext(Dispatchers.IO) {
        val cleanName = displayName.trim()
        val cleanEmail = email.trim().lowercase()
        if (cleanName.length < 2) return@withContext AuthResult.Error("Name must be at least 2 characters.")
        if (!cleanEmail.contains("@")) return@withContext AuthResult.Error("Enter a valid email address.")
        if (password.length < 6) return@withContext AuthResult.Error("Password must be at least 6 characters.")

        val health = _serverHealth.value
        if (health.isConnected && health.serverUrl.isNotBlank()) {
            val remote = runCatching {
                BajadFlixApi.create(health.serverUrl).register(AuthRequestDto(cleanEmail, password, cleanName))
            }.getOrNull()
            if (remote != null) {
                val session = UserSession(
                    id = remote.user.id,
                    displayName = remote.user.displayName,
                    email = remote.user.email,
                    role = UserRole.USER,
                    token = remote.token,
                    isRemote = true
                )
                _session.value = session
                prefs.setActiveSession(session.id, session.token)
                return@withContext AuthResult.Success(session)
            }
        }

        if (userDataDao.findUserByEmail(cleanEmail) != null) {
            return@withContext AuthResult.Error("An account with that email already exists.")
        }

        val newUser = UserEntity(
            id = "usr-${UUID.randomUUID().toString().take(8)}",
            displayName = cleanName,
            email = cleanEmail,
            passwordHash = PasswordHasher.hashPassword(password),
            role = "USER",
            createdAt = System.currentTimeMillis()
        )
        userDataDao.insertUser(newUser)
        val session = UserSession(newUser.id, newUser.displayName, newUser.email, UserRole.USER, "local-${UUID.randomUUID()}")
        _session.value = session
        prefs.setActiveSession(session.id, session.token)
        AuthResult.Success(session)
    }

    /**
     * One-time local admin claim allowed only before any local admin exists.
     * On a self-hosted server, admin accounts are provisioned exclusively via scripts/cli-admin.js.
     */
    suspend fun claimInitialLocalAdmin(displayName: String, email: String, password: String): AuthResult = withContext(Dispatchers.IO) {
        if (userDataDao.countAdmins() > 0) {
            return@withContext AuthResult.Error("Admin account is already claimed on this device.")
        }
        val cleanEmail = email.trim().lowercase()
        if (!cleanEmail.contains("@") || password.length < 8) {
            return@withContext AuthResult.Error("Valid email and 8+ character password required.")
        }
        val admin = UserEntity(
            id = "adm-${UUID.randomUUID().toString().take(8)}",
            displayName = displayName.trim().ifEmpty { "Studio Admin" },
            email = cleanEmail,
            passwordHash = PasswordHasher.hashPassword(password),
            role = "ADMIN",
            createdAt = System.currentTimeMillis()
        )
        userDataDao.insertUser(admin)
        _hasLocalAdmin.value = true
        val session = UserSession(admin.id, admin.displayName, admin.email, UserRole.ADMIN, "local-${UUID.randomUUID()}")
        _session.value = session
        prefs.setActiveSession(session.id, session.token)
        AuthResult.Success(session)
    }

    suspend fun signOut() {
        _session.value = null
        prefs.setActiveSession("guest", "")
    }

    suspend fun toggleWatchlist(mediaId: String) = withContext(Dispatchers.IO) {
        val userId = _session.value?.id ?: "guest"
        val current = userDataDao.observeWatchlist(userId).first()
        if (current.any { it.mediaId == mediaId }) {
            userDataDao.removeFromWatchlist(userId, mediaId)
        } else {
            userDataDao.addToWatchlist(WatchlistEntity(userId, mediaId, System.currentTimeMillis()))
        }
    }

    suspend fun saveProgress(mediaId: String, episodeId: String?, positionMs: Long, durationMs: Long) = withContext(Dispatchers.IO) {
        val userId = _session.value?.id ?: "guest"
        val entity = WatchProgressEntity(
            userId = userId,
            mediaId = mediaId,
            episodeId = episodeId,
            positionMs = positionMs.coerceAtLeast(0L),
            durationMs = durationMs.coerceAtLeast(1L),
            updatedAt = System.currentTimeMillis()
        )
        userDataDao.upsertProgress(entity)

        val currentSession = _session.value
        val health = _serverHealth.value
        if (currentSession?.isRemote == true && health.isConnected && health.serverUrl.isNotBlank()) {
            runCatching {
                BajadFlixApi.create(health.serverUrl).saveProgress(
                    bearer = "Bearer ${currentSession.token}",
                    mediaId = mediaId,
                    body = ProgressDto(mediaId, episodeId, entity.positionMs, entity.durationMs, entity.updatedAt)
                )
            }
        }
    }

    suspend fun scanLocalFolder(treeUri: Uri): Pair<Int, Int> = withContext(Dispatchers.IO) {
        val result = MediaScanner.scanTreeUri(context, treeUri)
        if (result.mediaItems.isNotEmpty()) {
            mediaDao.upsertMedia(result.mediaItems)
        }
        if (result.subtitles.isNotEmpty()) {
            mediaDao.upsertSubtitles(result.subtitles)
        }
        result.mediaItems.size to result.subtitles.size
    }

    suspend fun triggerLibraryRescan(): Pair<Int, Int> = withContext(Dispatchers.IO) {
        val currentSession = _session.value
        val health = _serverHealth.value
        if (currentSession?.isRemote == true && currentSession.role == UserRole.ADMIN && health.isConnected) {
            val remote = runCatching {
                BajadFlixApi.create(health.serverUrl).triggerScan("Bearer ${currentSession.token}")
            }.getOrNull()
            if (remote != null) {
                return@withContext remote.indexedMedia to remote.subtitlesPaired
            }
        }
        // Re-verify seeded sample catalog integrity
        mediaDao.upsertMedia(SampleCatalogSeeder.sampleMedia().filter { seeded ->
            mediaDao.getMediaById(seeded.id) == null
        })
        val total = mediaDao.countMedia()
        val subs = mediaDao.observeAllSubtitles().first().size
        total to subs
    }

    suspend fun setMediaVisibility(mediaId: String, visible: Boolean) = withContext(Dispatchers.IO) {
        mediaDao.setVisibility(mediaId, visible)
        val currentSession = _session.value
        val health = _serverHealth.value
        if (currentSession?.isRemote == true && currentSession.role == UserRole.ADMIN && health.isConnected) {
            runCatching {
                BajadFlixApi.create(health.serverUrl).patchMedia(
                    bearer = "Bearer ${currentSession.token}",
                    id = mediaId,
                    body = AdminPatchMediaDto(isVisible = visible)
                )
            }
        }
    }

    suspend fun updateMediaMetadata(
        mediaId: String,
        title: String,
        synopsis: String,
        releaseYear: Int,
        rating: Double,
        genresCsv: String,
        isFeatured: Boolean
    ) = withContext(Dispatchers.IO) {
        val existing = mediaDao.getMediaById(mediaId) ?: return@withContext
        val updated = existing.copy(
            title = title.trim().ifEmpty { existing.title },
            synopsis = synopsis.trim(),
            releaseYear = releaseYear,
            rating = rating.coerceIn(0.0, 10.0),
            genresCsv = genresCsv.trim(),
            isFeatured = isFeatured
        )
        mediaDao.updateMedia(updated)

        val currentSession = _session.value
        val health = _serverHealth.value
        if (currentSession?.isRemote == true && currentSession.role == UserRole.ADMIN && health.isConnected) {
            runCatching {
                BajadFlixApi.create(health.serverUrl).patchMedia(
                    bearer = "Bearer ${currentSession.token}",
                    id = mediaId,
                    body = AdminPatchMediaDto(
                        title = updated.title,
                        synopsis = updated.synopsis,
                        releaseYear = updated.releaseYear,
                        rating = updated.rating,
                        genres = updated.genresCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() },
                        isFeatured = updated.isFeatured
                    )
                )
            }
        }
    }

    suspend fun setPreferredSubtitleLang(lang: String) = prefs.setPreferredSubtitleLang(lang)
    suspend fun setDefaultPlaybackSpeed(speed: Float) = prefs.setDefaultPlaybackSpeed(speed)
    suspend fun setAutoPlayNext(enabled: Boolean) = prefs.setAutoPlayNext(enabled)

    fun computeStats(media: List<MediaItem>, episodes: List<Episode>, subtitles: List<SubtitleTrack>): AdminDashboardStats {
        return AdminDashboardStats(
            totalMovies = media.count { it.type == MediaType.MOVIE },
            totalSeries = media.count { it.type == MediaType.SERIES },
            totalEpisodes = episodes.size,
            totalSubtitles = subtitles.size,
            hiddenCount = media.count { !it.isVisible }
        )
    }

    private fun MediaEntity.toDomain(): MediaItem = MediaItem(
        id = id,
        title = title,
        type = if (type.equals("SERIES", ignoreCase = true)) MediaType.SERIES else MediaType.MOVIE,
        releaseYear = releaseYear,
        runtimeMinutes = runtimeMinutes,
        rating = rating,
        maturityRating = maturityRating,
        genres = genresCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() },
        synopsis = synopsis,
        cast = castCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() },
        director = director,
        videoUrl = videoUrl,
        trailerUrl = trailerUrl,
        codecLabel = codecLabel,
        resolutionLabel = resolutionLabel,
        isFeatured = isFeatured,
        isVisible = isVisible,
        sourceKind = sourceKind,
        localFileUri = localFileUri,
        artworkKey = artworkKey,
        accentHex = accentHex,
        audioTracks = audioTracksCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() },
        qualityOptions = qualityOptionsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() },
        filePathHint = filePathHint
    )

    private fun EpisodeEntity.toDomain(): Episode = Episode(
        id = id,
        mediaId = mediaId,
        seasonNumber = seasonNumber,
        episodeNumber = episodeNumber,
        title = title,
        runtimeMinutes = runtimeMinutes,
        synopsis = synopsis,
        videoUrl = videoUrl,
        localFileUri = localFileUri
    )

    private fun SubtitleTrackEntity.toDomain(): SubtitleTrack = SubtitleTrack(
        id = id,
        mediaId = mediaId,
        langCode = langCode,
        label = label,
        format = format,
        rawContent = rawContent
    )

    private fun WatchProgressEntity.toDomain(): WatchProgress = WatchProgress(
        userId = userId,
        mediaId = mediaId,
        episodeId = episodeId,
        positionMs = positionMs,
        durationMs = durationMs,
        updatedAt = updatedAt
    )
}
