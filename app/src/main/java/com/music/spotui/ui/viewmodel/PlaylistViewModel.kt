package com.music.spotui.ui.viewmodel

import androidx.compose.runtime.State
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.music.spotui.data.api.Response
import com.music.spotui.data.entity.AlbumsModel
import com.music.spotui.data.entity.SongsModel
import com.music.spotui.di.CurrentSongState
import com.music.spotui.ui.repository.AppRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PlaylistViewModel @Inject constructor(
    private val repository: AppRepository,
    private val currentSongState: CurrentSongState,
    @dagger.hilt.android.qualifiers.ApplicationContext private val appContext: android.content.Context,
) : ViewModel() {

    val currentSongPlayingState: State<Boolean> get() = currentSongState.playingState
    val currentSongId: State<Int> get() = currentSongState.songId

    private val _songs: MutableStateFlow<Response<List<SongsModel>>> = MutableStateFlow(Response.Loading())
    val songs: StateFlow<Response<List<SongsModel>>> = _songs

    private val _playlist: MutableStateFlow<Response<AlbumsModel>> = MutableStateFlow(Response.Loading())
    val playlist: StateFlow<Response<AlbumsModel>> = _playlist

    val queue: State<List<SongsModel>> get() = currentSongState.queue

    fun updateQueue(songs: List<SongsModel>) = currentSongState.updateQueue(songs)

    fun startShuffled(songs: List<SongsModel>) = currentSongState.startShuffled(songs)

    /** Pause/resume global playback (the header play button stays visible while playing). */
    fun setPlaying(playing: Boolean) {
        if (playing) com.music.spotui.di.SongPlayer.play() else com.music.spotui.di.SongPlayer.pause()
        currentSongState.updatePlayingState(playing)
    }

    fun updateSongState(coverUri: String, title: String, singer: String, playingState: Boolean, songId: Int, songIndex: Int = 0, album: String = "") {
        currentSongState.updateSongState(coverUri, title, singer, playingState, songId, songIndex, album)
    }

    val likeState = currentSongState.likeState

    fun updateLikeState(likeState: Boolean) {
        currentSongState.updateLikeState(likeState)
    }

    private var playlistKey: String? = null

    fun loadPlaylist(playlistId: String) {
        if (com.music.spotui.data.preferences.isLocalPlaylistId(playlistId)) {
            playlistKey = playlistId
            val local = com.music.spotui.data.preferences.LocalPlaylistsStore.getById(appContext, playlistId)
            val meta = AlbumsModel(
                id = playlistId.hashCode() and 0x7fffffff,
                artists = "Apple Music",
                coverUri = local?.coverUri.orEmpty().ifBlank { local?.tracks?.firstOrNull()?.coverUri.orEmpty() },
                name = local?.name ?: "Playlist",
                time = local?.tracks?.size?.let { "$it ${if (it == 1) "song" else "songs"}" }.orEmpty(),
            )
            _playlist.value = Response.Success(meta)
            val tracks = local?.tracks.orEmpty()
            _songs.value = Response.Success(tracks)
            if (tracks.isNotEmpty()) {
                currentSongState.registerForPlayback(tracks)
                com.music.spotui.di.SongPlayer.warmMatches(tracks.map { s -> s.url }, appContext, first = true)
            }
            return
        }
        if (com.music.spotui.data.applemusic.isApplePlaylistId(playlistId)) {
            if (playlistKey == playlistId) return
            playlistKey = playlistId
            _playlist.value = Response.Loading()
            _songs.value = Response.Loading()
            viewModelScope.launch(Dispatchers.IO) {
                val amTracks = com.music.spotui.data.applemusic.AppleMusicApi
                    .fetchLibraryPlaylistTracks(appContext, playlistId)
                val cachedSongs = amTracks.map { t ->
                    com.music.spotui.data.applemusic.AppleMusicRepository.toPlayableSongCached(appContext, t)
                }
                val meta = AlbumsModel(
                    id = playlistId.hashCode() and 0x7fffffff,
                    artists = "Apple Music",
                    coverUri = amTracks.firstOrNull()?.artworkUrl.orEmpty(),
                    name = "Apple Music Playlist",
                    time = "${amTracks.size} ${if (amTracks.size == 1) "song" else "songs"}",
                )
                _playlist.value = Response.Success(meta)
                _songs.value = Response.Success(cachedSongs)
                if (cachedSongs.isNotEmpty()) {
                    currentSongState.registerForPlayback(cachedSongs)
                    // Resolve ISRC / metadata -> YouTube videoIds for top tracks in background.
                    val resolved = amTracks.take(10).map { t ->
                        com.music.spotui.data.applemusic.AppleMusicRepository.toPlayableSong(appContext, t)
                    }
                    val merged = cachedSongs.toMutableList()
                    resolved.forEachIndexed { idx, s -> merged[idx] = s }
                    _songs.value = Response.Success(merged)
                    currentSongState.registerForPlayback(merged)
                    com.music.spotui.di.SongPlayer.warmMatches(merged.map { s -> s.url }, appContext, first = true)
                }
            }
            return
        }
        if (playlistKey == playlistId) return
        playlistKey = playlistId
        viewModelScope.launch(Dispatchers.IO) {
            repository.providePlaylist(playlistId).collect { _playlist.value = it }
        }
        viewModelScope.launch(Dispatchers.IO) {
            repository.providePlaylistSongs(playlistId).collect {
                _songs.value = it
                // Match this playlist on YouTube ahead (before liked songs), so tapping a song starts at once.
                if (it is Response.Success && it.data.isNotEmpty()) {
                    currentSongState.registerForPlayback(it.data)
                    com.music.spotui.di.SongPlayer.warmMatches(it.data.map { s -> s.url }, appContext, first = true)
                }
            }
        }
    }
}
