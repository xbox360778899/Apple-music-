package com.music.spotui.data.api

import android.content.Context
import com.music.spotui.data.entity.AlbumsModel
import com.music.spotui.data.entity.SongsModel
import com.music.spotui.data.preferences.getListeningHistory
import com.music.spotui.di.SongPlayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

/**
 * Auth-free live music catalog powered by Apple's public iTunes RSS charts & Search API
 * with short-TTL local caching and multi-region/genre rotation so New and Radio screens
 * stay fresh and never show the exact same static snapshot.
 * Playback still routes 100% through the existing YouTube/InnerTube + lossless FLAC engine.
 */
object LiveCatalog {
    private const val PREF = "live_catalog_cache"
    private const val KEY_TOP_SONGS = "top_songs_json"
    private const val KEY_TOP_ALBUMS = "top_albums_json"
    private const val KEY_UPDATED_AT = "updated_at"
    private const val KEY_ROTATION_IDX = "rotation_idx"
    private const val CACHE_TTL_MS = 10L * 60L * 1000L // 10 minutes for fresh music

    // Genre IDs from Apple's public iTunes RSS feeds for varied New / Radio discovery
    private val newReleaseGenres = listOf(
        14,   // Pop
        18,   // Hip-Hop/Rap
        15,   // R&B/Soul
        1262, // Indian
        7,    // Electronic
        21,   // Rock
        20,   // Alternative
    )

    private val storefronts = listOf("us", "in", "gb", "ca", "au")

    data class CatalogSnapshot(
        val topSongs: List<SongsModel> = emptyList(),
        val topAlbums: List<AlbumsModel> = emptyList(),
        val recommendations: List<SongsModel> = emptyList(),
    )

    data class RadioFeedSnapshot(
        val stations: List<SongsModel> = emptyList(),
        val genreMixes: List<AlbumsModel> = emptyList(),
    )

    @Volatile
    private var memoryCache: CatalogSnapshot? = null

    @Volatile
    private var radioMemoryCache: RadioFeedSnapshot? = null

    @Volatile
    private var radioUpdatedAt: Long = 0L

    private fun preferredStorefront(): String {
        val code = Locale.getDefault().country.lowercase(Locale.US)
        return when (code) {
            "in", "us", "gb", "ca", "au", "de", "fr", "jp", "kr", "br" -> code
            else -> "us"
        }
    }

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

    fun peekRadioCached(): RadioFeedSnapshot? = radioMemoryCache

    suspend fun loadCharts(context: Context, forceRefresh: Boolean = false): CatalogSnapshot =
        withContext(Dispatchers.IO) {
            val prefs = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            val updatedAt = prefs.getLong(KEY_UPDATED_AT, 0L)
            val cached = peekCached(context)
            if (!forceRefresh && cached != null && cached.recommendations.isNotEmpty() &&
                System.currentTimeMillis() - updatedAt < CACHE_TTL_MS
            ) {
                return@withContext cached
            }

            // Pick a live storefront + rotating genre on refresh so the feed stays fresh.
            val prevIdx = prefs.getInt(KEY_ROTATION_IDX, -1)
            val rotationIdx = if (forceRefresh || System.currentTimeMillis() - updatedAt >= CACHE_TTL_MS) {
                (prevIdx + 1) % newReleaseGenres.size
            } else {
                prevIdx.coerceAtLeast(0)
            }
            val store = if (forceRefresh && rotationIdx % 2 == 1) {
                storefronts[rotationIdx % storefronts.size]
            } else {
                preferredStorefront()
            }
            val genreId = newReleaseGenres[rotationIdx % newReleaseGenres.size]

            val rawSongs = fetchUrl("https://itunes.apple.com/$store/rss/topsongs/limit=25/json")
                ?: fetchUrl("https://itunes.apple.com/us/rss/topsongs/limit=25/json")
            val rawAlbums = fetchUrl("https://itunes.apple.com/$store/rss/topalbums/limit=20/genre=$genreId/json")
                ?: fetchUrl("https://itunes.apple.com/us/rss/topalbums/limit=20/json")

            val songs = rawSongs?.let(::parseTopSongs).orEmpty()
            val albums = rawAlbums?.let(::parseTopAlbums).orEmpty()

            // Personalized recommendations derived from recent listening history artists.
            val historyArtists = runCatching {
                getListeningHistory(context)
                    .mapNotNull { it.singer.substringBefore(",").trim().takeIf(String::isNotBlank) }
                    .distinct()
                    .take(3)
            }.getOrDefault(emptyList())

            val recQueries = if (historyArtists.isNotEmpty()) {
                historyArtists
            } else {
                val fallbackTerms = listOf(
                    "new music hits 2025",
                    "trending pop songs",
                    "viral hip hop",
                    "best indie tracks",
                    "latest bollywood hits",
                    "chill r&b soul",
                    "electronic dance hits",
                )
                listOf(fallbackTerms[rotationIdx % fallbackTerms.size], fallbackTerms[(rotationIdx + 2) % fallbackTerms.size])
            }

            val recs = ArrayList<SongsModel>()
            val seenIds = HashSet<Int>()
            for (term in recQueries) {
                val hits = searchTracks(term, limit = 8)
                for (h in hits) {
                    if (seenIds.add(h.id)) recs += h
                }
            }

            val finalSongs = songs.ifEmpty { cached?.topSongs.orEmpty() }
            val finalAlbums = albums.ifEmpty { cached?.topAlbums.orEmpty() }
            val finalRecs = recs.shuffled().take(16).ifEmpty {
                cached?.recommendations?.ifEmpty { finalSongs.shuffled().take(10) } ?: finalSongs.shuffled().take(10)
            }

            if (songs.isNotEmpty() || albums.isNotEmpty()) {
                prefs.edit().apply {
                    if (rawSongs != null && songs.isNotEmpty()) putString(KEY_TOP_SONGS, rawSongs)
                    if (rawAlbums != null && albums.isNotEmpty()) putString(KEY_TOP_ALBUMS, rawAlbums)
                    putLong(KEY_UPDATED_AT, System.currentTimeMillis())
                    putInt(KEY_ROTATION_IDX, rotationIdx)
                }.apply()
            }

            val fresh = CatalogSnapshot(
                topSongs = finalSongs,
                topAlbums = finalAlbums,
                recommendations = finalRecs,
            )
            memoryCache = fresh
            fresh
        }

