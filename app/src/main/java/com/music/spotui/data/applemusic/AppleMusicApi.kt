package com.music.spotui.data.applemusic

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Lightweight HTTPS client for the official Apple Music REST API (MusicKit).
 * Uses user-provided Developer Token (JWT) and optional Music User Token.
 * Audio playback and downloads NEVER call Apple Music streams — tracks are matched
 * to the existing YouTube/InnerTube engine via [AppleMusicTrackMatcher].
 */
object AppleMusicApi {
    private const val BASE_URL = "https://api.music.apple.com/v1"
    private const val TIMEOUT_MS = 8000

    sealed class ValidationResult {
        data class Valid(val message: String) : ValidationResult()
        data class Invalid(val message: String) : ValidationResult()
    }

    suspend fun validateTokens(
        developerToken: String,
        musicUserToken: String,
        storefront: String = "us",
    ): ValidationResult = withContext(Dispatchers.IO) {
        val dev = developerToken.trim()
        if (dev.isBlank()) {
            return@withContext ValidationResult.Invalid("Developer Token is empty — using Local / Guest Mode")
        }
        val sf = storefront.trim().lowercase().ifBlank { "us" }
        val catalogResp = request("$BASE_URL/catalog/$sf/charts?types=songs&limit=1", dev, null)
            ?: return@withContext ValidationResult.Invalid("Network error while verifying Developer Token")
        if (catalogResp.code == 401 || catalogResp.code == 403) {
            return@withContext ValidationResult.Invalid("Developer Token rejected (HTTP ${catalogResp.code})")
        }
        if (catalogResp.code !in 200..299) {
            return@withContext ValidationResult.Invalid("Apple Music API error (HTTP ${catalogResp.code})")
        }

        val user = musicUserToken.trim()
        if (user.isNotBlank()) {
            val userResp = request("$BASE_URL/me/library/playlists?limit=1", dev, user)
            if (userResp != null && userResp.code in 200..299) {
                return@withContext ValidationResult.Valid("Connected · Catalog + User Library active")
            }
            return@withContext ValidationResult.Valid("Developer Token valid · Music User Token inactive (HTTP ${userResp?.code ?: 0})")
        }
        ValidationResult.Valid("Connected · Catalog API active (add Music User Token for library sync)")
    }

    suspend fun fetchCatalogSearch(
        context: Context,
        query: String,
        limit: Int = 20,
    ): List<AppleMusicTrack> = withContext(Dispatchers.IO) {
        val creds = AppleMusicTokenStore.get(context)
        if (!creds.hasDeveloperToken || query.isBlank()) return@withContext emptyList()
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")
        val url = "$BASE_URL/catalog/${creds.cleanStorefront}/search?term=$encoded&types=songs&limit=$limit"
        val resp = request(url, creds.developerToken, creds.musicUserToken.takeIf { it.isNotBlank() })
            ?: return@withContext emptyList()
        if (resp.code !in 200..299) return@withContext emptyList()
        runCatching {
            val data = JSONObject(resp.body)
                .optJSONObject("results")
                ?.optJSONObject("songs")
                ?.optJSONArray("data")
                ?: JSONArray()
            parseTrackArray(data)
        }.getOrDefault(emptyList())
    }

    suspend fun fetchLibraryPlaylists(context: Context, limit: Int = 25): List<AppleMusicPlaylist> =
        withContext(Dispatchers.IO) {
            val creds = AppleMusicTokenStore.get(context)
            if (!creds.hasUserToken) return@withContext emptyList()
            val resp = request("$BASE_URL/me/library/playlists?limit=$limit", creds.developerToken, creds.musicUserToken)
                ?: return@withContext emptyList()
            if (resp.code !in 200..299) return@withContext emptyList()
            runCatching {
                val arr = JSONObject(resp.body).optJSONArray("data") ?: JSONArray()
                parsePlaylistArray(arr)
            }.getOrDefault(emptyList())
        }

    suspend fun fetchLibraryPlaylistTracks(
        context: Context,
        playlistId: String,
        limit: Int = 100,
    ): List<AppleMusicTrack> = withContext(Dispatchers.IO) {
        val creds = AppleMusicTokenStore.get(context)
        if (!creds.hasUserToken) return@withContext emptyList()
        val cleanId = playlistId.removePrefix(APPLE_PLAYLIST_PREFIX).trim()
        if (cleanId.isBlank()) return@withContext emptyList()
        val resp = request(
            "$BASE_URL/me/library/playlists/$cleanId/tracks?limit=$limit",
            creds.developerToken,
            creds.musicUserToken,
        ) ?: return@withContext emptyList()
        if (resp.code !in 200..299) return@withContext emptyList()
        runCatching {
            val arr = JSONObject(resp.body).optJSONArray("data") ?: JSONArray()
            parseTrackArray(arr)
        }.getOrDefault(emptyList())
    }

