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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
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
import com.music.spotui.ui.components.AppleProfileIconButton
import com.music.spotui.ui.components.AppleRadioLogoTile
import com.music.spotui.ui.components.AppleSectionHeader
import com.music.spotui.ui.components.SongOptionsSheet
import com.music.spotui.ui.navigation.Routes
import com.music.spotui.ui.navigation.categoryRoute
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
    val query: String,
    val accent: Color,
    val subtitle: String,
)

private val stationGridItems = listOf(
    RadioStationTile("1", "Music 1", "Top global hits 2025", AppPalette, "The world's best new music."),
    RadioStationTile("hits", "Music Hits", "Greatest pop hits", Color(0xFF00A8FF), "Songs you know and love."),
    RadioStationTile("country", "Music Country", "Top country hits", Color(0xFFFFB300), "Where country music lives."),
    RadioStationTile("musica", "Música Uno", "Latin hits", Color(0xFFE91E8C), "El ritmo que manda hoy."),
    RadioStationTile("club", "Music Club", "Electronic dance hits", Color(0xFF1D1D1F), "Nonstop energy and DJ mixes."),
    RadioStationTile("chill", "Music Chill", "Chill acoustic lofi", Color(0xFF00A8FF), "Relax, unwind, and focus."),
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

/**
 * Authentic Apple Music Radio screen matching the user's real Apple Music screenshots:
 * 2x3 crisp station tiles (1, HITS, COUNTRY, MÚSICA UNO, club, Chill),
 * Listen to Live Radio for Free hero cards, Music That Never Stops concentric-ring stations,
 * Stations For You, and Subscribe to Play Episodes stacked 3-row pager.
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
    val secondary = MaterialTheme.colorScheme.onSurfaceVariant
    val dividerColor = MaterialTheme.colorScheme.outlineVariant

    LazyColumn(
        contentPadding = PaddingValues(bottom = 176.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
            .statusBarsPadding(),
    ) {
        // Header: Radio + Refresh + Profile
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { refreshRadio(true) },
                    ) {
                        if (isRefreshing) {
                            CircularProgressIndicator(
                                color = AppPalette,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Refresh radio",
                                tint = AppPalette,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    AppleProfileIconButton(onClick = { navController.navigate(Routes.Profile.route) })
                }
            }
        }

        // Authentic 2x3 Station Logo Grid (1, HITS, COUNTRY, MÚSICA UNO, club, Chill)
        item {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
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

        // Listen to Live Radio for Free (matches real Apple Music Radio screenshot)
        item {
            AppleSectionHeader(title = "Listen to Live Radio for Free")
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                items(3) { i ->
                    val st = stationGridItems[i]
                    val bottomScrim = if (i == 0) Color(0xFFB39B9B) else if (i == 1) Color(0xFF4A6FA5) else Color(0xFFB88746)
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
                                .height(198.dp)
                                .background(Color.White),
                        ) {
                            when (i) {
                                0 -> Text(
                                    text = "1",
                                    color = AppleMusicRed,
                                    fontFamily = SFProDisplay,
                                    fontSize = 112.sp,
                                    fontWeight = FontWeight.Black,
                                )
                                1 -> Text(
                                    text = "HITS",
                                    color = Color(0xFF0091FF),
                                    fontFamily = SFProDisplay,
                                    fontSize = 72.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = (-2).sp,
                                )
                                else -> Text(
                                    text = "COUNTRY",
                                    color = Color(0xFF0057E7),
                                    fontFamily = SFProDisplay,
                                    fontSize = 44.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = (-1).sp,
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 12.dp),
                            ) {
                                Text("♪music ", color = Color(0xFF1D1D1F), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                Text("radio", color = st.accent, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(bottomScrim.copy(alpha = 0.85f), bottomScrim),
                                    ),
                                )
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                        ) {
                            Text(
                                text = "LIVE · ${st.label.uppercase()}",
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

        // Music That Never Stops — Authentic Concentric Ripple Ring Cards!
        item {
            AppleSectionHeader(
                title = "Music That Never Stops",
                onSeeAllClick = { navController.navigate(Routes.Search.route) },
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                items(concentricStations.size) { i ->
                    val rs = concentricStations[i]
                    AppleConcentricStationCard(
                        genreTitle = rs.title,
                        subtitle = "Radio Station",
                        baseColor = rs.baseColor,
                        ringColor = rs.ringColor,
                        size = 168.dp,
                        onClick = { playStationQuery(rs.query, rs.title) },
                    )
                }
            }
        }

        // Subscribe to Play Episodes — Stacked 3-row horizontal pager (matches real Apple Music Radio!)
        if (radioFeed.stations.isNotEmpty()) {
            item {
                AppleSectionHeader(
                    title = "Subscribe to Play Episodes",
                    onSeeAllClick = { refreshRadio(true) },
                )
                val columns = radioFeed.stations.chunked(3)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    items(columns.size) { colIdx ->
                        val colItems = columns[colIdx]
                        Column(
                            modifier = Modifier.width(310.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            colItems.forEachIndexed { rowIdx, song ->
                                val absIdx = colIdx * 3 + rowIdx
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            playerViewModel.updateQueue(radioFeed.stations)
                                            playerViewModel.playSongAt(radioFeed.stations, absIdx, context)
                                        },
                                ) {
                                    GlideImage(
                                        model = song.coverUri,
                                        contentDescription = song.title,
                                        contentScale = ContentScale.Crop,
                                        loading = placeholder(R.drawable.placeholder),
                                        failure = placeholder(R.drawable.placeholder),
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant),
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${song.singer} Radio",
                                            color = secondary,
                                            fontFamily = SFProText,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = song.title,
                                            color = onBg,
                                            fontFamily = SFProDisplay,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = song.album.ifBlank { "Live Station Mix" },
                                            color = secondary,
                                            fontFamily = SFProText,
                                            fontSize = 13.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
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
                                        color = dividerColor.copy(alpha = 0.45f),
                                        thickness = 0.5.dp,
                                        modifier = Modifier.padding(start = 76.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Personalized Artist Stations row
        if (radioFeed.stations.size > 3) {
            item {
                AppleSectionHeader(title = "Stations For You")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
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
