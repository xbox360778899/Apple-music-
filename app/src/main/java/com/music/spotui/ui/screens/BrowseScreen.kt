package com.music.spotui.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.bumptech.glide.integration.compose.ExperimentalGlideComposeApi
import com.bumptech.glide.integration.compose.GlideImage
import com.bumptech.glide.integration.compose.placeholder
import com.music.spotui.R
import com.music.spotui.data.api.LiveCatalog
import com.music.spotui.data.entity.SongsModel
import com.music.spotui.ui.components.AppleArtworkCard
import com.music.spotui.ui.components.AppleCityChartCard
import com.music.spotui.ui.components.AppleDownloadButton
import com.music.spotui.ui.components.AppleExplicitBadge
import com.music.spotui.ui.components.AppleExploreListRow
import com.music.spotui.ui.components.AppleOverflowMenuButton
import com.music.spotui.ui.components.AppleSectionHeader
import com.music.spotui.ui.components.AppleTop100MosaicCard
import com.music.spotui.ui.components.SongOptionsSheet
import com.music.spotui.ui.navigation.Routes
import com.music.spotui.ui.navigation.albumRoute
import com.music.spotui.ui.navigation.categoryRoute
import com.music.spotui.ui.theme.AppPalette
import com.music.spotui.ui.theme.LocalAppleDark
import com.music.spotui.ui.theme.SFProDisplay
import com.music.spotui.ui.theme.SFProText
import com.music.spotui.ui.viewmodel.PlayerViewModel
import kotlinx.coroutines.launch

private val top100Regions = listOf(
    Triple("Global", "Top global hits", listOf(Color(0xFFFA2D48), Color(0xFFFF6B81), Color(0xFFFFB8C6), Color(0xFFD7002A))),
    Triple("India", "Top India hits", listOf(Color(0xFFFF9500), Color(0xFFFFCC00), Color(0xFF34C759), Color(0xFF5856D6))),
    Triple("United States", "Top USA hits", listOf(Color(0xFF007AFF), Color(0xFF5AC8FA), Color(0xFFFF2D55), Color(0xFF1D3557))),
    Triple("United Kingdom", "Top UK hits", listOf(Color(0xFF5856D6), Color(0xFFFF3B30), Color(0xFF007AFF), Color(0xFFFF9500))),
)

private val cityCharts = listOf(
    Triple("Mumbai", "Mumbai hits", listOf(Color(0xFF1E88E5), Color(0xFFFFB74D))),
    Triple("Delhi", "Delhi trending songs", listOf(Color(0xFFE53935), Color(0xFFFFD54F))),
    Triple("Bengaluru", "Bengaluru hits", listOf(Color(0xFF43A047), Color(0xFF00ACC1))),
    Triple("London", "London top hits", listOf(Color(0xFF5E35B1), Color(0xFFEC407A))),
    Triple("New York", "New York hits", listOf(Color(0xFF00897B), Color(0xFF3949AB))),
)

private data class ComingSoonAlbum(
    val title: String,
    val artist: String,
    val isExplicit: Boolean,
    val c1: Color,
    val c2: Color,
)

private val comingSoonAlbums = listOf(
    ComingSoonAlbum("UGLY", "Teddy Swims", true, Color(0xFF1F2937), Color(0xFFB91C1C)),
    ComingSoonAlbum("Keep the Lights On", "Kameron Marlowe", false, Color(0xFF78350F), Color(0xFFD97706)),
    ComingSoonAlbum("Midnight Horizons", "The Weeknd", true, Color(0xFF0F172A), Color(0xFF6D28D9)),
)

private val moreToExploreItems = listOf(
    "Concerts" to "Live concert hits",
    "Browse by Genre" to "Top hits",
    "Decades" to "Greatest hits",
    "Moods and Activities" to "Chill vibes",
    "Worldwide" to "Global hits",
    "Charts" to "Top charts",
    "Music Videos" to "Viral hits",
    "Spatial Audio" to "Essential hits",
)

/**
 * 1:1 iOS 2026 Apple Music New / Browse screen:
 * Top-right circular frosted `⋮` menu, New Releases, Coming Soon > (with UGLY [E] Teddy Swims & Kameron Marlowe),
 * Daily Top 100 mosaics, City Charts, Everyone's Listening To…, Top Songs with inline AppleDownloadButton,
 * and More to Explore inside a grouped inset rounded card.
 */
