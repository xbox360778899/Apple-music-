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
import com.music.spotui.ui.navigation.videoPlayerRoute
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
    Triple("Dubai", "Dubai hits", listOf(Color(0xFF9C27B0), Color(0xFFFFB74D))),
    Triple("San Francisco", "San Francisco hits", listOf(Color(0xFF546E7A), Color(0xFFB0BEC5))),
    Triple("Mumbai", "Mumbai hits", listOf(Color(0xFF1E88E5), Color(0xFFFFB74D))),
    Triple("Delhi", "Delhi trending songs", listOf(Color(0xFFE53935), Color(0xFFFFD54F))),
    Triple("London", "London top hits", listOf(Color(0xFF5E35B1), Color(0xFFEC407A))),
)

private val newThisWeekMixes = listOf(
    Triple("NYE 2027 DJ Mix", "PLAY RECORDS", true to (Color(0xFFB45309) to Color(0xFF000000))),
    Triple("NYE 2027 (DJ Mix)", "Malugi", false to (Color(0xFF94A3B8) to Color(0xFF334155))),
    Triple("NYE 2027 (DJ Mix)", "Chloé", false to (Color(0xFF64748B) to Color(0xFF1E293B))),
)

private val newMusicVideos = listOf(
    Triple("AK47", "Meek Mill", true to (Color(0xFF083344) to Color(0xFF155E75))),
    Triple("Monsta", "2 Chainz & CeeLo Green", true to (Color(0xFF064E3B) to Color(0xFF134E4A))),
    Triple("Stuck", "LANY", false to (Color(0xFF1E3A8A) to Color(0xFF3B82F6))),
)

