package com.music.spotui.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.bumptech.glide.integration.compose.ExperimentalGlideComposeApi
import com.bumptech.glide.integration.compose.GlideImage
import com.bumptech.glide.integration.compose.placeholder
import com.music.spotui.R
import com.music.spotui.data.api.Api
import com.music.spotui.data.api.LiveCatalog
import com.music.spotui.data.entity.LibraryEntry
import com.music.spotui.ui.components.AppleOverflowMenuButton
import com.music.spotui.ui.components.AppleProfileIconButton
import com.music.spotui.ui.navigation.Routes
import com.music.spotui.ui.navigation.albumRoute
import com.music.spotui.ui.navigation.artistRoute
import com.music.spotui.ui.navigation.categoryRoute
import com.music.spotui.ui.navigation.playlistRoute
import com.music.spotui.ui.theme.AppleMusicRed
import com.music.spotui.ui.theme.LocalAppleDark
import com.music.spotui.ui.theme.SFProDisplay
import com.music.spotui.ui.theme.SFProText

private data class PinnedLibraryTile(
    val title: String,
    val coverUri: String,
    val isArtist: Boolean = false,
    val accentStart: Color = Color(0xFFFA2D48),
    val accentEnd: Color = Color(0xFF7C1C32),
    val onClick: () -> Unit,
)

private data class RecentLibraryCard(
    val title: String,
    val subtitle: String,
    val coverUri: String,
    val onClick: () -> Unit,
)

