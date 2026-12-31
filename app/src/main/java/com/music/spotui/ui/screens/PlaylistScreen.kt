package com.music.spotui.ui.screens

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
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import com.music.spotui.di.Palette
import com.music.spotui.di.SongPlayer
import com.music.spotui.ui.components.AppleBackCircleButton
import com.music.spotui.ui.components.AppleOverflowMenuButton
import com.music.spotui.ui.components.Loader
import com.music.spotui.ui.theme.AppleMusicRed
import com.music.spotui.ui.theme.LocalAppleDark
import com.music.spotui.ui.theme.SFProDisplay
import com.music.spotui.ui.theme.SFProText
import com.music.spotui.ui.viewmodel.PlaylistViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalGlideComposeApi::class, ExperimentalFoundationApi::class)
@Composable
fun PlaylistScreen(navController: NavController, playlistId: String, playlistName: String = "") {

    val playlistViewModel: PlaylistViewModel = hiltViewModel()
    val songsResp by playlistViewModel.songs.collectAsState()
    val playlistResp by playlistViewModel.playlist.collectAsState()
    val context = LocalContext.current

    val isDark = LocalAppleDark.current
    val bg = MaterialTheme.colorScheme.background
    val onBg = MaterialTheme.colorScheme.onBackground
    val secondary = MaterialTheme.colorScheme.onSurfaceVariant
    val dividerColor = MaterialTheme.colorScheme.outlineVariant
    val pillBg = if (isDark) Color(0xFF1C1C1E) else Color(0xFFF2F2F7)

    LaunchedEffect(playlistId) {
        playlistViewModel.loadPlaylist(playlistId)
    }

    val songs = (songsResp as? Response.Success)?.data.orEmpty()
    val playlist = (playlistResp as? Response.Success)?.data
        ?: AlbumsModel(
            id = playlistId.hashCode() and 0x7fffffff,
            artists = "",
            coverUri = songs.firstOrNull()?.coverUri ?: "",
            name = playlistName,
            time = "",
        )

    var menuSong by remember { mutableStateOf<com.music.spotui.data.entity.SongsModel?>(null) }
    menuSong?.let { sel ->
        com.music.spotui.ui.components.SongOptionsSheet(
            song = sel,
            navController = navController,
            context = context,
            onDismiss = { menuSong = null },
        )
    }

    // 0 = playlist order, 1 = title A-Z, 2 = title Z-A, 3 = artist A-Z
    var sortOrder by remember { mutableStateOf(0) }
    val displaySongs = when (sortOrder) {
        1 -> songs.sortedBy { it.title.lowercase() }
        2 -> songs.sortedByDescending { it.title.lowercase() }
        3 -> songs.sortedBy { it.singer.lowercase() }
        else -> songs
    }

    Surface(
        color = bg,
        modifier = Modifier
            .fillMaxSize()
            .background(bg),
    ) {
        if (songsResp is Response.Loading && playlistResp is Response.Loading) {
            Loader()
            return@Surface
        }

        var dominantColor by remember { mutableStateOf(bg) }
        Palette().extractSecondColorFromCoverUrl(context = context, playlist.coverUri) { color ->
            dominantColor = color
        }

        var askDownloadAll by remember { mutableStateOf(false) }
        if (askDownloadAll) {
            com.music.spotui.ui.components.ConfirmDownloadAllDialog(
                songs.size,
                onDismiss = { askDownloadAll = false },
            ) {
                com.music.spotui.di.Downloads.downloadAll(songs, context)
                android.widget.Toast.makeText(
                    context,
                    "Downloading ${songs.size} tracks…",
                    android.widget.Toast.LENGTH_SHORT,
                ).show()
            }
        }

        val surfaceLum = (0.299f * dominantColor.red + 0.587f * dominantColor.green + 0.114f * dominantColor.blue)
        val hasCoverTint = playlist.coverUri.isNotBlank() && dominantColor != bg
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
        val washDivider = if (isLightWash) Color.Black.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.14f)
        val sideCircleBg = if (isLightWash) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.18f)
        val playPillBg = if (isLightWash) Color(0xFF1C1C1E) else Color.White
        val playPillFg = if (isLightWash) Color.White else Color(0xFF1C1C1E)
        var showTopMenu by remember { mutableStateOf(false) }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(topWash, midWash, bottomWash))),
        ) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                CenterAlignedTopAppBar(
                    navigationIcon = {
                        AppleBackCircleButton(
                            onClick = { navController.navigateUp() },
                            modifier = Modifier.padding(start = 12.dp),
                        )
                    },
                    actions = {
                        if (songs.isNotEmpty()) {
                            Box(modifier = Modifier.padding(end = 12.dp)) {
                                AppleOverflowMenuButton(onClick = { showTopMenu = true })
                                DropdownMenu(
                                    expanded = showTopMenu,
                                    onDismissRequest = { showTopMenu = false },
                                    modifier = Modifier.background(if (isDark) Color(0xFF1C1C1E) else Color.White),
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Shuffle Play", fontFamily = SFProText) },
                                        onClick = {
                                            showTopMenu = false
                                            playlistViewModel.startShuffled(displaySongs)?.let { first ->
                                                SongPlayer.playSong(first.url, context)
                                                playlistViewModel.updateSongState(
                                                    first.coverUri,
                                                    first.title,
                                                    first.singer,
                                                    true,
                                                    first.id,
                                                    0,
                                                    playlist.name,
                                                )
                                            }
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Download All", fontFamily = SFProText) },
                                        onClick = {
                                            showTopMenu = false
                                            askDownloadAll = true
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Change Sort Order", fontFamily = SFProText) },
                                        onClick = {
                                            showTopMenu = false
                                            sortOrder = (sortOrder + 1) % 4
                                        },
                                    )
                                }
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
                            model = playlist.coverUri,
                            failure = placeholder(R.drawable.placeholder),
                            contentScale = ContentScale.Crop,
                            contentDescription = playlist.name,
                        )

                        Spacer(modifier = Modifier.height(22.dp))

                        Text(
                            text = playlist.name.ifBlank { playlistName },
                            color = inkPrimary,
                            fontFamily = SFProDisplay,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.5).sp,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )

                        if (playlist.artists.isNotBlank()) {
                            val ownerLabel = if (
                                playlist.artists.equals("Spotify", ignoreCase = true) ||
                                playlist.artists.equals("Apple Music", ignoreCase = true)
                            ) {
                                "Apple Music"
                            } else {
                                playlist.artists
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = ownerLabel,
                                color = if (isLightWash) inkPrimary.copy(alpha = 0.82f) else Color.White.copy(alpha = 0.88f),
                                fontFamily = SFProText,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium,
                                textAlign = TextAlign.Center,
                            )
                        }

                        if (playlist.time.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = playlist.time,
                                color = inkSecondary,
                                fontFamily = SFProText,
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 12.dp),
                            )
                        }

                        // iOS 26.4 centered action bar: Shuffle circle | High-contrast Play pill | Download circle
                        if (songs.isNotEmpty()) {
                            val isPlayingNow = playlistViewModel.currentSongPlayingState.value &&
                                songs.any { it.id == playlistViewModel.currentSongId.value }

                            Spacer(modifier = Modifier.height(20.dp))

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                // Shuffle circle button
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
                                            playlistViewModel.startShuffled(displaySongs)?.let { first ->
                                                SongPlayer.playSong(first.url, context)
                                                playlistViewModel.updateSongState(
                                                    first.coverUri,
                                                    first.title,
                                                    first.singer,
                                                    true,
                                                    first.id,
                                                    0,
                                                    playlist.name,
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

                                // Luminance-adaptive Solid Pill Play Button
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
                                                isPlayingNow -> playlistViewModel.setPlaying(false)
                                                songs.any { it.id == playlistViewModel.currentSongId.value } ->
                                                    playlistViewModel.setPlaying(true)
                                                else -> {
                                                    playlistViewModel.updateQueue(displaySongs)
                                                    SongPlayer.playSong(displaySongs[0].url, context)
                                                    playlistViewModel.updateSongState(
                                                        displaySongs[0].coverUri,
                                                        displaySongs[0].title,
                                                        displaySongs[0].singer,
                                                        true,
                                                        displaySongs[0].id,
                                                        0,
                                                        playlist.name,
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
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = if (isPlayingNow) "Pause" else "Play",
                                            color = playPillFg,
                                            fontFamily = SFProText,
                                            fontSize = 17.sp,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                }

                                // Circular Download / Add button
                                com.music.spotui.ui.components.AppleBatchDownloadButton(
                                    songs = songs,
                                    context = context,
                                    onRequestDownloadAll = { askDownloadAll = true },
                                    size = 48.dp,
                                    containerColor = sideCircleBg,
                                    tint = inkPrimary,
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            val sortLabels = listOf("Custom order", "Title A-Z", "Title Z-A", "Artist")
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "${songs.size} ${if (songs.size == 1) "song" else "songs"}",
                                    color = inkSecondary,
                                    fontFamily = SFProText,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                    ) { sortOrder = (sortOrder + 1) % 4 },
                                ) {
                                    Text(
                                        text = sortLabels[sortOrder],
                                        color = if (sortOrder == 0) inkSecondary else if (isLightWash) AppleMusicRed else Color.White,
                                        fontFamily = SFProText,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    Spacer(Modifier.width(2.dp))
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowDown,
                                        contentDescription = null,
                                        tint = if (sortOrder == 0) inkSecondary else if (isLightWash) AppleMusicRed else Color.White,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Hairline divider beneath hero header
                if (displaySongs.isNotEmpty()) {
                    item {
                        HorizontalDivider(
                            color = washDivider,
                            thickness = 0.6.dp,
                            modifier = Modifier.padding(horizontal = 20.dp),
                        )
                    }
                }

                // Duplicate-safe LazyColumn keys
                val rowKeys = run {
                    val seen = HashMap<Int, Int>()
                    displaySongs.map { s ->
                        seen.merge(s.id, 1, Int::plus).let { n -> if (n == 1) "${s.id}" else "${s.id}#$n" }
                    }
                }
                itemsIndexed(displaySongs, key = { index, _ -> rowKeys[index] }) { index, song ->
                    com.music.spotui.ui.components.SwipeToQueue(song) {
                        val isCurrent = song.id == playlistViewModel.currentSongId.value
                        val activeAccent = if (isLightWash) AppleMusicRed else Color.White
                        val currentColor = if (isCurrent) activeAccent else inkPrimary

                        Column {
                            Row(
                                horizontalArrangement = Arrangement.Start,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .combinedClickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onLongClick = { menuSong = song },
                                        onClick = {
                                            playlistViewModel.updateQueue(displaySongs)
                                            SongPlayer.playSong(song.url, context)
                                            playlistViewModel.updateSongState(
                                                song.coverUri,
                                                song.title,
                                                song.singer,
                                                true,
                                                song.id,
                                                index,
                                                playlist.name,
                                            )
                                        },
                                    )
                                    .padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                            ) {
                                GlideImage(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(8.dp)),
                                    model = song.coverUri,
                                    failure = placeholder(R.drawable.placeholder),
                                    contentScale = ContentScale.Crop,
                                    contentDescription = song.title,
                                )
                                Column(
                                    modifier = Modifier
                                        .padding(start = 12.dp)
                                        .weight(1f),
                                ) {
                                    Text(
                                        text = song.title,
                                        color = currentColor,
                                        fontFamily = SFProText,
                                        fontSize = 15.sp,
                                        fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = song.singer,
                                        color = inkSecondary,
                                        fontFamily = SFProText,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                com.music.spotui.ui.components.AppleDownloadButton(
                                    song = song,
                                    context = context,
                                    size = 24.dp,
                                    tint = if (isLightWash) AppleMusicRed else Color.White.copy(alpha = 0.85f),
                                )
                                IconButton(onClick = { menuSong = song }) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_dots),
                                        contentDescription = "More options for ${song.title}",
                                        tint = inkSecondary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            if (index < displaySongs.lastIndex) {
                                HorizontalDivider(
                                    color = washDivider,
                                    thickness = 0.6.dp,
                                    modifier = Modifier.padding(start = 80.dp, end = 20.dp),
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
