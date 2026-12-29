package com.music.spotui.data.api

import android.content.Context
import com.music.spotui.data.entity.AlbumsModel
import com.music.spotui.data.entity.SongsModel
import com.music.spotui.di.SongPlayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Auth-free live music catalog powered by Apple's public iTunes RSS charts API
 * with local SharedPreferences caching. Provides real 600x600 album artwork for
 * Listen Now and Browse before any account is connected, while playback still
 * routes 100% through the existing YouTube/InnerTube + lossless FLAC engine.
 */
object LiveCatalog {
    private const val PREF = "live_catalog_cache"
    private const val KEY_TOP_SONGS = "top_songs_json"
    private const val KEY_TOP_ALBUMS = "top_albums_json"
    private const val KEY_UPDATED_AT = "updated_at"
    private const val CACHE_TTL_MS = 60L * 60L * 1000L // 1 hour

    data class CatalogSnapshot(
        val topSongs: List<SongsModel> = emptyList(),
        val topAlbums: List<AlbumsModel> = emptyList(),
    )

    @Volatile
    private var memoryCache: CatalogSnapshot? = null

    fun peekCached(context: Context): CatalogSnapshot? {
        memoryCache?.let { return it }
        val prefs = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        val rawSongs = prefs.getString(KEY_TOP_SONGS, null)
        val rawAlbums = prefs.getString(KEY_TOP_ALBUMS, null)
        if (rawSongs.isNullOrBlank() && rawAlbums.isNullOrBlank()) return null
        val snapshot = CatalogSnapshot(
            topSongs = rawSongs?.let(::parseTopSongs).orEmpty(),
            topAlbums = rawAlbums?.let(::parseTopAlbums).orEmpty(),
        )
        if (snapshot.topSongs.isNotEmpty() || snapshot.topAlbums.isNotEmpty()) {
            memoryCache = snapshot
            return snapshot
        }
        return null
    }

    suspend fun loadCharts(context: Context, forceRefresh: Boolean = false): CatalogSnapshot =
        withContext(Dispatchers.IO) {
            val prefs = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            val updatedAt = prefs.getLong(KEY_UPDATED_AT, 0L)
            val cached = peekCached(context)
            if (!forceRefresh && cached != null && System.currentTimeMillis() - updatedAt < CACHE_TTL_MS) {
                return@withContext cached
            }

            val rawSongs = fetchUrl("https://itunes.apple.com/us/rss/topsongs/limit=20/json")
            val rawAlbums = fetchUrl("https://itunes.apple.com/us/rss/topalbums/limit=16/json")

            val songs = rawSongs?.let(::parseTopSongs).orEmpty()
            val albums = rawAlbums?.let(::parseTopAlbums).orEmpty()

            if (songs.isNotEmpty() || albums.isNotEmpty()) {
                prefs.edit().apply {
                    if (rawSongs != null && songs.isNotEmpty()) putString(KEY_TOP_SONGS, rawSongs)
                    if (rawAlbums != null && albums.isNotEmpty()) putString(KEY_TOP_ALBUMS, rawAlbums)
                    putLong(KEY_UPDATED_AT, System.currentTimeMillis())
                }.apply()
                val fresh = CatalogSnapshot(
                    topSongs = songs.ifEmpty { cached?.topSongs.orEmpty() },
                    topAlbums = albums.ifEmpty { cached?.topAlbums.orEmpty() },
                )
                memoryCache = fresh
                return@withContext fresh
            }

            cached ?: CatalogSnapshot()
        }

