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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.music.spotui.data.preferences.AppleAccountStore
import com.music.spotui.ui.components.AppleArtworkCard
import com.music.spotui.ui.components.AppleSectionHeader
import com.music.spotui.ui.components.SongOptionsSheet
import com.music.spotui.ui.navigation.Routes
import com.music.spotui.ui.navigation.albumRoute
import com.music.spotui.ui.navigation.categoryRoute
import com.music.spotui.ui.theme.AppPalette
import com.music.spotui.ui.viewmodel.PlayerViewModel

/**
 * Authentic Apple Music Browse tab powered by real 600x600 artwork from
 * Apple's public iTunes RSS charts API + curated genre categories.
 * Works immediately before login; playback routes via innertube/YouTube + FLAC.
 */
@OptIn(ExperimentalGlideComposeApi::class)
@Composable
fun BrowseScreen(navController: NavController) {
    val context = LocalContext.current
    val playerViewModel: PlayerViewModel = hiltViewModel()
    val appleAccount = AppleAccountStore.getAccount(context)
    var catalog by remember { mutableStateOf(LiveCatalog.peekCached(context) ?: LiveCatalog.CatalogSnapshot()) }
    var menuSong by remember { mutableStateOf<SongsModel?>(null) }

    LaunchedEffect(Unit) {
        catalog = LiveCatalog.loadCharts(context)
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
            contentPadding = PaddingValues(bottom = 140.dp),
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
                        text = "Browse",
                        color = onBg,
                        fontSize = 34.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.9).sp,
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(appleAccount.avatarColorHex))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) { navController.navigate(Routes.Profile.route) },
                    ) {
                        Text(
                            text = appleAccount.initial,
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            // New Releases Carousel (real 600x600 album art)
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

            // Top Songs Chart (tapping streams instantly via innertube/YouTube)
            if (catalog.topSongs.isNotEmpty()) {
                item {
                    AppleSectionHeader(title = "Top Songs")
                }
                val topTen = catalog.topSongs.take(12)
                items(topTen.size) { i ->
                    val song = topTen[i]
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { playerViewModel.playSongAt(catalog.topSongs, i, context) }
                            .padding(horizontal = 20.dp, vertical = 7.dp),
                    ) {
                        GlideImage(
                            model = song.coverUri,
                            contentDescription = song.title,
                            contentScale = ContentScale.Crop,
                            loading = placeholder(R.drawable.placeholder),
                            failure = placeholder(R.drawable.placeholder),
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "${i + 1}",
                            color = if (i < 3) AppPalette else secondary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.width(22.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = song.title,
                                color = onBg,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = song.singer,
                                color = secondary,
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
                                .size(22.dp)
                                .clickable { menuSong = song },
                        )
                    }
                    if (i < topTen.lastIndex) {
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
