package com.music.spotui.ui.screens

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.CookieManager
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.music.spotui.R
import com.music.spotui.data.preferences.setDeezerArl
import com.music.spotui.data.preferences.setDeezerTier
import com.music.spotui.data.preferences.MusicSource
import com.music.spotui.data.preferences.setPrimaryMusicSource
import com.music.spotui.deezer.DeezerSession
import com.music.spotui.ui.navigation.Routes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean

private const val DEEZER_LOGIN_URL = "https://www.deezer.com/login"
private const val DEEZER_PURPLE = 0xFFA238FF

/**
 * Deezer login. Shows Deezer's own web login in a full-screen WebView and
 * watches for the `arl` cookie it sets on success. The ARL is the account token
 * the streaming layer ([DeezerSession]) authenticates with; once captured we
 * store it, detect the account tier, and return to Settings.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun DeezerLoginScreen(navController: NavController, next: String = "") {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var statusMessage by remember { mutableStateOf("Log in to Deezer") }
    var hasError by remember { mutableStateOf(false) }
    val captured = remember { AtomicBoolean(false) }

    // Poll for the arl cookie — it's set on .deezer.com the moment login succeeds.
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            if (captured.get()) continue
            val arl = extractDeezerCookie("arl")
            if (!arl.isNullOrBlank() && captured.compareAndSet(false, true)) {
                statusMessage = "Connecting…"
                setDeezerArl(context, arl)
                scope.launch(Dispatchers.IO) {
                    DeezerSession.setArl(arl)
                    DeezerSession.authorize()
                    val tier = when (DeezerSession.entitledQuality) {
                        DeezerSession.QUALITY_FLAC -> "Premium (FLAC)"
                        DeezerSession.QUALITY_MP3_320 -> "Premium (MP3 320)"
                        else -> "Free (MP3 128)"
                    }
                    setDeezerTier(context, tier)
                    setPrimaryMusicSource(context, MusicSource.DEEZER)
                    withContext(Dispatchers.Main) {
                        statusMessage = "Signed in — $tier"
                        delay(400)
                        when (next) {
                            "home" -> {
                                finishOnboarding(navController, Routes.MusicSource.route)
                            }
                            else -> navController.popBackStack()
                        }
                    }
                }
            }
        }
    }

    val bg = MaterialTheme.colorScheme.background
    val onBg = MaterialTheme.colorScheme.onBackground
    val secondary = MaterialTheme.colorScheme.onSurfaceVariant
    val divider = MaterialTheme.colorScheme.outlineVariant

    Box(modifier = Modifier.fillMaxSize().background(bg)) {
        AndroidView(
            modifier = Modifier.fillMaxSize().statusBarsPadding().padding(top = 64.dp),
            factory = { ctx ->
                val cookieManager = CookieManager.getInstance()
                cookieManager.setAcceptCookie(true)
                WebView(ctx).apply {
                    cookieManager.setAcceptThirdPartyCookies(this, true)
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.databaseEnabled = true
                    settings.loadWithOverviewMode = true
                    settings.useWideViewPort = true
                    settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                    webViewClient = object : WebViewClient() {
                        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {}
                        override fun onPageFinished(view: WebView?, url: String?) {}
                    }
                    loadUrl(DEEZER_LOGIN_URL)
                }
            },
        )

        Column(
            modifier = Modifier.fillMaxWidth().background(bg).statusBarsPadding(),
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
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Apple Music",
                        color = onBg,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                    )
                    Text(
                        text = statusMessage,
                        color = if (hasError) Color(0xFFFF3B30) else secondary,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                        maxLines = 1,
                    )
                }
            }
            HorizontalDivider(color = divider, thickness = 0.5.dp)
        }
    }
}

private fun extractDeezerCookie(name: String): String? {
    val all = CookieManager.getInstance().getCookie("https://www.deezer.com") ?: return null
    return all.split(";")
        .mapNotNull {
            val parts = it.trim().split("=", limit = 2)
            if (parts.size == 2) parts[0].trim() to parts[1].trim() else null
        }
        .firstOrNull { it.first == name && it.second.isNotBlank() }
        ?.second
}
