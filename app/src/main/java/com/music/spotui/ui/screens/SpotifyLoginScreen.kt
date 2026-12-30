package com.music.spotui.ui.screens

import android.annotation.SuppressLint
import android.app.Activity
import android.graphics.Bitmap
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.navigation.NavController
import androidx.webkit.UserAgentMetadata
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.metrolist.spotify.Spotify
import com.metrolist.spotify.SpotifyAuth
import com.music.spotui.R
import com.music.spotui.data.api.Api
import com.music.spotui.data.api.SpotifySession
import com.music.spotui.data.api.SpotifyTokenProvider
import com.music.spotui.data.preferences.AppleAccountStore
import com.music.spotui.ui.navigation.Routes
import com.music.spotui.ui.theme.AppPalette
import com.music.spotui.ui.theme.SFProDisplay
import com.music.spotui.ui.theme.SFProText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import timber.log.Timber
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Apple Music-styled OAuth sheet for connecting the silent catalog/library backend.
 *
 * Key behaviors:
 * - Preserves WebView cookies/WebStorage across visits so saved Google IDs remain
 *   visible in the account chooser instead of forcing a blank re-login each time.
 * - Scopes layout CSS strictly to `accounts.spotify.com` / `open.spotify.com` so
 *   Google's own sign-in screen renders cleanly without overlapping logos/text.
 * - When launched from "Continue with Google", automatically triggers Google OAuth
 *   on the login page and pre-fills the selected Google email address.
 * - Audio playback and downloads always remain on YouTube/InnerTube + FLAC fallback.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun SpotifyLoginScreen(
    navController: NavController,
    initialGoogleEmail: String = "",
    autoGoogle: Boolean = false,
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var isProcessing by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf("") }
    var hasError by remember { mutableStateOf(false) }

    val pageReady = remember { AtomicBoolean(false) }
    val tokenFetchStarted = remember { AtomicBoolean(false) }
    val autoGoogleClicked = remember { AtomicBoolean(false) }
    val googleEmailPrefilled = remember { AtomicBoolean(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    // Detach off-screen playback WebView so it doesn't interfere with sign-in touches.
    LaunchedEffect(Unit) {
        com.music.spotui.di.SpotifyWebPlayer.detach()
    }

    val navigateToHome: () -> Unit = {
        com.music.spotui.di.SpotifyWebPlayer.attach(context as Activity)
        Api.clear()
        navController.navigate(Routes.Home.route) {
            popUpTo(0) { inclusive = true }
        }
    }

    // Poll for the session cookie set when OAuth completes.
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            if (tokenFetchStarted.get()) continue
            val spDc = extractCookie("sp_dc")
            if (!spDc.isNullOrBlank() && tokenFetchStarted.compareAndSet(false, true)) {
                finishLogin(
                    view = webViewRef,
                    activity = context as Activity,
                    scope = scope,
                    authProvider = if (autoGoogle) "google" else "music_account",
                    fallbackEmail = initialGoogleEmail,
                    setProcessing = { isProcessing = it },
                    setStatus = { statusMessage = it },
                    setError = { hasError = it },
                    tokenFetchStarted = tokenFetchStarted,
                    onSuccess = navigateToHome,
                )
            }
        }
    }

    val bg = MaterialTheme.colorScheme.background
    val onBg = MaterialTheme.colorScheme.onBackground
    val secondary = MaterialTheme.colorScheme.onSurfaceVariant
    val divider = MaterialTheme.colorScheme.outlineVariant

    Box(modifier = Modifier.fillMaxSize().background(bg)) {
        AndroidView(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(top = 69.dp)
                .imePadding(),
            factory = { ctx ->
                val cookieManager = CookieManager.getInstance()
                cookieManager.setAcceptCookie(true)
                // Only drop any stale/disconnected sp_dc session cookie when opening login.
                // NEVER wipe all cookies or WebStorage — Google keeps saved account IDs there!
                if (SpotifySession.spDc(ctx).isBlank()) {
                    cookieManager.setCookie("https://open.spotify.com", "sp_dc=; Max-Age=0; Path=/")
                    cookieManager.setCookie("https://accounts.spotify.com", "sp_dc=; Max-Age=0; Path=/")
                    cookieManager.flush()
                }

                WebView(ctx).apply {
                    webViewRef = this
                    layoutParams = android.view.ViewGroup.LayoutParams(
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                    cookieManager.setAcceptThirdPartyCookies(this, true)
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.databaseEnabled = true
                    settings.loadWithOverviewMode = true
                    settings.useWideViewPort = true
                    settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                    settings.javaScriptCanOpenWindowsAutomatically = true
                    settings.setSupportMultipleWindows(false)
                    settings.userAgentString = WebSettings.getDefaultUserAgent(ctx)
                        .replace("; wv", "")
                        .replace(Regex("""Version/\d+(\.\d+)* """), "")
                    hideWebViewIdentity(settings)

                    val xrwAtStart = WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)
                    if (xrwAtStart) {
                        WebViewCompat.addDocumentStartJavaScript(
                            this,
                            OVERRIDE_REQUESTED_WITH_JS,
                            setOf("https://accounts.spotify.com"),
                        )
                    }

                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?,
                        ): Boolean {
                            val url = request?.url?.toString().orEmpty()
                            if (url.startsWith("http://") || url.startsWith("https://")) {
                                return false
                            }
                            return true
                        }

                        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                            pageReady.set(false)
                            val safeUrl = url.orEmpty()
                            if (!xrwAtStart && safeUrl.contains("accounts.spotify.com")) {
                                view?.evaluateJavascript(OVERRIDE_REQUESTED_WITH_JS, null)
                            }
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            pageReady.set(true)
                            CookieManager.getInstance().flush()
                            val safeUrl = url.orEmpty()
                            when {
                                safeUrl.contains("accounts.spotify.com") -> {
                                    view?.let(::fixSpotifyLoginLayout)
                                    if (autoGoogle && autoGoogleClicked.compareAndSet(false, true)) {
                                        view?.postDelayed({
                                            view.evaluateJavascript(CLICK_GOOGLE_BUTTON_JS, null)
                                        }, 350)
                                    }
                                }
                                safeUrl.contains("open.spotify.com") -> {
                                    // Give CookieManager a beat to commit sp_dc; poll loop finishes sign-in.
                                    CookieManager.getInstance().flush()
                                }
                                safeUrl.contains("accounts.google.com") -> {
                                    // NEVER apply Spotify CSS overrides on Google's page (fixes overlapped logo/text).
                                    if (initialGoogleEmail.isNotBlank() && googleEmailPrefilled.compareAndSet(false, true)) {
                                        val quotedEmail = JSONObject.quote(initialGoogleEmail.trim())
                                        view?.postDelayed({
                                            view.evaluateJavascript(buildPrefillGoogleEmailJs(quotedEmail), null)
                                        }, 450)
                                    }
                                }
                            }
                        }
                    }
                    loadUrl(SpotifyAuth.LOGIN_URL)
                }
            },
        )

        // Apple Music Account sheet header chrome (zero third-party branding).
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(bg)
                .statusBarsPadding(),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .padding(top = 8.dp)
                    .align(Alignment.CenterHorizontally)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(secondary.copy(alpha = 0.3f)),
            ) {}
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .padding(horizontal = 16.dp),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.logo),
                    contentDescription = "Apple Music",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(9.dp)),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Apple Music Account",
                        color = onBg,
                        fontFamily = SFProDisplay,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        letterSpacing = (-0.3).sp,
                    )
                    Text(
                        text = when {
                            isProcessing -> statusMessage.ifBlank { "Connecting account…" }
                            autoGoogle && initialGoogleEmail.isNotBlank() -> "Continue with $initialGoogleEmail"
                            autoGoogle -> "Continue with Google"
                            else -> "Secure catalog & library sign-in"
                        },
                        color = if (hasError) Color(0xFFFF3B30) else secondary,
                        fontFamily = SFProText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (isProcessing) {
                    CircularProgressIndicator(
                        color = AppPalette,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(22.dp),
                    )
                } else {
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
                            tint = AppPalette,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
            HorizontalDivider(color = divider, thickness = 0.5.dp)
        }
    }
}

