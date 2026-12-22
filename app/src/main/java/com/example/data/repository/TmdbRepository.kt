package com.example.data.repository

import android.util.Log
import com.example.BuildConfig
import com.example.data.model.MediaItem
import com.example.data.model.MediaType
import com.example.data.remote.TmdbApi
import com.example.data.remote.TmdbMediaDto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

class TmdbRepository {

    private val tag = "TmdbRepo"

    // Open CC fallback playback streams so tapping Watch Now plays smoothly in ExoPlayer.
    private val sampleStreams = listOf(
        "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/TearsOfSteel.mp4",
        "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4",
        "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4",
        "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4"
    )
    private val trailerStreams = listOf(
        "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4",
        "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerEscapes.mp4"
    )

    private val apiKey: String
        get() = try {
            BuildConfig.TMDB_API_KEY.trim()
        } catch (_: Throwable) {
            ""
        }

    private val api: TmdbApi? by lazy {
        if (isConfigured()) TmdbApi.create(apiKey) else null
    }

    private val detailCache = ConcurrentHashMap<String, MediaItem>()

    fun isConfigured(): Boolean {
        val key = apiKey
        return key.isNotEmpty() &&
            !key.equals("MY_TMDB_API_KEY", ignoreCase = true) &&
            !key.equals("null", ignoreCase = true)
    }

    suspend fun fetchTrendingCatalog(): Result<List<MediaItem>> = withContext(Dispatchers.IO) {
        val service = api ?: return@withContext Result.failure(
            IllegalStateException("TMDB_API_KEY is not configured in Secrets.")
        )
        try {
            val (moviesResp, tvResp) = coroutineScope {
                val movies = async { service.getTrendingMovies() }
                val tv = async { service.getTrendingTv() }
                movies.await() to tv.await()
            }

            val movieItems = moviesResp.results
                .filter { !it.posterPath.isNullOrBlank() || !it.backdropPath.isNullOrBlank() }
                .take(14)
                .mapIndexed { idx, dto -> dto.toMediaItem(MediaType.MOVIE, isFeatured = idx == 0, streamIndex = idx) }

            val tvItems = tvResp.results
                .filter { !it.posterPath.isNullOrBlank() || !it.backdropPath.isNullOrBlank() }
                .take(12)
                .mapIndexed { idx, dto -> dto.toMediaItem(MediaType.SERIES, isFeatured = false, streamIndex = idx + 1) }

            val combined = (movieItems + tvItems)
            if (combined.isEmpty()) {
                Result.failure(IllegalStateException("TMDB returned an empty catalog."))
            } else {
                Result.success(combined)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(tag, "Failed to fetch TMDB trending catalog: ${e.javaClass.simpleName}: ${e.message}")
            Result.failure(e)
        }
    }

    suspend fun searchCatalog(query: String): Result<List<MediaItem>> = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim()
        if (cleanQuery.length < 2) return@withContext Result.success(emptyList())
        val service = api ?: return@withContext Result.success(emptyList())
        try {
            val response = service.searchMulti(query = cleanQuery)
            val items = response.results
                .filter { it.mediaType == "movie" || it.mediaType == "tv" }
                .filter { !it.posterPath.isNullOrBlank() || !it.backdropPath.isNullOrBlank() }
                .take(20)
                .mapIndexed { idx, dto ->
                    val type = if (dto.mediaType == "tv") MediaType.SERIES else MediaType.MOVIE
                    dto.toMediaItem(type, isFeatured = false, streamIndex = idx)
                }
            Result.success(items)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(tag, "TMDB search failed: ${e.javaClass.simpleName}: ${e.message}")
            Result.failure(e)
        }
    }

