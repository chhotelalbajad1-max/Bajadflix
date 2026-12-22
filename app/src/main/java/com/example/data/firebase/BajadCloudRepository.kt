package com.example.data.firebase

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Cloud Firestore repository strictly bound to R.string.firestore_database_id.
 * Never self-authenticates; relies on UI Google Sign-In session and enforces fail-fast UID checks.
 */
class BajadCloudRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUid: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        if (expectedUid != null && uid != expectedUid) {
            throw IllegalStateException("Signed-in user changed; refusing cross-user Firestore operation.")
        }
        return uid
    }

    private fun isSafeId(id: String): Boolean =
        id.isNotBlank() && id.length <= 128 && id.matches(Regex("^[a-zA-Z0-9_\\-]+$"))

    suspend fun ensureUserProfile(
        userId: String,
        displayName: String,
        email: String?,
        photoUrl: String?
    ): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            val cleanName = displayName.trim().ifEmpty { "Viewer" }.take(120)
            val cleanEmail = email?.trim()?.take(200).orEmpty()
            val cleanPhoto = photoUrl?.trim()?.take(600).orEmpty()

            if (!existing.exists()) {
                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanEmail.isNotEmpty()) payload["email"] = cleanEmail
                if (cleanPhoto.isNotEmpty()) payload["photoUrl"] = cleanPhoto
                docRef.set(payload).await()
            } else {
                val update = mutableMapOf<String, Any>(
                    "displayName" to cleanName,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanEmail.isNotEmpty()) update["email"] = cleanEmail
                if (cleanPhoto.isNotEmpty()) update["photoUrl"] = cleanPhoto
                docRef.update(update).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeWatchlist(userId: String): Flow<List<WatchlistEntryDoc>> = flow {
        require(isSafeId(userId)) { "Invalid user ID" }
        val path = "users/$userId/watchlist"
        emitAll(
            db.collection("users").document(userId).collection("watchlist")
                .snapshots()
                .map { snap -> snap.toObjects(WatchlistEntryDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addWatchlistItem(userId: String, mediaId: String, title: String): Result<Unit> {
        val path = "users/$userId/watchlist/$mediaId"
        return try {
            val uid = requireUserId(userId)
            require(isSafeId(mediaId)) { "Invalid media ID" }
            val payload = mapOf(
                "userId" to uid,
                "mediaId" to mediaId,
                "title" to title.trim().ifEmpty { mediaId }.take(200),
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid).collection("watchlist").document(mediaId)
                .set(payload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeWatchlistItem(userId: String, mediaId: String): Result<Unit> {
        val path = "users/$userId/watchlist/$mediaId"
        return try {
            val uid = requireUserId(userId)
            require(isSafeId(mediaId)) { "Invalid media ID" }
            db.collection("users").document(uid).collection("watchlist").document(mediaId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeProgress(userId: String): Flow<List<WatchProgressDoc>> = flow {
        require(isSafeId(userId)) { "Invalid user ID" }
        val path = "users/$userId/progress"
        emitAll(
            db.collection("users").document(userId).collection("progress")
                .snapshots()
                .map { snap -> snap.toObjects(WatchProgressDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveProgress(
        userId: String,
        mediaId: String,
        episodeId: String?,
        positionMs: Long,
        durationMs: Long
    ): Result<Unit> {
        val path = "users/$userId/progress/$mediaId"
        return try {
            val uid = requireUserId(userId)
            require(isSafeId(mediaId)) { "Invalid media ID" }
            val safePos = positionMs.coerceIn(0L, 86_400_000L)
            val safeDur = durationMs.coerceIn(1L, 86_400_000L)
            val safeEp = episodeId?.takeIf { isSafeId(it) }

            val docRef = db.collection("users").document(uid).collection("progress").document(mediaId)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "mediaId" to mediaId,
                    "positionMs" to safePos,
                    "durationMs" to safeDur,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (safeEp != null) payload["episodeId"] = safeEp
                docRef.set(payload).await()
            } else {
                val update = mutableMapOf<String, Any>(
                    "positionMs" to safePos,
                    "durationMs" to safeDur,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (safeEp != null) update["episodeId"] = safeEp
                docRef.update(update).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observePreferences(userId: String): Flow<PlaybackPreferencesDoc?> = flow {
        require(isSafeId(userId)) { "Invalid user ID" }
        val path = "users/$userId/preferences/settings"
        emitAll(
            db.collection("users").document(userId).collection("preferences").document("settings")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) snap.toObject(PlaybackPreferencesDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    else null
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun savePreferences(
        userId: String,
        subtitleLang: String,
        playbackSpeed: Float,
        autoPlayNext: Boolean,
        serverUrl: String
    ): Result<Unit> {
        val path = "users/$userId/preferences/settings"
        return try {
            val uid = requireUserId(userId)
            val safeLang = if (subtitleLang in setOf("en", "hi", "off")) subtitleLang else "en"
            val safeSpeed = playbackSpeed.toDouble().coerceIn(0.5, 2.0)
            val safeUrl = serverUrl.trim().take(400)

            val docRef = db.collection("users").document(uid).collection("preferences").document("settings")
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "preferredSubtitleLang" to safeLang,
                    "defaultPlaybackSpeed" to safeSpeed,
                    "autoPlayNext" to autoPlayNext,
                    "serverUrl" to safeUrl,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "preferredSubtitleLang" to safeLang,
                        "defaultPlaybackSpeed" to safeSpeed,
                        "autoPlayNext" to autoPlayNext,
                        "serverUrl" to safeUrl,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeCatalogOverrides(userId: String): Flow<List<CatalogOverrideDoc>> = flow {
        require(isSafeId(userId)) { "Invalid user ID" }
        val path = "users/$userId/catalog_overrides"
        emitAll(
            db.collection("users").document(userId).collection("catalog_overrides")
                .snapshots()
                .map { snap -> snap.toObjects(CatalogOverrideDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveCatalogOverride(
        userId: String,
        mediaId: String,
        title: String,
        synopsis: String,
        releaseYear: Int,
        rating: Double,
        genresCsv: String,
        featured: Boolean,
        visible: Boolean
    ): Result<Unit> {
        val path = "users/$userId/catalog_overrides/$mediaId"
        return try {
            val uid = requireUserId(userId)
            require(isSafeId(mediaId)) { "Invalid media ID" }
            val safeTitle = title.trim().ifEmpty { mediaId }.take(200)
            val safeSynopsis = synopsis.trim().take(2000)
            val safeYear = releaseYear.coerceIn(1888, 2100).toLong()
            val safeRating = rating.coerceIn(0.0, 10.0)
            val safeGenres = genresCsv.trim().take(300)

            val docRef = db.collection("users").document(uid).collection("catalog_overrides").document(mediaId)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "mediaId" to mediaId,
                    "title" to safeTitle,
                    "synopsis" to safeSynopsis,
                    "releaseYear" to safeYear,
                    "rating" to safeRating,
                    "genresCsv" to safeGenres,
                    "featured" to featured,
                    "visible" to visible,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "title" to safeTitle,
                        "synopsis" to safeSynopsis,
                        "releaseYear" to safeYear,
                        "rating" to safeRating,
                        "genresCsv" to safeGenres,
                        "featured" to featured,
                        "visible" to visible,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
