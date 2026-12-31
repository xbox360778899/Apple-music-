package com.music.spotui.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextAlign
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
import com.music.spotui.ui.components.AppleConcentricStationCard
import com.music.spotui.ui.components.AppleExplicitBadge
import com.music.spotui.ui.components.AppleOverflowMenuButton
import com.music.spotui.ui.components.AppleRadioLogoTile
import com.music.spotui.ui.components.AppleSectionHeader
import com.music.spotui.ui.components.SongOptionsSheet
import com.music.spotui.ui.navigation.Routes
import com.music.spotui.ui.navigation.categoryRoute
import com.music.spotui.ui.navigation.videoPlayerRoute
import com.music.spotui.ui.theme.AppPalette
import com.music.spotui.ui.theme.AppleMusicRed
import com.music.spotui.ui.theme.LocalAppleDark
import com.music.spotui.ui.theme.SFProDisplay
import com.music.spotui.ui.theme.SFProText
import com.music.spotui.ui.viewmodel.PlayerViewModel
import kotlinx.coroutines.launch

private data class RadioStationTile(
    val kind: String,
    val label: String,
    val schedule: String,
    val query: String,
    val accent: Color,
    val subtitle: String,
)

private val stationGridItems = listOf(
    RadioStationTile("1", "Apple Music 1", "LIVE · 8:00 AM–10:00 AM", "Top global hits 2025", AppPalette, "The world's best new music."),
    RadioStationTile("hits", "Apple Music Hits", "LIVE · ALL DAY", "Greatest pop hits", Color(0xFF00A8FF), "Songs you know and love."),
    RadioStationTile("country", "Apple Music Country", "LIVE · NOW PLAYING", "Top country hits", Color(0xFFFFB300), "Where country music lives."),
    RadioStationTile("musica", "Música Uno", "LIVE · 9:00 AM–11:00 AM", "Latin hits", Color(0xFFE91E8C), "El ritmo que manda hoy."),
    RadioStationTile("club", "Apple Music Club", "LIVE · DJ SET", "Electronic dance hits", Color(0xFF1D1D1F), "Nonstop energy and DJ mixes."),
    RadioStationTile("chill", "Apple Music Chill", "LIVE · 24/7", "Chill acoustic lofi", Color(0xFF00A8FF), "Relax, unwind, and focus."),
)

private data class RingStation(
    val title: String,
    val query: String,
    val baseColor: Color,
    val ringColor: Color,
)

private val concentricStations = listOf(
    RingStation("Bollywood", "Bollywood hits", Color(0xFF8C62E8), Color(0xFF3E1C8A)),
    RingStation("Pop", "Pop hits", Color(0xFFE82B6B), Color(0xFF7B0C35)),
    RingStation("Hip-Hop", "Hip hop rap hits", Color(0xFF3D73E6), Color(0xFF132D78)),
    RingStation("Electronic", "Electronic dance", Color(0xFF00A896), Color(0xFF024742)),
    RingStation("Chill", "Chill vibes", Color(0xFF5856D6), Color(0xFF1F1D68)),
    RingStation("Rock", "Rock classics", Color(0xFFEA580C), Color(0xFF7C2D12)),
)

private val featuredEpisodes = listOf(
    Triple("Rap Life Radio", "Best of 2026", "The tracks that defined the culture this year." to true),
    Triple("SOULECTION", "Episode 758", "Joe Kay revisits the records that moved the room." to false),
    Triple("The Kelleigh Bannen Show", "The Year's 15 Biggest Country Songs", "Country moments that struck a chord worldwide." to false),
    Triple("Apple Music Specials", "Holiday Sessions", "Exclusive acoustic performances recorded live." to false),
    Triple("The Ebro Show", "New Heat Friday", "Breaking voices and standout street anthems." to true),
    Triple("5 on Fridays", "Weekend Warmup", "Five essential cuts to kick off your weekend." to true),
)

