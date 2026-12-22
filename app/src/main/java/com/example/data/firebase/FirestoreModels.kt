package com.example.data.firebase

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfileDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WatchlistEntryDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val mediaId: String = "",
    val title: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WatchProgressDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val mediaId: String = "",
    val episodeId: String? = null,
    val positionMs: Long = 0L,
    val durationMs: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PlaybackPreferencesDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val preferredSubtitleLang: String = "en",
    val defaultPlaybackSpeed: Double = 1.0,
    val autoPlayNext: Boolean = true,
    val serverUrl: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CatalogOverrideDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val mediaId: String = "",
    val title: String = "",
    val synopsis: String = "",
    val releaseYear: Long = 2025L,
    val rating: Double = 8.0,
    val genresCsv: String = "",
    val featured: Boolean = false,
    val visible: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
