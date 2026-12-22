package com.example.data.model

import androidx.annotation.DrawableRes
import com.example.R

enum class MediaType {
    MOVIE,
    SERIES
}

enum class UserRole {
    USER,
    ADMIN
}

data class MediaItem(
    val id: String,
    val title: String,
    val type: MediaType,
    val releaseYear: Int,
    val runtimeMinutes: Int,
    val rating: Double,
    val maturityRating: String,
    val genres: List<String>,
    val synopsis: String,
    val cast: List<String>,
    val director: String,
    val videoUrl: String,
    val trailerUrl: String,
    val codecLabel: String,
    val resolutionLabel: String,
    val isFeatured: Boolean,
    val isVisible: Boolean,
    val sourceKind: String, // "SEEDED", "LOCAL_SAF", "REMOTE_SERVER"
    val localFileUri: String? = null,
    val artworkKey: String = "solaris",
    val accentHex: Long = 0xFFE50914,
    val audioTracks: List<String> = listOf("English · 5.1", "Hindi · Stereo"),
    val qualityOptions: List<String> = listOf("Auto", "1080p", "720p", "480p"),
    val filePathHint: String = "",
    val posterUrl: String? = null,
    val backdropUrl: String? = null,
    val tmdbId: Int? = null,
    val voteCount: Int = 0
) {
    @DrawableRes
    fun posterDrawableRes(): Int = when (artworkKey) {
        "monsoon" -> R.drawable.img_poster_monsoon_1797745509173
        "vermilion" -> R.drawable.img_poster_vermilion_1797745507495
        "circuit" -> R.drawable.img_poster_circuit_1797745508499
        else -> R.drawable.img_hero_solaris_1797745508619
    }

    @DrawableRes
    fun backdropDrawableRes(): Int = when (artworkKey) {
        "solaris" -> R.drawable.img_hero_solaris_1797745508619
        "monsoon" -> R.drawable.img_poster_monsoon_1797745509173
        "vermilion" -> R.drawable.img_poster_vermilion_1797745507495
        "circuit" -> R.drawable.img_poster_circuit_1797745508499
        else -> R.drawable.img_hero_solaris_1797745508619
    }
}

data class Episode(
    val id: String,
    val mediaId: String,
    val seasonNumber: Int,
    val episodeNumber: Int,
    val title: String,
    val runtimeMinutes: Int,
    val synopsis: String,
    val videoUrl: String,
    val localFileUri: String? = null
)

data class SubtitleCue(
    val startMs: Long,
    val endMs: Long,
    val text: String
)

data class SubtitleTrack(
    val id: String,
    val mediaId: String,
    val langCode: String,
    val label: String,
    val format: String, // "VTT" or "SRT"
    val rawContent: String
)

data class WatchProgress(
    val userId: String,
    val mediaId: String,
    val episodeId: String?,
    val positionMs: Long,
    val durationMs: Long,
    val updatedAt: Long
) {
    val fraction: Float
        get() = if (durationMs <= 0L) 0f else (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)

    val remainingMinutes: Int
        get() = ((durationMs - positionMs).coerceAtLeast(0L) / 60_000L).toInt()
}

data class UserSession(
    val id: String,
    val displayName: String,
    val email: String,
    val role: UserRole,
    val token: String,
    val isRemote: Boolean = false
)

data class ServerHealthState(
    val serverUrl: String = "https://backend-rosy-firefly-5168.fly.dev",
    val isConnected: Boolean = false,
    val statusMessage: String = "Using local library",
    val version: String? = null
)

data class LibraryScanLog(
    val timestamp: Long,
    val message: String,
    val mediaFound: Int,
    val subtitlesPaired: Int
)

data class AdminDashboardStats(
    val totalMovies: Int,
    val totalSeries: Int,
    val totalEpisodes: Int,
    val totalSubtitles: Int,
    val hiddenCount: Int
)

data class ActivePlaybackRequest(
    val media: MediaItem,
    val episode: Episode? = null,
    val startPositionMs: Long = 0L
)

fun formatTimecode(ms: Long): String {
    val totalSeconds = (ms.coerceAtLeast(0L)) / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%02d:%02d".format(minutes, seconds)
    }
}