private val radioInterviews = listOf(
    Triple("Elton John's Rocket Hour", "A conversation on timeless songwriting and new talent.", Color(0xFF1E3A8A) to Color(0xFF7C3AED)),
    Triple("Stefflon Don: The New Wave", "Inside the global sound shaping UK & Caribbean music.", Color(0xFFBE123C) to Color(0xFFFB7185)),
    Triple("The Zane Lowe Interview", "Deep dive into the studio sessions behind the album.", Color(0xFF0F172A) to Color(0xFF334155)),
)

private val internationalBroadcasters = listOf(
    Triple("La Z 107.3", "Mexico City · Regional", Color(0xFFE11D48)),
    Triple("Power987", "Johannesburg · Talk & Hits", Color(0xFF1D4ED8)),
    Triple("NRJ Hits", "Paris · Global Pop", Color(0xFFDC2626)),
    Triple("Radio Mirchi", "Mumbai · Bollywood", Color(0xFFF59E0B)),
    Triple("Beats London", "London · Electronic", Color(0xFF0F766E)),
)

/**
 * 1:1 iOS 2026 Apple Music Radio screen:
 * Circular frosted `⋮` menu, 3x2 station tiles, Live Radio schedule cards (Música Uno / 1 / Hits),
 * Music That Never Stops concentric stations, Subscribe to Play Episodes with E badges,
 * Watch Interviews, and International Broadcasters.
 */
