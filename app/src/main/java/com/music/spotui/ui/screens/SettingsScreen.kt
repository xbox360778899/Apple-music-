package com.music.spotui.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.music.spotui.data.preferences.AppleAccountStore
import com.music.spotui.data.preferences.CROSSFADE_MAX_MS
import com.music.spotui.data.preferences.MusicSource
import com.music.spotui.data.preferences.StreamQuality
import com.music.spotui.data.preferences.getCellularQuality
import com.music.spotui.data.preferences.getCrossfadeMs
import com.music.spotui.data.preferences.getDownloadQuality
import com.music.spotui.data.preferences.getLyricTranslateLang
import com.music.spotui.data.preferences.getPrimaryMusicSource
import com.music.spotui.data.preferences.getWifiQuality
import com.music.spotui.data.preferences.isVideoFallbackEnabled
import com.music.spotui.data.preferences.isYoutubeLoggedIn
import com.music.spotui.data.preferences.setCellularQuality
import com.music.spotui.data.preferences.setCrossfadeMs
import com.music.spotui.data.preferences.setDownloadQuality
import com.music.spotui.data.preferences.setLyricTranslateLang
import com.music.spotui.data.preferences.setPrimaryMusicSource
import com.music.spotui.data.preferences.setVideoFallbackEnabled
import com.music.spotui.data.preferences.setWifiQuality
import com.music.spotui.ui.components.AppleBackCircleButton
import com.music.spotui.ui.components.AppleOverflowMenuButton
import com.music.spotui.ui.navigation.Routes
import com.music.spotui.ui.theme.AppleMusicRed
import com.music.spotui.ui.theme.AppleThemeController
import com.music.spotui.ui.theme.AppleThemeMode
import com.music.spotui.ui.theme.LocalAppleDark
import com.music.spotui.ui.theme.SFProDisplay
import com.music.spotui.ui.theme.SFProText
import java.util.Locale

private val IosSystemBlue = Color(0xFF007AFF)
private const val SETTINGS_PREFS = "apple_ui_settings"
private const val KEY_INCREASE_CONTRAST = "increase_contrast"
private const val KEY_AUTO_DIAGNOSTICS = "auto_diagnostics"

private val translateLanguages by lazy {
    Locale.getISOLanguages()
        .map { it to Locale.forLanguageTag(it).getDisplayLanguage(Locale.getDefault()) }
        .filter { it.second.isNotBlank() }
        .sortedBy { it.second }
}

/**
 * 1:1 iOS 2026 Apple Music Settings screen:
 * Circular frosted back button + centered "Settings" title, grouped inset card rows,
 * DISPLAY OPTIONS, DIAGNOSTICS (blue iOS toggle), ABOUT (Get Support ↗),
 * full Playback & Audio Engine controls preserved below, and authentic footer.
 */
