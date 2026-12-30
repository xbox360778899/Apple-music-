package com.music.spotui.ui.viewmodel

import androidx.compose.runtime.State
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.music.spotui.data.api.Response
import com.music.spotui.data.entity.SearchResults
import com.music.spotui.data.entity.SongsModel
import com.music.spotui.di.CurrentSongState
import com.music.spotui.ui.repository.AppRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import com.music.spotui.di.SongPlayer
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val repository: AppRepository,
    private val currentSongState: CurrentSongState,
    @dagger.hilt.android.qualifiers.ApplicationContext private val appContext: android.content.Context,
) : ViewModel() {

    private val _songs : MutableStateFlow<Response<List<SongsModel>>> = MutableStateFlow(Response.Loading())
    val songs : StateFlow<Response<List<SongsModel>>> = _songs

    private val _results : MutableStateFlow<Response<SearchResults>> = MutableStateFlow(Response.Success(SearchResults()))
    val results : StateFlow<Response<SearchResults>> = _results

    val likeState = currentSongState.likeState

    val currentSongId: State<Int> get() = currentSongState.songId


    fun updateLikeState(likeState : Boolean){
        currentSongState.updateLikeState(likeState)
    }

    private var searchJob: Job? = null

    init {
        // Start empty — results come from live searches, not the rate-limited
        // personalized top-tracks feed (which returned 429 and blanked the screen).
        _songs.value = Response.Success(emptyList())
    }

    fun updateQueue(songs: List<SongsModel>) = currentSongState.updateQueue(songs)

    /**
     * Start playback of a single search result as a *radio*, the way Spotify does:
     * the queue becomes just this track, then Spotify-recommended tracks (seeded from
     * it) are appended as they load — instead of queuing the rest of the search list
     * (which made playback "just go down the search results"). The append is skipped
     * if the user has since started something else.
     */
    fun startRadioFromSong(song: SongsModel) {
        currentSongState.updateQueue(listOf(song))
        val seed = song.spotifyTrackId
        if (seed.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val recs = repository.provideRecommendations(listOf(seed))
            val current = currentSongState.queue.value
            // Only extend if this radio is still the active queue (user didn't tap away).
            if (current.size == 1 && current.first().id == song.id) {
                val fresh = recs.filter { it.id != song.id }
                if (fresh.isNotEmpty()) currentSongState.updateQueue(current + fresh)
            }
        }
    }

    fun updateSongState(coverUri: String, title: String, singer: String, playingState: Boolean, songId : Int, songIndex : Int = 0, album : String = "") {
        currentSongState.updateSongState(coverUri, title, singer, playingState, songId, songIndex, album)
    }

    // Only a safety net for a stuck YouTube search; results normally wait for the match.
    private val YT_WAIT_MS = 6_000L
    private val PREFETCH_WAIT_MS = 4_000L

    fun search(query: String) {
        searchJob?.cancel()
        searchJob = viewModelScope.launch(Dispatchers.IO) {
            delay(150) // short debounce for snappy real-time results
            val t0 = System.currentTimeMillis()
            if (query.isBlank()) {
                publish(Response.Success(SearchResults()))
                return@launch
            }
            publish(Response.Loading())

            // Step 1: When a Music Account session is connected, silently use the catalog
            // backend for rich multi-entity search (songs, albums, artists, shows, episodes).
            // All returned tracks still carry playback queries resolved via YouTube/InnerTube + FLAC.
            if (com.music.spotui.data.api.SpotifySession.spDc(appContext).isNotBlank()) {
                val catalogResult = withTimeoutOrNull(YT_WAIT_MS) {
                    repository.searchEverything(query).first { it !is Response.Loading }
                }
                if (catalogResult is Response.Success) {
                    val data = catalogResult.data
                    val hasResults = data.songs.isNotEmpty() || data.albums.isNotEmpty() ||
                        data.artists.isNotEmpty() || data.shows.isNotEmpty() || data.episodes.isNotEmpty()
                    if (hasResults) {
                        android.util.Log.d(
                            TAG,
                            "'$query': catalog hits songs=${data.songs.size} albums=${data.albums.size} artists=${data.artists.size} in ${System.currentTimeMillis() - t0} ms"
                        )
                        currentSongState.registerForPlayback(data.songs)
                        currentSongState.registerForPlayback(data.episodes)
                        publish(catalogResult)
                        return@launch
                    }
                }
            }

            // Step 2: Run YouTube Music (innertube) search directly — always available with no login.
            val ytDeferred = async {
                com.metrolist.innertube.YouTube.search(
                    query,
                    com.metrolist.innertube.YouTube.SearchFilter.FILTER_SONG,
                ).getOrNull()?.items
                    ?.filterIsInstance<com.metrolist.innertube.models.SongItem>()
                    .orEmpty()
                    .also { android.util.Log.d(TAG, "'$query': YouTube ${it.size} hits in ${System.currentTimeMillis() - t0} ms") }
            }

            // Step 3: If Apple Music API (MusicKit) Developer Token is configured, fetch official catalog metadata.
            val amDeferred = if (com.music.spotui.data.applemusic.AppleMusicTokenStore.isConfigured(appContext)) {
                async {
                    com.music.spotui.data.applemusic.AppleMusicApi.fetchCatalogSearch(appContext, query)
                        .also { android.util.Log.d(TAG, "'$query': Apple Music ${it.size} hits in ${System.currentTimeMillis() - t0} ms") }
                }
            } else null

            val amTracks = amDeferred?.let { withTimeoutOrNull(YT_WAIT_MS) { it.await() } }.orEmpty()
            if (amTracks.isNotEmpty()) {
                val mapped = amTracks.map { track ->
                    com.music.spotui.data.applemusic.AppleMusicRepository.toPlayableSongCached(appContext, track)
                }
                currentSongState.registerForPlayback(mapped)
                publish(Response.Success(SearchResults(songs = mapped)))
                // Match top Apple Music tracks to YouTube videoIds in the background for instant playback.
                launch(Dispatchers.IO) {
                    amTracks.take(5).forEach { track ->
                        com.music.spotui.data.applemusic.AppleMusicTrackMatcher.matchToYouTubeVideoId(appContext, track)
                    }
                }
                return@launch
            }

            // Step 4: Serve live YouTube/InnerTube results directly when no catalog backend returned hits.
            val ytList = withTimeoutOrNull(YT_WAIT_MS) { ytDeferred.await() }.orEmpty()
            if (ytList.isNotEmpty()) {
                val mapped = ytList.map { item ->
                    val artistText = item.artists.joinToString(", ") { it.name }
                    SongsModel(
                        id = item.id.hashCode() and 0x7fffffff,
                        title = item.title,
                        album = item.album?.name.orEmpty(),
                        singer = artistText,
                        coverUri = item.thumbnail,
                        url = item.id,
                        spotifyTrackId = "",
                        explicit = item.explicit,
                        durationMs = (item.duration ?: 0) * 1000,
                    )
                }
                currentSongState.registerForPlayback(mapped)
                publish(Response.Success(SearchResults(songs = mapped)))
            } else {
                // Safety net when YouTube search is momentarily throttled: search iTunes catalog (plays via YouTube/FLAC).
                val catalogHits = com.music.spotui.data.api.LiveCatalog.searchTracks(query)
                if (catalogHits.isNotEmpty()) {
                    currentSongState.registerForPlayback(catalogHits)
                    publish(Response.Success(SearchResults(songs = catalogHits)))
                } else {
                    publish(Response.Success(SearchResults()))
                }
            }
        }
    }

    private fun publish(result: Response<SearchResults>) {
        _results.value = result
        // Keep the legacy songs flow in sync for any remaining consumers.
        _songs.value = when (result) {
            is Response.Success -> Response.Success(result.data.songs)
            is Response.Error -> Response.Error(result.error)
            is Response.Loading -> Response.Loading()
        }
    }

    private companion object { const val TAG = "Search" }
}