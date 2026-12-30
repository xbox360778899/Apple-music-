package com.music.spotui.data.applemusic

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Private local store for user-supplied Apple Music API (MusicKit REST) credentials.
 * Tokens are never hardcoded or logged, and default cleanly to empty (Local / Guest Mode).
 */
data class AppleMusicCredentials(
    val developerToken: String = "",
    val musicUserToken: String = "",
    val storefront: String = "us",
    val authCallbackUrl: String = "",
    val statusMessage: String = "Not configured — using Local / Guest Mode",
) {
    val hasDeveloperToken: Boolean get() = developerToken.isNotBlank()
    val hasUserToken: Boolean get() = developerToken.isNotBlank() && musicUserToken.isNotBlank()
    val cleanStorefront: String get() = storefront.trim().lowercase().ifBlank { "us" }

    fun maskedDeveloperToken(): String = maskToken(developerToken)
    fun maskedUserToken(): String = maskToken(musicUserToken)

    private fun maskToken(token: String): String {
        val t = token.trim()
        if (t.isBlank()) return ""
        return if (t.length <= 10) "••••••" else "${t.take(4)}••••••${t.takeLast(4)}"
    }
}

object AppleMusicTokenStore {
    private const val PREF = "apple_music_tokens"
    private const val KEY_DEV_TOKEN = "developer_token"
    private const val KEY_USER_TOKEN = "music_user_token"
    private const val KEY_STOREFRONT = "storefront"
    private const val KEY_CALLBACK_URL = "auth_callback_url"
    private const val KEY_STATUS = "status_message"

    var credentials by mutableStateOf(AppleMusicCredentials())
        private set

    private var loaded = false

    fun init(context: Context) {
        if (loaded) return
        val prefs = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        credentials = AppleMusicCredentials(
            developerToken = prefs.getString(KEY_DEV_TOKEN, "").orEmpty().trim(),
            musicUserToken = prefs.getString(KEY_USER_TOKEN, "").orEmpty().trim(),
            storefront = prefs.getString(KEY_STOREFRONT, "us").orEmpty().trim().ifBlank { "us" },
            authCallbackUrl = prefs.getString(KEY_CALLBACK_URL, "").orEmpty().trim(),
            statusMessage = prefs.getString(KEY_STATUS, "Not configured — using Local / Guest Mode").orEmpty(),
        )
        loaded = true
    }

    fun get(context: Context): AppleMusicCredentials {
        if (!loaded) init(context)
        return credentials
    }

    fun isConfigured(context: Context): Boolean = get(context).hasDeveloperToken

    fun hasUserLibraryAccess(context: Context): Boolean = get(context).hasUserToken

    fun save(
        context: Context,
        developerToken: String,
        musicUserToken: String,
        storefront: String,
        authCallbackUrl: String,
        statusMessage: String,
    ) {
        val updated = AppleMusicCredentials(
            developerToken = developerToken.trim(),
            musicUserToken = musicUserToken.trim(),
            storefront = storefront.trim().lowercase().ifBlank { "us" },
            authCallbackUrl = authCallbackUrl.trim(),
            statusMessage = statusMessage,
        )
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_DEV_TOKEN, updated.developerToken)
            .putString(KEY_USER_TOKEN, updated.musicUserToken)
            .putString(KEY_STOREFRONT, updated.storefront)
            .putString(KEY_CALLBACK_URL, updated.authCallbackUrl)
            .putString(KEY_STATUS, updated.statusMessage)
            .apply()
        credentials = updated
        loaded = true
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .apply()
        credentials = AppleMusicCredentials()
        loaded = true
    }
}
