package com.music.spotui.data.preferences

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.music.spotui.data.entity.SongsModel
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

const val LOCAL_PLAYLIST_PREFIX = "local:"

fun isLocalPlaylistId(id: String): Boolean = id.startsWith(LOCAL_PLAYLIST_PREFIX)

data class LocalPlaylist(
    val id: String,
    val name: String,
    val description: String = "",
    val coverUri: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val tracks: List<SongsModel> = emptyList(),
)

/**
 * Local user playlists stored in SharedPreferences as JSON.
 * Audio playback for tracks inside local playlists continues to route through
 * the existing YouTube/InnerTube SongPlayer layer.
 */
object LocalPlaylistsStore {
    private const val PREF = "LocalPlaylists"
    private const val KEY = "playlists_json"

    var playlists by mutableStateOf<List<LocalPlaylist>>(emptyList())
        private set

    private var loaded = false

    fun refresh(context: Context): List<LocalPlaylist> {
        playlists = readAll(context)
        loaded = true
        return playlists
    }

    fun getAll(context: Context): List<LocalPlaylist> {
        if (!loaded) refresh(context)
        return playlists
    }

    fun getById(context: Context, id: String): LocalPlaylist? =
        getAll(context).firstOrNull { it.id == id }

    fun create(
        context: Context,
        name: String,
        description: String = "",
    ): LocalPlaylist {
        val current = getAll(context)
        val created = LocalPlaylist(
            id = "$LOCAL_PLAYLIST_PREFIX${UUID.randomUUID().toString().take(8)}",
            name = name.trim().ifBlank { "My Playlist" },
            description = description.trim(),
            createdAt = System.currentTimeMillis(),
        )
        saveAll(context, listOf(created) + current)
        return created
    }

    fun delete(context: Context, playlistId: String) {
        val next = getAll(context).filterNot { it.id == playlistId }
        saveAll(context, next)
    }

    fun addTrack(context: Context, playlistId: String, track: SongsModel) {
        val next = getAll(context).map { pl ->
            if (pl.id != playlistId) pl
            else {
                val alreadyExists = pl.tracks.any { it.id == track.id && it.title == track.title }
                if (alreadyExists) pl
                else {
                    val updatedTracks = pl.tracks + track
                    pl.copy(
                        tracks = updatedTracks,
                        coverUri = pl.coverUri.ifBlank { track.coverUri },
                    )
                }
            }
        }
        saveAll(context, next)
    }

    fun removeTrack(context: Context, playlistId: String, songId: Int) {
        val next = getAll(context).map { pl ->
            if (pl.id != playlistId) pl
            else {
                val updatedTracks = pl.tracks.filterNot { it.id == songId }
                pl.copy(
                    tracks = updatedTracks,
                    coverUri = updatedTracks.firstOrNull()?.coverUri.orEmpty(),
                )
            }
        }
        saveAll(context, next)
    }

    private fun saveAll(context: Context, list: List<LocalPlaylist>) {
        val arr = JSONArray()
        list.forEach { pl -> arr.put(pl.toJson()) }
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY, arr.toString())
            .apply()
        playlists = list
        loaded = true
    }

    private fun readAll(context: Context): List<LocalPlaylist> {
        val raw = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .getString(KEY, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { arr.getJSONObject(it).toPlaylist() }
        }.getOrDefault(emptyList())
    }

    private fun LocalPlaylist.toJson() = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("description", description)
        put("coverUri", coverUri)
        put("createdAt", createdAt)
        put("tracks", JSONArray().also { tArr -> tracks.forEach { tArr.put(it.toJson()) } })
    }

    private fun JSONObject.toPlaylist(): LocalPlaylist {
        val tArr = optJSONArray("tracks") ?: JSONArray()
        val parsedTracks = (0 until tArr.length()).mapNotNull { i ->
            runCatching { tArr.getJSONObject(i).toSongsModel() }.getOrNull()
        }
        return LocalPlaylist(
            id = optString("id"),
            name = optString("name", "Playlist"),
            description = optString("description", ""),
            coverUri = optString("coverUri", parsedTracks.firstOrNull()?.coverUri.orEmpty()),
            createdAt = optLong("createdAt", System.currentTimeMillis()),
            tracks = parsedTracks,
        )
    }

    private fun SongsModel.toJson() = JSONObject().apply {
        put("id", id)
        put("title", title)
        put("album", album)
        put("singer", singer)
        put("coverUri", coverUri)
        put("url", url)
        put("spotifyTrackId", spotifyTrackId)
        put("explicit", explicit)
        put("durationMs", durationMs)
    }

    private fun JSONObject.toSongsModel() = SongsModel(
        id = optInt("id", -1),
        title = optString("title", ""),
        album = optString("album", ""),
        singer = optString("singer", ""),
        coverUri = optString("coverUri", ""),
        url = optString("url", ""),
        spotifyTrackId = optString("spotifyTrackId", ""),
        explicit = optBoolean("explicit", false),
        durationMs = optInt("durationMs", 0),
    )
}