private fun hideWebViewIdentity(settings: WebSettings) {
    if (WebViewFeature.isFeatureSupported(WebViewFeature.REQUESTED_WITH_HEADER_ALLOW_LIST)) {
        WebSettingsCompat.setRequestedWithHeaderOriginAllowList(settings, emptySet())
    }
    if (WebViewFeature.isFeatureSupported(WebViewFeature.USER_AGENT_METADATA)) {
        val chrome = Regex("Chrome/([0-9.]+)").find(settings.userAgentString)?.groupValues?.get(1) ?: "131.0.0.0"
        val brands = listOf("Chromium", "Google Chrome").map {
            UserAgentMetadata.BrandVersion.Builder()
                .setBrand(it).setMajorVersion(chrome.substringBefore('.')).setFullVersion(chrome).build()
        }
        WebSettingsCompat.setUserAgentMetadata(
            settings,
            UserAgentMetadata.Builder()
                .setBrandVersionList(brands).setFullVersion(chrome).setPlatform("Android")
                .setPlatformVersion(android.os.Build.VERSION.RELEASE).setArchitecture("arm")
                .setBitness(64).setMobile(true).setModel(android.os.Build.MODEL).setWow64(false)
                .build(),
        )
    }
}

private val OVERRIDE_REQUESTED_WITH_JS = """
    (function(){
      if (window.__spotuiXrw) return; window.__spotuiXrw = true;
      var H = 'X-Requested-With', V = 'XMLHttpRequest';
      function same(u){ try { return new URL(u, location.href).origin === location.origin; } catch(e) { return false; } }
      var f = window.fetch;
      window.fetch = function(input, init){
        var url = typeof input === 'string' ? input : (input && input.url) || String(input);
        if (same(url)) {
          init = Object.assign({}, init);
          var h = new Headers(init.headers || (input instanceof Request ? input.headers : undefined));
          if (!h.has(H)) h.set(H, V);
          init.headers = h;
        }
        return f.call(this, input, init);
      };
      var open = XMLHttpRequest.prototype.open, send = XMLHttpRequest.prototype.send;
      XMLHttpRequest.prototype.open = function(m, u){ this.__spotuiSame = same(u); return open.apply(this, arguments); };
      XMLHttpRequest.prototype.send = function(){
        if (this.__spotuiSame) try { this.setRequestHeader(H, V); } catch(e) {}
        return send.apply(this, arguments);
      };
    })();
""".trimIndent()

