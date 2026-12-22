package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.bajadDataStore by preferencesDataStore(name = "bajad_flix_prefs")

data class UserPreferences(
    val serverUrl: String = "https://backend-rosy-firefly-5168.fly.dev",
    val activeUserId: String = "guest",
    val activeToken: String = "",
    val preferredSubtitleLang: String = "en",
    val defaultPlaybackSpeed: Float = 1.0f,
    val autoPlayNext: Boolean = true
)

class PreferencesStore(private val context: Context) {

    private object Keys {
        val SERVER_URL = stringPreferencesKey("server_url")
        val ACTIVE_USER_ID = stringPreferencesKey("active_user_id")
        val ACTIVE_TOKEN = stringPreferencesKey("active_token")
        val SUBTITLE_LANG = stringPreferencesKey("subtitle_lang")
        val PLAYBACK_SPEED = floatPreferencesKey("playback_speed")
        val AUTOPLAY_NEXT = booleanPreferencesKey("autoplay_next")
    }

    val preferences: Flow<UserPreferences> = context.bajadDataStore.data.map { prefs ->
        UserPreferences(
            serverUrl = prefs[Keys.SERVER_URL]?.takeIf { it.isNotBlank() } ?: "https://backend-rosy-firefly-5168.fly.dev",
            activeUserId = prefs[Keys.ACTIVE_USER_ID] ?: "guest",
            activeToken = prefs[Keys.ACTIVE_TOKEN].orEmpty(),
            preferredSubtitleLang = prefs[Keys.SUBTITLE_LANG] ?: "en",
            defaultPlaybackSpeed = prefs[Keys.PLAYBACK_SPEED] ?: 1.0f,
            autoPlayNext = prefs[Keys.AUTOPLAY_NEXT] ?: true
        )
    }

    suspend fun setServerUrl(url: String) {
        context.bajadDataStore.edit { it[Keys.SERVER_URL] = url.trim().trimEnd('/') }
    }

    suspend fun setActiveSession(userId: String, token: String) {
        context.bajadDataStore.edit {
            it[Keys.ACTIVE_USER_ID] = userId
            it[Keys.ACTIVE_TOKEN] = token
        }
    }

    suspend fun setPreferredSubtitleLang(lang: String) {
        context.bajadDataStore.edit { it[Keys.SUBTITLE_LANG] = lang }
    }

    suspend fun setDefaultPlaybackSpeed(speed: Float) {
        context.bajadDataStore.edit { it[Keys.PLAYBACK_SPEED] = speed }
    }

    suspend fun setAutoPlayNext(enabled: Boolean) {
        context.bajadDataStore.edit { it[Keys.AUTOPLAY_NEXT] = enabled }
    }
}