@OptIn(ExperimentalGlideComposeApi::class)
@Composable
fun RadioScreen(navController: NavController) {
    val context = LocalContext.current
    val playerViewModel: PlayerViewModel = hiltViewModel()
    val scope = rememberCoroutineScope()
    var radioFeed by remember {
        mutableStateOf(LiveCatalog.peekRadioCached() ?: LiveCatalog.RadioFeedSnapshot())
    }
    var isRefreshing by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var menuSong by remember { mutableStateOf<SongsModel?>(null) }

    val refreshRadio: (Boolean) -> Unit = { force ->
        if (!isRefreshing) {
            scope.launch {
                isRefreshing = true
                radioFeed = LiveCatalog.loadRadioFeed(context, forceRefresh = force)
                isRefreshing = false
            }
        }
    }

    val playStationQuery: (String, String) -> Unit = { query, fallbackTitle ->
        scope.launch {
            val liveTracks = LiveCatalog.searchTracks(query, limit = 15)
            if (liveTracks.isNotEmpty()) {
                playerViewModel.updateQueue(liveTracks)
                playerViewModel.playSongAt(liveTracks, 0, context)
            } else {
                navController.navigate(categoryRoute(query, fallbackTitle))
            }
        }
    }

    LaunchedEffect(Unit) {
        refreshRadio(false)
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
    val cardBg = if (isDark) Color(0xFF1C1C1E) else Color.White
    val dividerColor = if (isDark) Color(0xFF2C2C2E) else Color(0xFFE5E5EA)

    LazyColumn(
        contentPadding = PaddingValues(bottom = 176.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
            .statusBarsPadding(),
    ) {
        // Header: Radio + circular frosted ⋮ button
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, top = 22.dp, end = 16.dp, bottom = 12.dp),
            ) {
                Text(
                    text = "Radio",
                    color = onBg,
                    fontFamily = SFProDisplay,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.8).sp,
                )
                Box {
                    AppleOverflowMenuButton(onClick = { showMenu = true })
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                        modifier = Modifier.background(cardBg),
                    ) {
                        DropdownMenuItem(
                            text = { Text(if (isRefreshing) "Refreshing…" else "Refresh Radio", color = onBg, fontFamily = SFProText) },
                            onClick = {
                                showMenu = false
                                refreshRadio(true)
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

        // Authentic 3x2 Station Logo Grid (1, HITS, COUNTRY, MÚSICA UNO, club, Chill)
        item {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                stationGridItems.chunked(3).forEach { row ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        row.forEach { st ->
                            AppleRadioLogoTile(
                                kind = st.kind,
                                accent = st.accent,
                                onClick = { playStationQuery(st.query, st.label) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
        }

        // Listen to Live Radio for Free (features Música Uno + Apple Music 1 + Hits with schedule text)
        item {
            AppleSectionHeader(title = "Listen to Live Radio for Free")
            val featuredOrder = listOf(stationGridItems[3], stationGridItems[0], stationGridItems[1])
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                items(featuredOrder.size) { i ->
                    val st = featuredOrder[i]
                    val bottomScrim = when (st.kind) {
                        "musica" -> Color(0xFFB3126B)
                        "1" -> Color(0xFF9C7A7A)
                        else -> Color(0xFF2E5C9A)
                    }
                    Column(
                        modifier = Modifier
                            .width(292.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) { playStationQuery(st.query, st.label) },
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(190.dp)
                                .background(Color.White),
                        ) {
                            when (st.kind) {
                                "1" -> Text(
                                    text = "1",
                                    color = AppleMusicRed,
                                    fontFamily = SFProDisplay,
                                    fontSize = 112.sp,
                                    fontWeight = FontWeight.Black,
                                )
                                "hits" -> Text(
                                    text = "HITS",
                                    color = Color(0xFF0091FF),
                                    fontFamily = SFProDisplay,
                                    fontSize = 72.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = (-2).sp,
                                )
                                else -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "MÚSICA",
                                        color = Color(0xFFE91E8C),
                                        fontFamily = SFProDisplay,
                                        fontSize = 36.sp,
                                        lineHeight = 36.sp,
                                        fontWeight = FontWeight.Black,
                                    )
                                    Text(
                                        text = "UNO",
                                        color = Color(0xFFE91E8C),
                                        fontFamily = SFProDisplay,
                                        fontSize = 46.sp,
                                        lineHeight = 44.sp,
                                        fontWeight = FontWeight.Black,
                                    )
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 12.dp),
                            ) {
                                Text("♪music ", color = Color(0xFF1D1D1F), fontSize = 17.sp, fontWeight = FontWeight.Bold)
                                Text("radio", color = st.accent, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(bottomScrim.copy(alpha = 0.88f), bottomScrim),
                                    ),
                                )
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                        ) {
                            Text(
                                text = st.schedule,
                                color = Color.White.copy(alpha = 0.85f),
                                fontFamily = SFProText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = st.label,
                                color = Color.White,
                                fontFamily = SFProDisplay,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = st.subtitle,
                                color = Color.White.copy(alpha = 0.92f),
                                fontFamily = SFProText,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        // Music That Never Stops — Concentric Ripple Ring Cards
        item {
            AppleSectionHeader(
                title = "Music That Never Stops",
                onSeeAllClick = { navController.navigate(Routes.Search.route) },
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                items(concentricStations.size) { i ->
                    val rs = concentricStations[i]
                    AppleConcentricStationCard(
                        genreTitle = rs.title,
                        subtitle = "Radio Station",
                        baseColor = rs.baseColor,
                        ringColor = rs.ringColor,
                        size = 166.dp,
                        onClick = { playStationQuery(rs.query, rs.title) },
                    )
                }
            }
        }

        // Subscribe to Play Episodes — Stacked 3-row horizontal pager with E badges
        item {
            AppleSectionHeader(
                title = "Subscribe to Play Episodes",
                onSeeAllClick = { refreshRadio(true) },
            )
            val epColumns = featuredEpisodes.chunked(3)
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                items(epColumns.size) { colIdx ->
                    val colItems = epColumns[colIdx]
                    Column(
                        modifier = Modifier.width(308.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        colItems.forEachIndexed { rowIdx, (showName, epTitle, descPair) ->
                            val (desc, isExplicit) = descPair
                            val absIdx = colIdx * 3 + rowIdx
                            val liveTrack = radioFeed.stations.getOrNull(absIdx)
                            val accentBg = when (absIdx % 6) {
                                0 -> Color(0xFF1E1B4B)
                                1 -> Color(0xFF0F766E)
                                2 -> Color(0xFF9D174D)
                                3 -> Color(0xFFB91C1C)
                                4 -> Color(0xFF1D4ED8)
                                else -> Color(0xFF16A34A)
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (liveTrack != null) {
                                            playerViewModel.updateQueue(radioFeed.stations)
                                            playerViewModel.playSongAt(radioFeed.stations, absIdx, context)
                                        } else {
                                            playStationQuery(showName, showName)
                                        }
                                    },
                            ) {
                                if (liveTrack != null && liveTrack.coverUri.isNotBlank()) {
                                    GlideImage(
                                        model = liveTrack.coverUri,
                                        contentDescription = showName,
                                        contentScale = ContentScale.Crop,
                                        loading = placeholder(R.drawable.placeholder),
                                        failure = placeholder(R.drawable.placeholder),
                                        modifier = Modifier
                                            .size(68.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(accentBg),
                                    )
                                } else {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(68.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(accentBg),
                                    ) {
                                        Text(
                                            text = showName.take(2).uppercase(),
                                            color = Color.White,
                                            fontFamily = SFProDisplay,
                                            fontSize = 22.sp,
                                            fontWeight = FontWeight.Black,
                                        )
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = showName,
                                        color = secondary,
                                        fontFamily = SFProText,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = epTitle,
                                            color = onBg,
                                            fontFamily = SFProDisplay,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold,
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
                                        text = desc,
                                        color = secondary,
                                        fontFamily = SFProText,
                                        fontSize = 13.sp,
                                        lineHeight = 16.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = "Options",
                                    tint = secondary,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clickable {
                                            if (liveTrack != null) menuSong = liveTrack
                                        },
                                )
                            }
                            if (rowIdx < colItems.lastIndex) {
                                HorizontalDivider(
                                    color = dividerColor,
                                    thickness = 0.6.dp,
                                    modifier = Modifier.padding(start = 80.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Watch Interviews > — clean 16:9 editorial thumbnails matching Screenshots 4, 6 & 8
        item {
            AppleSectionHeader(
                title = "Watch Interviews",
                onSeeAllClick = { navController.navigate(categoryRoute("Music interview live", "Interviews")) },
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(radioInterviews.size) { i ->
                    val (title, subtitle, colors) = radioInterviews[i]
                    val liveThumb = radioFeed.stations.getOrNull(i + 2)?.coverUri.orEmpty()
                    Column(
                        modifier = Modifier
                            .width(214.dp)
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
                                .height(122.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Brush.linearGradient(listOf(colors.first, colors.second))),
                        ) {
                            if (liveThumb.isNotBlank()) {
                                GlideImage(
                                    model = liveThumb,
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
                            fontWeight = FontWeight.Normal,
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

        // International Broadcasters > — white bordered station logo cards with TuneIn subtitle (Screenshot 8)
        item {
            AppleSectionHeader(
                title = "International Broadcasters",
                onSeeAllClick = { navController.navigate(categoryRoute("International radio hits", "Broadcasters")) },
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(internationalBroadcasters.size) { i ->
                    val (stationName, _, color) = internationalBroadcasters[i]
                    Column(
                        horizontalAlignment = Alignment.Start,
                        modifier = Modifier
                            .width(148.dp)
                            .clickable { playStationQuery(stationName, stationName) },
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(148.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White)
                                .then(
                                    Modifier.padding(1.dp)
                                ),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(if (i == 4) color else Color.White),
                            ) {
                                Text(
                                    text = stationName,
                                    color = if (i == 4) Color.White else color,
                                    fontFamily = SFProDisplay,
                                    fontSize = 22.sp,
                                    lineHeight = 24.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = (-0.6).sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = stationName,
                            color = onBg,
                            fontFamily = SFProText,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "TuneIn",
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

        // Personalized Artist Stations row
        if (radioFeed.stations.size > 3) {
            item {
                AppleSectionHeader(title = "Stations For You")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    val picks = radioFeed.stations.drop(3)
                    items(picks.size) { i ->
                        val song = picks[i]
                        AppleArtworkCard(
                            imageUrl = song.coverUri,
                            title = "${song.singer} Radio",
                            subtitle = "Featuring ${song.title}",
                            size = 154.dp,
                            onClick = {
                                playerViewModel.updateQueue(radioFeed.stations)
                                playerViewModel.playSongAt(radioFeed.stations, i + 3, context)
                            },
                        )
                    }
                }
            }
        }
    }
}