    /**
     * Dedicated live feed for RadioScreen so Radio displays varied genre stations &
     * personalized artist mixes instead of duplicating BrowseScreen's exact chart list.
     */
    suspend fun loadRadioFeed(context: Context, forceRefresh: Boolean = false): RadioFeedSnapshot =
        withContext(Dispatchers.IO) {
            val cached = radioMemoryCache
            if (!forceRefresh && cached != null && System.currentTimeMillis() - radioUpdatedAt < CACHE_TTL_MS) {
                return@withContext cached
            }

            val prefs = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            val step = (prefs.getInt(KEY_ROTATION_IDX, 0) + if (forceRefresh) 1 else 0)
            if (forceRefresh) prefs.edit().putInt(KEY_ROTATION_IDX, step).apply()

            // Choose two distinct genres different from New Releases top chart
            val genreA = newReleaseGenres[(step + 2) % newReleaseGenres.size]
            val genreB = newReleaseGenres[(step + 4) % newReleaseGenres.size]

            val historyArtists = runCatching {
                getListeningHistory(context)
                    .mapNotNull { it.singer.substringBefore(",").trim().takeIf(String::isNotBlank) }
                    .distinct()
                    .take(3)
            }.getOrDefault(emptyList())

            val stations = ArrayList<SongsModel>()
            val seenStationArtists = HashSet<String>()

            // Seed with user's own recently played artists first
            for (artist in historyArtists) {
                val track = searchTracks(artist, limit = 2).firstOrNull() ?: continue
                if (seenStationArtists.add(track.singer.lowercase(Locale.US))) stations += track
            }

            val rawStationSongs = fetchUrl("https://itunes.apple.com/us/rss/topsongs/limit=25/genre=$genreA/json")
            val parsedStationSongs = rawStationSongs?.let(::parseTopSongs).orEmpty()
            for (song in parsedStationSongs.shuffled()) {
                if (seenStationArtists.add(song.singer.lowercase(Locale.US))) {
                    stations += song
                    if (stations.size >= 14) break
                }
            }

            val rawMixAlbums = fetchUrl("https://itunes.apple.com/us/rss/topalbums/limit=16/genre=$genreB/json")
                ?: fetchUrl("https://itunes.apple.com/gb/rss/topalbums/limit=16/json")
            val mixes = rawMixAlbums?.let(::parseTopAlbums).orEmpty().shuffled().take(10)

            val fresh = RadioFeedSnapshot(
                stations = stations.ifEmpty { cached?.stations.orEmpty() },
                genreMixes = mixes.ifEmpty { cached?.genreMixes.orEmpty() },
            )
            if (fresh.stations.isNotEmpty() || fresh.genreMixes.isNotEmpty()) {
                radioMemoryCache = fresh
                radioUpdatedAt = System.currentTimeMillis()
            }
            fresh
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
        val httpsUrl = if (url.startsWith("http://")) "https://" + url.removePrefix("http://") else url
        return httpsUrl
            .replace(Regex("""\d+x\d+bb\.(jpg|png|webp)"""), "600x600bb.$1")
            .replace(Regex("""/\d+x\d+"""), "/600x600")
    }
}
