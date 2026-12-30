package com.music.spotui.data.applemusic

const val APPLE_PLAYLIST_PREFIX = "apple:"

fun isApplePlaylistId(id: String): Boolean = id.startsWith(APPLE_PLAYLIST_PREFIX)

data class AppleMusicTrack(
    val id: String,
    val title: String,
    val artist: String,
    val album: String = "",
    val durationMs: Int = 0,
    val isrc: String = "",
    val artworkUrl: String = "",
    val explicit: Boolean = false,
)

data class AppleMusicPlaylist(
    val id: String,
    val name: String,
    val description: String = "",
    val curatorName: String = "Apple Music",
    val artworkUrl: String = "",
    val trackCount: Int = 0,
    val tracks: List<AppleMusicTrack> = emptyList(),
)

data class AppleMusicLibrarySnapshot(
    val playlists: List<AppleMusicPlaylist> = emptyList(),
    val librarySongs: List<AppleMusicTrack> = emptyList(),
    val likedSongs: List<AppleMusicTrack> = emptyList(),
    val recentlyPlayed: List<AppleMusicTrack> = emptyList(),
    val recommendations: List<AppleMusicPlaylist> = emptyList(),
)
