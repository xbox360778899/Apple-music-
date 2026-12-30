package com.music.spotui.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.vectorResource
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
import com.music.spotui.data.entity.SongsModel
import com.music.spotui.data.preferences.getDownloadedSongs
import com.music.spotui.di.SongPlayer
import com.music.spotui.ui.theme.AppleMusicRed
import com.music.spotui.ui.theme.LocalAppleDark
import com.music.spotui.ui.theme.SFProDisplay
import com.music.spotui.ui.theme.SFProText
import com.music.spotui.ui.viewmodel.PlayerViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class, ExperimentalGlideComposeApi::class, ExperimentalFoundationApi::class)
@Composable
fun DownloadsScreen(navController: NavController) {

    val playerViewModel: PlayerViewModel = hiltViewModel()
    val context = LocalContext.current

    val isDark = LocalAppleDark.current
    val bg = MaterialTheme.colorScheme.background
    val onBg = MaterialTheme.colorScheme.onBackground
    val secondary = MaterialTheme.colorScheme.onSurfaceVariant
    val dividerColor = MaterialTheme.colorScheme.outlineVariant
    val cardBg = if (isDark) Color(0xFF1C1C1E) else Color(0xFFF2F2F7)

    var songs by remember { mutableStateOf(getDownloadedSongs(context)) }
    var inProgress by remember {
        mutableStateOf(com.music.spotui.di.Downloads.downloadingSnapshot())
    }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        while (true) {
            val snap = com.music.spotui.di.Downloads.downloadingSnapshot()
            if (snap.size != inProgress.size) songs = getDownloadedSongs(context)
            inProgress = snap
            kotlinx.coroutines.delay(400)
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

    Surface(
        color = bg,
        modifier = Modifier
            .fillMaxSize()
            .background(bg),
    ) {
        Scaffold(
            containerColor = bg,
            topBar = {
                CenterAlignedTopAppBar(
                    navigationIcon = {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .padding(start = 12.dp)
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(cardBg)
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
                    title = {
                        Text(
                            text = "Downloaded",
                            color = onBg,
                            fontFamily = SFProDisplay,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = bg,
                    ),
                )
            },
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(bg)
                    .consumeWindowInsets(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(top = innerPadding.calculateTopPadding(), bottom = 160.dp),
            ) {
                // Authentic Apple Music centered artwork header
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(top = 12.dp, bottom = 20.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(208.dp)
                            .shadow(
                                elevation = 16.dp,
                                shape = RoundedCornerShape(12.dp),
                                ambientColor = AppleMusicRed.copy(alpha = 0.25f),
                                spotColor = AppleMusicRed.copy(alpha = 0.25f),
                            )
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        Color(0xFFFF4F6D),
                                        AppleMusicRed,
                                        Color(0xFFD7002A),
                                    ),
                                ),
                            ),
                    ) {
                        Icon(
                            imageVector = ImageVector.vectorResource(R.drawable.ic_download),
                            contentDescription = "Downloaded",
                            tint = Color.White,
                            modifier = Modifier.size(84.dp),
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Text(
                        text = "Downloaded",
                        color = onBg,
                        fontFamily = SFProDisplay,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${songs.size} ${if (songs.size == 1) "song" else "songs"} • Available offline",
                        color = secondary,
                        fontFamily = SFProText,
                        fontSize = 14.sp,
                    )

                    if (songs.isNotEmpty()) {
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
                                    .clickable {
                                        playerViewModel.updateQueue(songs)
                                        SongPlayer.playSong(songs[0].url, context)
                                        playerViewModel.updateSongState(
                                            songs[0].coverUri,
                                            songs[0].title,
                                            songs[0].singer,
                                            true,
                                            songs[0].id,
                                            0,
                                            "Downloaded",
                                        )
                                    },
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        painter = painterResource(R.drawable.play_svgrepo_com),
                                        contentDescription = "Play",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Play",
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
                                    .background(cardBg)
                                    .clickable {
                                        val shuffled = songs.shuffled()
                                        playerViewModel.updateQueue(shuffled)
                                        SongPlayer.playSong(shuffled[0].url, context)
                                        playerViewModel.updateSongState(
                                            shuffled[0].coverUri,
                                            shuffled[0].title,
                                            shuffled[0].singer,
                                            true,
                                            shuffled[0].id,
                                            0,
                                            "Downloaded",
                                        )
                                    },
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_player_shuffle),
                                        contentDescription = "Shuffle",
                                        tint = AppleMusicRed,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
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

                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(cardBg)
                                    .clickable {
                                        CoroutineScope(Dispatchers.IO).launch {
                                            val (n, dest) = com.music.spotui.data.preferences.exportDownloads(context)
                                            withContext(Dispatchers.Main) {
                                                android.widget.Toast.makeText(
                                                    context,
                                                    if (n > 0) "Exported $n track${if (n == 1) "" else "s"} to $dest"
                                                    else dest,
                                                    android.widget.Toast.LENGTH_LONG,
                                                ).show()
                                            }
                                        }
                                    }
                                    .padding(vertical = 10.dp),
                            ) {
                                Text(
                                    text = "Export all",
                                    color = AppleMusicRed,
                                    fontFamily = SFProText,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(cardBg)
                                    .clickable {
                                        val n = com.music.spotui.data.preferences.clearAllDownloads(context)
                                        songs = getDownloadedSongs(context)
                                        android.widget.Toast.makeText(
                                            context,
                                            "Removed $n download${if (n == 1) "" else "s"}",
                                            android.widget.Toast.LENGTH_SHORT,
                                        ).show()
                                    }
                                    .padding(vertical = 10.dp),
                            ) {
                                Text(
                                    text = "Clear all",
                                    color = Color(0xFFFF3B30),
                                    fontFamily = SFProText,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }

                // In-progress downloads with live progress bar
                if (inProgress.isNotEmpty()) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = "Downloading",
                            color = onBg,
                            fontFamily = SFProDisplay,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        TextButton(onClick = { com.music.spotui.di.Downloads.cancelAll() }) {
                            Text(
                                text = "Cancel all (${inProgress.size})",
                                color = AppleMusicRed,
                                fontFamily = SFProText,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                    inProgress.forEach { (song, pct) ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 8.dp),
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
                            Column(modifier = Modifier.padding(start = 12.dp).weight(1f)) {
                                Text(
                                    text = song.title,
                                    color = onBg,
                                    fontFamily = SFProText,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                LinearProgressIndicator(
                                    progress = { (pct.coerceIn(0, 100)) / 100f },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(6.dp)),
                                    color = AppleMusicRed,
                                    trackColor = dividerColor,
                                )
                            }
                            Text(
                                text = "$pct%",
                                color = secondary,
                                fontFamily = SFProText,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(start = 12.dp),
                            )
                        }
                    }
                }

                if (songs.isEmpty() && inProgress.isEmpty()) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 8.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(cardBg)
                            .padding(horizontal = 24.dp, vertical = 28.dp),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(AppleMusicRed.copy(alpha = 0.14f)),
                        ) {
                            Icon(
                                imageVector = ImageVector.vectorResource(R.drawable.ic_download),
                                contentDescription = null,
                                tint = AppleMusicRed,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No Downloads Yet",
                            color = onBg,
                            fontFamily = SFProDisplay,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Tap ••• on any song and choose Download to save tracks for offline listening.",
                            color = secondary,
                            fontFamily = SFProText,
                            fontSize = 14.sp,
                            lineHeight = 19.sp,
                            textAlign = TextAlign.Center,
                        )
                    }
                } else if (songs.isNotEmpty()) {
                    HorizontalDivider(
                        color = dividerColor,
                        thickness = 0.5.dp,
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                    repeat(songs.size) { index ->
                        com.music.spotui.ui.components.SwipeToQueue(songs[index]) {
                            val song = songs[index]
                            val isCurrent = song.id == playerViewModel.currentSongId.value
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
                                                playerViewModel.updateQueue(songs)
                                                SongPlayer.playSong(song.url, context)
                                                playerViewModel.updateSongState(
                                                    song.coverUri,
                                                    song.title,
                                                    song.singer,
                                                    true,
                                                    song.id,
                                                    index,
                                                    "Downloaded",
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
                                            color = secondary,
                                            fontFamily = SFProText,
                                            fontSize = 13.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    IconButton(onClick = { menuSong = song }) {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_dots),
                                            contentDescription = "More options for ${song.title}",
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
}
