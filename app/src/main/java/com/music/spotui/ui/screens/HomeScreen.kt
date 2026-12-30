package com.music.spotui.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.bumptech.glide.integration.compose.ExperimentalGlideComposeApi
import com.bumptech.glide.integration.compose.GlideImage
import com.bumptech.glide.integration.compose.placeholder
import com.music.spotui.R
import com.music.spotui.data.api.Response
import com.music.spotui.data.entity.AlbumsModel
import com.music.spotui.data.entity.ArtistsModel
import com.music.spotui.data.entity.HomeFeedModel
import com.music.spotui.data.entity.HomeItem
import com.music.spotui.data.entity.HomeSection
import com.music.spotui.ui.components.Loader
import com.music.spotui.ui.components.AppleArtworkCard
import com.music.spotui.ui.components.AppleLargeTitle
import com.music.spotui.ui.components.AppleProfileIconButton
import com.music.spotui.ui.components.AppleSectionHeader
import com.music.spotui.ui.navigation.Routes
import com.music.spotui.ui.navigation.albumRoute
import com.music.spotui.ui.navigation.artistRoute
import com.music.spotui.ui.navigation.playlistRoute
import com.music.spotui.ui.theme.AppBackground
import com.music.spotui.ui.theme.AppPalette
import com.music.spotui.ui.theme.GridBackground
import com.music.spotui.ui.theme.LocalAppleDark
import com.music.spotui.ui.viewmodel.HomeViewModel
import java.time.LocalTime


@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun HomeScreen(navController: NavController) {
    val context = LocalContext.current
    val appleAccount = com.music.spotui.data.preferences.AppleAccountStore.getAccount(context)

    val hasMusicBackend = remember {
        com.music.spotui.data.api.SpotifySession.spDc(context).isNotBlank()
    }
    val homeViewModel: HomeViewModel? = if (hasMusicBackend) hiltViewModel() else null
    val homeFeedState = homeViewModel?.home?.collectAsState()?.value

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        if (homeFeedState is Response.Success && homeFeedState.data.sections.isNotEmpty()) {
            // Silent catalog feed rendered with authentic Apple Music styling.
            // Audio playback and downloads always resolve via YouTube/InnerTube + FLAC fallback.
            HomeFeedContent(navController = navController, feed = homeFeedState.data)
        } else {
            // Local-first Apple Music Listen Now using Listening History, Local Playlists, and LiveCatalog.
            LocalListenNowScreen(navController = navController, accountName = appleAccount.name)
        }
    }
}

