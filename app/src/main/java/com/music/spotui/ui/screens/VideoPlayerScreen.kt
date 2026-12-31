package com.music.spotui.ui.screens

import android.annotation.SuppressLint
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.bumptech.glide.integration.compose.ExperimentalGlideComposeApi
import com.bumptech.glide.integration.compose.GlideImage
import com.bumptech.glide.integration.compose.placeholder
import com.metrolist.innertube.YouTube
import com.metrolist.innertube.models.SongItem
import com.music.spotui.R
import com.music.spotui.data.entity.SongsModel
import com.music.spotui.di.SongPlayer
import com.music.spotui.ui.navigation.Routes
import com.music.spotui.ui.theme.AppleMusicRed
import com.music.spotui.ui.theme.SFProDisplay
import com.music.spotui.ui.theme.SFProText
import com.music.spotui.ui.viewmodel.PlayerViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Apple Music-style in-app Music Video Player.
 * Resolves real video IDs and related videos via :innertube (YouTube Music InnerTube)
 * and plays them in a clean embedded 16:9 HD player with an audio-only handoff button.
 */
@OptIn(ExperimentalGlideComposeApi::class)
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun VideoPlayerScreen(
    navController: NavController,
    query: String,
    title: String = "",
    subtitle: String = "",
) {
    val context = LocalContext.current
    val playerViewModel: PlayerViewModel = hiltViewModel()

    var videoItems by remember { mutableStateOf<List<SongItem>>(emptyList()) }
    var activeIndex by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var retryKey by remember { mutableIntStateOf(0) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    // Pause background audio when entering video player
    LaunchedEffect(Unit) {
        runCatching { SongPlayer.pause() }
    }

    // Properly destroy WebView when leaving screen so audio/video never leaks
    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                webViewRef?.stopLoading()
                webViewRef?.loadUrl("about:blank")
                webViewRef?.destroy()
            }
            webViewRef = null
        }
    }

    LaunchedEffect(query, retryKey) {
        isLoading = true
        errorMsg = null
        val q = query.ifBlank { "$title $subtitle official music video".trim() }
            .ifBlank { "latest official music video" }
        val results = withContext(Dispatchers.IO) {
            val videoSearch = YouTube.search(q, YouTube.SearchFilter.FILTER_VIDEO)
                .getOrNull()?.items?.filterIsInstance<SongItem>().orEmpty()
            if (videoSearch.isNotEmpty()) {
                videoSearch
            } else {
                YouTube.search(q, YouTube.SearchFilter.FILTER_SONG)
                    .getOrNull()?.items?.filterIsInstance<SongItem>().orEmpty()
            }
        }
        if (results.isEmpty()) {
            errorMsg = "Couldn't load a video for this track. Check your connection and try again."
        } else {
            videoItems = results
            activeIndex = 0
        }
        isLoading = false
    }

    val currentItem = videoItems.getOrNull(activeIndex)
    val displayTitle = currentItem?.title ?: title.ifBlank { "Music Video" }
    val displaySubtitle = currentItem?.artists?.joinToString(", ") { it.name }
        ?.takeIf { it.isNotBlank() }
        ?: subtitle.ifBlank { "Music Video · HD" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Minimal dark top bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.14f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { navController.popBackStack() },
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
            }

            Text(
                text = "Music Video",
                color = Color.White.copy(alpha = 0.85f),
                fontFamily = SFProDisplay,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
            )

            // Play Audio Only handoff button
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(AppleMusicRed)
                    .clickable {
                        val item = currentItem
                        val audioSong = SongsModel(
                            id = (item?.id ?: displayTitle).hashCode() and 0x7fffffff,
                            title = displayTitle,
                            album = "Music Video",
                            singer = displaySubtitle,
                            coverUri = item?.thumbnail.orEmpty(),
                            url = item?.id ?: SongPlayer.buildSpotifyPlayQuery("", displayTitle, displaySubtitle),
                        )
                        playerViewModel.updateQueue(listOf(audioSong))
                        playerViewModel.playSongAt(listOf(audioSong), 0, context)
                        navController.navigate(Routes.Player.route)
                    }
                    .padding(horizontal = 12.dp, vertical = 7.dp),
            ) {
                Text(
                    text = "Audio",
                    color = Color.White,
                    fontFamily = SFProText,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        // 16:9 Embedded HD Video Player
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(Color(0xFF0A0A0C)),
        ) {
            when {
                isLoading -> {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(
                            color = AppleMusicRed,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(32.dp),
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Loading video…",
                            color = Color.White.copy(alpha = 0.7f),
                            fontFamily = SFProText,
                            fontSize = 13.sp,
                        )
                    }
                }
                errorMsg != null -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 24.dp),
                    ) {
                        Text(
                            text = errorMsg.orEmpty(),
                            color = Color.White.copy(alpha = 0.8f),
                            fontFamily = SFProText,
                            fontSize = 14.sp,
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.16f))
                                .clickable { retryKey++ }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Retry",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Try Again",
                                color = Color.White,
                                fontFamily = SFProText,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
                currentItem != null -> {
                    val videoId = currentItem.id
                    val embedHtml = remember(videoId) {
                        """
                        <!DOCTYPE html>
                        <html>
                        <head>
                          <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">
                          <style>
                            html, body { margin: 0; padding: 0; width: 100%; height: 100%; background: #000; overflow: hidden; }
                            iframe { width: 100%; height: 100%; border: 0; }
                          </style>
                        </head>
                        <body>
                          <iframe
                            src="https://www.youtube-nocookie.com/embed/$videoId?autoplay=1&playsinline=1&rel=0&modestbranding=1&enablejsapi=1"
                            allow="autoplay; encrypted-media; fullscreen; picture-in-picture"
                            allowfullscreen>
                          </iframe>
                        </body>
                        </html>
                        """.trimIndent()
                    }
                    AndroidView(
                        factory = { ctx ->
                            WebView(ctx).apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                )
                                setBackgroundColor(android.graphics.Color.BLACK)
                                settings.apply {
                                    javaScriptEnabled = true
                                    domStorageEnabled = true
                                    mediaPlaybackRequiresUserGesture = false
                                    loadWithOverviewMode = true
                                    useWideViewPort = true
                                    mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                                }
                                webChromeClient = WebChromeClient()
                                webViewClient = object : WebViewClient() {
                                    override fun shouldOverrideUrlLoading(
                                        view: WebView?,
                                        request: WebResourceRequest?,
                                    ): Boolean {
                                        val url = request?.url?.toString().orEmpty()
                                        return !(url.contains("youtube") || url.contains("googlevideo") || url.startsWith("about:"))
                                    }
                                }
                                webViewRef = this
                            }
                        },
                        update = { view ->
                            if (view.tag != videoId) {
                                view.tag = videoId
                                view.loadDataWithBaseURL(
                                    "https://www.youtube-nocookie.com",
                                    embedHtml,
                                    "text/html",
                                    "UTF-8",
                                    null,
                                )
                            }
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }

        // Video metadata + Up Next list
        LazyColumn(
            contentPadding = PaddingValues(bottom = 32.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                ) {
                    Text(
                        text = displayTitle,
                        color = Color.White,
                        fontFamily = SFProDisplay,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.4).sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = displaySubtitle,
                        color = Color.White.copy(alpha = 0.65f),
                        fontFamily = SFProText,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Music Video · HD",
                        color = AppleMusicRed,
                        fontFamily = SFProText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                HorizontalDivider(
                    color = Color.White.copy(alpha = 0.12f),
                    thickness = 0.6.dp,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }

            if (videoItems.size > 1) {
                item {
                    Text(
                        text = "Up Next Videos",
                        color = Color.White,
                        fontFamily = SFProDisplay,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 10.dp),
                    )
                }

                itemsIndexed(videoItems, key = { idx, it -> "${it.id}_$idx" }) { idx, item ->
                    val isActive = idx == activeIndex
                    val artistLine = item.artists.joinToString(", ") { it.name }.ifBlank { "Music Video" }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (isActive) Color.White.copy(alpha = 0.08f) else Color.Transparent)
                            .clickable { activeIndex = idx }
                            .padding(horizontal = 20.dp, vertical = 9.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(104.dp)
                                .height(58.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF1C1C1E)),
                        ) {
                            GlideImage(
                                model = item.thumbnail,
                                contentDescription = item.title,
                                contentScale = ContentScale.Crop,
                                loading = placeholder(R.drawable.placeholder),
                                failure = placeholder(R.drawable.placeholder),
                                modifier = Modifier.fillMaxSize(),
                            )
                            if (isActive) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black.copy(alpha = 0.45f)),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = "Playing",
                                        tint = AppleMusicRed,
                                        modifier = Modifier.size(26.dp),
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                color = if (isActive) AppleMusicRed else Color.White,
                                fontFamily = SFProText,
                                fontSize = 15.sp,
                                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = artistLine,
                                color = Color.White.copy(alpha = 0.6f),
                                fontFamily = SFProText,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}
