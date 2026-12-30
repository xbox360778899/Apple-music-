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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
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
import com.music.spotui.ui.components.AppleDownloadButton
import com.music.spotui.ui.components.AppleProfileIconButton
import com.music.spotui.ui.components.AppleSectionHeader
import com.music.spotui.ui.components.SongOptionsSheet
import com.music.spotui.ui.navigation.Routes
import com.music.spotui.ui.navigation.albumRoute
import com.music.spotui.ui.navigation.categoryRoute
import com.music.spotui.ui.theme.AppPalette
import com.music.spotui.ui.theme.SFProDisplay
import com.music.spotui.ui.theme.SFProText
import com.music.spotui.ui.viewmodel.PlayerViewModel
import kotlinx.coroutines.launch

/**
 * Authentic Apple Music New tab with rotating live releases, personalized
 * recommendations based on listening history, and on-demand refresh.
 * Works immediately before login; playback routes via innertube/YouTube + FLAC.
 */
@OptIn(ExperimentalGlideComposeApi::class)
@Composable
fun BrowseScreen(navController: NavController) {
    val context = LocalContext.current
    val playerViewModel: PlayerViewModel = hiltViewModel()
    val scope = rememberCoroutineScope()
    var catalog by remember { mutableStateOf(LiveCatalog.peekCached(context) ?: LiveCatalog.CatalogSnapshot()) }
    var isRefreshing by remember { mutableStateOf(false) }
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

    val bg = MaterialTheme.colorScheme.background
    val onBg = MaterialTheme.colorScheme.onBackground
    val secondary = MaterialTheme.colorScheme.onSurfaceVariant
    val dividerColor = MaterialTheme.colorScheme.outlineVariant

    Surface(color = bg, modifier = Modifier.fillMaxSize()) {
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
                                .clickable { refreshFeed(true) },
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
                                    contentDescription = "Refresh new music",
                                    tint = AppPalette,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        AppleProfileIconButton(
                            onClick = { navController.navigate(Routes.Profile.route) },
                        )
                    }
                }
            }

            // New Releases Carousel (rotates live genres & regions)
            if (catalog.topAlbums.isNotEmpty()) {
                item {
                    AppleSectionHeader(title = "New Releases")
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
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

            // Personalized Recommendations (from listening history + fresh genres)
            if (catalog.recommendations.isNotEmpty()) {
                item {
                    AppleSectionHeader(title = "Picked For You")
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        items(catalog.recommendations.size) { i ->
                            val rec = catalog.recommendations[i]
                            AppleArtworkCard(
                                imageUrl = rec.coverUri,
                                title = rec.title,
                                subtitle = rec.singer,
                                size = 152.dp,
                                onClick = { playerViewModel.playSongAt(catalog.recommendations, i, context) },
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
                val topSongs = catalog.topSongs.take(15)
                items(topSongs.size) { i ->
                    val song = topSongs[i]
                    val isCurrent = song.id == playerViewModel.currentSongId.value
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { playerViewModel.playSongAt(catalog.topSongs, i, context) }
                            .padding(start = 20.dp, end = 12.dp, top = 7.dp, bottom = 7.dp),
                    ) {
                        GlideImage(
                            model = song.coverUri,
                            contentDescription = song.title,
                            contentScale = ContentScale.Crop,
                            loading = placeholder(R.drawable.placeholder),
                            failure = placeholder(R.drawable.placeholder),
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(12.dp))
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
                            color = dividerColor.copy(alpha = 0.5f),
                            thickness = 0.5.dp,
                            modifier = Modifier.padding(start = 104.dp, end = 20.dp),
                        )
                    }
                }
            }

            item {
                Spacer(Modifier.height(10.dp))
                BrowseAllSection { genre, title ->
                    navController.navigate(categoryRoute(genre, title))
                }
            }
        }
    }
}