    suspend fun searchTracks(query: String, limit: Int = 15): List<SongsModel> =
        withContext(Dispatchers.IO) {
            val trimmed = query.trim()
            if (trimmed.isBlank()) return@withContext emptyList()
            val encoded = URLEncoder.encode(trimmed, "UTF-8")
            val body = fetchUrl("https://itunes.apple.com/search?term=$encoded&entity=song&limit=$limit")
                ?: return@withContext emptyList()
            runCatching {
                val results = JSONObject(body).optJSONArray("results") ?: return@withContext emptyList()
                (0 until results.length()).mapNotNull { i ->
                    val o = results.optJSONObject(i) ?: return@mapNotNull null
                    val title = o.optString("trackName")
                    val artist = o.optString("artistName")
                    if (title.isBlank() || artist.isBlank()) return@mapNotNull null
                    val album = o.optString("collectionName")
                    val art = upgradeArtwork(o.optString("artworkUrl100"))
                    val id = o.optLong("trackId", "$title|$artist".hashCode().toLong()).toInt()
                        .let { if (it < 0) -it else it }
                    SongsModel(
                        id = id,
                        title = title,
                        album = album,
                        singer = artist,
                        coverUri = art,
                        url = SongPlayer.buildSpotifyPlayQuery("", title, artist),
                        durationMs = o.optInt("trackTimeMillis", 0),
                    )
                }
            }.getOrDefault(emptyList())
        }

    private fun fetchUrl(urlString: String): String? = runCatching {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 7000
            readTimeout = 7000
            setRequestProperty("User-Agent", "AppleMusicAndroid/1.0")
        }
        try {
            if (conn.responseCode !in 200..299) null
            else conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }.getOrNull()

    private fun parseTopSongs(raw: String): List<SongsModel> = runCatching {
        val feed = JSONObject(raw).optJSONObject("feed") ?: return@runCatching emptyList()
        val entries = feed.optJSONArray("entry") ?: return@runCatching emptyList()
        (0 until entries.length()).mapNotNull { i ->
            val e = entries.optJSONObject(i) ?: return@mapNotNull null
            val title = e.optJSONObject("im:name")?.optString("label").orEmpty()
            val artist = e.optJSONObject("im:artist")?.optString("label").orEmpty()
            if (title.isBlank() || artist.isBlank()) return@mapNotNull null
            val album = e.optJSONObject("im:collection")
                ?.optJSONObject("im:name")
                ?.optString("label")
                .orEmpty()
            val images = e.optJSONArray("im:image")
            val rawArt = if (images != null && images.length() > 0) {
                images.optJSONObject(images.length() - 1)?.optString("label").orEmpty()
            } else ""
            val art = upgradeArtwork(rawArt)
            val idStr = e.optJSONObject("id")?.optJSONObject("attributes")?.optString("im:id").orEmpty()
            val id = (idStr.ifBlank { "$title|$artist" }).hashCode() and 0x7fffffff
            SongsModel(
                id = id,
                title = title,
                album = album,
                singer = artist,
                coverUri = art,
                url = SongPlayer.buildSpotifyPlayQuery("", title, artist),
            )
        }
    }.getOrDefault(emptyList())

    private fun parseTopAlbums(raw: String): List<AlbumsModel> = runCatching {
        val feed = JSONObject(raw).optJSONObject("feed") ?: return@runCatching emptyList()
        val entries = feed.optJSONArray("entry") ?: return@runCatching emptyList()
        (0 until entries.length()).mapNotNull { i ->
            val e = entries.optJSONObject(i) ?: return@mapNotNull null
            val name = e.optJSONObject("im:name")?.optString("label").orEmpty()
            val artist = e.optJSONObject("im:artist")?.optString("label").orEmpty()
            if (name.isBlank()) return@mapNotNull null
            val images = e.optJSONArray("im:image")
            val rawArt = if (images != null && images.length() > 0) {
                images.optJSONObject(images.length() - 1)?.optString("label").orEmpty()
            } else ""
            val releaseDate = e.optJSONObject("im:releaseDate")
                ?.optJSONObject("attributes")
                ?.optString("label")
                .orEmpty()
            val idStr = e.optJSONObject("id")?.optJSONObject("attributes")?.optString("im:id").orEmpty()
            AlbumsModel(
                id = (idStr.ifBlank { "$name|$artist" }).hashCode() and 0x7fffffff,
                name = name,
                artists = artist,
                coverUri = upgradeArtwork(rawArt),
                time = releaseDate,
            )
        }
    }.getOrDefault(emptyList())

    private fun upgradeArtwork(url: String): String {
        if (url.isBlank()) return ""
        return url
            .replace(Regex("""\d+x\d+bb\.(jpg|png|webp)"""), "600x600bb.$1")
            .replace(Regex("""/\d+x\d+"""), "/600x600")
    }
}