@OptIn(ExperimentalGlideComposeApi::class)
@Composable
fun BrowseScreen(navController: NavController) {
    val context = LocalContext.current
    val playerViewModel: PlayerViewModel = hiltViewModel()
    val scope = rememberCoroutineScope()
    var catalog by remember { mutableStateOf(LiveCatalog.peekCached(context) ?: LiveCatalog.CatalogSnapshot()) }
    var isRefreshing by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var menuSong by remember { mutableStateOf<SongsModel?>(null) }

    val refreshFeed: (Boolean) -> Unit = { force ->
        if (!isRefreshing) {
            scope.launch {
                isRefreshing = true
                catalog = LiveCatalog.loadCharts(context, forceRefresh = force)
                isRefreshing = false
            }
        }
    }

    LaunchedEffect(Unit) {
        refreshFeed(false)
    }

    menuSong?.let { sel ->
        SongOptionsSheet(
            song = sel,
            navController = navController,
            context = context,
            onDismiss = { menuSong = null },
        )
    }

    val isDark = LocalAppleDark.current
    val bg = MaterialTheme.colorScheme.background
    val onBg = MaterialTheme.colorScheme.onBackground
    val secondary = Color(0xFF8E8E93)
    val groupBg = if (isDark) Color(0xFF1C1C1E) else Color(0xFFF2F2F7)
    val menuBg = if (isDark) Color(0xFF1C1C1E) else Color.White
    val dividerColor = if (isDark) Color(0xFF2C2C2E) else Color(0xFFE5E5EA)

    Surface(color = bg, modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(bottom = 176.dp),
            modifier = Modifier
                .fillMaxSize()
                .background(bg)
                .statusBarsPadding(),
        ) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 16.dp, top = 22.dp, bottom = 6.dp),
                ) {
                    Text(
                        text = "New",
                        color = onBg,
                        fontFamily = SFProDisplay,
                        fontSize = 34.sp,
                        lineHeight = 40.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.8).sp,
                    )
                    Box {
                        AppleOverflowMenuButton(onClick = { showMenu = true })
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false },
                            modifier = Modifier.background(menuBg),
                        ) {
                            DropdownMenuItem(
                                text = { Text(if (isRefreshing) "Refreshing…" else "Refresh New Music", color = onBg, fontFamily = SFProText) },
                                onClick = {
                                    showMenu = false
                                    refreshFeed(true)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Account Profile", color = onBg, fontFamily = SFProText) },
                                onClick = {
                                    showMenu = false
                                    navController.navigate(Routes.Profile.route)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Downloads", color = onBg, fontFamily = SFProText) },
                                onClick = {
                                    showMenu = false
                                    navController.navigate(Routes.Downloads.route)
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
                }
            }

            // New Releases Carousel
            if (catalog.topAlbums.isNotEmpty()) {
                item {
                    AppleSectionHeader(title = "New Releases")
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        items(catalog.topAlbums.size) { i ->
                            val album = catalog.topAlbums[i]
                            AppleArtworkCard(
                                imageUrl = album.coverUri,
                                title = album.name,
                                subtitle = album.artists,
                                size = 168.dp,
                                onClick = { navController.navigate(albumRoute(album.name, album.artists)) },
                            )
                        }
                    }
                }
            }

            // Coming Soon > Carousel (matches Screenshot 10: UGLY [E] Teddy Swims, Kameron Marlowe)
            item {
                AppleSectionHeader(
                    title = "Coming Soon",
                    onSeeAllClick = { navController.navigate(categoryRoute("New releases", "Coming Soon")) },
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    items(comingSoonAlbums.size) { i ->
                        val item = comingSoonAlbums[i]
                        val liveCover = catalog.topAlbums.getOrNull(i + 2)?.coverUri.orEmpty()
                        Column(
                            modifier = Modifier
                                .width(164.dp)
                                .clickable { navController.navigate(albumRoute(item.title, item.artist)) },
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(164.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Brush.linearGradient(listOf(item.c1, item.c2))),
                            ) {
                                if (liveCover.isNotBlank()) {
                                    GlideImage(
                                        model = liveCover,
                                        contentDescription = item.title,
                                        contentScale = ContentScale.Crop,
                                        loading = placeholder(R.drawable.placeholder),
                                        failure = placeholder(R.drawable.placeholder),
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                } else {
                                    Text(
                                        text = item.title.uppercase(),
                                        color = Color.White,
                                        fontFamily = SFProDisplay,
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.Black,
                                        modifier = Modifier
                                            .align(Alignment.Center)
                                            .padding(12.dp),
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = item.title,
                                    color = onBg,
                                    fontFamily = SFProText,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                if (item.isExplicit) {
                                    Spacer(Modifier.width(5.dp))
                                    AppleExplicitBadge()
                                }
                            }
                            Text(
                                text = item.artist,
                                color = secondary,
                                fontFamily = SFProText,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Daily Top 100 — authentic Apple Music mosaic cards
            item {
                AppleSectionHeader(
                    title = "Daily Top 100",
                    onSeeAllClick = { navController.navigate(categoryRoute("Top global hits", "Daily Top 100")) },
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    items(top100Regions.size) { i ->
                        val (region, query, colors) = top100Regions[i]
                        AppleTop100MosaicCard(
                            region = region,
                            palette = colors,
                            size = 160.dp,
                            onClick = { navController.navigate(categoryRoute(query, "Top 100: $region")) },
                        )
                    }
                }
            }

            // City Charts — Top 25 city cards
            item {
                AppleSectionHeader(
                    title = "City Charts",
                    onSeeAllClick = { navController.navigate(categoryRoute("Top hits", "City Charts")) },
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    items(cityCharts.size) { i ->
                        val (city, query, colors) = cityCharts[i]
                        val cover = catalog.topAlbums.getOrNull(i)?.coverUri.orEmpty()
                        AppleCityChartCard(
                            city = city,
                            gradientColors = colors,
                            imageUrl = cover,
                            size = 160.dp,
                            onClick = { navController.navigate(categoryRoute(query, "Top 25: $city")) },
                        )
                    }
                }
            }

            // Personalized Recommendations
            if (catalog.recommendations.isNotEmpty()) {
                item {
                    AppleSectionHeader(title = "Everyone's Listening To…")
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        items(catalog.recommendations.size) { i ->
                            val rec = catalog.recommendations[i]
                            AppleArtworkCard(
                                imageUrl = rec.coverUri,
                                title = rec.title,
                                subtitle = rec.singer,
                                size = 152.dp,
                                onClick = {
                                    playerViewModel.updateQueue(catalog.recommendations)
                                    playerViewModel.playSongAt(catalog.recommendations, i, context)
                                },
                            )
                        }
                    }
                }
            }

            // Top Songs Chart (with inline Apple Music download progress)
            if (catalog.topSongs.isNotEmpty()) {
                item {
                    AppleSectionHeader(title = "Top Songs")
                }
                val topSongs = catalog.topSongs.take(12)
                items(topSongs.size) { i ->
                    val song = topSongs[i]
                    val isCurrent = song.id == playerViewModel.currentSongId.value
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                playerViewModel.updateQueue(catalog.topSongs)
                                playerViewModel.playSongAt(catalog.topSongs, i, context)
                            }
                            .padding(start = 16.dp, end = 12.dp, top = 7.dp, bottom = 7.dp),
                    ) {
                        GlideImage(
                            model = song.coverUri,
                            contentDescription = song.title,
                            contentScale = ContentScale.Crop,
                            loading = placeholder(R.drawable.placeholder),
                            failure = placeholder(R.drawable.placeholder),
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "${i + 1}",
                            color = if (i < 3) AppPalette else secondary,
                            fontFamily = SFProText,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.width(22.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = song.title,
                                color = if (isCurrent) AppPalette else onBg,
                                fontFamily = SFProText,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = song.singer,
                                color = secondary,
                                fontFamily = SFProText,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        AppleDownloadButton(song = song, context = context, size = 24.dp)
                        Spacer(Modifier.width(2.dp))
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Options",
                            tint = secondary,
                            modifier = Modifier
                                .size(22.dp)
                                .clickable { menuSong = song },
                        )
                    }
                    if (i < topSongs.lastIndex) {
                        HorizontalDivider(
                            color = dividerColor,
                            thickness = 0.6.dp,
                            modifier = Modifier.padding(start = 102.dp, end = 16.dp),
                        )
                    }
                }
            }

            // More to Explore — grouped inset rounded card matching Screenshot 10
            item {
                Spacer(Modifier.height(10.dp))
                AppleSectionHeader(title = "More to Explore")
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(groupBg),
                ) {
                    moreToExploreItems.forEachIndexed { idx, (title, query) ->
                        AppleExploreListRow(
                            title = title,
                            showDivider = idx < moreToExploreItems.lastIndex,
                            onClick = {
                                if (title == "Browse by Genre") navController.navigate(Routes.Search.route)
                                else navController.navigate(categoryRoute(query, title))
                            },
                        )
                    }
                }
            }
        }
    }
}
