package com.music.spotui.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.music.spotui.data.applemusic.AppleMusicApi
import com.music.spotui.data.applemusic.AppleMusicTokenStore
import com.music.spotui.data.applemusic.AppleMusicTrackMatcher
import com.music.spotui.ui.theme.AppPalette
import com.music.spotui.ui.theme.LocalAppleDark
import kotlinx.coroutines.launch

/**
 * Settings screen to configure, validate, and clear Apple Music REST API (MusicKit) tokens.
 * Tokens are stored privately on-device in SharedPreferences and never logged.
 * Audio playback and lossless downloads always run via YouTube/InnerTube + FLAC fallback.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppleMusicSettingsScreen(navController: NavController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val saved = remember { AppleMusicTokenStore.get(context) }

    var developerToken by remember { mutableStateOf(saved.developerToken) }
    var musicUserToken by remember { mutableStateOf(saved.musicUserToken) }
    var storefront by remember { mutableStateOf(saved.storefront) }
    var authCallbackUrl by remember { mutableStateOf(saved.authCallbackUrl) }

    var showDevToken by remember { mutableStateOf(false) }
    var showUserToken by remember { mutableStateOf(false) }
    var validating by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf(saved.statusMessage) }
    var statusOk by remember { mutableStateOf(saved.hasDeveloperToken) }

    val isDark = LocalAppleDark.current
    val bg = if (isDark) Color(0xFF000000) else Color(0xFFF2F2F7)
    val cardBg = if (isDark) Color(0xFF1C1C1E) else Color.White
    val fieldBg = if (isDark) Color(0xFF2C2C2E) else Color(0xFFF2F2F7)
    val onBg = MaterialTheme.colorScheme.onBackground
    val secondary = MaterialTheme.colorScheme.onSurfaceVariant
    val dividerColor = MaterialTheme.colorScheme.outlineVariant

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = onBg,
        unfocusedTextColor = onBg,
        cursorColor = AppPalette,
        focusedBorderColor = AppPalette,
        unfocusedBorderColor = Color.Transparent,
        focusedLabelColor = AppPalette,
        unfocusedLabelColor = secondary,
        focusedContainerColor = fieldBg,
        unfocusedContainerColor = fieldBg,
    )

    Scaffold(
        containerColor = bg,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "Apple Music API",
                        color = onBg,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                    )
                },
                navigationIcon = {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = AppPalette,
                        modifier = Modifier
                            .padding(start = 10.dp)
                            .size(26.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) { navController.popBackStack() },
                    )
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = bg),
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // ── Status Banner ──
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(cardBg)
                    .padding(16.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(if (statusOk) Color(0xFF34C759) else Color(0xFFFF9F0A)),
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (statusOk) "Apple Music API Connected" else "Local / Guest Mode",
                        color = onBg,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = statusText,
                        color = secondary,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                    )
                }
            }

            // ── Credentials Form ──
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(cardBg)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "MUSICKIT REST CREDENTIALS",
                    color = secondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.6.sp,
                )

                OutlinedTextField(
                    value = developerToken,
                    onValueChange = { developerToken = it },
                    label = { Text("Developer Token (JWT)") },
                    placeholder = { Text("Paste ES256 MusicKit JWT", color = secondary.copy(alpha = 0.6f)) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    visualTransformation = if (showDevToken) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        Text(
                            text = if (showDevToken) "Hide" else "Show",
                            color = AppPalette,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clickable { showDevToken = !showDevToken }
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    },
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = musicUserToken,
                    onValueChange = { musicUserToken = it },
                    label = { Text("Music User Token (Optional)") },
                    placeholder = { Text("Required for personal library & playlists", color = secondary.copy(alpha = 0.6f)) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    visualTransformation = if (showUserToken) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        Text(
                            text = if (showUserToken) "Hide" else "Show",
                            color = AppPalette,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clickable { showUserToken = !showUserToken }
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    },
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = storefront,
                    onValueChange = { storefront = it.take(5) },
                    label = { Text("Storefront Region") },
                    placeholder = { Text("us, in, gb, jp…", color = secondary.copy(alpha = 0.6f)) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = authCallbackUrl,
                    onValueChange = { authCallbackUrl = it },
                    label = { Text("Auth Callback URL (Optional)") },
                    placeholder = { Text("https://your-backend.example/apple-auth", color = secondary.copy(alpha = 0.6f)) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth(),
                )

                Text(
                    text = "Tokens stay strictly private on this device. Leave blank to keep browsing with live charts and local playlists.",
                    color = secondary,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                )

                Button(
                    enabled = !validating,
                    onClick = {
                        if (developerToken.isBlank()) {
                            AppleMusicTokenStore.clear(context)
                            statusOk = false
                            statusText = "Not configured — using Local / Guest Mode"
                            Toast.makeText(context, "Switched to Local / Guest Mode", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        validating = true
                        scope.launch {
                            val res = AppleMusicApi.validateTokens(
                                developerToken = developerToken,
                                musicUserToken = musicUserToken,
                                storefront = storefront,
                            )
                            validating = false
                            when (res) {
                                is AppleMusicApi.ValidationResult.Valid -> {
                                    AppleMusicTokenStore.save(
                                        context = context,
                                        developerToken = developerToken,
                                        musicUserToken = musicUserToken,
                                        storefront = storefront,
                                        authCallbackUrl = authCallbackUrl,
                                        statusMessage = res.message,
                                    )
                                    statusOk = true
                                    statusText = res.message
                                    Toast.makeText(context, "Apple Music API saved", Toast.LENGTH_SHORT).show()
                                }
                                is AppleMusicApi.ValidationResult.Invalid -> {
                                    statusOk = false
                                    statusText = res.message
                                    Toast.makeText(context, res.message, Toast.LENGTH_LONG).show()
                                }
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AppPalette,
                        contentColor = Color.White,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) {
                    if (validating) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp),
                        )
                    } else {
                        Text(
                            text = "Validate & Save",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            // ── Audio Engine (Read-only) ──
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(cardBg)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "AUDIO ENGINE",
                    color = secondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.6.sp,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFFF0033)),
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "YouTube / YouTube Music",
                            color = onBg,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "InnerTube streaming + lossless FLAC fallback — always active",
                            color = secondary,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Active",
                        tint = Color(0xFF34C759),
                        modifier = Modifier.size(20.dp),
                    )
                }
                Text(
                    text = "Apple Music tracks are matched by ISRC first, then title, artist, and duration, and cached locally for instant playback.",
                    color = secondary,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                )
            }

            // ── Actions ──
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(cardBg),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            AppleMusicTrackMatcher.clearCache(context)
                            Toast.makeText(context, "Track match cache cleared", Toast.LENGTH_SHORT).show()
                        }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Clear Track Match Cache", color = onBg, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        Text("Re-match Apple Music tracks to YouTube audio IDs", color = secondary, fontSize = 12.sp)
                    }
                }
                HorizontalDivider(color = dividerColor, thickness = 0.5.dp, modifier = Modifier.padding(start = 16.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            AppleMusicTokenStore.clear(context)
                            developerToken = ""
                            musicUserToken = ""
                            storefront = "us"
                            authCallbackUrl = ""
                            statusOk = false
                            statusText = "Not configured — using Local / Guest Mode"
                            Toast.makeText(context, "Apple Music tokens cleared", Toast.LENGTH_SHORT).show()
                        }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Text(
                        text = "Clear Tokens",
                        color = Color(0xFFFF3B30),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}