private fun onHomeItemClick(navController: NavController, item: HomeItem) {
    when (item) {
        is HomeItem.Album -> navController.navigate(albumRoute(item.name, item.artists.ifBlank { item.subtitle }))
        is HomeItem.Artist -> navController.navigate(artistRoute(item.name, item.id))
        // Load the real playlist content by its Spotify id (daily mixes, etc).
        is HomeItem.Playlist ->
            if (item.id.isNotBlank()) navController.navigate(playlistRoute(item.id, item.name))
            else navController.navigate(albumRoute(item.name))
    }
}

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun HomeFeedContent(navController: NavController, feed: HomeFeedModel) {
    val sections = feed.sections
    val gridSection = sections.firstOrNull()?.takeIf { it.title.isBlank() }
    val carousels = if (gridSection != null) sections.drop(1) else sections

    LazyColumn(
        contentPadding = PaddingValues(bottom = 130.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        item {
            HomeHeaderRow(navController)
        }
        item {
            AppleLocalHistoryStrip(navController)
        }
        gridSection?.let { section ->
            item {
                HomeShortcutGrid(navController, section.items.take(8))
            }
        }
        if (isWrappedSeason()) item { WrappedHomeSection(navController) }
        items(carousels.size) { i ->
            HomeFeedSection(navController, carousels[i])
        }
    }
}

/**
 * Local-first Apple Music Listen Now view shown whenever Spotify isn't connected
 * or no cloud home feed is available. Uses real local Listening History, Local
 * Playlists, and imported Local Files — playback routes through innertube/YouTube.
 */
@OptIn(ExperimentalGlideComposeApi::class)
@Composable
private fun LocalListenNowScreen(navController: NavController, accountName: String) {
    val context = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val playerViewModel: com.music.spotui.ui.viewmodel.PlayerViewModel = hiltViewModel()
    val history = remember { com.music.spotui.data.preferences.getListeningHistory(context) }
    val localPlaylists = com.music.spotui.data.preferences.LocalPlaylistsStore.getAll(context)
    val localTracks = remember { com.music.spotui.data.preferences.getLocalTracks(context) }
    val amCreds = com.music.spotui.data.applemusic.AppleMusicTokenStore.credentials
    var amSnapshot by remember {
        mutableStateOf(com.music.spotui.data.applemusic.AppleMusicLibrarySnapshot())
    }
    var catalog by remember {
        mutableStateOf(
            com.music.spotui.data.api.LiveCatalog.peekCached(context)
                ?: com.music.spotui.data.api.LiveCatalog.CatalogSnapshot()
        )
    }

    androidx.compose.runtime.LaunchedEffect(Unit) {
        catalog = com.music.spotui.data.api.LiveCatalog.loadCharts(context)
    }

    androidx.compose.runtime.LaunchedEffect(amCreds) {
        amSnapshot = if (amCreds.hasUserToken) {
            com.music.spotui.data.applemusic.AppleMusicRepository.loadLibrarySnapshot(context)
        } else {
            com.music.spotui.data.applemusic.AppleMusicLibrarySnapshot()
        }
    }

    val distinctHistory = remember(history) {
        history.distinctBy { "${it.title.lowercase()}|${it.singer.lowercase()}" }
    }
    val topHistorySongs = remember(history) {
        history.groupingBy { "${it.title.lowercase()}|${it.singer.lowercase()}" }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .mapNotNull { entry -> distinctHistory.firstOrNull { "${it.title.lowercase()}|${it.singer.lowercase()}" == entry.key } }
            .take(12)
    }

    val onBg = MaterialTheme.colorScheme.onBackground
    val secondary = MaterialTheme.colorScheme.onSurfaceVariant
    val isDark = LocalAppleDark.current
    val groupBg = if (isDark) Color(0xFF1C1C1E) else Color(0xFFF2F2F7)

    LazyColumn(
        contentPadding = PaddingValues(bottom = 140.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        item {
            HomeHeaderRow(navController)
        }

        // Apple Music API Recently Played — large hero cards (when Music User Token is configured)
        if (amSnapshot.recentlyPlayed.isNotEmpty()) {
            item {
                AppleSectionHeader(
                    title = "Recently Played",
                    onSeeAllClick = { navController.navigate(Routes.History.route) },
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    val amRecent = amSnapshot.recentlyPlayed.take(15)
                    val cachedSongs = amRecent.map {
                        com.music.spotui.data.applemusic.AppleMusicRepository.toPlayableSongCached(context, it)
                    }
                    items(amRecent.size) { i ->
                        val track = amRecent[i]
                        AppleHeroCard(
                            imageUrl = track.artworkUrl,
                            eyebrow = "RECENTLY PLAYED",
                            title = track.title,
                            subtitle = track.artist,
                            onClick = {
                                scope.launch {
                                    val resolved = com.music.spotui.data.applemusic.AppleMusicRepository
                                        .toPlayableSong(context, track)
                                    val updated = cachedSongs.toMutableList().apply { set(i, resolved) }
                                    playerViewModel.updateQueue(updated)
                                    playerViewModel.playSongAt(updated, i, context)
                                }
                            },
                        )
                    }
                }
            }
        }

        // Apple Music API Recommendations (when Music User Token is configured)
        if (amSnapshot.recommendations.isNotEmpty()) {
            item {
                AppleSectionHeader(title = "For You")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    val recs = amSnapshot.recommendations.take(12)
                    items(recs.size) { i ->
                        val pl = recs[i]
                        AppleArtworkCard(
                            imageUrl = pl.artworkUrl,
                            title = pl.name,
                            subtitle = pl.curatorName,
                            size = 166.dp,
                            onClick = { navController.navigate(playlistRoute(pl.id, pl.name)) },
                        )
                    }
                }
            }
        }

        // Top Picks — large full-bleed hero artwork cards (24-30pt titles, 12dp radius)
        if (catalog.topSongs.isNotEmpty()) {
            item {
                AppleSectionHeader(
                    title = "Top Picks",
                    onSeeAllClick = { navController.navigate(Routes.Browse.route) },
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    val picks = catalog.topSongs.take(12)
                    items(picks.size) { i ->
                        val song = picks[i]
                        AppleHeroCard(
                            imageUrl = song.coverUri,
                            eyebrow = "TOP PICK FOR YOU",
                            title = song.title,
                            subtitle = song.singer,
                            onClick = {
                                playerViewModel.updateQueue(catalog.topSongs)
                                playerViewModel.playSongAt(catalog.topSongs, i, context)
                            },
                        )
                    }
                }
            }
        }

        // Recently Played — large hero cards (from local listening history when Apple Music API has none)
        if (amSnapshot.recentlyPlayed.isEmpty() && distinctHistory.isNotEmpty()) {
            item {
                AppleSectionHeader(
                    title = "Recently Played",
                    onSeeAllClick = { navController.navigate(Routes.History.route) },
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    val items = distinctHistory.take(15)
                    val songsList = items.map { h ->
                        com.music.spotui.data.entity.SongsModel(
                            id = h.songId,
                            title = h.title,
                            album = h.album,
                            singer = h.singer,
                            coverUri = h.image,
                            url = com.music.spotui.di.SongPlayer.buildSpotifyPlayQuery("", h.title, h.singer),
                        )
                    }
                    items(items.size) { i ->
                        val entry = items[i]
                        AppleHeroCard(
                            imageUrl = entry.image,
                            eyebrow = "LISTEN AGAIN",
                            title = entry.title,
                            subtitle = entry.singer,
                            onClick = {
                                playerViewModel.updateQueue(songsList)
                                playerViewModel.playSongAt(songsList, i, context)
                            },
                        )
                    }
                }
            }
        }

        // Made For You / Heavy Rotation (real artwork from history, local playlists, or catalog)
        item {
            AppleSectionHeader(
                title = if (accountName.isNotBlank()) "Made For ${accountName.substringBefore(" ")}" else "Made For You"
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                items(localPlaylists.size) { i ->
                    val pl = localPlaylists[i]
                    AppleArtworkCard(
                        imageUrl = pl.coverUri.ifBlank {
                            pl.tracks.firstOrNull()?.coverUri.orEmpty()
                                .ifBlank { catalog.topAlbums.getOrNull(i)?.coverUri.orEmpty() }
                        },
                        title = pl.name,
                        subtitle = "${pl.tracks.size} ${if (pl.tracks.size == 1) "song" else "songs"}",
                        size = 162.dp,
                        onClick = { navController.navigate(playlistRoute(pl.id, pl.name)) },
                    )
                }
                if (topHistorySongs.isNotEmpty()) {
                    val heavySongs = topHistorySongs.map { h ->
                        com.music.spotui.data.entity.SongsModel(
                            id = h.songId,
                            title = h.title,
                            album = h.album,
                            singer = h.singer,
                            coverUri = h.image,
                            url = com.music.spotui.di.SongPlayer.buildSpotifyPlayQuery("", h.title, h.singer),
                        )
                    }
                    item {
                        AppleArtworkCard(
                            imageUrl = topHistorySongs.firstOrNull()?.image.orEmpty()
                                .ifBlank { catalog.topSongs.firstOrNull()?.coverUri.orEmpty() },
                            title = "Heavy Rotation",
                            subtitle = "${history.size} plays logged",
                            size = 162.dp,
                            onClick = { playerViewModel.playSongAt(heavySongs, 0, context) },
                        )
                    }
                }
                if (localTracks.isNotEmpty()) {
                    item {
                        AppleArtworkCard(
                            imageUrl = localTracks.firstOrNull()?.coverUri.orEmpty()
                                .ifBlank { catalog.topAlbums.lastOrNull()?.coverUri.orEmpty() },
                            title = "Local Lossless",
                            subtitle = "${localTracks.size} offline songs",
                            size = 162.dp,
                            onClick = { navController.navigate(Routes.LocalFiles.route) },
                        )
                    }
                }
                // Extra live chart mixes when user has few local playlists
                val extraSongs = catalog.topSongs.drop(12).take(6)
                items(extraSongs.size) { idx ->
                    val s = extraSongs[idx]
                    AppleArtworkCard(
                        imageUrl = s.coverUri,
                        title = s.title,
                        subtitle = s.singer,
                        size = 162.dp,
                        onClick = { playerViewModel.playSongAt(catalog.topSongs, 12 + idx, context) },
                    )
                }
            }
        }

        // New Releases — 2-column grid with real 600x600 album art
        if (catalog.topAlbums.isNotEmpty()) {
            item {
                AppleSectionHeader(
                    title = "New Releases",
                    onSeeAllClick = { navController.navigate(Routes.Browse.route) },
                )
            }
            val albumRows = catalog.topAlbums.take(10).chunked(2)
            items(albumRows.size) { r ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp),
                ) {
                    albumRows[r].forEach { alb ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(groupBg)
                                .clickable { navController.navigate(albumRoute(alb.name, alb.artists)) }
                                .padding(end = 8.dp),
                        ) {
                            GlideImage(
                                model = alb.coverUri,
                                contentDescription = alb.name,
                                contentScale = ContentScale.Crop,
                                loading = placeholder(R.drawable.placeholder),
                                failure = placeholder(R.drawable.placeholder),
                                modifier = Modifier
                                    .size(62.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = alb.name,
                                    color = onBg,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = alb.artists,
                                    color = secondary,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    if (albumRows[r].size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

/** Compact local Recently Played carousel shown at the top of Listen Now even with cloud feeds. */
@Composable
private fun AppleLocalHistoryStrip(navController: NavController) {
    val context = LocalContext.current
    val playerViewModel: com.music.spotui.ui.viewmodel.PlayerViewModel = hiltViewModel()
    val history = remember { com.music.spotui.data.preferences.getListeningHistory(context) }
    val distinct = remember(history) {
        history.distinctBy { "${it.title.lowercase()}|${it.singer.lowercase()}" }.take(10)
    }
    if (distinct.isEmpty()) return

    val songsList = remember(distinct) {
        distinct.map { h ->
            com.music.spotui.data.entity.SongsModel(
                id = h.songId,
                title = h.title,
                album = h.album,
                singer = h.singer,
                coverUri = h.image,
                url = com.music.spotui.di.SongPlayer.buildSpotifyPlayQuery("", h.title, h.singer),
            )
        }
    }

    AppleSectionHeader(title = "Recently Played")
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        items(distinct.size) { i ->
            val entry = distinct[i]
            AppleArtworkCard(
                imageUrl = entry.image,
                title = entry.title,
                subtitle = entry.singer,
                size = 140.dp,
                onClick = { playerViewModel.playSongAt(songsList, i, context) },
            )
        }
    }
}

/** Large full-bleed Apple Music hero artwork card (12dp radius, 24-28pt bold title). */
@OptIn(ExperimentalGlideComposeApi::class)
@Composable
private fun AppleHeroCard(
    imageUrl: String,
    eyebrow: String,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .width(292.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            ),
    ) {
        Text(
            text = eyebrow,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.6.sp,
            modifier = Modifier.padding(bottom = 6.dp),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(320.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            GlideImage(
                model = imageUrl,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                loading = placeholder(R.drawable.placeholder),
                failure = placeholder(R.drawable.placeholder),
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.78f),
                            ),
                        )
                    ),
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(16.dp),
            ) {
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 24.sp,
                    lineHeight = 28.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp,
                    maxLines = 2,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
                if (subtitle.isNotBlank()) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = subtitle,
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** Authentic iOS Apple Music header: 34pt bold "Listen Now" title + clean person.circle profile icon. */
@Composable
private fun HomeHeaderRow(navController: NavController) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, top = 22.dp, end = 16.dp, bottom = 6.dp),
    ) {
        Text(
            text = "Listen Now",
            color = MaterialTheme.colorScheme.onBackground,
            fontSize = 34.sp,
            lineHeight = 40.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.8).sp,
        )
        AppleProfileIconButton(
            onClick = { navController.navigate(Routes.Profile.route) },
        )
    }
}

@Composable
private fun HomePill(label: String, selected: Boolean = false, onClick: () -> Unit) {
    val isDark = LocalAppleDark.current
    val bg = when {
        selected -> AppPalette
        isDark -> Color(0xFF1C1C1E)
        else -> Color(0xFFF2F2F7)
    }
    val textColor = when {
        selected -> Color.White
        isDark -> Color(0xFFE5E5EA)
        else -> Color(0xFF1D1D1F)
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(
                width = if (selected) 0.dp else 0.5.dp,
                color = if (selected) Color.Transparent else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(10.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

/** "Apple Music x.y" pill: checks GitHub every few hours and turns into an update link. */
@Composable
private fun UpdateButton() {
    val context = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var update by remember { androidx.compose.runtime.mutableStateOf<com.music.spotui.data.api.UpdateChecker.Update?>(null) }
    val current = com.music.spotui.BuildConfig.VERSION_NAME
    androidx.compose.runtime.LaunchedEffect(Unit) {
        update = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            com.music.spotui.data.api.UpdateChecker.check(context, current)
        }
    }
    fun openRelease(url: String) = runCatching {
        context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url)))
    }
    val found = update
    val chipBg = if (found != null) AppPalette else MaterialTheme.colorScheme.surfaceVariant
    val chipText = if (found != null) Color.White else MaterialTheme.colorScheme.onBackground
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(chipBg)
            .clickable {
                if (found != null) openRelease(found.url) else scope.launch {
                    val fresh = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        com.music.spotui.data.api.UpdateChecker.check(context, current, force = true)
                    }
                    update = fresh
                    android.widget.Toast.makeText(
                        context,
                        if (fresh != null) "Update ${fresh.version} is available" else "You're up to date ($current)",
                        android.widget.Toast.LENGTH_SHORT,
                    ).show()
                }
            }
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Text(
            text = if (found != null) "Update ${found.version}" else "Apple Music $current",
            color = chipText,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@OptIn(ExperimentalGlideComposeApi::class)
@Composable
private fun HomeShortcutGrid(navController: NavController, items: List<HomeItem>) {
    Column(modifier = Modifier.padding(8.dp, 4.dp)) {
        items.chunked(2).forEach { rowItems ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp, 4.dp),
            ) {
                rowItems.forEach { item ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) { onHomeItemClick(navController, item) },
                    ) {
                        GlideImage(
                            modifier = Modifier.size(48.dp),
                            contentScale = ContentScale.Crop,
                            model = item.imageUrl,
                            loading = placeholder(R.drawable.placeholder),
                            failure = placeholder(R.drawable.placeholder),
                            contentDescription = "",
                        )
                        Text(
                            text = item.name,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            modifier = Modifier.padding(8.dp, 4.dp),
                        )
                    }
                }
                if (rowItems.size == 1) Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun HomeFeedSection(navController: NavController, section: HomeSection) {
    AppleSectionHeader(title = section.title)
    LazyRow(
        contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp, 0.dp, 20.dp, 0.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        items(section.items.size) { i ->
            HomeFeedCard(section.items[i]) { onHomeItemClick(navController, section.items[i]) }
        }
    }
}

@OptIn(ExperimentalGlideComposeApi::class)
@Composable
private fun HomeFeedCard(item: HomeItem, onClick: () -> Unit) {
    val isArtist = item is HomeItem.Artist
    val subtitle = when (item) {
        is HomeItem.Album -> item.subtitle
        is HomeItem.Playlist -> item.subtitle
        is HomeItem.Artist -> "Artist"
    }
    // Apple Music artwork card: bigger cover, rounder corners, same click target.
    AppleArtworkCard(
        imageUrl = item.imageUrl,
        title = item.name,
        subtitle = subtitle,
        onClick = onClick,
        size = 170.dp,
        circleArtwork = isArtist,
    )
}

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun SumUpHomeScreen(navController : NavController, albums: List<AlbumsModel>, artists: List<ArtistsModel>) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .background(MaterialTheme.colorScheme.background)
    ){

        GreetingSection()
        //ChipSection(chip = listOf(" All ", "Music", "Podcasts"))

        if (albums.isNotEmpty()) {
            HomePlaylistGrid(navController, albums)
            HomeAlbums(album = albums, navController)
        }
        //HomeRecentlyPlayed(navController, albums = listOf("karan aujla", "diljit", "fudfu", "frref", "frrf"))
        if (artists.isNotEmpty()) {
            HomeArtists(artists = artists, navController)
        }
        if (albums.isNotEmpty()) {
            ImageCard(navController, albums)
        }
    }
}



@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun GreetingSection(name : String = "User") {
    val currentHour = LocalTime.now().hour
    val greeting = when {
        currentHour < 12 -> "Good Morning"
        currentHour < 17 -> "Good Afternoon"
        else -> "Good Evening"
    }
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.Center) {
            Text(
                text = greeting,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold
                )
            Text(
                text = "Have a Nice Day",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp
                )
        }
//        Icon(imageVector = Icons.Outlined.Person, contentDescription = "Profile", tint = Color.White)
    }
}

