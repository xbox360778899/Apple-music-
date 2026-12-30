package com.music.spotui.ui.screens

import android.annotation.SuppressLint
import android.webkit.CookieManager
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.navigation.NavController
import com.metrolist.innertube.YouTube
import com.music.spotui.R
import com.music.spotui.data.preferences.MusicSource
import com.music.spotui.data.preferences.setPrimaryMusicSource
import com.music.spotui.data.preferences.setYoutubeLogin
import com.music.spotui.ui.navigation.Routes
import kotlinx.coroutines.delay
import java.util.concurrent.atomic.AtomicBoolean

private const val YOUTUBE_LOGIN_URL =
    "https://accounts.google.com/ServiceLogin?ltmpl=music&service=youtube&passive=true&continue=https%3A%2F%2Fmusic.youtube.com%2F"

/** Meld-style Google login: captures and validates cookie, visitor id and data-sync id together. */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YouTubeLoginScreen(navController: NavController, next: String = "") {
    val context = LocalContext.current
    var webView by remember { mutableStateOf<WebView?>(null) }
    var status by remember { mutableStateOf("Log in to YouTube Music") }
    var hasError by remember { mutableStateOf(false) }
    val validating = remember { AtomicBoolean(false) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(750)
            if (validating.get()) continue
            if (webView?.url?.startsWith("https://music.youtube.com") != true) continue
            val cookie = CookieManager.getInstance().getCookie("https://music.youtube.com").orEmpty()
            val hasSapisid = cookie.split(';').any { it.substringBefore('=').trim() == "SAPISID" }
            if (!hasSapisid) continue
            if (!validating.compareAndSet(false, true)) continue

            status = "Connecting YouTube Music…"
            hasError = false
            YouTube.cookie = cookie
            YouTube.dataSyncId = null
            val visitorData = YouTube.visitorData().getOrNull()
            YouTube.visitorData = visitorData
            setYoutubeLogin(context, cookie, visitorData.orEmpty())
            YouTube.useLoginForBrowse = true
            setPrimaryMusicSource(context, MusicSource.YOUTUBE_MUSIC)
            status = "YouTube Music connected"
            delay(350)
            when (next) {
                "home" -> {
                    com.music.spotui.data.preferences.AppleAccountStore.signIn(
                        context = context,
                        name = "YouTube Music Listener",
                        email = "Connected via YouTube Music",
                        authProvider = "youtube_music",
                    )
                    navController.navigate(Routes.Home.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
                else -> navController.popBackStack()
            }
        }
    }

    val bg = MaterialTheme.colorScheme.background
    val onBg = MaterialTheme.colorScheme.onBackground
    val secondary = MaterialTheme.colorScheme.onSurfaceVariant
    val divider = MaterialTheme.colorScheme.outlineVariant

    Box(Modifier.fillMaxSize().background(bg)) {
        AndroidView(
            modifier = Modifier.fillMaxSize().statusBarsPadding().padding(top = 64.dp),
            factory = { ctx ->
                val cookies = CookieManager.getInstance().apply { setAcceptCookie(true) }
                WebView(ctx).apply {
                    webView = this
                    cookies.setAcceptThirdPartyCookies(this, true)
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.databaseEnabled = true
                    settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                    webViewClient = WebViewClient()
                    loadUrl(YOUTUBE_LOGIN_URL)
                }
            },
        )
        Column(
            Modifier.fillMaxWidth().background(bg).statusBarsPadding(),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 16.dp),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.logo),
                    contentDescription = "Apple Music",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)),
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Apple Music",
                        color = onBg,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = status,
                        color = if (hasError) Color(0xFFFF3B30) else secondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                    )
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { navController.popBackStack() },
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = com.music.spotui.ui.theme.AppleMusicRed,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            HorizontalDivider(color = divider, thickness = 0.5.dp)
        }
    }

    BackHandler(enabled = webView?.canGoBack() == true) { webView?.goBack() }
}
