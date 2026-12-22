package com.example.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "media_items")
data class MediaEntity(
    @PrimaryKey val id: String,
    val title: String,
    val type: String, // MOVIE | SERIES
    val releaseYear: Int,
    val runtimeMinutes: Int,
    val rating: Double,
    val maturityRating: String,
    val genresCsv: String,
    val synopsis: String,
    val castCsv: String,
    val director: String,
    val videoUrl: String,
    val trailerUrl: String,
    val codecLabel: String,
    val resolutionLabel: String,
    val isFeatured: Boolean,
    val isVisible: Boolean,
    val sourceKind: String,
    val localFileUri: String?,
    val artworkKey: String,
    val accentHex: Long,
    val audioTracksCsv: String,
    val qualityOptionsCsv: String,
    val filePathHint: String
)

@Entity(tableName = "episodes")
data class EpisodeEntity(
    @PrimaryKey val id: String,
    val mediaId: String,
    val seasonNumber: Int,
    val episodeNumber: Int,
    val title: String,
    val runtimeMinutes: Int,
    val synopsis: String,
    val videoUrl: String,
    val localFileUri: String?
)

@Entity(tableName = "subtitle_tracks")
data class SubtitleTrackEntity(
    @PrimaryKey val id: String,
    val mediaId: String,
    val langCode: String,
    val label: String,
    val format: String,
    val rawContent: String
)

@Entity(tableName = "watch_progress", primaryKeys = ["userId", "mediaId"])
data class WatchProgressEntity(
    val userId: String,
    val mediaId: String,
    val episodeId: String?,
    val positionMs: Long,
    val durationMs: Long,
    val updatedAt: Long
)

@Entity(tableName = "watchlist", primaryKeys = ["userId", "mediaId"])
data class WatchlistEntity(
    val userId: String,
    val mediaId: String,
    val addedAt: Long
)

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val id: String,
    val displayName: String,
    val email: String,
    val passwordHash: String,
    val role: String, // USER | ADMIN
    val createdAt: Long
)

@Dao
interface MediaDao {
    @Query("SELECT * FROM media_items ORDER BY isFeatured DESC, rating DESC")
    fun observeAllMedia(): Flow<List<MediaEntity>>

    @Query("SELECT * FROM media_items WHERE isVisible = 1 ORDER BY isFeatured DESC, rating DESC")
    fun observeVisibleMedia(): Flow<List<MediaEntity>>

    @Query("SELECT * FROM media_items WHERE id = :id LIMIT 1")
    suspend fun getMediaById(id: String): MediaEntity?

    @Query("SELECT * FROM media_items")
    suspend fun getAllMediaOnce(): List<MediaEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMedia(items: List<MediaEntity>)

    @Update
    suspend fun updateMedia(item: MediaEntity)

    @Query("UPDATE media_items SET isVisible = :visible WHERE id = :id")
    suspend fun setVisibility(id: String, visible: Boolean)

    @Query("SELECT COUNT(*) FROM media_items")
    suspend fun countMedia(): Int

    @Query("SELECT * FROM episodes WHERE mediaId = :mediaId ORDER BY seasonNumber ASC, episodeNumber ASC")
    fun observeEpisodesForMedia(mediaId: String): Flow<List<EpisodeEntity>>

    @Query("SELECT * FROM episodes ORDER BY seasonNumber ASC, episodeNumber ASC")
    fun observeAllEpisodes(): Flow<List<EpisodeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEpisodes(episodes: List<EpisodeEntity>)

    @Query("SELECT * FROM subtitle_tracks WHERE mediaId = :mediaId ORDER BY label ASC")
    fun observeSubtitlesForMedia(mediaId: String): Flow<List<SubtitleTrackEntity>>

    @Query("SELECT * FROM subtitle_tracks")
    fun observeAllSubtitles(): Flow<List<SubtitleTrackEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSubtitles(tracks: List<SubtitleTrackEntity>)
}

@Dao
interface UserDataDao {
    @Query("SELECT * FROM watch_progress WHERE userId = :userId ORDER BY updatedAt DESC")
    fun observeProgress(userId: String): Flow<List<WatchProgressEntity>>

    @Query("SELECT * FROM watch_progress WHERE userId = :userId AND mediaId = :mediaId LIMIT 1")
    suspend fun getProgress(userId: String, mediaId: String): WatchProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProgress(progress: WatchProgressEntity)

    @Query("SELECT * FROM watchlist WHERE userId = :userId ORDER BY addedAt DESC")
    fun observeWatchlist(userId: String): Flow<List<WatchlistEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addToWatchlist(entry: WatchlistEntity)

    @Query("DELETE FROM watchlist WHERE userId = :userId AND mediaId = :mediaId")
    suspend fun removeFromWatchlist(userId: String, mediaId: String)

    @Query("SELECT * FROM users WHERE LOWER(email) = LOWER(:email) LIMIT 1")
    suspend fun findUserByEmail(email: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun findUserById(id: String): UserEntity?

    @Query("SELECT COUNT(*) FROM users WHERE role = 'ADMIN'")
    suspend fun countAdmins(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUser(user: UserEntity)
}

@Database(
    entities = [
        MediaEntity::class,
        EpisodeEntity::class,
        SubtitleTrackEntity::class,
        WatchProgressEntity::class,
        WatchlistEntity::class,
        UserEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class BajadFlixDatabase : RoomDatabase() {
    abstract fun mediaDao(): MediaDao
    abstract fun userDataDao(): UserDataDao
}