//@Composable
//fun ChipSection(
//    chip : List<String>
//) {
//    var selectedChip by remember {
//        mutableStateOf(0)
//    }
//    LazyRow{
//        items(chip.size){
//            Box(contentAlignment = Alignment.Center,
//                modifier = Modifier
//                    .padding(15.dp, 0.dp, 0.dp, 0.dp)
//                    .clickable {
//                        selectedChip = it
//                    }
//                    .clip(RoundedCornerShape(50.dp))
//                    .background(
//                        if (selectedChip == it) Color.Green
//                        else Color.Gray
//                    )
//                    .padding(10.dp, 5.dp)
//
//            ){
//                Text(text = chip[it], color = Color.White)
//            }
//        }
//    }
//}

@OptIn(ExperimentalGlideComposeApi::class)
@Composable
fun HomePlaylistGrid(navController: NavController, albums: List<AlbumsModel>) {
    // Use up to 8 albums, but don't assume there are at least 8 (rate-limited /
    // small feeds can return fewer) — that previously caused IndexOutOfBounds.
    val gridAlbums = albums.take(8)

    val chunkedAlbums = gridAlbums.chunked(2)
    Log.d("giveme", chunkedAlbums.toString())
    Column(
        modifier = Modifier
            .padding(0.dp, 10.dp)
    ){
        repeat(chunkedAlbums.size){
            Row(verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .padding(15.dp, 5.dp, 7.dp, 0.dp)
                    .fillMaxWidth()
            )
            {
                repeat(chunkedAlbums[it].size){ album ->
                    Row(
                        horizontalArrangement = Arrangement.Start,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .padding(2.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .width(180.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                val albumModel = chunkedAlbums[it][album]
                                Log.d("check", albumModel.name)
                                navController.navigate(albumRoute(albumModel.name, albumModel.artists))
                            }
                    ) {
                        GlideImage(modifier = Modifier
                            .size(55.dp),
                            contentScale = ContentScale.Crop,
                            model = chunkedAlbums[it][album].coverUri,
                            loading = placeholder(R.drawable.placeholder),
                            failure = placeholder(R.drawable.placeholder),
                            contentDescription = "Profile")
                        Text(modifier = Modifier.padding(5.dp),
                            text = chunkedAlbums[it][album].name,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )

                    }
                }

            }
        }
    }
}


@OptIn(ExperimentalGlideComposeApi::class)
@Composable
fun HomeAlbums(
    album : List<AlbumsModel>,
    navController: NavController
) {
    val reversedAlbum = album.reversed().dropLast(1)
    Text(modifier = Modifier
        .padding(20.dp, 10.dp, 0.dp, 0.dp),
        text = "Albums",
        color = MaterialTheme.colorScheme.onBackground,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold)
        LazyRow(modifier = Modifier.padding(6.dp)){
            items(reversedAlbum.size){ album ->
                Box(modifier = Modifier
                    .padding(10.dp)
                    .width(150.dp)
                    .height(195.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        navController.navigate(albumRoute(reversedAlbum[album].name, reversedAlbum[album].artists))
                    }
            ){
                Column(
                    horizontalAlignment = Alignment.Start,
                    ) {

                    GlideImage(modifier = Modifier
                        .size(150.dp)
                        .clip(RoundedCornerShape(14.dp)),
                        contentScale = ContentScale.Crop,
                        model = reversedAlbum[album].coverUri,
                        loading = placeholder(R.drawable.placeholder),
                        failure = placeholder(R.drawable.placeholder),
                        contentDescription = "Albums")
                    Text(
                        fontSize = 13.sp,
                        text = reversedAlbum[album].name,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Bold)
                    Text(
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        text = reversedAlbum[album].artists,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

            }
        }
    }
}

@Composable
fun HomeRecentlyPlayed(
    navController: NavController,
    albums : List<String>
) {
    Text(modifier = Modifier
        .padding(20.dp, 10.dp, 0.dp, 0.dp),
        text = "Recently Played",
        color = Color.White,
        fontSize = 23.sp,
        fontWeight = FontWeight.Bold)
    LazyRow(modifier = Modifier.padding(6.dp)){
        items(albums.size){
            Box(modifier = Modifier
                .padding(10.dp)
                .width(130.dp)
                .height(140.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    navController.navigate(Routes.Player.route)
                }
            ){
                Column(horizontalAlignment = Alignment.Start) {
                    Image(modifier = Modifier
                        .size(120.dp)
                        .background(Color.Green),
                        contentScale = ContentScale.Crop,
                        painter = painterResource(id = R.drawable.album),
                        contentDescription = "Albums")
                    Text(modifier = Modifier.padding(2.dp),
                        text = "Album name",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp)
                }

            }
        }
    }
}

@OptIn(ExperimentalGlideComposeApi::class)
@Composable
fun HomeArtists(
    artists : List<ArtistsModel>,
    navController: NavController
) {
    Text(modifier = Modifier
        .padding(20.dp, 10.dp, 0.dp, 0.dp),
        text = "Best of Artists",
        color = MaterialTheme.colorScheme.onBackground,
        fontSize = 23.sp,
        fontWeight = FontWeight.Bold)
    LazyRow(modifier = Modifier.padding(6.dp)){
        items(artists.size){artist ->
            Box(modifier = Modifier
                .padding(10.dp)
                .width(150.dp)
                .height(200.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    Log.d("check", artists[artist].name)
                    navController.navigate(artistRoute(artists[artist].name, artists[artist].id))
                }
            ){
                Column(horizontalAlignment = Alignment.Start) {



                    GlideImage(modifier = Modifier
                        .size(150.dp)
                        .clip(CircleShape),
                        contentScale = ContentScale.Crop,
                        model = artists[artist].coverUri,
                        loading = placeholder(R.drawable.placeholder),
                        failure = placeholder(R.drawable.placeholder),
                        contentDescription = "Albums")
                    Text(modifier = Modifier.padding(2.dp),
                        text = "This is ${artists[artist].name}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp)
                }

            }
        }
    }
}


@OptIn(ExperimentalGlideComposeApi::class)
@Composable
fun ImageCard(
    navController: NavController,
    allAlbums: List<AlbumsModel>,
    modifier: Modifier = Modifier
) {

    val albums = allAlbums.takeLast(3)
    Text(modifier = Modifier
        .padding(20.dp, 10.dp, 0.dp, 0.dp),
        text = "Discover",
        color = MaterialTheme.colorScheme.onBackground,
        fontSize = 22.sp,
        fontWeight = FontWeight.Bold)
    Column(
        modifier = Modifier.padding(0.dp, 10.dp, 0.dp, 50.dp)
    ) {
        repeat(albums.size) { album ->
            Card(
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(
                    defaultElevation = 5.dp
                ),
                modifier = Modifier
                    .padding(15.dp)
                    .fillMaxWidth()
                    .height(380.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                       navController.navigate(albumRoute(albums[album].name, albums[album].artists))
                    }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                ) {
                    GlideImage(
                        modifier = Modifier.fillMaxSize(),
                        model = albums[album].coverUri,
                        contentDescription = "artists",
                        loading = placeholder(R.drawable.placeholder),
                        failure = placeholder(R.drawable.placeholder),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color(AppBackground.toArgb())
                                    ),
                                    startY = 150f
                                )
                            )
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(0.dp, 0.dp, 0.dp, 30.dp),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Text(
                            text = "Album : ${albums[album].name}",
                            style = TextStyle(color = Color.White, fontSize = 20.sp),
                            textAlign = TextAlign.Center
                        )

                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(100.dp))
    }
}



















