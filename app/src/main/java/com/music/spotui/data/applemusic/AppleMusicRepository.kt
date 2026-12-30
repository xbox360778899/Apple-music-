package com.music.spotui.data.applemusic

import android.content.Context
import com.music.spotui.data.entity.SongsModel
import com.music.spotui.di.SongPlayer

/**
 * Hybrid coordinator bridging Apple Music API metadata with local storage fallbacks
 * and the existing YouTube/InnerTube playback & lossless download engine.
 */
object AppleMusicRepository {

    suspend fun loadLibrarySnapshot(context: Context): AppleMusicLibrarySnapshot {
        if (!AppleMusicTokenStore.hasUserLibraryAccess(context)) {
            return AppleMusicLibrarySnapshot()
        }
        return AppleMusicLibrarySnapshot(
            playlists = AppleMusicApi.fetchLibraryPlaylists(context),
            librarySongs = AppleMusicApi.fetchLibrarySongs(context),
            likedSongs = AppleMusicApi.fetchLikedSongs(context),
            recentlyPlayed = AppleMusicApi.fetchRecentlyPlayed(context),
            recommendations = AppleMusicApi.fetchRecommendations(context),
        )
    }

    /**
     * Converts an [AppleMusicTrack] into a playable [SongsModel] backed by
     * a cached/matched YouTube videoId (or a safe title+artist query fallback
     * so SongPlayer always resolves audio via innertube/YouTube + FLAC fallback).
     */
    suspend fun toPlayableSong(context: Context, track: AppleMusicTrack): SongsModel {
        val matchedVideoId = AppleMusicTrackMatcher.matchToYouTubeVideoId(context, track)
        val playableUrl = matchedVideoId
            ?: SongPlayer.buildSpotifyPlayQuery("", track.title, track.artist)
        return SongsModel(
            id = (track.id.ifBlank { "${track.title}|${track.artist}" }).hashCode() and 0x7fffffff,
            title = track.title,
            album = track.album,
            singer = track.artist,
            coverUri = track.artworkUrl,
            url = playableUrl,
            spotifyTrackId = "",
            explicit = track.explicit,
            durationMs = track.durationMs,
        )
    }

    /** Fast non-blocking conversion using cached match if available, otherwise search fallback query. */
    fun toPlayableSongCached(context: Context, track: AppleMusicTrack): SongsModel {
        val cachedId = AppleMusicTrackMatcher.getCachedVideoId(context, track)
        val playableUrl = cachedId
            ?: SongPlayer.buildSpotifyPlayQuery("", track.title, track.artist)
        return SongsModel(
            id = (track.id.ifBlank { "${track.title}|${track.artist}" }).hashCode() and 0x7fffffff,
            title = track.title,
            album = track.album,
            singer = track.artist,
            coverUri = track.artworkUrl,
            url = playableUrl,
            spotifyTrackId = "",
            explicit = track.explicit,
            durationMs = track.durationMs,
        )
    }
}