@Composable
fun SettingsScreen(navController: NavController) {
    val context = LocalContext.current
    val uiPrefs = remember { context.getSharedPreferences(SETTINGS_PREFS, Context.MODE_PRIVATE) }

    var increaseContrast by remember { mutableStateOf(uiPrefs.getBoolean(KEY_INCREASE_CONTRAST, false)) }
    var autoDiagnostics by remember { mutableStateOf(uiPrefs.getBoolean(KEY_AUTO_DIAGNOSTICS, true)) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showLyricsPicker by remember { mutableStateOf(false) }
    var showPlaybackControls by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var infoDialog by remember { mutableStateOf<Pair<String, String>?>(null) }

    var wifiQ by remember { mutableStateOf(getWifiQuality(context)) }
    var cellQ by remember { mutableStateOf(getCellularQuality(context)) }
    var dlQ by remember { mutableStateOf(getDownloadQuality(context)) }
    var crossfadeMs by remember { mutableStateOf(getCrossfadeMs(context).toFloat()) }
    var videoFallback by remember { mutableStateOf(isVideoFallbackEnabled(context)) }
    var selectedLanguage by remember { mutableStateOf(getLyricTranslateLang(context)) }
    var languageQuery by remember { mutableStateOf("") }

    val deezerConnected = com.music.spotui.data.preferences.getDeezerArl(context) != null
    val deezerTier = com.music.spotui.data.preferences.getDeezerTier(context)
    val youtubeConnected = isYoutubeLoggedIn(context)
    var primarySource by remember {
        mutableStateOf(getPrimaryMusicSource(context) ?: MusicSource.YOUTUBE_MUSIC)
    }
    val appleAccount = AppleAccountStore.getAccount(context)
    val isSignedIn = AppleAccountStore.isSignedIn(context)

    val isDark = LocalAppleDark.current
    val canvasBg = if (isDark) Color(0xFF000000) else Color(0xFFF2F2F7)
    val cardBg = if (isDark) Color(0xFF1C1C1E) else Color(0xFFFFFFFF)
    val onBg = if (isDark) Color.White else Color(0xFF000000)
    val secondary = Color(0xFF8E8E93)
    val dividerColor = if (isDark) Color(0xFF2C2C2E) else Color(0xFFE5E5EA)

    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            containerColor = if (isDark) Color(0xFF1C1C1E) else Color.White,
            title = {
                Text("Theme", fontFamily = SFProDisplay, fontWeight = FontWeight.Bold, color = onBg)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    AppleThemeMode.entries.forEach { mode ->
                        val isSel = mode == AppleThemeController.mode
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    AppleThemeController.setMode(context, mode)
                                    showThemeDialog = false
                                }
                                .padding(horizontal = 10.dp, vertical = 12.dp),
                        ) {
                            Text(
                                text = mode.label,
                                color = onBg,
                                fontFamily = SFProText,
                                fontSize = 16.sp,
                                modifier = Modifier.weight(1f),
                            )
                            if (isSel) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Selected",
                                    tint = IosSystemBlue,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showThemeDialog = false }) {
                    Text("Done", color = IosSystemBlue, fontFamily = SFProText, fontWeight = FontWeight.SemiBold)
                }
            },
        )
    }

    infoDialog?.let { (title, body) ->
        AlertDialog(
            onDismissRequest = { infoDialog = null },
            containerColor = if (isDark) Color(0xFF1C1C1E) else Color.White,
            title = {
                Text(title, fontFamily = SFProDisplay, fontWeight = FontWeight.Bold, color = onBg)
            },
            text = {
                Text(body, fontFamily = SFProText, fontSize = 14.sp, lineHeight = 20.sp, color = secondary)
            },
            confirmButton = {
                TextButton(onClick = { infoDialog = null }) {
                    Text("OK", color = IosSystemBlue, fontFamily = SFProText, fontWeight = FontWeight.SemiBold)
                }
            },
        )
    }

    Scaffold(
        containerColor = canvasBg,
        topBar = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(canvasBg)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                AppleBackCircleButton(onClick = { navController.popBackStack() })
                Text(
                    text = "Settings",
                    color = onBg,
                    fontFamily = SFProDisplay,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
                Box {
                    AppleOverflowMenuButton(onClick = { showMenu = true })
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                        modifier = Modifier.background(cardBg),
                    ) {
                        DropdownMenuItem(
                            text = { Text("Playback & Audio Engine", color = onBg, fontFamily = SFProText) },
                            onClick = {
                                showMenu = false
                                showPlaybackControls = !showPlaybackControls
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Downloads", color = onBg, fontFamily = SFProText) },
                            onClick = {
                                showMenu = false
                                navController.navigate(Routes.Downloads.route)
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Account Profile", color = onBg, fontFamily = SFProText) },
                            onClick = {
                                showMenu = false
                                navController.navigate(Routes.Profile.route)
                            },
                        )
                    }
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(canvasBg)
                .padding(padding)
                .consumeWindowInsets(padding)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 44.dp),
        ) {
            Spacer(Modifier.height(6.dp))

            // Top Sign In grouped card
            GroupedInsetCard(cardBg = cardBg) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (isSignedIn) navController.navigate(Routes.Profile.route)
                            else navController.navigate(Routes.AppleLogin.route)
                        }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Text(
                        text = if (isSignedIn && appleAccount.name.isNotBlank()) appleAccount.name else "Sign In",
                        color = if (isSignedIn) onBg else AppleMusicRed,
                        fontFamily = SFProText,
                        fontSize = 17.sp,
                        fontWeight = if (isSignedIn) FontWeight.Medium else FontWeight.Normal,
                        modifier = Modifier.weight(1f),
                    )
                    if (isSignedIn && appleAccount.email.isNotBlank()) {
                        Text(
                            text = appleAccount.email,
                            color = secondary,
                            fontFamily = SFProText,
                            fontSize = 13.sp,
                            maxLines = 1,
                            modifier = Modifier.padding(end = 6.dp),
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = secondary.copy(alpha = 0.65f),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            // DISPLAY OPTIONS
            IosSectionHeader("DISPLAY OPTIONS")
            GroupedInsetCard(cardBg = cardBg) {
                IosSettingsRow(
                    title = "Theme",
                    subtitle = AppleThemeController.mode.label,
                    onBg = onBg,
                    secondary = secondary,
                    onClick = { showThemeDialog = true },
                )
                IosRowDivider(dividerColor)
                IosSettingsRow(
                    title = "Motion",
                    subtitle = "Manage how animations are displayed.",
                    onBg = onBg,
                    secondary = secondary,
                    onClick = {
                        infoDialog = "Motion" to "Smooth transitions and animated artwork are enabled automatically based on your device preferences."
                    },
                )
                IosRowDivider(dividerColor)
                IosSettingsRow(
                    title = "Lyrics",
                    subtitle = if (selectedLanguage.isBlank()) "Larger Text: Pronunciation"
                    else "Translate to: ${translateLanguages.firstOrNull { it.first == selectedLanguage }?.second ?: selectedLanguage}",
                    onBg = onBg,
                    secondary = secondary,
                    onClick = { showLyricsPicker = !showLyricsPicker },
                )
                if (showLyricsPicker) {
                    val languageMatches = remember(languageQuery) {
                        val query = languageQuery.trim()
                        if (query.isBlank()) emptyList()
                        else translateLanguages.filter { (code, name) ->
                            code.contains(query, true) || name.contains(query, true)
                        }.take(6)
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                    ) {
                        OutlinedTextField(
                            value = languageQuery,
                            onValueChange = {
                                languageQuery = it
                                if (it.isBlank()) {
                                    selectedLanguage = ""
                                    setLyricTranslateLang(context, "")
                                }
                            },
                            singleLine = true,
                            label = { Text("Translate lyrics to", color = secondary) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = onBg,
                                unfocusedTextColor = onBg,
                                cursorColor = AppleMusicRed,
                                focusedBorderColor = AppleMusicRed,
                                unfocusedBorderColor = dividerColor,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        languageMatches.forEach { (code, name) ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedLanguage = code
                                        setLyricTranslateLang(context, code)
                                        languageQuery = ""
                                    }
                                    .padding(vertical = 10.dp),
                            ) {
                                Text(name, color = onBg, fontFamily = SFProText, fontSize = 15.sp, modifier = Modifier.weight(1f))
                                Text(code, color = IosSystemBlue, fontFamily = SFProText, fontSize = 13.sp)
                            }
                        }
                    }
                }
                IosRowDivider(dividerColor)
                IosToggleRow(
                    title = "Increase Contrast",
                    subtitle = "Increase color contrast between app foreground and background colors.",
                    checked = increaseContrast,
                    onBg = onBg,
                    secondary = secondary,
                    trackColor = IosSystemBlue,
                    isDark = isDark,
                    onCheckedChange = {
                        increaseContrast = it
                        uiPrefs.edit().putBoolean(KEY_INCREASE_CONTRAST, it).apply()
                    },
                )
            }

            // DIAGNOSTICS
            IosSectionHeader("DIAGNOSTICS")
            GroupedInsetCard(cardBg = cardBg) {
                IosToggleRow(
                    title = "Automatically Send",
                    subtitle = null,
                    checked = autoDiagnostics,
                    onBg = onBg,
                    secondary = secondary,
                    trackColor = IosSystemBlue,
                    isDark = isDark,
                    onCheckedChange = {
                        autoDiagnostics = it
                        uiPrefs.edit().putBoolean(KEY_AUTO_DIAGNOSTICS, it).apply()
                    },
                )
                IosRowDivider(dividerColor)
                IosSettingsRow(
                    title = "About Diagnostics & Privacy",
                    subtitle = null,
                    onBg = onBg,
                    secondary = secondary,
                    onClick = {
                        infoDialog = "Diagnostics & Privacy" to "Anonymous crash and playback performance data helps improve stability and audio quality."
                    },
                )
            }

            // ABOUT
            IosSectionHeader("ABOUT")
            GroupedInsetCard(cardBg = cardBg) {
                IosSettingsRow(
                    title = "About Apple Music & Privacy",
                    subtitle = null,
                    onBg = onBg,
                    secondary = secondary,
                    onClick = {
                        infoDialog = "About Apple Music & Privacy" to "Your library, downloads, and playback preferences stay private on your device."
                    },
                )
                IosRowDivider(dividerColor)
                IosSettingsRow(
                    title = "Apple Music Terms & Conditions",
                    subtitle = null,
                    onBg = onBg,
                    secondary = secondary,
                    onClick = {
                        infoDialog = "Terms & Conditions" to "Personal media playback and offline lossless downloads are unlocked with no trial restrictions."
                    },
                )
                IosRowDivider(dividerColor)
                IosSettingsRow(
                    title = "Acknowledgments",
                    subtitle = null,
                    onBg = onBg,
                    secondary = secondary,
                    onClick = {
                        infoDialog = "Acknowledgments" to "Built with Jetpack Compose, Media3 ExoPlayer, and open-source audio libraries."
                    },
                )
                IosRowDivider(dividerColor)
                IosSettingsRow(
                    title = "Provide Feedback",
                    subtitle = null,
                    onBg = onBg,
                    secondary = secondary,
                    onClick = {
                        infoDialog = "Provide Feedback" to "Share playback or UI feedback to help refine every screen."
                    },
                )
                IosRowDivider(dividerColor)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse("https://support.apple.com/music"))
                                )
                            }
                        }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Text(
                        text = "Get Support",
                        color = onBg,
                        fontFamily = SFProText,
                        fontSize = 17.sp,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "↗",
                        color = IosSystemBlue,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            // PLAYBACK & AUDIO (preserves all real streaming/lossless/engine settings!)
            IosSectionHeader("PLAYBACK & AUDIO")
            GroupedInsetCard(cardBg = cardBg) {
                IosSettingsRow(
                    title = "Audio Quality & Downloads",
                    subtitle = "Wi-Fi: ${wifiQ.label} · Download: ${dlQ.label}",
                    onBg = onBg,
                    secondary = secondary,
                    onClick = { showPlaybackControls = !showPlaybackControls },
                )
                if (showPlaybackControls) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        QualityPicker("Streaming over Wi-Fi", wifiQ, onBg, secondary, cardBg) {
                            wifiQ = it; setWifiQuality(context, it)
                        }
                        QualityPicker("Streaming over cellular", cellQ, onBg, secondary, cardBg) {
                            cellQ = it; setCellularQuality(context, it)
                        }
                        QualityPicker("Download quality", dlQ, onBg, secondary, cardBg) {
                            dlQ = it; setDownloadQuality(context, it)
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Crossfade", color = onBg, fontFamily = SFProText, fontSize = 16.sp, modifier = Modifier.weight(1f))
                            Text(
                                if (crossfadeMs <= 0f) "Off" else "${String.format("%.0f", crossfadeMs / 1000f)}s",
                                color = if (crossfadeMs <= 0f) secondary else AppleMusicRed,
                                fontFamily = SFProText,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        Slider(
                            value = crossfadeMs,
                            onValueChange = { crossfadeMs = it },
                            onValueChangeFinished = { setCrossfadeMs(context, crossfadeMs.toInt()) },
                            valueRange = 0f..CROSSFADE_MAX_MS.toFloat(),
                            steps = (CROSSFADE_MAX_MS / 1000) - 1,
                            colors = SliderDefaults.colors(
                                thumbColor = AppleMusicRed,
                                activeTrackColor = AppleMusicRed,
                                inactiveTrackColor = dividerColor,
                            ),
                        )
                        Spacer(Modifier.height(6.dp))
                        IosToggleRow(
                            title = "Allow Video Fallback",
                            subtitle = "Use regular videos only if song results fail.",
                            checked = videoFallback,
                            onBg = onBg,
                            secondary = secondary,
                            trackColor = AppleMusicRed,
                            isDark = isDark,
                            onCheckedChange = {
                                videoFallback = it
                                setVideoFallbackEnabled(context, it)
                            },
                        )
                    }
                }
                IosRowDivider(dividerColor)
                IosSettingsRow(
                    title = "YouTube Music",
                    subtitle = if (youtubeConnected) "Connected" else "Tap to sign in for explicit tracks",
                    onBg = onBg,
                    secondary = secondary,
                    onClick = {
                        if (youtubeConnected) {
                            primarySource = MusicSource.YOUTUBE_MUSIC
                            setPrimaryMusicSource(context, primarySource)
                        }
                        navController.navigate(Routes.YouTubeLogin.route)
                    },
                )
                IosRowDivider(dividerColor)
                IosSettingsRow(
                    title = "Deezer HiFi Lossless",
                    subtitle = if (deezerConnected) "Connected${if (deezerTier.isNotBlank()) " · $deezerTier" else ""}" else "Not connected",
                    onBg = onBg,
                    secondary = secondary,
                    onClick = { navController.navigate(Routes.DeezerLogin.route) },
                )
            }

            // Sign Out row when signed in
            if (isSignedIn) {
                Spacer(Modifier.height(18.dp))
                GroupedInsetCard(cardBg = cardBg) {
                    Text(
                        text = "Sign Out",
                        color = AppleMusicRed,
                        fontFamily = SFProText,
                        fontSize = 17.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                AppleAccountStore.signOut(context)
                                navController.navigate(Routes.AppleLogin.route) {
                                    popUpTo(0) { inclusive = true }
                                }
                            }
                            .padding(vertical = 14.dp),
                    )
                }
            }

            // Authentic 2026 Apple Music footer
            Spacer(Modifier.height(28.dp))
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
            ) {
                Text(
                    text = "Version 7.1.0 (1635)",
                    color = secondary,
                    fontFamily = SFProText,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Copyright © 2015–2026 Apple Inc. All rights reserved.",
                    color = secondary,
                    fontFamily = SFProText,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun IosSectionHeader(title: String) {
    Text(
        text = title,
        color = Color(0xFF8E8E93),
        fontFamily = SFProText,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.4.sp,
        modifier = Modifier.padding(start = 32.dp, top = 22.dp, bottom = 6.dp, end = 16.dp),
    )
}

@Composable
private fun GroupedInsetCard(
    cardBg: Color,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(cardBg),
        content = content,
    )
}

@Composable
private fun IosRowDivider(color: Color) {
    HorizontalDivider(
        color = color,
        thickness = 0.6.dp,
        modifier = Modifier.padding(start = 16.dp),
    )
}

@Composable
private fun IosSettingsRow(
    title: String,
    subtitle: String?,
    onBg: Color,
    secondary: Color,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = onBg,
                fontFamily = SFProText,
                fontSize = 17.sp,
                fontWeight = FontWeight.Normal,
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = secondary,
                    fontFamily = SFProText,
                    fontSize = 13.sp,
                    lineHeight = 17.sp,
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = secondary.copy(alpha = 0.65f),
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun IosToggleRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    onBg: Color,
    secondary: Color,
    trackColor: Color,
    isDark: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = onBg,
                fontFamily = SFProText,
                fontSize = 17.sp,
                fontWeight = FontWeight.Normal,
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = secondary,
                    fontFamily = SFProText,
                    fontSize = 13.sp,
                    lineHeight = 17.sp,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = trackColor,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = if (isDark) Color(0xFF39393D) else Color(0xFFE5E5EA),
                uncheckedBorderColor = Color.Transparent,
            ),
        )
    }
}

@Composable
private fun QualityPicker(
    title: String,
    selected: StreamQuality,
    onBg: Color,
    secondary: Color,
    cardBg: Color,
    onSelect: (StreamQuality) -> Unit,
) {
    Column(modifier = Modifier.padding(vertical = 6.dp)) {
        Text(
            text = title,
            color = onBg,
            fontFamily = SFProText,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(4.dp))
        StreamQuality.entries.forEach { q ->
            val isSel = q == selected
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isSel) AppleMusicRed.copy(alpha = 0.08f) else cardBg)
                    .clickable { onSelect(q) }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        q.label,
                        color = onBg,
                        fontFamily = SFProText,
                        fontSize = 14.sp,
                        fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Normal,
                    )
                    Text(q.detail, color = secondary, fontFamily = SFProText, fontSize = 12.sp)
                }
                if (isSel) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Selected",
                        tint = AppleMusicRed,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}
