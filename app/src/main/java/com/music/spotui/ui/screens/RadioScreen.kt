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
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.res.painterResource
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
import com.music.spotui.ui.components.AppleArtworkCard
import com.music.spotui.ui.components.AppleProfileIconButton
import com.music.spotui.ui.components.AppleSectionHeader
import com.music.spotui.ui.navigation.Routes
import com.music.spotui.ui.navigation.albumRoute
import com.music.spotui.ui.navigation.categoryRoute
import com.music.spotui.ui.theme.AppPalette
import com.music.spotui.ui.theme.SFProDisplay
import com.music.spotui.ui.theme.SFProText
import com.music.spotui.ui.viewmodel.PlayerViewModel
import kotlinx.coroutines.launch

private data class RadioStation(
    val eyebrow: String,
    val title: String,
    val subtitle: String,
    val query: String,
    val gradientStart: Color,
    val gradientEnd: Color,
)

private val featuredStations = listOf(
    RadioStation(
        eyebrow = "LIVE · GLOBAL",
        title = "Music 1",
        subtitle = "The new music that matters now.",
        query = "Top global hits",
        gradientStart = Color(0xFFFA2D48),
        gradientEnd = Color(0xFF9C1028),
    ),
    RadioStation(
        eyebrow = "LIVE · HITS",
        title = "Music Hits",
        subtitle = "Songs you know and love from every era.",
        query = "Greatest pop hits",
        gradientStart = Color(0xFF1D4ED8),
        gradientEnd = Color(0xFF1E1B4B),
    ),
    RadioStation(
        eyebrow = "LIVE · CLUB",
        title = "Music Club",
        subtitle = "Electronic energy and nonstop dance mixes.",
        query = "Electronic dance hits",
        gradientStart = Color(0xFF7C3AED),
        gradientEnd = Color(0xFF311B92),
    ),
    RadioStation(
        eyebrow = "LIVE · COUNTRY",
        title = "Music Country",
        subtitle = "Where country music lives.",
        query = "Top country hits",
        gradientStart = Color(0xFFEA580C),
        gradientEnd = Color(0xFF7C2D12),
    ),
)

/**
 * Authentic iOS Apple Music Radio tab with its own live rotating genre &
 * personalized artist station feed (distinct from Browse/New).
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

    val refreshRadio: (Boolean) -> Unit = { force ->
        if (!isRefreshing) {
            scope.launch {
                isRefreshing = true
                radioFeed = LiveCatalog.loadRadioFeed(context, forceRefresh = force)
                isRefreshing = false
            }
        }
    }

    LaunchedEffect(Unit) {
        refreshRadio(false)
    }

    val bg = MaterialTheme.colorScheme.background
    val onBg = MaterialTheme.colorScheme.onBackground
    val secondary = MaterialTheme.colorScheme.onSurfaceVariant

    LazyColumn(
        contentPadding = PaddingValues(bottom = 160.dp),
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
                    .padding(start = 20.dp, top = 22.dp, end = 16.dp, bottom = 8.dp),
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
                                contentDescription = "Refresh radio stations",
                                tint = AppPalette,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    AppleProfileIconButton(onClick = { navController.navigate(Routes.Profile.route) })
                }
            }
        }

        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                items(featuredStations.size) { i ->
                    val station = featuredStations[i]
                    Box(
                        modifier = Modifier
                            .width(300.dp)
                            .height(210.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(station.gradientStart, station.gradientEnd),
                                )
                            )
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) {
                                scope.launch {
                                    val liveTracks = LiveCatalog.searchTracks(station.query, limit = 15)
                                    if (liveTracks.isNotEmpty()) {
                                        playerViewModel.updateQueue(liveTracks)
                                        playerViewModel.playSongAt(liveTracks, 0, context)
                                    } else {
                                        navController.navigate(categoryRoute(station.query, station.title))
                                    }
                                }
                            }
                            .padding(20.dp),
                    ) {
                        Column(modifier = Modifier.align(Alignment.TopStart)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_sf_radio),
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.9f),
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = station.eyebrow,
                                    color = Color.White.copy(alpha = 0.85f),
                                    fontFamily = SFProText,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp,
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = station.title,
                                color = Color.White,
                                fontFamily = SFProDisplay,
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.6).sp,
                            )
                        }
                        Text(
                            text = station.subtitle,
                            color = Color.White.copy(alpha = 0.92f),
                            fontFamily = SFProText,
                            fontSize = 15.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.align(Alignment.BottomStart),
                        )
                    }
                }
            }
        }

        if (radioFeed.stations.isNotEmpty()) {
            item {
                AppleSectionHeader(
                    title = "Stations For You",
                    onSeeAllClick = { refreshRadio(true) },
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    items(radioFeed.stations.size) { i ->
                        val song = radioFeed.stations[i]
                        AppleArtworkCard(
                            imageUrl = song.coverUri,
                            title = "${song.singer} Radio",
                            subtitle = "Featuring ${song.title}",
                            size = 166.dp,
                            onClick = {
                                playerViewModel.updateQueue(radioFeed.stations)
                                playerViewModel.playSongAt(radioFeed.stations, i, context)
                            },
                        )
                    }
                }
            }
        }

        if (radioFeed.genreMixes.isNotEmpty()) {
            item {
                AppleSectionHeader(title = "Featured Episodes & Mixes")
            }
            val pairs = radioFeed.genreMixes.chunked(2)
            items(pairs.size) { r ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp),
                ) {
                    pairs[r].forEach { alb ->
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) {
                                    navController.navigate(albumRoute(alb.name, alb.artists))
                                },
                        ) {
                            GlideImage(
                                model = alb.coverUri,
                                contentDescription = alb.name,
                                contentScale = ContentScale.Crop,
                                loading = placeholder(R.drawable.placeholder),
                                failure = placeholder(R.drawable.placeholder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(150.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = alb.name,
                                color = onBg,
                                fontFamily = SFProText,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = alb.artists.ifBlank { "Live Mix" },
                                color = secondary,
                                fontFamily = SFProText,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (pairs[r].size == 1) Spacer(Modifier.weight(1f))
                }
            }
        } else if (!isRefreshing) {
            item {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(24.dp),
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_sf_radio),
                            contentDescription = null,
                            tint = AppPalette,
                            modifier = Modifier.size(34.dp),
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Tap a station above to start listening",
                            color = onBg,
                            fontFamily = SFProText,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}
