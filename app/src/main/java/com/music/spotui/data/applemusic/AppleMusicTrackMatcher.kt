package com.music.spotui.data.applemusic

import android.content.Context
import com.metrolist.innertube.YouTube
import com.metrolist.innertube.models.SongItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs

/**
 * Matches Apple Music metadata (ISRC, title, artist, album, duration) to the
 * existing innertube/YouTube Music audio layer and caches resolved video IDs
 * locally in SharedPreferences.
 */
object AppleMusicTrackMatcher {
    private const val PREF = "apple_music_yt_match_cache"

    private fun cacheKey(track: AppleMusicTrack): String {
        if (track.isrc.isNotBlank()) return "isrc:${track.isrc.trim().uppercase()}"
        val sec = track.durationMs / 1000
        return "meta:${track.title.trim().lowercase()}|${track.artist.trim().lowercase()}|$sec"
    }

    fun getCachedVideoId(context: Context, track: AppleMusicTrack): String? =
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .getString(cacheKey(track), null)
            ?.takeIf { it.isNotBlank() }

    private fun saveCachedVideoId(context: Context, track: AppleMusicTrack, videoId: String) {
        if (videoId.isBlank()) return
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .edit()
            .putString(cacheKey(track), videoId)
            .apply()
    }

    fun clearCache(context: Context) {
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().clear().apply()
    }

    /**
     * Resolves an [AppleMusicTrack] to a YouTube Music videoId using:
     *  1) Local cache lookup
     *  2) ISRC search via innertube/YouTube
     *  3) Title + artist + duration scored search via innertube/YouTube
     */
    suspend fun matchToYouTubeVideoId(context: Context, track: AppleMusicTrack): String? =
        withContext(Dispatchers.IO) {
            getCachedVideoId(context, track)?.let { return@withContext it }

            // Strategy 1: ISRC lookup (most accurate when available)
            if (track.isrc.isNotBlank()) {
                val isrcHits = YouTube.search(track.isrc.trim(), YouTube.SearchFilter.FILTER_SONG)
                    .getOrNull()?.items?.filterIsInstance<SongItem>().orEmpty()
                val bestIsrc = pickBestMatch(track, isrcHits)
                if (bestIsrc != null) {
                    saveCachedVideoId(context, track, bestIsrc.id)
                    return@withContext bestIsrc.id
                }
            }

            // Strategy 2: Title + artist + duration scoring
            val query = listOf(track.title, track.artist).filter { it.isNotBlank() }.joinToString(" ").trim()
            if (query.isBlank()) return@withContext null

            val hits = YouTube.search(query, YouTube.SearchFilter.FILTER_SONG)
                .getOrNull()?.items?.filterIsInstance<SongItem>().orEmpty()
            val best = pickBestMatch(track, hits) ?: return@withContext null
            saveCachedVideoId(context, track, best.id)
            best.id
        }

    private fun pickBestMatch(track: AppleMusicTrack, candidates: List<SongItem>): SongItem? {
        if (candidates.isEmpty()) return null
        val targetTitle = track.title.trim().lowercase()
        val targetArtist = track.artist.substringBefore(",").trim().lowercase()
        val targetSec = track.durationMs / 1000

        return candidates.maxByOrNull { item ->
            var score = 0
            val itemTitle = item.title.trim().lowercase()
            val itemArtists = item.artists.joinToString(", ") { it.name }.lowercase()

            when {
                itemTitle == targetTitle -> score += 50
                itemTitle.contains(targetTitle) || targetTitle.contains(itemTitle) -> score += 30
            }
            if (targetArtist.isNotBlank() && itemArtists.contains(targetArtist)) {
                score += 35
            }
            val itemSec = item.duration ?: 0
            if (targetSec > 0 && itemSec > 0) {
                val diff = abs(targetSec - itemSec)
                when {
                    diff <= 3 -> score += 25
                    diff <= 8 -> score += 15
                    diff <= 15 -> score += 5
                    diff > 30 -> score -= 20
                }
            }
            if (item.explicit == track.explicit) score += 4
            score
        }
    }
}
