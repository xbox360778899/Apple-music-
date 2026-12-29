package com.music.spotui.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.music.spotui.data.api.SpotifySession
import com.music.spotui.data.preferences.AppleAccountStore
import com.music.spotui.data.preferences.LocalPlaylistsStore
import com.music.spotui.data.preferences.getListeningHistory
import com.music.spotui.data.preferences.getLocalTracks
import com.music.spotui.ui.navigation.Routes
import com.music.spotui.ui.theme.AppPalette
import com.music.spotui.ui.theme.LocalAppleDark

/**
 * Apple ID / Apple Music–style sign-in screen stored locally in SharedPreferences.
 * No Spotify OAuth is required to use Listen Now, Search, Library, or playback.
 */
@Composable
fun AppleLoginScreen(navController: NavController) {
    val context = LocalContext.current
    val existing = remember { AppleAccountStore.getAccount(context) }

    var name by remember { mutableStateOf(existing.name) }
    var email by remember { mutableStateOf(existing.email) }
    var selectedPlan by remember {
        mutableStateOf(existing.plan.ifBlank { AppleAccountStore.plans.first() })
    }
    var selectedColor by remember { mutableLongStateOf(existing.avatarColorHex) }

    val isDark = LocalAppleDark.current
    val bg = MaterialTheme.colorScheme.background
    val onBg = MaterialTheme.colorScheme.onBackground
    val secondary = MaterialTheme.colorScheme.onSurfaceVariant
    val cardBg = if (isDark) Color(0xFF1C1C1E) else Color(0xFFF2F2F7)

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = onBg,
        unfocusedTextColor = onBg,
        cursorColor = AppPalette,
        focusedBorderColor = AppPalette,
        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
        focusedLabelColor = AppPalette,
        unfocusedLabelColor = secondary,
        focusedContainerColor = if (isDark) Color(0xFF1C1C1E) else Color.White,
        unfocusedContainerColor = if (isDark) Color(0xFF1C1C1E) else Color.White,
    )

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
        Spacer(Modifier.height(16.dp))

        Image(
            painter = painterResource(id = R.drawable.logo),
            contentDescription = "Apple Music",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(84.dp)
                .clip(RoundedCornerShape(22.dp)),
        )

        Spacer(Modifier.height(20.dp))

        Text(
            text = "Apple Music",
            color = onBg,
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.8).sp,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Sign in with your Apple ID to personalize Listen Now, Library, and Listening History on this device.",
            color = secondary,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(28.dp))

        // Live avatar preview
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(Color(selectedColor)),
        ) {
            val previewInitial = name.trim().firstOrNull()?.uppercase()
                ?: email.trim().firstOrNull()?.uppercase()
                ?: "A"
            Text(
                text = previewInitial,
                color = Color.White,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
            )
        }

        Spacer(Modifier.height(12.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppleAccountStore.avatarColors.forEach { hex ->
                val isSelected = hex == selectedColor
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color(hex))
                        .border(
                            width = if (isSelected) 2.5.dp else 0.dp,
                            color = if (isSelected) onBg else Color.Transparent,
                            shape = CircleShape,
                        )
                        .clickable { selectedColor = hex },
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Full Name") },
            placeholder = { Text("Your name", color = secondary.copy(alpha = 0.6f)) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Apple ID (Email)") },
            placeholder = { Text("name@icloud.com", color = secondary.copy(alpha = 0.6f)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            shape = RoundedCornerShape(14.dp),
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.height(18.dp))

        Text(
            text = "Subscription Badge",
            color = secondary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, bottom = 8.dp),
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            AppleAccountStore.plans.forEach { plan ->
                val shortLabel = plan.removePrefix("Apple Music ")
                val isSelected = selectedPlan == plan
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSelected) AppPalette else cardBg)
                        .clickable { selectedPlan = plan }
                        .padding(vertical = 10.dp),
                ) {
                    Text(
                        text = shortLabel,
                        color = if (isSelected) Color.White else onBg,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        Spacer(Modifier.height(28.dp))

        Button(
            onClick = {
                AppleAccountStore.signIn(
                    context = context,
                    name = name,
                    email = email,
                    plan = selectedPlan,
                    avatarColorHex = selectedColor,
                )
                navController.navigate(Routes.Home.route) {
                    popUpTo(0) { inclusive = true }
                }
            },
            colors = ButtonDefaults.buttonColors(
                containerColor = AppPalette,
                contentColor = Color.White,
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
        ) {
            Text(
                text = "Continue to Apple Music",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }

        Spacer(Modifier.height(14.dp))

        Text(
            text = "Music streams via YouTube / InnerTube & lossless downloads work immediately without Spotify login.",
            color = secondary,
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
            lineHeight = 16.sp,
        )

        Spacer(Modifier.height(16.dp))

        Text(
            text = "Optional: Connect Spotify to import playlists",
            color = AppPalette,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .clickable { navController.navigate(Routes.Login.route) }
                .padding(horizontal = 12.dp, vertical = 8.dp),
        )

        Spacer(Modifier.height(16.dp))
    }
}

/**
 * Full Apple ID / Apple Music Account Profile screen with edit dialog,
 * subscription badge, stats summary, current device info, shortcuts, and sign out.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppleProfileScreen(navController: NavController) {
    val context = LocalContext.current
    val account = AppleAccountStore.getAccount(context)
    val devices = remember { AppleAccountStore.getDevices() }
    val historyCount = remember { getListeningHistory(context).size }
    val playlistsCount = LocalPlaylistsStore.getAll(context).size
    val localSongsCount = remember { getLocalTracks(context).size }
    val spotifyLinked = remember { SpotifySession.spDc(context).isNotBlank() }

    var showEditDialog by remember { mutableStateOf(false) }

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
            // Hero Apple ID profile card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(cardBg)
                    .padding(vertical = 24.dp, horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    contentAlignment = Alignment.BottomEnd,
                    modifier = Modifier.clickable { showEditDialog = true },
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(86.dp)
                            .clip(CircleShape)
                            .background(Color(account.avatarColorHex)),
                    ) {
                        Text(
                            text = account.initial,
                            color = Color.White,
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(cardBg)
                            .padding(2.dp)
                            .clip(CircleShape)
                            .background(AppPalette),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit profile",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                Text(
                    text = account.name.ifBlank { "Apple Music Listener" },
                    color = onBg,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = account.email.ifBlank { "listener@icloud.com" },
                    color = secondary,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(AppPalette.copy(alpha = 0.14f))
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = account.plan.ifBlank { "Apple Music Individual" },
                        color = AppPalette,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Quick local stats strip
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                ProfileStatCard("Plays", historyCount.toString(), cardBg, onBg, secondary, Modifier.weight(1f))
                ProfileStatCard("Playlists", playlistsCount.toString(), cardBg, onBg, secondary, Modifier.weight(1f))
                ProfileStatCard("Local", localSongsCount.toString(), cardBg, onBg, secondary, Modifier.weight(1f))
            }

            Spacer(Modifier.height(20.dp))

            ProfileSectionLabel("Devices", secondary)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(cardBg),
            ) {
                devices.forEachIndexed { index, device ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(AppPalette.copy(alpha = 0.14f)),
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_devices),
                                contentDescription = null,
                                tint = AppPalette,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = device.name,
                                color = onBg,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = device.os,
                                color = secondary,
                                fontSize = 12.sp,
                            )
                        }
                        if (device.isCurrent) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF34C759)),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "This device",
                                    color = Color(0xFF34C759),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                    }
                    if (index < devices.lastIndex) {
                        HorizontalDivider(color = dividerColor, thickness = 0.5.dp, modifier = Modifier.padding(start = 66.dp))
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            ProfileSectionLabel("Library & Preferences", secondary)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(cardBg),
            ) {
                ProfileMenuRow(
                    label = "Settings",
                    subtitle = "Appearance, audio quality & crossfade",
                    iconRes = R.drawable.ic_settings,
                    onClick = { navController.navigate(Routes.Settings.route) },
                )
                HorizontalDivider(color = dividerColor, thickness = 0.5.dp, modifier = Modifier.padding(start = 52.dp))
                ProfileMenuRow(
                    label = "Downloads",
                    subtitle = "Offline lossless FLAC & saved tracks",
                    iconRes = R.drawable.ic_download,
                    onClick = { navController.navigate(Routes.Downloads.route) },
                )
                HorizontalDivider(color = dividerColor, thickness = 0.5.dp, modifier = Modifier.padding(start = 52.dp))
                ProfileMenuRow(
                    label = "Listening History",
                    subtitle = "$historyCount plays recorded on device",
                    iconVector = Icons.Default.DateRange,
                    onClick = { navController.navigate(Routes.History.route) },
                )
                HorizontalDivider(color = dividerColor, thickness = 0.5.dp, modifier = Modifier.padding(start = 52.dp))
                ProfileMenuRow(
                    label = "Music Source",
                    subtitle = "YouTube Music & Deezer playback",
                    iconRes = R.drawable.ic_devices,
                    onClick = { navController.navigate(Routes.MusicSource.route) },
                )
                HorizontalDivider(color = dividerColor, thickness = 0.5.dp, modifier = Modifier.padding(start = 52.dp))
                ProfileMenuRow(
                    label = if (spotifyLinked) "Spotify Connected (Import)" else "Connect Spotify (Optional)",
                    subtitle = if (spotifyLinked) "Tap to manage playlist import" else "Optional playlist sync only",
                    iconVector = Icons.Default.Person,
                    onClick = { navController.navigate(Routes.Login.route) },
                )
            }

            Spacer(Modifier.height(20.dp))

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
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Sign Out",
                    color = Color(0xFFFF3B30),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            Spacer(Modifier.height(36.dp))
        }
    }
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
            .padding(vertical = 14.dp, horizontal = 8.dp),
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
            Text(text = label, color = onBg, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            if (subtitle.isNotBlank()) {
                Text(text = subtitle, color = secondary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = secondary.copy(alpha = 0.6f),
            modifier = Modifier.size(20.dp),
        )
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
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}
