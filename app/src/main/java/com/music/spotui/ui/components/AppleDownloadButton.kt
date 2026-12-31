package com.music.spotui.ui.components

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.music.spotui.R
import com.music.spotui.data.entity.SongsModel
import com.music.spotui.data.preferences.isDownloaded
import com.music.spotui.di.Downloads
import com.music.spotui.ui.theme.AppleMusicRed
import kotlinx.coroutines.delay

/**
 * Authentic iOS Apple Music per-track download process button:
 * - Idle: clean #FA2D48 arrow-down circle
 * - Downloading: live circular progress ring (0..100%) with centered stop square
 * - Downloaded: solid #FA2D48 circle with white checkmark
 */
@Composable
fun AppleDownloadButton(
    song: SongsModel,
    context: Context,
    modifier: Modifier = Modifier,
    size: Dp = 26.dp,
    tint: Color = AppleMusicRed,
) {
    var downloaded by remember(song.id) {
        mutableStateOf(isDownloaded(context, song.id.toString()))
    }
    var downloading by remember(song.url) {
        mutableStateOf(Downloads.isDownloading(song.url))
    }
    var progress by remember(song.url) {
        mutableIntStateOf(Downloads.downloadProgress(song.url).coerceAtLeast(0))
    }

    LaunchedEffect(song.id, song.url) {
        while (true) {
            val active = Downloads.isDownloading(song.url)
            val saved = isDownloaded(context, song.id.toString())
            val pct = Downloads.downloadProgress(song.url).coerceAtLeast(0)
            downloading = active
            downloaded = saved
            progress = pct
            if (active) delay(200) else delay(1200)
        }
    }

    val trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size + 8.dp)
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {
                when {
                    downloaded -> Unit
                    downloading -> {
                        // Already downloading; tapping lets user know via toast if desired
                    }
                    else -> {
                        downloading = true
                        progress = 0
                        Downloads.downloadSong(song, context) { ok ->
                            downloading = false
                            downloaded = ok || isDownloaded(context, song.id.toString())
                            progress = if (ok) 100 else 0
                        }
                    }
                }
            },
    ) {
        when {
            downloading -> {
                if (progress > 0) {
                    CircularProgressIndicator(
                        progress = { (progress / 100f).coerceIn(0f, 1f) },
                        color = tint,
                        trackColor = trackColor,
                        strokeWidth = 2.2.dp,
                        strokeCap = StrokeCap.Round,
                        modifier = Modifier.size(size - 2.dp),
                    )
                } else {
                    CircularProgressIndicator(
                        color = tint,
                        trackColor = trackColor,
                        strokeWidth = 2.2.dp,
                        modifier = Modifier.size(size - 2.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(size * 0.28f)
                        .clip(RoundedCornerShape(2.dp))
                        .background(tint),
                )
            }
            downloaded -> {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(size - 4.dp)
                        .clip(CircleShape)
                        .background(tint),
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Downloaded",
                        tint = Color.White,
                        modifier = Modifier.size(size * 0.56f),
                    )
                }
            }
            else -> {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(size - 2.dp)
                        .clip(CircleShape)
                        .background(tint.copy(alpha = 0.12f)),
                ) {
                    Icon(
                        imageVector = ImageVector.vectorResource(R.drawable.ic_download),
                        contentDescription = "Download ${song.title}",
                        tint = tint,
                        modifier = Modifier.size(size * 0.58f),
                    )
                }
            }
        }
    }
}

/**
 * Authentic iOS Apple Music collection/header download button for Albums, Playlists,
 * and Liked Songs. Shows live aggregate circular progress while any track in [songs]
 * is downloading, a solid checkmark circle once all are saved, or an arrow-down badge.
 */
@Composable
fun AppleBatchDownloadButton(
    songs: List<SongsModel>,
    context: Context,
    onRequestDownloadAll: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 34.dp,
    containerColor: Color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
    tint: Color = AppleMusicRed,
) {
    var allDone by remember(songs) {
        mutableStateOf(songs.isNotEmpty() && Downloads.allDownloaded(songs, context))
    }
    var anyActive by remember(songs) { mutableStateOf(false) }
    var overallProgress by remember(songs) { mutableIntStateOf(0) }

    LaunchedEffect(songs) {
        if (songs.isEmpty()) {
            allDone = false
            anyActive = false
            overallProgress = 0
            return@LaunchedEffect
        }
        while (true) {
            val savedCount = songs.count { isDownloaded(context, it.id.toString()) }
            var activeCount = 0
            var activeFrac = 0f
            songs.forEach { s ->
                if (Downloads.isDownloading(s.url)) {
                    activeCount++
                    activeFrac += (Downloads.downloadProgress(s.url).coerceIn(0, 100)) / 100f
                }
            }
            allDone = savedCount == songs.size
            anyActive = activeCount > 0
            overallProgress = (((savedCount + activeFrac) / songs.size) * 100f).toInt().coerceIn(0, 100)
            if (anyActive) delay(250) else delay(1200)
        }
    }

    val trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
    val ringSize = size * 0.58f
    val iconSize = size * 0.48f

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(containerColor)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {
                if (!allDone && !anyActive && songs.isNotEmpty()) {
                    onRequestDownloadAll()
                }
            },
    ) {
        when {
            anyActive -> {
                CircularProgressIndicator(
                    progress = { (overallProgress / 100f).coerceIn(0.05f, 1f) },
                    color = tint,
                    trackColor = trackColor,
                    strokeWidth = 2.4.dp,
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier.size(ringSize),
                )
                Box(
                    modifier = Modifier
                        .size(ringSize * 0.28f)
                        .clip(RoundedCornerShape(1.5.dp))
                        .background(tint),
                )
            }
            allDone -> {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(ringSize)
                        .clip(CircleShape)
                        .background(tint),
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "All downloaded",
                        tint = Color.White,
                        modifier = Modifier.size(ringSize * 0.62f),
                    )
                }
            }
            else -> {
                Icon(
                    imageVector = ImageVector.vectorResource(R.drawable.ic_download),
                    contentDescription = "Download all",
                    tint = tint,
                    modifier = Modifier.size(iconSize),
                )
            }
        }
    }
}