private val CLICK_GOOGLE_BUTTON_JS = """
    (function(){
      var tries = 0;
      var timer = setInterval(function(){
        tries++;
        var btn = document.querySelector('[data-testid="google-login"]')
          || document.querySelector('a[href*="google"]')
          || Array.prototype.find.call(document.querySelectorAll('button, a'), function(el){
               return /continue with google|sign in with google/i.test((el.innerText || '').trim());
             });
        if (btn) {
          clearInterval(timer);
          btn.click();
        } else if (tries >= 15) {
          clearInterval(timer);
        }
      }, 300);
    })();
""".trimIndent()

private fun buildPrefillGoogleEmailJs(quotedEmail: String): String = """
    (function(){
      var email = $quotedEmail;
      if (!email) return;
      var input = document.querySelector('input#identifierId') || document.querySelector('input[type="email"]');
      if (input && !input.value) {
        var setter = Object.getOwnPropertyDescriptor(window.HTMLInputElement.prototype, 'value').set;
        if (setter) setter.call(input, email); else input.value = email;
        input.dispatchEvent(new Event('input', { bubbles: true }));
        input.dispatchEvent(new Event('change', { bubbles: true }));
      }
    })();
""".trimIndent()

private fun fixSpotifyLoginLayout(webView: WebView) {
    webView.post {
        val viewportHeight = webView.height.coerceAtLeast(1)
        webView.evaluateJavascript(
            """
            (function(){
              if (location.hostname.indexOf('spotify.com') === -1) return;
              var style = document.getElementById('spotui-login-layout-fix');
              if (!style) {
                style = document.createElement('style');
                style.id = 'spotui-login-layout-fix';
                document.head.appendChild(style);
              }
              style.textContent = 'html,body,#__next{min-height:${viewportHeight}px!important;}' +
                'main{min-height:${viewportHeight}px!important;overflow:auto!important;}';
            })();
            """.trimIndent(),
            null,
        )
    }
}

private fun extractCookie(name: String): String? {
    val allCookies = CookieManager.getInstance().getCookie("https://open.spotify.com") ?: return null
    return allCookies.split(";")
        .mapNotNull {
            val parts = it.trim().split("=", limit = 2)
            if (parts.size == 2) parts[0].trim() to parts[1].trim() else null
        }
        .firstOrNull { it.first == name && it.second.isNotBlank() }
        ?.second
}

private fun finishLogin(
    view: WebView?,
    activity: Activity,
    scope: kotlinx.coroutines.CoroutineScope,
    authProvider: String,
    fallbackEmail: String,
    setProcessing: (Boolean) -> Unit,
    setStatus: (String) -> Unit,
    setError: (Boolean) -> Unit,
    tokenFetchStarted: AtomicBoolean,
    onSuccess: () -> Unit,
) {
    val spDc = extractCookie("sp_dc")
    if (spDc.isNullOrBlank()) {
        setProcessing(true)
        setError(true)
        setStatus("Couldn't read sign-in session. Please try again.")
        tokenFetchStarted.set(false)
        return
    }

    setProcessing(true)
    setError(false)
    setStatus("Connecting Apple Music Account…")
    view?.stopLoading()
    view?.loadUrl("about:blank")

    scope.launch(Dispatchers.IO) {
        SpotifySession.setSpDc(activity, spDc)
        repeat(3) { attempt ->
            if (SpotifyTokenProvider.ensureToken(activity, force = true)) {
                // Populate the local Apple Account profile silently with the connected account info.
                val me = runCatching { Spotify.me().getOrNull() }.getOrNull()
                val current = AppleAccountStore.getAccount(activity)
                AppleAccountStore.signIn(
                    context = activity,
                    name = me?.displayName?.takeIf { it.isNotBlank() } ?: current.name.ifBlank { "Apple Music Listener" },
                    email = me?.email?.takeIf { it.isNotBlank() }
                        ?: fallbackEmail.ifBlank { current.email.ifBlank { "listener@icloud.com" } },
                    plan = current.plan.ifBlank { AppleAccountStore.plans.first() },
                    avatarColorHex = current.avatarColorHex,
                    authProvider = authProvider,
                )
                withContext(Dispatchers.Main) { setStatus("Connected!") }
                delay(250)
                withContext(Dispatchers.Main) { onSuccess() }
                return@launch
            }
            Timber.e("Music account token fetch failed (attempt ${attempt + 1})")
            if (attempt < 2) delay(800)
        }
        withContext(Dispatchers.Main) {
            setStatus("Sign-in failed. Check your connection and try again.")
            setError(true)
        }
        tokenFetchStarted.set(false)
    }
}
