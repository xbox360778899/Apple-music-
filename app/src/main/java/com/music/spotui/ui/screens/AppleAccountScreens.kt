package com.music.spotui.ui.screens

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import android.accounts.AccountManager
import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.music.spotui.R
import com.music.spotui.data.applemusic.AppleMusicTokenStore
import com.music.spotui.data.preferences.AppleAccountStore
import com.music.spotui.data.preferences.CROSSFADE_MAX_MS
import com.music.spotui.data.preferences.LocalPlaylistsStore
import com.music.spotui.data.preferences.StreamQuality
import com.music.spotui.data.preferences.clearListeningHistory
import com.music.spotui.data.preferences.getCellularQuality
import com.music.spotui.data.preferences.getCrossfadeMs
import com.music.spotui.data.preferences.getDownloadQuality
import com.music.spotui.data.preferences.getDownloadedEntries
import com.music.spotui.data.preferences.getLikedSongIds
import com.music.spotui.data.preferences.getListeningHistory
import com.music.spotui.data.preferences.getLocalTracks
import com.music.spotui.data.preferences.getWifiQuality
import com.music.spotui.data.preferences.setCellularQuality
import com.music.spotui.data.preferences.setCrossfadeMs
import com.music.spotui.data.preferences.setDownloadQuality
import com.music.spotui.data.preferences.setWifiQuality
import com.music.spotui.data.api.SpotifySession
import com.music.spotui.ui.navigation.Routes
import com.music.spotui.ui.navigation.playlistRoute
import com.music.spotui.ui.theme.AppPalette
import com.music.spotui.ui.theme.AppleThemeController
import com.music.spotui.ui.theme.AppleThemeMode
import com.music.spotui.ui.theme.LocalAppleDark
import com.music.spotui.ui.theme.SFProDisplay
import com.music.spotui.ui.theme.SFProText
import java.io.File
import java.util.Locale

/**
 * Original Apple Music-styled Welcome & Sign-In screen shown on first launch
 * and when logged out. Provides three clean sign-in options:
 *   1) Continue with Google (Android system Google account picker + email fallback)
 *   2) Continue with Email / Phone (Apple ID-style local account)
 *   3) Sign in with Music Account (Connect) — opens Apple Music-wrapped OAuth WebView sheet
 * Audio playback and downloads always remain on YouTube/InnerTube + FLAC fallback.
 */
