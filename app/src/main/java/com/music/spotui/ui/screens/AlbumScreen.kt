package com.music.spotui.ui.screens

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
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
import com.music.spotui.data.api.Response
import com.music.spotui.data.entity.AlbumsModel
import com.music.spotui.data.entity.SongsModel
import com.music.spotui.data.preferences.addLikedAlbumId
import com.music.spotui.data.preferences.isAlbumLiked
import com.music.spotui.data.preferences.removeLikedAlbumId
import com.music.spotui.di.Palette
import com.music.spotui.di.SongPlayer
import com.music.spotui.ui.components.AppleBatchDownloadButton
import com.music.spotui.ui.components.AppleDownloadButton
import com.music.spotui.ui.components.LikedSongsScreen
import com.music.spotui.ui.components.Loader
import com.music.spotui.ui.navigation.artistRoute
import com.music.spotui.ui.theme.AppleMusicRed
import com.music.spotui.ui.theme.LocalAppleDark
import com.music.spotui.ui.theme.SFProDisplay
import com.music.spotui.ui.theme.SFProText
import com.music.spotui.ui.viewmodel.AlbumViewModel

@Composable
fun AlbumScreen(navController: NavController, albumName: String, artist: String = "") {
    val albumViewModel: AlbumViewModel = hiltViewModel()
    val songs by albumViewModel.songs.collectAsState()
    val albums by albumViewModel.albums.collectAsState()

    LaunchedEffect(albumName, artist) {
        albumViewModel.loadAlbumSongs(albumName, artist)
    }

    val context = LocalContext.current
    val bg = MaterialTheme.colorScheme.background

    Surface(
        color = bg,
        modifier = Modifier
            .fillMaxSize()
            .background(bg),
    ) {
        val albumsResponse = (albums as? Response.Success)?.data.orEmpty()
        val songsResponse = (songs as? Response.Success)?.data.orEmpty()

        when {
            albums is Response.Loading && songs is Response.Loading -> Loader()
            else -> {
                if (albumName == "Liked Songs") {
                    LikedSongsScreen(albumsResponse, songsResponse, navController, context)
                } else {
                    SumUpAlbumScreen(
                        navController = navController,
                        albumViewModel = albumViewModel,
                        albums = albumsResponse,
                        songs = songsResponse,
                        albumName = albumName,
                        fallbackArtist = artist,
                        context = context,
                    )
                }
            }
        }
    }
}

