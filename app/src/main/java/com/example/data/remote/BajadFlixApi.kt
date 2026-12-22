package com.example.data.remote

import com.squareup.moshi.JsonClass
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class HealthDto(
    val status: String,
    val version: String? = null,
    val mediaCount: Int? = null
)

@JsonClass(generateAdapter = true)
data class CatalogPageDto(
    val items: List<MediaDto> = emptyList(),
    val total: Int = 0,
    val page: Int = 1
)

@JsonClass(generateAdapter = true)
data class MediaDto(
    val id: String,
    val title: String,
    val type: String,
    val releaseYear: Int = 2025,
    val runtimeMinutes: Int = 90,
    val rating: Double = 8.0,
    val maturityRating: String = "PG-13",
    val genres: List<String> = emptyList(),
    val synopsis: String = "",
    val cast: List<String> = emptyList(),
    val director: String = "",
    val codecLabel: String = "H.264",
    val resolutionLabel: String = "1080p",
    val isFeatured: Boolean = false,
    val isVisible: Boolean = true,
    val filePathHint: String = ""
)

@JsonClass(generateAdapter = true)
data class AuthRequestDto(
    val email: String,
    val password: String,
    val displayName: String? = null
)

@JsonClass(generateAdapter = true)
data class UserDto(
    val id: String,
    val displayName: String,
    val email: String,
    val role: String
)

@JsonClass(generateAdapter = true)
data class AuthResponseDto(
    val token: String,
    val user: UserDto
)

@JsonClass(generateAdapter = true)
data class ProgressDto(
    val mediaId: String,
    val episodeId: String? = null,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val updatedAt: Long = 0L
)

@JsonClass(generateAdapter = true)
data class ScanResponseDto(
    val scannedFiles: Int = 0,
    val indexedMedia: Int = 0,
    val subtitlesPaired: Int = 0,
    val message: String = "Scan complete"
)

@JsonClass(generateAdapter = true)
data class AdminPatchMediaDto(
    val title: String? = null,
    val synopsis: String? = null,
    val releaseYear: Int? = null,
    val rating: Double? = null,
    val genres: List<String>? = null,
    val isVisible: Boolean? = null,
    val isFeatured: Boolean? = null
)

interface BajadFlixApi {
    @GET("api/health")
    suspend fun getHealth(): HealthDto

    @GET("api/catalog")
    suspend fun getCatalog(
        @Query("page") page: Int = 1,
        @Query("search") search: String? = null,
        @Query("genre") genre: String? = null,
        @Query("type") type: String? = null
    ): CatalogPageDto

    @GET("api/catalog/{id}")
    suspend fun getMediaDetail(@Path("id") id: String): MediaDto

    @POST("api/auth/login")
    suspend fun login(@Body body: AuthRequestDto): AuthResponseDto

    @POST("api/auth/register")
    suspend fun register(@Body body: AuthRequestDto): AuthResponseDto

    @GET("api/auth/me")
    suspend fun me(@Header("Authorization") bearer: String): UserDto

    @GET("api/progress/{mediaId}")
    suspend fun getProgress(
        @Header("Authorization") bearer: String,
        @Path("mediaId") mediaId: String
    ): ProgressDto

    @PUT("api/progress/{mediaId}")
    suspend fun saveProgress(
        @Header("Authorization") bearer: String,
        @Path("mediaId") mediaId: String,
        @Body body: ProgressDto
    ): ProgressDto

    @POST("api/admin/scan")
    suspend fun triggerScan(
        @Header("Authorization") bearer: String
    ): ScanResponseDto

    @PATCH("api/admin/media/{id}")
    suspend fun patchMedia(
        @Header("Authorization") bearer: String,
        @Path("id") id: String,
        @Body body: AdminPatchMediaDto
    ): MediaDto

    companion object {
        fun isValidServerUrl(raw: String): Boolean {
            val trimmed = raw.trim()
            return trimmed.startsWith("http://") || trimmed.startsWith("https://")
        }

        fun create(baseUrl: String): BajadFlixApi {
            val normalized = baseUrl.trim().trimEnd('/') + "/"
            val logger = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            }
            val client = OkHttpClient.Builder()
                .connectTimeout(4, TimeUnit.SECONDS)
                .readTimeout(6, TimeUnit.SECONDS)
                .addInterceptor(logger)
                .build()

            return Retrofit.Builder()
                .baseUrl(normalized)
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create())
                .build()
                .create(BajadFlixApi::class.java)
        }
    }
}
