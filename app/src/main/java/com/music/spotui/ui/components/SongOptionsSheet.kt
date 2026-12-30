package com.music.spotui.ui.components

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.bumptech.glide.integration.compose.ExperimentalGlideComposeApi
import com.bumptech.glide.integration.compose.GlideImage
import com.music.spotui.R
import com.music.spotui.data.entity.SongsModel
import com.music.spotui.data.preferences.addLikedSongId
import com.music.spotui.data.preferences.isSongLiked
import com.music.spotui.data.preferences.removeLikedSongId
import com.music.spotui.ui.navigation.albumRoute
import com.music.spotui.ui.theme.AppleMusicRed
import com.music.spotui.ui.theme.LocalAppleDark
import com.music.spotui.ui.theme.SFProDisplay
import com.music.spotui.ui.theme.SFProText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Authentic iOS Apple Music grouped action sheet for a single track.
 * Adapts cleanly to Light (#F2F2F7 / #FFFFFF) and Dark (#1C1C1E / #2C2C2E) modes
 * with 3 quick-action tiles (Favorite, Add to Playlist, Download) above grouped rows.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalGlideComposeApi::class)
@Composable
fun SongOptionsSheet(
    song: SongsModel,
    navController: NavController,
    context: Context,
    onDismiss: () -> Unit,
) {
    val playerViewModel: com.music.spotui.ui.viewmodel.PlayerViewModel =
        androidx.hilt.navigation.compose.hiltViewModel()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var liked by remember { mutableStateOf(isSongLiked(context, song.id.toString())) }
    var downloaded by remember { mutableStateOf(com.music.spotui.data.preferences.isDownloaded(context, song.id.toString())) }
    var downloadingNow by remember { mutableStateOf(com.music.spotui.di.Downloads.isDownloading(song.url)) }
    var downloadPct by remember { mutableStateOf(com.music.spotui.di.Downloads.downloadProgress(song.url)) }

    androidx.compose.runtime.LaunchedEffect(downloadingNow) {
        while (downloadingNow) {
            downloadPct = com.music.spotui.di.Downloads.downloadProgress(song.url)
            kotlinx.coroutines.delay(300)
        }
    }

    var showSavedIn by remember { mutableStateOf(false) }
    if (showSavedIn) {
        SavedInSheet(
            song = song,
            context = context,
            onDismiss = { showSavedIn = false; onDismiss() },
            onLikedChanged = { liked = it },
        )
        return
    }

    var showLocalPicker by remember { mutableStateOf(false) }
    if (showLocalPicker) {
        val localLists = com.music.spotui.data.preferences.LocalPlaylistsStore.getAll(context)
        var newPlaylistName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showLocalPicker = false },
            title = { Text("Add to Playlist", fontFamily = SFProDisplay, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    if (localLists.isEmpty()) {
                        Text("No playlists yet. Create one below.", fontFamily = SFProText, fontSize = 13.sp, color = Color.Gray)
                        Spacer(modifier = Modifier.height(6.dp))
                    } else {
                        localLists.forEach { pl ->
                            Text(
                                text = "${pl.name} (${pl.tracks.size})",
                                fontFamily = SFProText,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        com.music.spotui.data.preferences.LocalPlaylistsStore.addTrack(context, pl.id, song)
                                        android.widget.Toast.makeText(context, "Added to ${pl.name}", android.widget.Toast.LENGTH_SHORT).show()
                                        showLocalPicker = false
                                        onDismiss()
                                    }
                                    .padding(vertical = 10.dp),
                            )
                        }
                        HorizontalDivider(color = Color.Gray.copy(alpha = 0.25f))
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = newPlaylistName,
                        onValueChange = { newPlaylistName = it },
                        label = { Text("New playlist") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newPlaylistName.isNotBlank()) {
                            val created = com.music.spotui.data.preferences.LocalPlaylistsStore.create(context, newPlaylistName)
                            com.music.spotui.data.preferences.LocalPlaylistsStore.addTrack(context, created.id, song)
                            android.widget.Toast.makeText(context, "Added to ${created.name}", android.widget.Toast.LENGTH_SHORT).show()
                        }
                        showLocalPicker = false
                        onDismiss()
                    },
                ) { Text("Create & Add", color = AppleMusicRed, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showLocalPicker = false }) { Text("Cancel") }
            },
        )
    }

    val isDark = LocalAppleDark.current
    val sheetBg = if (isDark) Color(0xFF1C1C1E) else Color(0xFFF2F2F7)
    val groupBg = if (isDark) Color(0xFF2C2C2E) else Color(0xFFFFFFFF)
    val onBg = if (isDark) Color.White else Color.Black
    val secondary = if (isDark) Color(0xFF98989F) else Color(0xFF6C6C70)
    val dividerColor = if (isDark) Color(0xFF3A3A3C) else Color(0xFFE5E5EA)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBg,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(secondary.copy(alpha = 0.4f)),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 18.dp),
        ) {
            // ── Song header ──
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
            ) {
                GlideImage(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    model = song.coverUri,
                    contentScale = ContentScale.Crop,
                    contentDescription = song.title,
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = song.title,
                        color = onBg,
                        fontFamily = SFProDisplay,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = listOf(song.singer, song.album).filter { it.isNotBlank() }.joinToString(" — "),
                        color = secondary,
                        fontFamily = SFProText,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // ── 3-Tile Apple Music Quick Action Bar ──
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                QuickActionTile(
                    icon = if (liked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    label = if (liked) "Favorited" else "Favorite",
                    tint = if (liked) AppleMusicRed else onBg,
                    cardBg = groupBg,
                    modifier = Modifier.weight(1f),
                ) {
                    if (liked) removeLikedSongId(context, song.id.toString())
                    else addLikedSongId(context, song.id.toString())
                    liked = !liked
                    com.music.spotui.data.api.SpotifySync.setTrackSaved(context, song.spotifyTrackId, liked)
                }
                QuickActionTile(
                    icon = Icons.Default.Add,
                    label = "Playlist",
                    tint = onBg,
                    cardBg = groupBg,
                    modifier = Modifier.weight(1f),
                ) {
                    if (song.spotifyTrackId.isNotBlank()) showSavedIn = true
                    else showLocalPicker = true
                }
                QuickActionTile(
                    icon = if (downloaded) Icons.Default.CheckCircle else ImageVector.vectorResource(R.drawable.ic_download),
                    label = when {
                        downloaded -> "Saved"
                        downloadingNow -> if (downloadPct in 1..99) "$downloadPct%" else "Saving…"
                        else -> "Download"
                    },
                    tint = if (downloaded) AppleMusicRed else onBg,
                    cardBg = groupBg,
                    enabled = !downloadingNow,
                    modifier = Modifier.weight(1f),
                ) {
                    if (downloaded) {
                        com.music.spotui.data.preferences.removeDownload(context, song.id.toString())
                        downloaded = false
                    } else {
                        downloadingNow = true
                        com.music.spotui.di.Downloads.downloadSong(song, context) { ok ->
                            downloadingNow = false
                            downloaded = ok
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // ── Grouped Card 1: Queue actions ──
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(groupBg),
            ) {
                SongMenuRow(
                    icon = Icons.Default.PlayArrow,
                    label = "Play Next",
                    textColor = onBg,
                    iconTint = AppleMusicRed,
                    secondaryColor = secondary,
                ) {
                    playerViewModel.playNext(song)
                    onDismiss()
                }
                HorizontalDivider(color = dividerColor, thickness = 0.5.dp, modifier = Modifier.padding(start = 52.dp))
                SongMenuRow(
                    icon = Icons.AutoMirrored.Filled.List,
                    label = "Add to Queue",
                    textColor = onBg,
                    iconTint = onBg,
                    secondaryColor = secondary,
                ) {
                    playerViewModel.addToQueue(song)
                    onDismiss()
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // ── Grouped Card 2: Navigation & Export ──
            val artist = song.singer.substringBefore(",").trim()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(groupBg),
            ) {
                SongMenuRow(
                    icon = Icons.Default.Person,
                    label = "Go to Artist",
                    textColor = onBg,
                    iconTint = onBg,
                    secondaryColor = secondary,
                    enabled = artist.isNotBlank(),
                    trailingArrow = true,
                ) {
                    playerViewModel.goToArtist(song.spotifyTrackId, song.singer) { route ->
                        navController.navigate(route)
                    }
                    onDismiss()
                }
                HorizontalDivider(color = dividerColor, thickness = 0.5.dp, modifier = Modifier.padding(start = 52.dp))
                SongMenuRow(
                    icon = Icons.Default.Add,
                    label = "Go to Album",
                    textColor = onBg,
                    iconTint = onBg,
                    secondaryColor = secondary,
                    enabled = song.album.isNotBlank(),
                    trailingArrow = true,
                ) {
                    navController.navigate(albumRoute(song.album, song.singer))
                    onDismiss()
                }
                if (downloaded) {
                    HorizontalDivider(color = dividerColor, thickness = 0.5.dp, modifier = Modifier.padding(start = 52.dp))
                    SongMenuRow(
                        icon = ImageVector.vectorResource(R.drawable.ic_download),
                        label = "Export to Music",
                        textColor = onBg,
                        iconTint = AppleMusicRed,
                        secondaryColor = secondary,
                    ) {
                        onDismiss()
                        val app = context.applicationContext
                        CoroutineScope(Dispatchers.IO).launch {
                            val ok = com.music.spotui.data.preferences.exportDownload(app, song)
                            withContext(Dispatchers.Main) {
                                android.widget.Toast.makeText(
                                    app,
                                    if (ok) "Saved to Music/spotui" else "Export failed",
                                    android.widget.Toast.LENGTH_SHORT,
                                ).show()
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // ── Grouped Card 3: Share ──
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(groupBg),
            ) {
                SongMenuRow(
                    icon = Icons.Default.Share,
                    label = "Share Song",
                    textColor = onBg,
                    iconTint = onBg,
                    secondaryColor = secondary,
                ) {
                    val shareText = song.spotifyTrackId.takeIf { it.isNotBlank() }
                        ?.let { "https://open.spotify.com/track/$it" }
                        ?: "Listening to ${song.title} by ${song.singer}"
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, shareText)
                    }
                    context.startActivity(Intent.createChooser(send, "Share"))
                    onDismiss()
                }
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    tint: Color,
    cardBg: Color,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .height(68.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(cardBg)
            .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 6.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (enabled) tint else tint.copy(alpha = 0.4f),
            modifier = Modifier.size(22.dp),
        )
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = label,
            color = if (enabled) tint else tint.copy(alpha = 0.4f),
            fontFamily = SFProText,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
    }
}

@Composable
private fun SongMenuRow(
    icon: ImageVector,
    label: String,
    textColor: Color,
    iconTint: Color,
    secondaryColor: Color,
    enabled: Boolean = true,
    trailingArrow: Boolean = false,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (enabled) Modifier.clickable { onClick() } else Modifier)
            .padding(horizontal = 16.dp, vertical = 13.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (enabled) iconTint else secondaryColor.copy(alpha = 0.4f),
            modifier = Modifier.size(21.dp),
        )
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = label,
            color = if (enabled) textColor else secondaryColor.copy(alpha = 0.4f),
            fontFamily = SFProText,
            fontSize = 16.sp,
            fontWeight = FontWeight.Normal,
            modifier = Modifier.weight(1f),
        )
        if (trailingArrow) {
            Icon(
                imageVector = Icons.Default.KeyboardArrowRight,
                contentDescription = null,
                tint = secondaryColor.copy(alpha = 0.6f),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