/**
 * Pixel-accurate iOS 26 Apple Music Library screen matching the WWDC25 reference:
 * - Bold "Library" title with circular "..." menu and Profile avatar (opens new Settings UI)
 * - 3x2 Pinned grid (rounded squares for albums/playlists, circles for artists)
 * - Full-width flat list rows with Apple Music Red icons and right chevrons
 * - "Recently Added" 2-column rounded-square artwork grid
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalGlideComposeApi::class)
@Composable
fun LibraryScreen(navController: NavController) {
    val context = LocalContext.current
    val isDark = LocalAppleDark.current
    val bg = MaterialTheme.colorScheme.background
    val onBg = MaterialTheme.colorScheme.onBackground
    val secondary = MaterialTheme.colorScheme.onSurfaceVariant
    val dividerColor = if (isDark) Color(0xFF2C2C2E) else Color(0xFFE5E5EA)
    val searchBg = if (isDark) Color(0xFF1C1C1E) else Color(0xFFF2F2F7)
    val menuBg = if (isDark) Color(0xFF1C1C1E) else Color.White

    var showMenu by remember { mutableStateOf(false) }
    var showCreatePlaylist by remember { mutableStateOf(false) }
    var searchActive by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var catalog by remember { mutableStateOf(LiveCatalog.peekCached(context) ?: LiveCatalog.CatalogSnapshot()) }

    LaunchedEffect(Unit) {
        if (catalog.topAlbums.isEmpty() && catalog.topSongs.isEmpty()) {
            catalog = LiveCatalog.loadCharts(context)
        }
    }

    val localPlaylists = com.music.spotui.data.preferences.LocalPlaylistsStore.getAll(context)
    val history = remember { com.music.spotui.data.preferences.getListeningHistory(context) }
    val likedIds = remember { com.music.spotui.data.preferences.getLikedSongIds(context) }
    val downloadedCount = remember { com.music.spotui.data.preferences.getDownloadedSongs(context).size }
    val localCount = remember { com.music.spotui.data.preferences.getLocalTracks(context).size }

    if (showCreatePlaylist) {
        var newName by remember { mutableStateOf("") }
        var newDesc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreatePlaylist = false },
            containerColor = menuBg,
            title = { Text("New Playlist", fontFamily = SFProDisplay, fontWeight = FontWeight.Bold, color = onBg) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text("Playlist name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = newDesc,
                        onValueChange = { newDesc = it },
                        label = { Text("Description (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        com.music.spotui.data.preferences.LocalPlaylistsStore.create(
                            context = context,
                            name = newName,
                            description = newDesc,
                        )
                        showCreatePlaylist = false
                    },
                ) {
                    Text("Create", color = AppleMusicRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePlaylist = false }) {
                    Text("Cancel", color = secondary)
                }
            },
        )
    }

    // Build authentic 6-item Pinned 3x2 grid (playlists/albums + 1 circular artist in slot 3!)
    val pinnedItems = remember(localPlaylists, history, catalog, likedIds.size) {
        val list = mutableListOf<PinnedLibraryTile>()
        val seen = mutableSetOf<String>()

        fun addTile(tile: PinnedLibraryTile) {
            val key = tile.title.lowercase().trim()
            if (key.isNotBlank() && seen.add(key) && list.size < 6) {
                list.add(tile)
            }
        }

        // Slot 1: first local playlist or Liked Songs or top album
        localPlaylists.firstOrNull()?.let { pl ->
            addTile(
                PinnedLibraryTile(
                    title = pl.name,
                    coverUri = pl.coverUri.ifBlank { pl.tracks.firstOrNull()?.coverUri.orEmpty() },
                    onClick = { navController.navigate(playlistRoute(pl.id, pl.name)) },
                ),
            )
        }
        // Extra playlists
        localPlaylists.drop(1).take(2).forEach { pl ->
            addTile(
                PinnedLibraryTile(
                    title = pl.name,
                    coverUri = pl.coverUri.ifBlank { pl.tracks.firstOrNull()?.coverUri.orEmpty() },
                    onClick = { navController.navigate(playlistRoute(pl.id, pl.name)) },
                ),
            )
        }
        // Add real recent albums from listening history
        history.distinctBy { it.album.lowercase() }.take(4).forEach { h ->
            if (list.size == 2) {
                // Keep slot 3 as a circular Artist tile matching the iOS 26 reference!
                val artistName = h.singer.substringBefore(",").trim()
                addTile(
                    PinnedLibraryTile(
                        title = artistName,
                        coverUri = h.image,
                        isArtist = true,
                        onClick = { navController.navigate(artistRoute(artistName)) },
                    ),
                )
            }
            if (h.album.isNotBlank()) {
                addTile(
                    PinnedLibraryTile(
                        title = h.album,
                        coverUri = h.image,
                        onClick = { navController.navigate(albumRoute(h.album, h.singer)) },
                    ),
                )
            }
        }
        // Fill remaining slots with live catalog albums / artists so 3x2 grid is always complete
        val fallbackAlbums = catalog.topAlbums
        val fallbackSongs = catalog.topSongs
        var albIdx = 0
        while (list.size < 6 && albIdx < fallbackAlbums.size) {
            if (list.size == 2) {
                val songArtist = fallbackSongs.getOrNull(0)
                val artistName = songArtist?.singer?.substringBefore(",")?.trim()
                    ?: fallbackAlbums[albIdx].artists.substringBefore(",").trim()
                addTile(
                    PinnedLibraryTile(
                        title = artistName,
                        coverUri = songArtist?.coverUri.orEmpty().ifBlank { fallbackAlbums[albIdx].coverUri },
                        isArtist = true,
                        onClick = { navController.navigate(artistRoute(artistName)) },
                    ),
                )
            } else {
                val alb = fallbackAlbums[albIdx]
                addTile(
                    PinnedLibraryTile(
                        title = alb.name,
                        coverUri = alb.coverUri,
                        onClick = { navController.navigate(albumRoute(alb.name, alb.artists)) },
                    ),
                )
                albIdx++
            }
        }
        list.take(6)
    }

    // Build Recently Added 2-column grid (local playlists + history + catalog albums)
    val recentCards = remember(localPlaylists, history, catalog, searchQuery) {
        val list = mutableListOf<RecentLibraryCard>()
        val seen = mutableSetOf<String>()

        fun addCard(card: RecentLibraryCard) {
            val key = card.title.lowercase().trim()
            if (key.isNotBlank() && seen.add(key)) {
                list.add(card)
            }
        }

        localPlaylists.forEach { pl ->
            addCard(
                RecentLibraryCard(
                    title = pl.name,
                    subtitle = "${pl.tracks.size} ${if (pl.tracks.size == 1) "song" else "songs"}",
                    coverUri = pl.coverUri.ifBlank { pl.tracks.firstOrNull()?.coverUri.orEmpty() },
                    onClick = { navController.navigate(playlistRoute(pl.id, pl.name)) },
                ),
            )
        }
        history.distinctBy { "${it.album.lowercase()}|${it.singer.lowercase()}" }.take(8).forEach { h ->
            val albumLabel = h.album.ifBlank { h.title }
            addCard(
                RecentLibraryCard(
                    title = albumLabel,
                    subtitle = h.singer,
                    coverUri = h.image,
                    onClick = { navController.navigate(albumRoute(albumLabel, h.singer)) },
                ),
            )
        }
        catalog.topAlbums.take(10).forEach { alb ->
            addCard(
                RecentLibraryCard(
                    title = alb.name,
                    subtitle = alb.artists,
                    coverUri = alb.coverUri,
                    onClick = { navController.navigate(albumRoute(alb.name, alb.artists)) },
                ),
            )
        }

        if (searchQuery.isBlank()) list.take(12)
        else list.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
                it.subtitle.contains(searchQuery, ignoreCase = true)
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 160.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
            .statusBarsPadding(),
    ) {
        // Header: Large bold "Library" + circular "..." menu + Profile avatar (opens new Settings UI)
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, top = 18.dp, end = 16.dp, bottom = 10.dp),
            ) {
                Text(
                    text = "Library",
                    color = onBg,
                    fontFamily = SFProDisplay,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.8).sp,
                    modifier = Modifier.weight(1f),
                )
                Box {
                    AppleOverflowMenuButton(onClick = { showMenu = true })
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                        modifier = Modifier.background(menuBg),
                    ) {
                        DropdownMenuItem(
                            text = { Text("New Playlist", color = onBg, fontFamily = SFProText) },
                            onClick = {
                                showMenu = false
                                showCreatePlaylist = true
                            },
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    if (searchActive) "Hide Search" else "Search Library",
                                    color = onBg,
                                    fontFamily = SFProText,
                                )
                            },
                            onClick = {
                                showMenu = false
                                searchActive = !searchActive
                                if (!searchActive) searchQuery = ""
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Settings", color = onBg, fontFamily = SFProText) },
                            onClick = {
                                showMenu = false
                                navController.navigate(Routes.Settings.route)
                            },
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
                AppleProfileIconButton(
                    onClick = { navController.navigate(Routes.Profile.route) },
                )
            }
        }

        // Optional collapsible inline search field
        item {
            AnimatedVisibility(visible = searchActive) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(searchBg)
                        .padding(horizontal = 12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = secondary,
                        modifier = Modifier.size(18.dp),
                    )
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = TextStyle(color = onBg, fontFamily = SFProText, fontSize = 15.sp),
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        decorationBox = { inner ->
                            Box {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = "Filter your library…",
                                        color = secondary,
                                        fontFamily = SFProText,
                                        fontSize = 15.sp,
                                    )
                                }
                                inner()
                            }
                        },
                    )
                    if (searchQuery.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Clear",
                            tint = secondary,
                            modifier = Modifier
                                .size(18.dp)
                                .clickable { searchQuery = "" },
                        )
                    }
                }
            }
        }

        // Pinned 3x2 grid — exact iOS 26 WWDC25 Library Pin layout
        if (pinnedItems.isNotEmpty() && searchQuery.isBlank()) {
            item {
                Column(
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 8.dp),
                ) {
                    pinnedItems.chunked(3).forEach { rowItems ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            rowItems.forEach { tile ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            onClick = tile.onClick,
                                        ),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(1f)
                                            .clip(if (tile.isArtist) CircleShape else RoundedCornerShape(12.dp))
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(tile.accentStart, tile.accentEnd),
                                                ),
                                            ),
                                    ) {
                                        if (tile.coverUri.isNotBlank()) {
                                            GlideImage(
                                                model = tile.coverUri,
                                                contentDescription = tile.title,
                                                contentScale = ContentScale.Crop,
                                                loading = placeholder(R.drawable.placeholder),
                                                failure = placeholder(R.drawable.placeholder),
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = tile.title,
                                        color = onBg,
                                        fontFamily = SFProText,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                            repeat(3 - rowItems.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
        }

        // Full-width flat iOS 26 Library category rows with Apple Music Red icons + right chevrons
        item {
            IosLibraryRow(
                label = "Playlists",
                iconRes = R.drawable.ic_view_list,
                onBg = onBg,
                chevronTint = secondary.copy(alpha = 0.5f),
                dividerColor = dividerColor,
                onClick = {
                    val firstPl = localPlaylists.firstOrNull()
                    if (firstPl != null) navController.navigate(playlistRoute(firstPl.id, firstPl.name))
                    else showCreatePlaylist = true
                },
            )
            IosLibraryRow(
                label = "Artists",
                iconVector = Icons.Default.Person,
                onBg = onBg,
                chevronTint = secondary.copy(alpha = 0.5f),
                dividerColor = dividerColor,
                onClick = {
                    val topArtist = history.firstOrNull()?.singer?.substringBefore(",")?.trim()
                        ?: catalog.topSongs.firstOrNull()?.singer?.substringBefore(",")?.trim()
                        ?: "Top Artists"
                    navController.navigate(artistRoute(topArtist))
                },
            )
            IosLibraryRow(
                label = "Albums",
                iconRes = R.drawable.ic_sf_library_books,
                onBg = onBg,
                chevronTint = secondary.copy(alpha = 0.5f),
                dividerColor = dividerColor,
                onClick = {
                    val firstAlb = catalog.topAlbums.firstOrNull()
                    if (firstAlb != null) navController.navigate(albumRoute(firstAlb.name, firstAlb.artists))
                    else navController.navigate(categoryRoute("Top albums", "Albums"))
                },
            )
            IosLibraryRow(
                label = "Songs",
                iconVector = Icons.Default.Favorite,
                onBg = onBg,
                chevronTint = secondary.copy(alpha = 0.5f),
                dividerColor = dividerColor,
                onClick = { navController.navigate(Routes.Liked.route) },
            )
            IosLibraryRow(
                label = if (downloadedCount > 0) "Downloaded ($downloadedCount)" else "Downloaded",
                iconRes = R.drawable.ic_download,
                onBg = onBg,
                chevronTint = secondary.copy(alpha = 0.5f),
                dividerColor = dividerColor,
                onClick = { navController.navigate(Routes.Downloads.route) },
            )
            IosLibraryRow(
                label = if (localCount > 0) "Local Files ($localCount)" else "Local Files",
                iconRes = R.drawable.ic_library_big,
                onBg = onBg,
                chevronTint = secondary.copy(alpha = 0.5f),
                dividerColor = dividerColor,
                onClick = { navController.navigate(Routes.LocalFiles.route) },
            )
            IosLibraryRow(
                label = "Listening History",
                iconVector = Icons.Default.DateRange,
                onBg = onBg,
                chevronTint = secondary.copy(alpha = 0.5f),
                dividerColor = dividerColor,
                showDivider = false,
                onClick = { navController.navigate(Routes.History.route) },
            )
        }

        // Recently Added — 2-column square rounded-corner artwork grid (matching iOS 26 reference)
        if (recentCards.isNotEmpty()) {
            item {
                Text(
                    text = "Recently Added",
                    color = onBg,
                    fontFamily = SFProDisplay,
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp,
                    modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 22.dp, bottom = 12.dp),
                )
            }
            val rows = recentCards.chunked(2)
            items(rows.size) { rowIndex ->
                val pair = rows[rowIndex]
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 7.dp),
                ) {
                    pair.forEach { card ->
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = card.onClick,
                                ),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isDark) Color(0xFF1C1C1E) else Color(0xFFF2F2F7)),
                            ) {
                                if (card.coverUri.isNotBlank()) {
                                    GlideImage(
                                        model = card.coverUri,
                                        contentDescription = card.title,
                                        contentScale = ContentScale.Crop,
                                        loading = placeholder(R.drawable.placeholder),
                                        failure = placeholder(R.drawable.placeholder),
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = card.title,
                                color = onBg,
                                fontFamily = SFProText,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = card.subtitle,
                                color = secondary,
                                fontFamily = SFProText,
                                fontSize = 12.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (pair.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun IosLibraryRow(
    label: String,
    iconRes: Int? = null,
    iconVector: ImageVector? = null,
    onBg: Color,
    chevronTint: Color,
    dividerColor: Color,
    showDivider: Boolean = true,
    onClick: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 18.dp, vertical = 14.dp),
        ) {
            if (iconRes != null) {
                Icon(
                    painter = painterResource(id = iconRes),
                    contentDescription = null,
                    tint = AppleMusicRed,
                    modifier = Modifier.size(23.dp),
                )
            } else if (iconVector != null) {
                Icon(
                    imageVector = iconVector,
                    contentDescription = null,
                    tint = AppleMusicRed,
                    modifier = Modifier.size(23.dp),
                )
            }
            Spacer(Modifier.width(16.dp))
            Text(
                text = label,
                color = onBg,
                fontFamily = SFProText,
                fontSize = 18.sp,
                fontWeight = FontWeight.Normal,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = chevronTint,
                modifier = Modifier.size(22.dp),
            )
        }
        if (showDivider) {
            HorizontalDivider(
                color = dividerColor,
                thickness = 0.6.dp,
                modifier = Modifier.padding(start = 57.dp, end = 18.dp),
            )
        }
    }
}

// Retained helper for callers referencing LibraryEntry navigation
@Suppress("unused")
private fun openLibraryEntry(entry: LibraryEntry, navController: NavController) {
    if (entry.spotifyId == Api.HomeCache.LIKED_SONGS_ID) navController.navigate(Routes.Liked.route)
    else if (entry.spotifyId == Api.HomeCache.DOWNLOADS_ID) navController.navigate(Routes.Downloads.route)
    else if (entry.isPlaylist) navController.navigate(playlistRoute(entry.spotifyId, entry.name))
    else navController.navigate(albumRoute(entry.name, entry.artists))
}