/**
 * Authentic adaptive Light/Dark iOS Apple Music Album screen with centered
 * 12.dp-rounded artwork, side-by-side Play/Shuffle buttons, clean metadata,
 * hairline dividers, and live circular download progress indicators.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalGlideComposeApi::class, ExperimentalFoundationApi::class)
@Composable
fun SumUpAlbumScreen(
    navController: NavController,
    albumViewModel: AlbumViewModel,
    albums: List<AlbumsModel>,
    songs: List<SongsModel>,
    albumName: String,
    fallbackArtist: String = "",
    context: Context,
) {
    val bg = MaterialTheme.colorScheme.background
    val isDark = LocalAppleDark.current
    val albumSongs: List<SongsModel> = songs
    val albumByName: Map<String, List<AlbumsModel>> = albums.groupBy { it.name }
    val currentAlbum = albumByName[albumName]?.firstOrNull()
        ?: AlbumsModel(
            id = albumName.hashCode() and 0x7fffffff,
            artists = albumSongs.firstOrNull()?.singer ?: fallbackArtist,
            coverUri = albumSongs.firstOrNull()?.coverUri ?: "",
            name = albumName,
            time = "",
        )
    val displayArtist = currentAlbum.artists
        .ifBlank { albumSongs.firstOrNull()?.singer ?: fallbackArtist }
    val releaseMeta = remember(currentAlbum.time, albumSongs.size) {
        val cleanedTime = currentAlbum.time.trim()
        val typeLabel = if (albumSongs.size == 1) "Single" else "Album"
        if (cleanedTime.isNotBlank()) "$typeLabel · $cleanedTime · Lossless" else "$typeLabel · Lossless"
    }

    var dominantColor by remember { mutableStateOf(bg) }
    Palette().extractSecondColorFromCoverUrl(context = context, currentAlbum.coverUri) { color ->
        dominantColor = color
    }

    // Compute luminance-aware iOS 26.4 full-bleed atmospheric surface palette
    val surfaceLum = (0.299f * dominantColor.red + 0.587f * dominantColor.green + 0.114f * dominantColor.blue)
    val hasCoverTint = currentAlbum.coverUri.isNotBlank() && dominantColor != bg
    val isLightWash = if (hasCoverTint) surfaceLum >= 0.54f else !isDark
    val topWash = if (hasCoverTint) dominantColor else if (isDark) Color(0xFF1C1C1E) else Color(0xFFF2F2F7)
    val midWash = if (hasCoverTint) {
        Color(
            red = dominantColor.red * 0.86f + (if (isLightWash) 0.14f else 0.04f),
            green = dominantColor.green * 0.86f + (if (isLightWash) 0.14f else 0.04f),
            blue = dominantColor.blue * 0.86f + (if (isLightWash) 0.14f else 0.04f),
            alpha = 1f,
        )
    } else bg
    val bottomWash = if (hasCoverTint) {
        Color(
            red = dominantColor.red * 0.72f + (if (isLightWash) 0.28f else 0.03f),
            green = dominantColor.green * 0.72f + (if (isLightWash) 0.28f else 0.03f),
            blue = dominantColor.blue * 0.72f + (if (isLightWash) 0.28f else 0.03f),
            alpha = 1f,
        )
    } else bg

    val inkPrimary = if (isLightWash) Color(0xFF1C1C1E) else Color.White
    val inkSecondary = if (isLightWash) Color(0xFF1C1C1E).copy(alpha = 0.62f) else Color.White.copy(alpha = 0.70f)
    val dividerColor = if (isLightWash) Color.Black.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.14f)
    val sideCircleBg = if (isLightWash) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.18f)
    val playPillBg = if (isLightWash) Color(0xFF1C1C1E) else Color.White
    val playPillFg = if (isLightWash) Color.White else Color(0xFF1C1C1E)
    val activeAccent = if (isLightWash) AppleMusicRed else Color.White

    var isAlbumLiked by remember(currentAlbum.id) {
        mutableStateOf(isAlbumLiked(context, currentAlbum.id.toString()))
    }
    var askDownloadAll by remember { mutableStateOf(false) }
    if (askDownloadAll) {
        com.music.spotui.ui.components.ConfirmDownloadAllDialog(
            albumSongs.size,
            onDismiss = { askDownloadAll = false },
        ) {
            com.music.spotui.di.Downloads.downloadAll(albumSongs, context)
            Toast.makeText(
                context,
                "Downloading ${albumSongs.size} tracks…",
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    var menuSong by remember { mutableStateOf<SongsModel?>(null) }
    menuSong?.let { sel ->
        com.music.spotui.ui.components.SongOptionsSheet(
            song = sel,
            navController = navController,
            context = context,
            onDismiss = { menuSong = null },
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(topWash, midWash, bottomWash),
                ),
            ),
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                CenterAlignedTopAppBar(
                    navigationIcon = {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .padding(start = 12.dp)
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(sideCircleBg)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) { navController.navigateUp() },
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = inkPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    },
                    actions = {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(end = 12.dp),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(if (isAlbumLiked) AppleMusicRed else sideCircleBg)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                    ) {
                                        if (isAlbumLiked) {
                                            removeLikedAlbumId(context, currentAlbum.id.toString())
                                            Toast.makeText(context, "Removed from Library", Toast.LENGTH_SHORT).show()
                                        } else {
                                            addLikedAlbumId(context, currentAlbum.id.toString())
                                            Toast.makeText(context, "Added to Library", Toast.LENGTH_SHORT).show()
                                        }
                                        isAlbumLiked = isAlbumLiked(context, currentAlbum.id.toString())
                                    },
                            ) {
                                Icon(
                                    imageVector = if (isAlbumLiked) Icons.Default.Check else Icons.Default.Add,
                                    contentDescription = if (isAlbumLiked) "In Library" else "Add to Library",
                                    tint = if (isAlbumLiked) Color.White else inkPrimary,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = Color.Transparent,
                    ),
                    title = { Text(text = "") },
                )
            },
        ) { innerPadding ->
            LazyColumn(
                contentPadding = PaddingValues(
                    top = innerPadding.calculateTopPadding(),
                    bottom = 160.dp,
                ),
                modifier = Modifier
                    .fillMaxSize()
                    .consumeWindowInsets(innerPadding),
            ) {
                item {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp)
                            .padding(top = 6.dp, bottom = 22.dp),
                    ) {
                        GlideImage(
                            modifier = Modifier
                                .size(254.dp)
                                .shadow(
                                    elevation = 24.dp,
                                    shape = RoundedCornerShape(14.dp),
                                    ambientColor = Color.Black.copy(alpha = 0.35f),
                                    spotColor = Color.Black.copy(alpha = 0.35f),
                                )
                                .clip(RoundedCornerShape(14.dp)),
                            model = currentAlbum.coverUri,
                            failure = placeholder(R.drawable.placeholder),
                            contentScale = ContentScale.Crop,
                            contentDescription = albumName,
                        )

                        Spacer(modifier = Modifier.height(22.dp))

                        Text(
                            text = albumName,
                            color = inkPrimary,
                            fontFamily = SFProDisplay,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.5).sp,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )

                        if (displayArtist.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = displayArtist,
                                color = if (isLightWash) inkPrimary.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.90f),
                                fontFamily = SFProText,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Medium,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) {
                                    val primaryArtist = displayArtist.substringBefore(",").trim()
                                    if (primaryArtist.isNotBlank()) {
                                        navController.navigate(artistRoute(primaryArtist))
                                    }
                                },
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = releaseMeta,
                            color = inkSecondary,
                            fontFamily = SFProText,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center,
                        )

                        // iOS 26.4 centered action row: Shuffle circle | High-contrast Play pill | Download circle
                        if (albumSongs.isNotEmpty()) {
                            val isPlayingNow = albumViewModel.currentSongPlayingState.value &&
                                albumSongs.any { it.id == albumViewModel.currentSongId.value }

                            Spacer(modifier = Modifier.height(20.dp))

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(sideCircleBg)
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                        ) {
                                            albumViewModel.startShuffled(albumSongs)?.let { first ->
                                                SongPlayer.playSong(first.url, context)
                                                albumViewModel.updateSongState(
                                                    first.coverUri,
                                                    first.title,
                                                    first.singer,
                                                    true,
                                                    first.id,
                                                    0,
                                                    albumName,
                                                )
                                            }
                                        },
                                ) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_player_shuffle),
                                        contentDescription = "Shuffle",
                                        tint = inkPrimary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }

                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .width(168.dp)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(playPillBg)
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                        ) {
                                            when {
                                                isPlayingNow -> albumViewModel.setPlaying(false)
                                                albumSongs.any { it.id == albumViewModel.currentSongId.value } ->
                                                    albumViewModel.setPlaying(true)
                                                else -> {
                                                    albumViewModel.updateQueue(albumSongs)
                                                    SongPlayer.playSong(albumSongs[0].url, context)
                                                    albumViewModel.updateSongState(
                                                        albumSongs[0].coverUri,
                                                        albumSongs[0].title,
                                                        albumSongs[0].singer,
                                                        true,
                                                        albumSongs[0].id,
                                                        0,
                                                        albumName,
                                                    )
                                                }
                                            }
                                        },
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            painter = painterResource(
                                                id = if (isPlayingNow) R.drawable.ic_playing else R.drawable.play_svgrepo_com,
                                            ),
                                            contentDescription = if (isPlayingNow) "Pause" else "Play",
                                            tint = playPillFg,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = if (isPlayingNow) "Pause" else "Play",
                                            color = playPillFg,
                                            fontFamily = SFProText,
                                            fontSize = 17.sp,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                }

                                AppleBatchDownloadButton(
                                    songs = albumSongs,
                                    context = context,
                                    onRequestDownloadAll = { askDownloadAll = true },
                                    size = 48.dp,
                                    containerColor = sideCircleBg,
                                    tint = inkPrimary,
                                )
                            }
                        }
                    }
                }

                if (albumSongs.isNotEmpty()) {
                    item {
                        HorizontalDivider(
                            color = dividerColor,
                            thickness = 0.6.dp,
                            modifier = Modifier.padding(horizontal = 20.dp),
                        )
                    }

                    itemsIndexed(albumSongs, key = { idx, s -> "${s.id}_$idx" }) { index, song ->
                        com.music.spotui.ui.components.SwipeToQueue(song) {
                            val isCurrent = song.id == albumViewModel.currentSongId.value
                            val titleColor = if (isCurrent) activeAccent else inkPrimary

                            Column {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .combinedClickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            onLongClick = { menuSong = song },
                                            onClick = {
                                                albumViewModel.updateQueue(albumSongs)
                                                SongPlayer.playSong(song.url, context)
                                                albumViewModel.updateSongState(
                                                    song.coverUri,
                                                    song.title,
                                                    song.singer,
                                                    true,
                                                    song.id,
                                                    index,
                                                    albumName,
                                                )
                                            },
                                        )
                                        .padding(start = 20.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                                ) {
                                    Text(
                                        text = "${index + 1}",
                                        color = if (isCurrent) activeAccent else inkSecondary,
                                        fontFamily = SFProText,
                                        fontSize = 14.sp,
                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                        modifier = Modifier.width(28.dp),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = song.title,
                                            color = titleColor,
                                            fontFamily = SFProText,
                                            fontSize = 16.sp,
                                            fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (song.singer.isNotBlank() && song.singer != displayArtist) {
                                            Text(
                                                text = song.singer,
                                                color = inkSecondary,
                                                fontFamily = SFProText,
                                                fontSize = 13.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    AppleDownloadButton(
                                        song = song,
                                        context = context,
                                        size = 24.dp,
                                        tint = if (isLightWash) AppleMusicRed else Color.White.copy(alpha = 0.85f),
                                    )
                                    IconButton(onClick = { menuSong = song }) {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_dots),
                                            contentDescription = "Options for ${song.title}",
                                            tint = inkSecondary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                                if (index < albumSongs.lastIndex) {
                                    HorizontalDivider(
                                        color = dividerColor,
                                        thickness = 0.6.dp,
                                        modifier = Modifier.padding(start = 48.dp, end = 20.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
