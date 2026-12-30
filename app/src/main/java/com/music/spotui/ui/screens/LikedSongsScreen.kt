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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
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
import com.music.spotui.di.SongPlayer
import com.music.spotui.ui.components.AppleBatchDownloadButton
import com.music.spotui.ui.components.AppleDownloadButton
import com.music.spotui.ui.components.Loader
import com.music.spotui.ui.theme.AppleMusicRed
import com.music.spotui.ui.theme.LocalAppleDark
import com.music.spotui.ui.theme.SFProDisplay
import com.music.spotui.ui.theme.SFProText
import com.music.spotui.ui.viewmodel.LikedSongsViewModel

/**
 * Authentic adaptive Light/Dark iOS Apple Music Favorites / Liked Songs screen
 * with circular download progress indicators on rows and header.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalGlideComposeApi::class, ExperimentalFoundationApi::class)
@Composable
fun LikedSongsScreen(navController: NavController) {

    val likedSongsViewModel: LikedSongsViewModel = hiltViewModel()
    val songsResp by likedSongsViewModel.songs.collectAsState()
    val context = LocalContext.current

    val isDark = LocalAppleDark.current
    val bg = MaterialTheme.colorScheme.background
    val onBg = MaterialTheme.colorScheme.onBackground
    val secondary = MaterialTheme.colorScheme.onSurfaceVariant
    val dividerColor = MaterialTheme.colorScheme.outlineVariant
    val pillBg = if (isDark) Color(0xFF1C1C1E) else Color(0xFFF2F2F7)

    val songs = (songsResp as? Response.Success)?.data.orEmpty()

    var menuSong by remember { mutableStateOf<com.music.spotui.data.entity.SongsModel?>(null) }
    menuSong?.let { sel ->
        com.music.spotui.ui.components.SongOptionsSheet(
            song = sel,
            navController = navController,
            context = context,
            onDismiss = {
                if (!com.music.spotui.data.preferences.isSongLiked(context, sel.id.toString())) {
                    likedSongsViewModel.removeLocally(sel.id)
                }
                menuSong = null
            },
        )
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

    Surface(
        color = bg,
        modifier = Modifier
            .fillMaxSize()
            .background(bg),
    ) {
        if (songsResp is Response.Loading) {
            Loader()
            return@Surface
        }

        val headerTint = if (isDark) AppleMusicRed.copy(alpha = 0.24f) else AppleMusicRed.copy(alpha = 0.10f)

        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                CenterAlignedTopAppBar(
                    navigationIcon = {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .padding(start = 12.dp)
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(pillBg.copy(alpha = 0.9f))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) { navController.navigateUp() },
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = AppleMusicRed,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    },
                    actions = {
                        if (songs.isNotEmpty()) {
                            AppleBatchDownloadButton(
                                songs = songs,
                                context = context,
                                onRequestDownloadAll = { askDownloadAll = true },
                                containerColor = pillBg.copy(alpha = 0.9f),
                                modifier = Modifier.padding(end = 12.dp),
                            )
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
                    .background(bg)
                    .consumeWindowInsets(innerPadding),
            ) {
                item {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                brush = Brush.verticalGradient(
                                    colors = listOf(headerTint, bg),
                                ),
                            )
                            .padding(horizontal = 20.dp)
                            .padding(top = 8.dp, bottom = 20.dp),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(236.dp)
                                .shadow(
                                    elevation = 18.dp,
                                    shape = RoundedCornerShape(12.dp),
                                    ambientColor = AppleMusicRed.copy(alpha = if (isDark) 0.45f else 0.25f),
                                    spotColor = AppleMusicRed.copy(alpha = if (isDark) 0.45f else 0.25f),
                                )
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    brush = Brush.linearGradient(
                                        colors = listOf(
                                            Color(0xFFFF5A76),
                                            AppleMusicRed,
                                            Color(0xFFD7002A),
                                        ),
                                    ),
                                ),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Favorite,
                                contentDescription = "Favourite Songs",
                                tint = Color.White,
                                modifier = Modifier.size(92.dp),
                            )
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        Text(
                            text = "Liked Songs",
                            color = onBg,
                            fontFamily = SFProDisplay,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.5).sp,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${songs.size} ${if (songs.size == 1) "song" else "songs"}",
                            color = AppleMusicRed,
                            fontFamily = SFProText,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                        )

                        if (songs.isNotEmpty()) {
                            val isPlayingNow = likedSongsViewModel.currentSongPlayingState.value &&
                                songs.any { it.id == likedSongsViewModel.currentSongId.value }

                            Spacer(modifier = Modifier.height(18.dp))

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(AppleMusicRed)
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                        ) {
                                            when {
                                                isPlayingNow -> likedSongsViewModel.setPlaying(false)
                                                songs.any { it.id == likedSongsViewModel.currentSongId.value } ->
                                                    likedSongsViewModel.setPlaying(true)
                                                else -> {
                                                    likedSongsViewModel.updateQueue(songs)
                                                    SongPlayer.playSong(songs[0].url, context)
                                                    likedSongsViewModel.updateSongState(
                                                        songs[0].coverUri,
                                                        songs[0].title,
                                                        songs[0].singer,
                                                        true,
                                                        songs[0].id,
                                                        0,
                                                        "Liked Songs",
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
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = if (isPlayingNow) "Pause" else "Play",
                                            color = Color.White,
                                            fontFamily = SFProText,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                }

                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(pillBg)
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                        ) {
                                            likedSongsViewModel.startShuffled(songs)?.let { first ->
                                                SongPlayer.playSong(first.url, context)
                                                likedSongsViewModel.updateSongState(
                                                    first.coverUri,
                                                    first.title,
                                                    first.singer,
                                                    true,
                                                    first.id,
                                                    0,
                                                    "Liked Songs",
                                                )
                                            }
                                        },
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            painter = painterResource(id = R.drawable.ic_player_shuffle),
                                            contentDescription = "Shuffle",
                                            tint = AppleMusicRed,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "Shuffle",
                                            color = AppleMusicRed,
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

                if (songs.isNotEmpty()) {
                    item {
                        HorizontalDivider(
                            color = dividerColor,
                            thickness = 0.5.dp,
                            modifier = Modifier.padding(horizontal = 20.dp),
                        )
                    }
                }

                itemsIndexed(songs, key = { _, song -> song.id }) { index, song ->
                    com.music.spotui.ui.components.SwipeToQueue(song) {
                        val isCurrent = song.id == likedSongsViewModel.currentSongId.value
                        val currentColor = if (isCurrent) AppleMusicRed else onBg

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
                                            likedSongsViewModel.updateQueue(songs)
                                            SongPlayer.playSong(song.url, context)
                                            likedSongsViewModel.updateSongState(
                                                song.coverUri,
                                                song.title,
                                                song.singer,
                                                true,
                                                song.id,
                                                index,
                                                "Liked Songs",
                                            )
                                        },
                                    )
                                    .padding(start = 20.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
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
                                        color = secondary,
                                        fontFamily = SFProText,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                AppleDownloadButton(song = song, context = context, size = 24.dp)
                                IconButton(onClick = { menuSong = song }) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_dots),
                                        contentDescription = "Options for ${song.title}",
                                        tint = secondary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            if (index < songs.lastIndex) {
                                HorizontalDivider(
                                    color = dividerColor,
                                    thickness = 0.5.dp,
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