    suspend fun fetchLibrarySongs(context: Context, limit: Int = 50): List<AppleMusicTrack> =
        withContext(Dispatchers.IO) {
            val creds = AppleMusicTokenStore.get(context)
            if (!creds.hasUserToken) return@withContext emptyList()
            val resp = request("$BASE_URL/me/library/songs?limit=$limit", creds.developerToken, creds.musicUserToken)
                ?: return@withContext emptyList()
            if (resp.code !in 200..299) return@withContext emptyList()
            runCatching {
                val arr = JSONObject(resp.body).optJSONArray("data") ?: JSONArray()
                parseTrackArray(arr)
            }.getOrDefault(emptyList())
        }

    suspend fun fetchLikedSongs(context: Context, limit: Int = 50): List<AppleMusicTrack> =
        withContext(Dispatchers.IO) {
            // MusicKit does not provide a standalone liked-only endpoint without catalog rating filters;
            // fall back safely to the user's library songs so callers always receive valid tracks.
            fetchLibrarySongs(context, limit)
        }

    suspend fun fetchRecentlyPlayed(context: Context, limit: Int = 20): List<AppleMusicTrack> =
        withContext(Dispatchers.IO) {
            val creds = AppleMusicTokenStore.get(context)
            if (!creds.hasUserToken) return@withContext emptyList()
            val resp = request("$BASE_URL/me/recent/played/tracks?limit=$limit", creds.developerToken, creds.musicUserToken)
                ?: return@withContext emptyList()
            if (resp.code !in 200..299) return@withContext emptyList()
            runCatching {
                val arr = JSONObject(resp.body).optJSONArray("data") ?: JSONArray()
                parseTrackArray(arr)
            }.getOrDefault(emptyList())
        }

    suspend fun fetchRecommendations(context: Context, limit: Int = 10): List<AppleMusicPlaylist> =
        withContext(Dispatchers.IO) {
            val creds = AppleMusicTokenStore.get(context)
            if (!creds.hasUserToken) return@withContext emptyList()
            val resp = request("$BASE_URL/me/recommendations?limit=$limit", creds.developerToken, creds.musicUserToken)
                ?: return@withContext emptyList()
            if (resp.code !in 200..299) return@withContext emptyList()
            runCatching {
                val groups = JSONObject(resp.body).optJSONArray("data") ?: JSONArray()
                val out = mutableListOf<AppleMusicPlaylist>()
                for (i in 0 until groups.length()) {
                    val g = groups.optJSONObject(i) ?: continue
                    val contents = g.optJSONObject("relationships")
                        ?.optJSONObject("contents")
                        ?.optJSONArray("data") ?: continue
                    out.addAll(parsePlaylistArray(contents))
                }
                out
            }.getOrDefault(emptyList())
        }

    private fun parseTrackArray(arr: JSONArray): List<AppleMusicTrack> =
        (0 until arr.length()).mapNotNull { i ->
            val obj = arr.optJSONObject(i) ?: return@mapNotNull null
            val attrs = obj.optJSONObject("attributes") ?: return@mapNotNull null
            val title = attrs.optString("name")
            val artist = attrs.optString("artistName")
            if (title.isBlank()) return@mapNotNull null
            val artwork = formatArtworkUrl(attrs.optJSONObject("artwork")?.optString("url").orEmpty())
            AppleMusicTrack(
                id = obj.optString("id"),
                title = title,
                artist = artist,
                album = attrs.optString("albumName"),
                durationMs = attrs.optInt("durationInMillis", 0),
                isrc = attrs.optString("isrc"),
                artworkUrl = artwork,
                explicit = attrs.optString("contentRating").equals("explicit", ignoreCase = true),
            )
        }

    private fun parsePlaylistArray(arr: JSONArray): List<AppleMusicPlaylist> =
        (0 until arr.length()).mapNotNull { i ->
            val obj = arr.optJSONObject(i) ?: return@mapNotNull null
            val attrs = obj.optJSONObject("attributes") ?: return@mapNotNull null
            val name = attrs.optString("name")
            if (name.isBlank()) return@mapNotNull null
            val id = obj.optString("id")
            val artwork = formatArtworkUrl(attrs.optJSONObject("artwork")?.optString("url").orEmpty())
            val description = attrs.optJSONObject("description")?.optString("standard").orEmpty()
            val curator = attrs.optString("curatorName").ifBlank { "Apple Music" }
            AppleMusicPlaylist(
                id = if (id.startsWith(APPLE_PLAYLIST_PREFIX)) id else "$APPLE_PLAYLIST_PREFIX$id",
                name = name,
                description = description,
                curatorName = curator,
                artworkUrl = artwork,
            )
        }

    private fun formatArtworkUrl(template: String): String {
        if (template.isBlank()) return ""
        return template
            .replace("{w}", "600")
            .replace("{h}", "600")
    }

    private data class HttpResp(val code: Int, val body: String)

    private fun request(
        urlString: String,
        developerToken: String,
        musicUserToken: String?,
    ): HttpResp? = runCatching {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            setRequestProperty("Authorization", "Bearer ${developerToken.trim()}")
            if (!musicUserToken.isNullOrBlank()) {
                setRequestProperty("Music-User-Token", musicUserToken.trim())
            }
            setRequestProperty("Accept", "application/json")
        }
        try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            HttpResp(code, body)
        } finally {
            conn.disconnect()
        }
    }.getOrNull()
}