@Composable
fun AppleLoginScreen(navController: NavController) {
    val context = LocalContext.current
    val existing = remember { AppleAccountStore.getAccount(context) }

    var showEmailForm by remember { mutableStateOf(false) }
    var showGoogleEmailDialog by remember { mutableStateOf(false) }
    var googleEmailInput by remember { mutableStateOf("") }
    var name by remember { mutableStateOf(existing.name) }
    var contact by remember { mutableStateOf(existing.email) }
    var selectedColor by remember { mutableLongStateOf(existing.avatarColorHex) }
    var formError by remember { mutableStateOf("") }

    val isDark = LocalAppleDark.current
    val bg = if (isDark) Color(0xFF000000) else Color(0xFFFFFFFF)
    val groupBg = if (isDark) Color(0xFF1C1C1E) else Color(0xFFF2F2F7)
    val onBg = MaterialTheme.colorScheme.onBackground
    val secondary = MaterialTheme.colorScheme.onSurfaceVariant
    val dividerColor = MaterialTheme.colorScheme.outlineVariant

    val completeAndEnterHome: (String, String, String, Long) -> Unit = { displayName, userContact, provider, colorHex ->
        AppleAccountStore.signIn(
            context = context,
            name = displayName,
            email = userContact,
            plan = existing.plan.ifBlank { AppleAccountStore.plans.first() },
            avatarColorHex = colorHex,
            authProvider = provider,
        )
        navController.navigate(Routes.Home.route) {
            popUpTo(0) { inclusive = true }
        }
    }

    // Native Android Google account chooser — requires zero extra Gradle dependencies or permissions on API 26+.
    val googlePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val email = result.data?.getStringExtra(AccountManager.KEY_ACCOUNT_NAME)?.trim().orEmpty()
            if (email.isNotBlank()) {
                val derivedName = email.substringBefore('@')
                    .replace(Regex("[._-]+"), " ")
                    .split(" ")
                    .filter { it.isNotBlank() }
                    .joinToString(" ") { part -> part.replaceFirstChar { it.uppercase() } }
                    .ifBlank { "Apple Music Listener" }
                completeAndEnterHome(derivedName, email, "google", selectedColor)
            } else {
                showGoogleEmailDialog = true
            }
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = onBg,
        unfocusedTextColor = onBg,
        cursorColor = AppPalette,
        focusedBorderColor = AppPalette,
        unfocusedBorderColor = Color.Transparent,
        focusedLabelColor = AppPalette,
        unfocusedLabelColor = secondary,
        focusedContainerColor = groupBg,
        unfocusedContainerColor = groupBg,
    )

    if (showGoogleEmailDialog) {
        AlertDialog(
            onDismissRequest = { showGoogleEmailDialog = false },
            containerColor = if (isDark) Color(0xFF1C1C1E) else Color.White,
            title = {
                Text(
                    "Continue with Google",
                    color = onBg,
                    fontFamily = SFProDisplay,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Enter your Google email address to set up your Apple Music profile.",
                        color = secondary,
                        fontFamily = SFProText,
                        fontSize = 14.sp,
                    )
                    OutlinedTextField(
                        value = googleEmailInput,
                        onValueChange = { googleEmailInput = it },
                        singleLine = true,
                        label = { Text("Google Email") },
                        placeholder = { Text("you@gmail.com", color = secondary.copy(alpha = 0.6f)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        shape = RoundedCornerShape(12.dp),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmed = googleEmailInput.trim()
                        if (trimmed.contains("@")) {
                            val derivedName = trimmed.substringBefore('@')
                                .replace(Regex("[._-]+"), " ")
                                .split(" ")
                                .filter { it.isNotBlank() }
                                .joinToString(" ") { part -> part.replaceFirstChar { it.uppercase() } }
                                .ifBlank { "Apple Music Listener" }
                            showGoogleEmailDialog = false
                            completeAndEnterHome(derivedName, trimmed, "google", selectedColor)
                        } else {
                            Toast.makeText(context, "Enter a valid Google email", Toast.LENGTH_SHORT).show()
                        }
                    },
                ) {
                    Text("Continue", color = AppPalette, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showGoogleEmailDialog = false }) {
                    Text("Cancel", color = secondary)
                }
            },
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(22.dp))

        Image(
            painter = painterResource(id = R.drawable.logo),
            contentDescription = "Apple Music",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(84.dp)
                .clip(RoundedCornerShape(18.dp)),
        )

        Spacer(Modifier.height(18.dp))

        Text(
            text = "Apple Music",
            color = onBg,
            fontFamily = SFProDisplay,
            fontSize = 34.sp,
            lineHeight = 40.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.8).sp,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Discover over 100 million songs with lossless audio, curated playlists, and synced lyrics.",
            color = secondary,
            fontFamily = SFProText,
            fontSize = 15.sp,
            lineHeight = 21.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp),
        )

        Spacer(Modifier.height(28.dp))

        if (!showEmailForm) {
            // Option A: Continue with Google
            Button(
                onClick = {
                    val launched = runCatching {
                        val intent = AccountManager.newChooseAccountIntent(
                            null,
                            null,
                            arrayOf("com.google"),
                            null,
                            null,
                            null,
                            null,
                        )
                        googlePickerLauncher.launch(intent)
                    }.isSuccess
                    if (!launched) showGoogleEmailDialog = true
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = onBg,
                    contentColor = bg,
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(bg),
                ) {
                    Text(
                        text = "G",
                        color = onBg,
                        fontFamily = SFProDisplay,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Continue with Google",
                    fontFamily = SFProText,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            Spacer(Modifier.height(12.dp))

            // Option B: Continue with Email / Phone (Apple ID-style local account)
            Button(
                onClick = { showEmailForm = true },
                colors = ButtonDefaults.buttonColors(
                    containerColor = AppPalette,
                    contentColor = Color.White,
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(19.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Continue with Email / Phone",
                    fontFamily = SFProText,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            Spacer(Modifier.height(12.dp))

            // Option C: Sign in with Music Account (Connect) — Apple Music-wrapped OAuth WebView sheet
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(groupBg)
                    .border(
                        width = 1.dp,
                        color = AppPalette.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(12.dp),
                    )
                    .clickable { navController.navigate(Routes.Login.route) },
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Favorite,
                        contentDescription = null,
                        tint = AppPalette,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Sign in with Music Account (Connect)",
                        color = onBg,
                        fontFamily = SFProText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            Spacer(Modifier.height(26.dp))

            // Subtle Apple Music feature summary
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(groupBg)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                WelcomeFeatureRow(
                    title = "Lossless & Instant Streaming",
                    subtitle = "High-quality audio & offline FLAC downloads ready right away",
                    onBg = onBg,
                    secondary = secondary,
                )
                HorizontalDivider(color = dividerColor, thickness = 0.5.dp)
                WelcomeFeatureRow(
                    title = "Rich Catalog & Curated Mixes",
                    subtitle = "Connect a Music Account for personalized search, picks, and playlists",
                    onBg = onBg,
                    secondary = secondary,
                )
                HorizontalDivider(color = dividerColor, thickness = 0.5.dp)
                WelcomeFeatureRow(
                    title = "Sync Your Library",
                    subtitle = "Liked songs, custom playlists, and listening history stay with you",
                    onBg = onBg,
                    secondary = secondary,
                )
            }
        } else {
            // Apple ID-style Email / Phone Sign-In Form
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = AppPalette,
                    modifier = Modifier
                        .size(24.dp)
                        .clickable { showEmailForm = false },
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Create or Sign In",
                    color = onBg,
                    fontFamily = SFProDisplay,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                )
            }

            Spacer(Modifier.height(18.dp))

            val previewInitial = name.trim().firstOrNull()?.uppercase()
                ?: contact.trim().firstOrNull()?.uppercase()
                ?: "A"
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(Color(selectedColor)),
            ) {
                Text(
                    text = previewInitial,
                    color = Color.White,
                    fontFamily = SFProDisplay,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                )
            }

            Spacer(Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AppleAccountStore.avatarColors.forEach { colorHex ->
                    val chosen = colorHex == selectedColor
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color(colorHex))
                            .border(
                                width = if (chosen) 2.5.dp else 0.dp,
                                color = if (chosen) onBg else Color.Transparent,
                                shape = CircleShape,
                            )
                            .clickable { selectedColor = colorHex },
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    formError = ""
                },
                label = { Text("Full Name") },
                placeholder = { Text("e.g. Alex", color = secondary.copy(alpha = 0.6f)) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = contact,
                onValueChange = {
                    contact = it
                    formError = ""
                },
                label = { Text("Email or Phone Number") },
                placeholder = { Text("name@icloud.com or +1 ...", color = secondary.copy(alpha = 0.6f)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth(),
            )

            if (formError.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = formError,
                    color = AppPalette,
                    fontFamily = SFProText,
                    fontSize = 13.sp,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Spacer(Modifier.height(20.dp))

            Button(
                onClick = {
                    if (contact.trim().isBlank()) {
                        formError = "Please enter an email address or phone number."
                    } else {
                        val resolvedName = name.trim().ifBlank {
                            if (contact.contains("@")) contact.substringBefore("@") else "Apple Music Listener"
                        }
                        completeAndEnterHome(resolvedName, contact.trim(), "apple_local", selectedColor)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = AppPalette,
                    contentColor = Color.White,
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                Text(
                    text = "Continue to Apple Music",
                    fontFamily = SFProText,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        Spacer(Modifier.height(20.dp))

        Text(
            text = "By continuing, you agree to Apple Music's terms. Your listening history and playlists are stored securely on this device.",
            color = secondary.copy(alpha = 0.75f),
            fontFamily = SFProText,
            fontSize = 11.sp,
            lineHeight = 15.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
    }
}

@Composable
private fun WelcomeFeatureRow(
    title: String,
    subtitle: String,
    onBg: Color,
    secondary: Color,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(AppPalette.copy(alpha = 0.14f)),
        ) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = AppPalette,
                modifier = Modifier.size(16.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(
                text = title,
                color = onBg,
                fontFamily = SFProText,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = subtitle,
                color = secondary,
                fontFamily = SFProText,
                fontSize = 12.sp,
                lineHeight = 16.sp,
            )
        }
    }
}

/**
 * Full Apple ID / Apple Music "Manage Everything Hub":
 * Profile info, Connected Sources (YouTube/YT Music + Spotify), Library & History management,
 * Playback & Audio quality/crossfade, Storage & Cache, Appearance, and Sign Out.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppleProfileScreen(navController: NavController) {
    val context = LocalContext.current
    val account = AppleAccountStore.getAccount(context)
    val devices = remember { AppleAccountStore.getDevices() }
    val localPlaylists = LocalPlaylistsStore.getAll(context)

    var historyCount by remember { mutableStateOf(getListeningHistory(context).size) }
    val localSongsCount = remember { getLocalTracks(context).size }
    val likedCount = remember { getLikedSongIds(context).size }
    var downloadEntries by remember { mutableStateOf(getDownloadedEntries(context)) }
    val downloadBytes = remember(downloadEntries) {
        downloadEntries.sumOf { (_, path) -> runCatching { File(path).length() }.getOrDefault(0L) }
    }
    var cacheBytes by remember { mutableStateOf(dirSizeBytes(context.cacheDir)) }
    val amCreds = AppleMusicTokenStore.get(context)
    var hasMusicAccount by remember { mutableStateOf(SpotifySession.spDc(context).isNotBlank()) }

    var wifiQ by remember { mutableStateOf(getWifiQuality(context)) }
    var cellQ by remember { mutableStateOf(getCellularQuality(context)) }
    var dlQ by remember { mutableStateOf(getDownloadQuality(context)) }
    var crossfadeMs by remember { mutableFloatStateOf(getCrossfadeMs(context).toFloat()) }

    var showEditDialog by remember { mutableStateOf(false) }
    var showManagePlaylists by remember { mutableStateOf(false) }
    var showClearHistoryConfirm by remember { mutableStateOf(false) }

    val isDark = LocalAppleDark.current
    val bg = if (isDark) Color(0xFF000000) else Color(0xFFF2F2F7)
    val cardBg = if (isDark) Color(0xFF1C1C1E) else Color.White
    val onBg = MaterialTheme.colorScheme.onBackground
    val secondary = MaterialTheme.colorScheme.onSurfaceVariant
    val dividerColor = MaterialTheme.colorScheme.outlineVariant

    if (showEditDialog) {
        EditAppleProfileDialog(
            initialName = account.name,
            initialEmail = account.email,
            initialPlan = account.plan,
            initialColor = account.avatarColorHex,
            onDismiss = { showEditDialog = false },
            onSave = { newName, newEmail, newPlan, newColor ->
                AppleAccountStore.updateProfile(context, newName, newEmail, newPlan, newColor)
                showEditDialog = false
            },
        )
    }

    if (showClearHistoryConfirm) {
        AlertDialog(
            onDismissRequest = { showClearHistoryConfirm = false },
            title = { Text("Clear Listening History?", fontWeight = FontWeight.Bold) },
            text = { Text("This removes all $historyCount plays logged on this device.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        clearListeningHistory(context)
                        historyCount = 0
                        showClearHistoryConfirm = false
                        Toast.makeText(context, "Listening history cleared", Toast.LENGTH_SHORT).show()
                    },
                ) { Text("Clear", color = Color(0xFFFF3B30), fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showClearHistoryConfirm = false }) { Text("Cancel") }
            },
        )
    }

    if (showManagePlaylists) {
        ManageLocalPlaylistsDialog(
            onDismiss = { showManagePlaylists = false },
            onOpenPlaylist = { id, title ->
                showManagePlaylists = false
                navController.navigate(playlistRoute(id, title))
            },
        )
    }

    Scaffold(
        containerColor = bg,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text("Account", color = onBg, fontWeight = FontWeight.Bold, fontSize = 18.sp)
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
                actions = {
                    Text(
                        text = "Edit",
                        color = AppPalette,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .padding(end = 16.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) { showEditDialog = true },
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
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // ── Profile Hero Card ──
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(cardBg)
                    .clickable { showEditDialog = true }
                    .padding(16.dp),
            ) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(66.dp)
                            .clip(CircleShape)
                            .background(Color(account.avatarColorHex)),
                    ) {
                        Text(
                            text = account.initial,
                            color = Color.White,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(cardBg)
                            .padding(2.dp)
                            .clip(CircleShape)
                            .background(AppPalette),
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, tint = Color.White, modifier = Modifier.size(11.dp))
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = account.name.ifBlank { "Apple Music Listener" },
                        color = onBg,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = account.email.ifBlank { account.providerLabel },
                        color = secondary,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(AppPalette.copy(alpha = 0.14f))
                            .padding(horizontal = 10.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = account.plan.ifBlank { "Apple Music Individual" },
                            color = AppPalette,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = secondary.copy(alpha = 0.55f),
                    modifier = Modifier.size(20.dp),
                )
            }

            Spacer(Modifier.height(12.dp))

            // ── Quick Stats ──
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                ProfileStatCard("Plays", historyCount.toString(), cardBg, onBg, secondary, Modifier.weight(1f))
                ProfileStatCard("Playlists", localPlaylists.size.toString(), cardBg, onBg, secondary, Modifier.weight(1f))
                ProfileStatCard("Downloads", downloadEntries.size.toString(), cardBg, onBg, secondary, Modifier.weight(1f))
            }

            Spacer(Modifier.height(20.dp))

            // ── Connected Sources ──
            ProfileSectionLabel("Connected Sources", secondary)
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
                        .clickable { navController.navigate(Routes.MusicSource.route) }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(Color(0xFFFF0033)),
                    ) {
                        Icon(Icons.Default.PlayArrow, null, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("YouTube / YouTube Music", color = onBg, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Text("Active · Default streaming & FLAC fallback", color = secondary, fontSize = 12.sp)
                    }
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF34C759)),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Active", color = Color(0xFF248A3D), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }

                HorizontalDivider(color = dividerColor, thickness = 0.5.dp, modifier = Modifier.padding(start = 62.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { navController.navigate(Routes.AppleMusicSettings.route) }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(AppPalette),
                    ) {
                        Icon(Icons.Default.Favorite, null, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Apple Music API (MusicKit)", color = onBg, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            when {
                                amCreds.hasUserToken -> "Active · Catalog + User Library synced"
                                amCreds.hasDeveloperToken -> "Catalog active · Add User Token for library"
                                else -> "Not configured — Local / Guest Mode"
                            },
                            color = secondary,
                            fontSize = 12.sp,
                        )
                    }
                    Text(
                        text = if (amCreds.hasDeveloperToken) "Manage" else "Configure",
                        color = if (amCreds.hasDeveloperToken) Color(0xFF248A3D) else AppPalette,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                HorizontalDivider(color = dividerColor, thickness = 0.5.dp, modifier = Modifier.padding(start = 62.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (hasMusicAccount) {
                                SpotifySession.setSpDc(context, "")
                                com.music.spotui.data.api.Api.clear()
                                hasMusicAccount = false
                                Toast.makeText(context, "Music Account disconnected", Toast.LENGTH_SHORT).show()
                            } else {
                                navController.navigate(Routes.Login.route)
                            }
                        }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(AppPalette.copy(alpha = 0.14f)),
                    ) {
                        Icon(Icons.Default.Person, null, tint = AppPalette, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Apple Music Account", color = onBg, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            if (hasMusicAccount) "Connected · Catalog & personalized search active"
                            else "Connect for rich catalog search & curated mixes",
                            color = secondary,
                            fontSize = 12.sp,
                        )
                    }
                    Text(
                        text = if (hasMusicAccount) "Disconnect" else "Connect",
                        color = if (hasMusicAccount) Color(0xFFFF3B30) else AppPalette,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            // ── Manage Library & History ──
            ProfileSectionLabel("Manage Library & History", secondary)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(cardBg),
            ) {
                ProfileMenuRow(
                    label = "Listening History",
                    subtitle = "$historyCount plays recorded on this device",
                    iconVector = Icons.Default.DateRange,
                    trailingText = if (historyCount > 0) "Clear" else null,
                    onTrailingClick = { showClearHistoryConfirm = true },
                    onClick = { navController.navigate(Routes.History.route) },
                )
                HorizontalDivider(color = dividerColor, thickness = 0.5.dp, modifier = Modifier.padding(start = 52.dp))
                ProfileMenuRow(
                    label = "Local Files",
                    subtitle = "$localSongsCount offline songs imported from device",
                    iconRes = R.drawable.ic_library_big,
                    onClick = { navController.navigate(Routes.LocalFiles.route) },
                )
                HorizontalDivider(color = dividerColor, thickness = 0.5.dp, modifier = Modifier.padding(start = 52.dp))
                ProfileMenuRow(
                    label = "Downloaded (incl. FLAC)",
                    subtitle = "${downloadEntries.size} tracks · ${formatBytes(downloadBytes)}",
                    iconRes = R.drawable.ic_download,
                    onClick = { navController.navigate(Routes.Downloads.route) },
                )
                HorizontalDivider(color = dividerColor, thickness = 0.5.dp, modifier = Modifier.padding(start = 52.dp))
                ProfileMenuRow(
                    label = "Liked Songs",
                    subtitle = "$likedCount favorite songs",
                    iconVector = Icons.Default.Favorite,
                    onClick = { navController.navigate(Routes.Liked.route) },
                )
                HorizontalDivider(color = dividerColor, thickness = 0.5.dp, modifier = Modifier.padding(start = 52.dp))
                ProfileMenuRow(
                    label = "Manage Playlists",
                    subtitle = "${localPlaylists.size} local playlists · create or delete",
                    iconVector = Icons.Default.Add,
                    onClick = { showManagePlaylists = true },
                )
            }

            Spacer(Modifier.height(20.dp))

            // ── Playback & Audio ──
            ProfileSectionLabel("Playback & Audio", secondary)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(cardBg)
                    .padding(16.dp),
            ) {
                QuickQualityRow("Wi-Fi Streaming", wifiQ, onBg, secondary) {
                    wifiQ = it
                    setWifiQuality(context, it)
                }
                Spacer(Modifier.height(12.dp))
                QuickQualityRow("Cellular Streaming", cellQ, onBg, secondary) {
                    cellQ = it
                    setCellularQuality(context, it)
                }
                Spacer(Modifier.height(12.dp))
                QuickQualityRow("Downloads (FLAC)", dlQ, onBg, secondary) {
                    dlQ = it
                    setDownloadQuality(context, it)
                }
                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = dividerColor, thickness = 0.5.dp)
                Spacer(Modifier.height(12.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Crossfade", color = onBg, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Text(
                        if (crossfadeMs <= 0f) "Off" else "${(crossfadeMs / 1000f).toInt()}s",
                        color = if (crossfadeMs <= 0f) secondary else AppPalette,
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
                        thumbColor = AppPalette,
                        activeTrackColor = AppPalette,
                        inactiveTrackColor = if (isDark) Color(0xFF2C2C2E) else Color(0xFFE5E5EA),
                    ),
                )
                Text(
                    text = "More audio options in Full Settings",
                    color = AppPalette,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { navController.navigate(Routes.Settings.route) }
                        .padding(vertical = 4.dp),
                )
            }

            Spacer(Modifier.height(20.dp))

            // ── Storage & Cache ──
            ProfileSectionLabel("Storage & Cache", secondary)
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
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Downloaded Audio", color = onBg, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        Text("${downloadEntries.size} offline tracks", color = secondary, fontSize = 12.sp)
                    }
                    Text(formatBytes(downloadBytes), color = secondary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
                HorizontalDivider(color = dividerColor, thickness = 0.5.dp, modifier = Modifier.padding(start = 16.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Cache", color = onBg, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        Text(formatBytes(cacheBytes), color = secondary, fontSize = 12.sp)
                    }
                    Text(
                        text = "Clear Cache",
                        color = AppPalette,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                runCatching { context.cacheDir.deleteRecursively() }
                                cacheBytes = dirSizeBytes(context.cacheDir)
                                Toast.makeText(context, "Cache cleared", Toast.LENGTH_SHORT).show()
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            // ── Appearance ──
            ProfileSectionLabel("Appearance", secondary)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(cardBg)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                AppleThemeMode.entries.forEach { mode ->
                    val isSel = mode == AppleThemeController.mode
                    val activePill = if (isDark) Color(0xFF3A3A3C) else Color(0xFFF2F2F7)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSel) activePill else Color.Transparent)
                            .clickable { AppleThemeController.setMode(context, mode) }
                            .padding(vertical = 10.dp),
                    ) {
                        Text(
                            text = mode.label,
                            color = if (isSel) onBg else secondary,
                            fontSize = 14.sp,
                            fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Medium,
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            // ── Device ──
            ProfileSectionLabel("Devices", secondary)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(cardBg),
            ) {
                devices.forEach { device ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 13.dp),
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_devices),
                            contentDescription = null,
                            tint = AppPalette,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(device.name, color = onBg, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Text(device.os, color = secondary, fontSize = 12.sp)
                        }
                        if (device.isCurrent) {
                            Text("This device", color = Color(0xFF248A3D), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            // ── Sign Out ──
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(cardBg)
                    .clickable {
                        AppleAccountStore.signOut(context)
                        navController.navigate(Routes.AppleLogin.route) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                    .padding(vertical = 15.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Sign Out",
                    color = Color(0xFFFF3B30),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            Spacer(Modifier.height(40.dp))
        }
    }
}

@Composable
private fun QuickQualityRow(
    title: String,
    selected: StreamQuality,
    onBg: Color,
    secondary: Color,
    onSelect: (StreamQuality) -> Unit,
) {
    val isDark = LocalAppleDark.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(title, color = onBg, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text(selected.label, color = AppPalette, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            StreamQuality.entries.forEach { q ->
                val isSel = q == selected
                val idleBg = if (isDark) Color(0xFF2C2C2E) else Color(0xFFF2F2F7)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSel) AppPalette else idleBg)
                        .clickable { onSelect(q) }
                        .padding(vertical = 7.dp, horizontal = 4.dp),
                ) {
                    Text(
                        text = q.label.substringBefore(" "),
                        color = if (isSel) Color.White else secondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun ManageLocalPlaylistsDialog(
    onDismiss: () -> Unit,
    onOpenPlaylist: (id: String, name: String) -> Unit,
) {
    val context = LocalContext.current
    val playlists = LocalPlaylistsStore.getAll(context)
    var newName by remember { mutableStateOf("") }
    val onBg = MaterialTheme.colorScheme.onBackground
    val secondary = MaterialTheme.colorScheme.onSurfaceVariant

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Manage Playlists", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("New playlist name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (playlists.isEmpty()) {
                    Text("No local playlists yet.", color = secondary, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
                } else {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(top = 4.dp),
                    ) {
                        playlists.forEach { pl ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onOpenPlaylist(pl.id, pl.name) }
                                    .padding(vertical = 8.dp, horizontal = 4.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(pl.name, color = onBg, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${pl.tracks.size} songs", color = secondary, fontSize = 12.sp)
                                }
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete playlist",
                                    tint = Color(0xFFFF3B30),
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clickable { LocalPlaylistsStore.delete(context, pl.id) },
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (newName.isNotBlank()) {
                        LocalPlaylistsStore.create(context, newName)
                        newName = ""
                        Toast.makeText(context, "Playlist created", Toast.LENGTH_SHORT).show()
                    } else {
                        onDismiss()
                    }
                },
            ) { Text(if (newName.isNotBlank()) "Create" else "Done", color = AppPalette, fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

@Composable
private fun ProfileStatCard(
    label: String,
    value: String,
    cardBg: Color,
    onBg: Color,
    secondary: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(cardBg)
            .padding(vertical = 12.dp, horizontal = 8.dp),
    ) {
        Text(text = value, color = onBg, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(2.dp))
        Text(text = label, color = secondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun ProfileSectionLabel(text: String, color: Color) {
    Text(
        text = text.uppercase(),
        color = color,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.6.sp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, bottom = 6.dp),
    )
}

@Composable
private fun ProfileMenuRow(
    label: String,
    subtitle: String = "",
    iconRes: Int? = null,
    iconVector: ImageVector? = null,
    trailingText: String? = null,
    onTrailingClick: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    val onBg = MaterialTheme.colorScheme.onBackground
    val secondary = MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
    ) {
        if (iconRes != null) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                tint = AppPalette,
                modifier = Modifier.size(22.dp),
            )
        } else if (iconVector != null) {
            Icon(
                imageVector = iconVector,
                contentDescription = null,
                tint = AppPalette,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, color = onBg, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            if (subtitle.isNotBlank()) {
                Text(text = subtitle, color = secondary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (trailingText != null && onTrailingClick != null) {
            Text(
                text = trailingText,
                color = Color(0xFFFF3B30),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onTrailingClick)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            )
        } else {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = secondary.copy(alpha = 0.55f),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun EditAppleProfileDialog(
    initialName: String,
    initialEmail: String,
    initialPlan: String,
    initialColor: Long,
    onDismiss: () -> Unit,
    onSave: (String, String, String, Long) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var email by remember { mutableStateOf(initialEmail) }
    var plan by remember { mutableStateOf(initialPlan.ifBlank { AppleAccountStore.plans.first() }) }
    var colorHex by remember { mutableLongStateOf(initialColor) }
    val onBg = MaterialTheme.colorScheme.onBackground

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Apple ID Profile", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Full Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Apple ID Email") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    AppleAccountStore.plans.forEach { p ->
                        val short = p.removePrefix("Apple Music ")
                        val sel = plan == p
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (sel) AppPalette else MaterialTheme.colorScheme.surfaceVariant)
                                .clickable { plan = p }
                                .padding(vertical = 8.dp),
                        ) {
                            Text(
                                text = short,
                                color = if (sel) Color.White else onBg,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(top = 4.dp),
                ) {
                    AppleAccountStore.avatarColors.forEach { hex ->
                        val sel = hex == colorHex
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .border(
                                    width = if (sel) 2.dp else 0.dp,
                                    color = if (sel) onBg else Color.Transparent,
                                    shape = CircleShape,
                                )
                                .clickable { colorHex = hex },
                        ) {
                            if (sel) {
                                Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name, email, plan, colorHex) }) {
                Text("Save", color = AppPalette, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

private fun dirSizeBytes(dir: File?): Long {
    if (dir == null || !dir.exists()) return 0L
    return runCatching {
        dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }.getOrDefault(0L)
}

private fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1024.0) {
        String.format(Locale.US, "%.2f GB", mb / 1024.0)
    } else {
        String.format(Locale.US, "%.1f MB", mb)
    }
}