    suspend fun enrichMediaDetail(base: MediaItem): Result<MediaItem> = withContext(Dispatchers.IO) {
        val tmdbId = base.tmdbId ?: return@withContext Result.success(base)
        detailCache[base.id]?.let { return@withContext Result.success(it) }
        val service = api ?: return@withContext Result.success(base)
        try {
            val enriched = if (base.type == MediaType.SERIES) {
                val detail = service.getTvDetail(tmdbId)
                val creators = detail.createdBy.map { it.name }.filter { it.isNotBlank() }
                val cast = detail.credits?.cast?.take(8)?.map { it.name }.orEmpty()
                val runtime = detail.episodeRunTime.firstOrNull { it > 0 } ?: base.runtimeMinutes
                val genres = detail.genres.map { it.name }.ifEmpty { base.genres }
                base.copy(
                    title = (detail.name ?: base.title).trim(),
                    synopsis = detail.overview?.take(1900)?.ifBlank { base.synopsis } ?: base.synopsis,
                    releaseYear = parseYear(detail.firstAirDate) ?: base.releaseYear,
                    runtimeMinutes = runtime,
                    rating = (detail.voteAverage ?: base.rating).coerceIn(0.0, 10.0),
                    voteCount = detail.voteCount ?: base.voteCount,
                    genres = genres,
                    cast = cast.ifEmpty { base.cast },
                    director = creators.joinToString(", ").ifBlank { base.director },
                    posterUrl = detail.posterPath?.let { TmdbApi.POSTER_BASE_URL + it } ?: base.posterUrl,
                    backdropUrl = detail.backdropPath?.let { TmdbApi.BACKDROP_BASE_URL + it } ?: base.backdropUrl
                )
            } else {
                val detail = service.getMovieDetail(tmdbId)
                val director = detail.credits?.crew
                    ?.firstOrNull { it.job.equals("Director", ignoreCase = true) }
                    ?.name
                val cast = detail.credits?.cast?.take(8)?.map { it.name }.orEmpty()
                val genres = detail.genres.map { it.name }.ifEmpty { base.genres }
                base.copy(
                    title = (detail.title ?: base.title).trim(),
                    synopsis = detail.overview?.take(1900)?.ifBlank { base.synopsis } ?: base.synopsis,
                    releaseYear = parseYear(detail.releaseDate) ?: base.releaseYear,
                    runtimeMinutes = detail.runtime?.takeIf { it > 0 } ?: base.runtimeMinutes,
                    rating = (detail.voteAverage ?: base.rating).coerceIn(0.0, 10.0),
                    voteCount = detail.voteCount ?: base.voteCount,
                    genres = genres,
                    maturityRating = if (detail.adult == true) "R" else base.maturityRating,
                    cast = cast.ifEmpty { base.cast },
                    director = director?.ifBlank { null } ?: base.director,
                    posterUrl = detail.posterPath?.let { TmdbApi.POSTER_BASE_URL + it } ?: base.posterUrl,
                    backdropUrl = detail.backdropPath?.let { TmdbApi.BACKDROP_BASE_URL + it } ?: base.backdropUrl
                )
            }
            detailCache[base.id] = enriched
            Result.success(enriched)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(tag, "TMDB detail fetch failed for ${base.id}: ${e.javaClass.simpleName}: ${e.message}")
            Result.failure(e)
        }
    }

    private fun TmdbMediaDto.toMediaItem(
        type: MediaType,
        isFeatured: Boolean,
        streamIndex: Int
    ): MediaItem {
        val rawTitle = (if (type == MediaType.SERIES) name else title) ?: title ?: name ?: "Untitled"
        val cleanTitle = rawTitle.trim().take(180)
        val rawDate = if (type == MediaType.SERIES) firstAirDate else releaseDate
        val year = parseYear(rawDate) ?: 2025
        val mappedGenres = genreIds.mapNotNull { genreNameById[it] }.distinct().ifEmpty {
            listOf(if (type == MediaType.SERIES) "Drama" else "Cinema")
        }
        val artworkKeys = listOf("solaris", "monsoon", "vermilion", "circuit")
        val typeSlug = if (type == MediaType.SERIES) "tv" else "movie"

        return MediaItem(
            id = "tmdb-$typeSlug-$id",
            title = cleanTitle,
            type = type,
            releaseYear = year,
            runtimeMinutes = if (type == MediaType.SERIES) 48 else 120,
            rating = (voteAverage ?: 0.0).coerceIn(0.0, 10.0),
            maturityRating = if (adult == true) "R" else if (type == MediaType.SERIES) "TV-14" else "PG-13",
            genres = mappedGenres,
            synopsis = (overview?.trim().orEmpty().take(1900)).ifEmpty {
                "Synopsis details are loading from TMDB."
            },
            cast = listOf("Loading cast from TMDB…"),
            director = "TMDB Catalog",
            videoUrl = sampleStreams[streamIndex % sampleStreams.size],
            trailerUrl = trailerStreams[streamIndex % trailerStreams.size],
            codecLabel = "TMDB · HD",
            resolutionLabel = "HD",
            isFeatured = isFeatured,
            isVisible = true,
            sourceKind = "TMDB",
            localFileUri = null,
            artworkKey = artworkKeys[streamIndex % artworkKeys.size],
            accentHex = 0xFFE50914,
            audioTracks = listOf("Original Audio", "Demo Stream"),
            qualityOptions = listOf("Auto", "1080p", "720p"),
            filePathHint = "TMDB #$id ($typeSlug)",
            posterUrl = posterPath?.let { TmdbApi.POSTER_BASE_URL + it },
            backdropUrl = backdropPath?.let { TmdbApi.BACKDROP_BASE_URL + it }
                ?: posterPath?.let { TmdbApi.BACKDROP_BASE_URL + it },
            tmdbId = id,
            voteCount = voteCount ?: 0
        )
    }

    private fun parseYear(date: String?): Int? {
        if (date.isNullOrBlank() || date.length < 4) return null
        return date.take(4).toIntOrNull()?.takeIf { it in 1888..2100 }
    }

    private val genreNameById = mapOf(
        28 to "Action",
        12 to "Adventure",
        16 to "Animation",
        35 to "Comedy",
        80 to "Crime",
        99 to "Documentary",
        18 to "Drama",
        10751 to "Family",
        14 to "Fantasy",
        36 to "History",
        27 to "Horror",
        10402 to "Music",
        9648 to "Mystery",
        10749 to "Romance",
        878 to "Sci-Fi",
        10770 to "TV Movie",
        53 to "Thriller",
        10752 to "War",
        37 to "Western",
        10759 to "Action & Adventure",
        10762 to "Kids",
        10763 to "News",
        10764 to "Reality",
        10765 to "Sci-Fi & Fantasy",
        10766 to "Soap",
        10767 to "Talk",
        10768 to "War & Politics"
    )
}