private val comingSoonAlbums = listOf(
    Triple("UGLY", "Teddy Swims", true to (Color(0xFF94A3B8) to Color(0xFF334155))),
    Triple("Kameron Marlowe", "Kameron Marlowe", false to (Color(0xFF78350F) to Color(0xFFB45309))),
    Triple("Wasteland", "Clutch", false to (Color(0xFF18181B) to Color(0xFF52525B))),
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
 * Pixel-accurate Apple Music 7.1.0 New / Browse screen matching Screenshots 5, 9 & 10:
 * Best New Songs > (4-row stacked horizontal pager), New This Week > (NYE 2027 DJ Mixes),
 * Recent Releases >, Watch Interviews > (16:9), New Music Videos > (16:9),
 * Coming Soon > (UGLY [E] Teddy Swims, Kameron Marlowe), Daily Top 100, City Charts,
 * and full-width flat More to Explore rows with hairline dividers (no chevrons).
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
    val menuBg = if (isDark) Color(0xFF1C1C1E) else Color.White
    val dividerColor = if (isDark) Color(0xFF2C2C2E) else Color(0xFFE5E5EA)

    Surface(color = bg, modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(bottom = 170.dp),
            modifier = Modifier
                .fillMaxSize()
                .background(bg)
                .statusBarsPadding(),
        ) {
            // Top bar: New + circular frosted ⋮
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 16.dp, top = 18.dp, bottom = 4.dp),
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

            // 1. Best New Songs > — 4-row stacked horizontal pager (Screenshot 9)
            if (catalog.topSongs.isNotEmpty()) {
                item {
                    AppleSectionHeader(
                        title = "Best New Songs",
                        onSeeAllClick = { navController.navigate(categoryRoute("Best new songs", "Best New Songs")) },
                    )
                    val columns = catalog.topSongs.take(16).chunked(4)
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        items(columns.size) { colIdx ->
                            val colItems = columns[colIdx]
                            Column(modifier = Modifier.width(308.dp)) {
                                colItems.forEachIndexed { rowIdx, song ->
                                    val absIdx = colIdx * 4 + rowIdx
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                playerViewModel.updateQueue(catalog.topSongs)
                                                playerViewModel.playSongAt(catalog.topSongs, absIdx, context)
                                            }
                                            .padding(vertical = 7.dp),
                                    ) {
                                        GlideImage(
                                            model = song.coverUri,
                                            contentDescription = song.title,
                                            contentScale = ContentScale.Crop,
                                            loading = placeholder(R.drawable.placeholder),
                                            failure = placeholder(R.drawable.placeholder),
                                            modifier = Modifier
                                                .size(50.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(MaterialTheme.colorScheme.surfaceVariant),
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = song.title,
                                                color = onBg,
                                                fontFamily = SFProText,
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.Normal,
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
                                        AppleDownloadButton(song = song, context = context, size = 22.dp)
                                        Spacer(Modifier.width(4.dp))
                                        Icon(
                                            imageVector = Icons.Default.MoreVert,
                                            contentDescription = "Options",
                                            tint = secondary,
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clickable { menuSong = song },
                                        )
                                    }
                                    if (rowIdx < colItems.lastIndex) {
                                        HorizontalDivider(
                                            color = dividerColor,
                                            thickness = 0.6.dp,
                                            modifier = Modifier.padding(start = 62.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. New This Week > — NYE 2027 DJ Mixes carousel (Screenshot 9)
            item {
                AppleSectionHeader(
                    title = "New This Week",
                    onSeeAllClick = { navController.navigate(categoryRoute("New Year DJ mix 2027", "New This Week")) },
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(newThisWeekMixes.size) { i ->
                        val (title, subtitle, meta) = newThisWeekMixes[i]
                        val (isExplicit, colors) = meta
                        val cover = catalog.topAlbums.getOrNull(i)?.coverUri.orEmpty()
                        Column(
                            modifier = Modifier
                                .width(172.dp)
                                .clickable { navController.navigate(categoryRoute("$title $subtitle", title)) },
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(172.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Brush.linearGradient(listOf(colors.first, colors.second))),
                            ) {
                                if (cover.isNotBlank()) {
                                    GlideImage(
                                        model = cover,
                                        contentDescription = title,
                                        contentScale = ContentScale.Crop,
                                        loading = placeholder(R.drawable.placeholder),
                                        failure = placeholder(R.drawable.placeholder),
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(Color.Black.copy(alpha = 0.45f), Color.Transparent, Color.Black.copy(alpha = 0.45f)),
                                            ),
                                        ),
                                )
                                Text(
                                    text = "DJ Mix",
                                    color = Color.White.copy(alpha = 0.92f),
                                    fontFamily = SFProText,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(10.dp),
                                )
                                Text(
                                    text = "♪music",
                                    color = Color.White.copy(alpha = 0.92f),
                                    fontFamily = SFProText,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(10.dp),
                                )
                                Text(
                                    text = "NYE 2027",
                                    color = Color.White,
                                    fontFamily = SFProDisplay,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .padding(horizontal = 10.dp),
                                )
                            }
                            Spacer(Modifier.height(7.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = title,
                                    color = onBg,
                                    fontFamily = SFProText,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                if (isExplicit) {
                                    Spacer(Modifier.width(5.dp))
                                    AppleExplicitBadge()
                                }
                            }
                            Text(
                                text = subtitle,
                                color = secondary,
                                fontFamily = SFProText,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // 3. Recent Releases > (Screenshot 9)
            if (catalog.topAlbums.isNotEmpty()) {
                item {
                    AppleSectionHeader(
                        title = "Recent Releases",
                        onSeeAllClick = { navController.navigate(categoryRoute("New releases", "Recent Releases")) },
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(catalog.topAlbums.size) { i ->
                            val album = catalog.topAlbums[i]
                            AppleArtworkCard(
                                imageUrl = album.coverUri,
                                title = album.name,
                                subtitle = album.artists,
                                size = 172.dp,
                                onClick = { navController.navigate(albumRoute(album.name, album.artists)) },
                            )
                        }
                    }
                }
            }

            // 4. Watch Interviews > — 16:9 clean thumbnails (Screenshot 10)
            item {
                AppleSectionHeader(
                    title = "Watch Interviews",
                    onSeeAllClick = { navController.navigate(categoryRoute("Music interview", "Watch Interviews")) },
                )
                val interviews = listOf(
                    Triple("Kings of Leon on performing", "Kings of Leon", Color(0xFF334155) to Color(0xFF0F172A)),
                    Triple("Sheryl Crow: The Journey", "Sheryl Crow & Zane Lowe", Color(0xFF4C1D95) to Color(0xFF1E1B4B)),
                    Triple("Elton John's Rocket Hour", "Haute & Freddy", Color(0xFF9A3412) to Color(0xFF431407)),
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(interviews.size) { i ->
                        val (title, subtitle, colors) = interviews[i]
                        val cover = catalog.recommendations.getOrNull(i)?.coverUri.orEmpty()
                        Column(
                            modifier = Modifier
                                .width(208.dp)
                                .clickable {
                                    navController.navigate(
                                        videoPlayerRoute(
                                            query = "$title $subtitle interview",
                                            title = title,
                                            subtitle = subtitle,
                                        ),
                                    )
                                },
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(118.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Brush.linearGradient(listOf(colors.first, colors.second))),
                            ) {
                                if (cover.isNotBlank()) {
                                    GlideImage(
                                        model = cover,
                                        contentDescription = title,
                                        contentScale = ContentScale.Crop,
                                        loading = placeholder(R.drawable.placeholder),
                                        failure = placeholder(R.drawable.placeholder),
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                                Text(
                                    text = "♪music",
                                    color = Color.White.copy(alpha = 0.9f),
                                    fontFamily = SFProText,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(8.dp),
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = title,
                                color = onBg,
                                fontFamily = SFProText,
                                fontSize = 15.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = subtitle,
                                color = secondary,
                                fontFamily = SFProText,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // 5. New Music Videos > — 16:9 wide rounded cards (Screenshot 10)
            item {
                AppleSectionHeader(
                    title = "New Music Videos",
                    onSeeAllClick = { navController.navigate(categoryRoute("New music videos", "New Music Videos")) },
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(newMusicVideos.size) { i ->
                        val (title, artist, meta) = newMusicVideos[i]
                        val (isExplicit, colors) = meta
                        val cover = catalog.recommendations.getOrNull(i + 3)?.coverUri.orEmpty()
                        Column(
                            modifier = Modifier
                                .width(208.dp)
                                .clickable {
                                    navController.navigate(
                                        videoPlayerRoute(
                                            query = "$title $artist official music video",
                                            title = title,
                                            subtitle = artist,
                                        ),
                                    )
                                },
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(118.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Brush.linearGradient(listOf(colors.first, colors.second))),
                            ) {
                                if (cover.isNotBlank()) {
                                    GlideImage(
                                        model = cover,
                                        contentDescription = title,
                                        contentScale = ContentScale.Crop,
                                        loading = placeholder(R.drawable.placeholder),
                                        failure = placeholder(R.drawable.placeholder),
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = title,
                                    color = onBg,
                                    fontFamily = SFProText,
                                    fontSize = 15.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                if (isExplicit) {
                                    Spacer(Modifier.width(5.dp))
                                    AppleExplicitBadge()
                                }
                            }
                            Text(
                                text = artist,
                                color = secondary,
                                fontFamily = SFProText,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // 6. Coming Soon > — UGLY [E] Teddy Swims, Kameron Marlowe (Screenshot 5 & 10)
            item {
                AppleSectionHeader(
                    title = "Coming Soon",
                    onSeeAllClick = { navController.navigate(categoryRoute("Upcoming albums", "Coming Soon")) },
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(comingSoonAlbums.size) { i ->
                        val (title, artist, meta) = comingSoonAlbums[i]
                        val (isExplicit, colors) = meta
                        val cover = catalog.topAlbums.getOrNull(i + 4)?.coverUri.orEmpty()
                        Column(
                            modifier = Modifier
                                .width(172.dp)
                                .clickable { navController.navigate(albumRoute(title, artist)) },
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(172.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Brush.linearGradient(listOf(colors.first, colors.second))),
                            ) {
                                if (cover.isNotBlank()) {
                                    GlideImage(
                                        model = cover,
                                        contentDescription = title,
                                        contentScale = ContentScale.Crop,
                                        loading = placeholder(R.drawable.placeholder),
                                        failure = placeholder(R.drawable.placeholder),
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                            }
                            Spacer(Modifier.height(7.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = title,
                                    color = onBg,
                                    fontFamily = SFProText,
                                    fontSize = 15.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                if (isExplicit) {
                                    Spacer(Modifier.width(5.dp))
                                    AppleExplicitBadge()
                                }
                            }
                            Text(
                                text = artist,
                                color = secondary,
                                fontFamily = SFProText,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // 7. Daily Top 100 >
            item {
                AppleSectionHeader(
                    title = "Daily Top 100",
                    onSeeAllClick = { navController.navigate(categoryRoute("Top global hits", "Daily Top 100")) },
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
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

            // 8. City Charts > (Dubai, San Francisco, Mumbai, Delhi, London)
            item {
                AppleSectionHeader(
                    title = "City Charts",
                    onSeeAllClick = { navController.navigate(categoryRoute("Top hits", "City Charts")) },
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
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

            // 9. More to Explore — exact full-width flat rows with hairline dividers (Screenshot 5)
            item {
                Spacer(Modifier.height(6.dp))
                AppleSectionHeader(title = "More to Explore")
                moreToExploreItems.forEachIndexed { idx, (title, query) ->
                    AppleExploreListRow(
                        title = title,
                        showDivider = idx < moreToExploreItems.lastIndex,
                        onClick = {
                            when (title) {
                                "Browse by Genre" -> navController.navigate(Routes.Search.route)
                                "Music Videos" -> navController.navigate(
                                    videoPlayerRoute(
                                        query = "latest official music videos 2026",
                                        title = "Music Videos",
                                        subtitle = "Trending Official Videos",
                                    ),
                                )
                                else -> navController.navigate(categoryRoute(query, title))
                            }
                        },
                    )
                }
            }
        }
    }
}
