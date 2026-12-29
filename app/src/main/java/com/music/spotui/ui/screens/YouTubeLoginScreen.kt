package com.music.spotui.ui.screens

import android.annotation.SuppressLint
import android.webkit.CookieManager
import android.webkit.WebSettings
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.navigation.NavController
import com.metrolist.innertube.YouTube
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
    var loadError by remember { mutableStateOf<String?>(null) }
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
                    finishOnboarding(navController, Routes.MusicSource.route)
                }
                else -> navController.popBackStack()
            }
        }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(
            modifier = Modifier.fillMaxSize().statusBarsPadding().padding(top = 42.dp),
            factory = { ctx ->
                val cookies = CookieManager.getInstance().apply { setAcceptCookie(true) }
                WebView(ctx).apply {
                    webView = this
                    cookies.setAcceptThirdPartyCookies(this, true)
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.databaseEnabled = true
                    settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                    // Hide the "; wv" WebView marker so Google treats this
                    // page like mobile Chrome instead of an embedded WebView.
                    settings.userAgentString = settings.userAgentString
                        .replace("; wv", "")
                        .replace("Version/4.0 ", "")
                    webViewClient = object : WebViewClient() {
                        override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                            super.onPageStarted(view, url, favicon)
                            loadError = null
                            hasError = false
                            status = "Log in to YouTube Music"
                        }

                        override fun onReceivedError(
                            view: WebView?,
                            request: WebResourceRequest?,
                            error: WebResourceError?,
                        ) {
                            super.onReceivedError(view, request, error)
                            // Only main-page failures matter; subresources
                            // (images/ads) failing must not blank the login.
                            if (request?.isForMainFrame == true) {
                                loadError = error?.description?.toString()
                                    ?: "Page could not be loaded"
                                hasError = true
                                status = "Connection problem"
                            }
                        }
                    }
                    loadUrl(YOUTUBE_LOGIN_URL)
                }
            },
        )
        Box(
            Modifier.fillMaxWidth().statusBarsPadding().height(42.dp).background(Color.Black),
            contentAlignment = Alignment.Center,
        ) {
            Text(status, color = if (hasError) Color(0xFFFF5252) else Color(0xFFFF0033),
                fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp))
        }

        // Retry overlay instead of Android's default white
        // "Webpage not available" error page.
        if (loadError != null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .statusBarsPadding()
                    .padding(top = 42.dp, start = 24.dp, end = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = "Couldn’t load the login page",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "YouTube/Google connection reset hua. Internet ya VPN check karke Retry dabao.",
                    color = Color(0xFF98989F),
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = {
                        loadError = null
                        hasError = false
                        status = "Log in to YouTube Music"
                        webView?.clearCache(true)
                        webView?.loadUrl(YOUTUBE_LOGIN_URL)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFFA2D48),
                        contentColor = Color.White,
                    ),
                ) {
                    Text("Retry", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    BackHandler(enabled = webView?.canGoBack() == true) { webView?.goBack() }
}
