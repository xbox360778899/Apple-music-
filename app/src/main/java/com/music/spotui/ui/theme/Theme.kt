package com.music.spotui.ui.theme

import android.app.Activity
import android.content.Context
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

enum class AppleThemeMode(val label: String) {
    LIGHT("Light"),
    DARK("Dark"),
    SYSTEM("System"),
}

/**
 * Reactive UI-layer theme preference persisted in SharedPreferences("settings_prefs").
 * Defaults to LIGHT (Apple Music white mode) and updates every screen immediately.
 */
object AppleThemeController {
    private const val PREFS = "settings_prefs"
    private const val KEY = "apple_theme_mode"
    private var loaded = false

    var mode by mutableStateOf(AppleThemeMode.LIGHT)
        private set

    fun init(context: Context) {
        if (loaded) return
        loaded = true
        val saved = context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY, AppleThemeMode.LIGHT.name)
        mode = runCatching { AppleThemeMode.valueOf(saved ?: AppleThemeMode.LIGHT.name) }
            .getOrDefault(AppleThemeMode.LIGHT)
    }

    fun setMode(context: Context, newMode: AppleThemeMode) {
        mode = newMode
        loaded = true
        context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY, newMode.name)
            .apply()
    }
}

val LocalAppleDark = staticCompositionLocalOf { false }

// Apple Music dark scheme: pure black background, elevated/surface grays,
// #F5F5F7 primary text and the #FA2D48 Apple Music accent.
private val DarkColorScheme = darkColorScheme(
    primary = Purple80,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF2C2C2E),
    onPrimaryContainer = Color(0xFFF5F5F7),
    secondary = PurpleGrey80,
    onSecondary = Color.Black,
    secondaryContainer = Color(0xFF1C1C1E),
    onSecondaryContainer = Color(0xFFF5F5F7),
    tertiary = Pink80,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFF1C1C1E),
    onTertiaryContainer = Color(0xFFF5F5F7),
    background = Color.Black,
    onBackground = AppleDarkInk,
    surface = Color.Black,
    onSurface = AppleDarkInk,
    surfaceVariant = AppleDarkGrouped,
    onSurfaceVariant = AppleDarkSecondary,
    outline = Color(0xFF38383A),
    outlineVariant = AppleDarkDivider,
    error = Color(0xFFFF453A),
    onError = Color.White,
    errorContainer = Color(0xFF5C1A16),
    onErrorContainer = Color.White,
    scrim = Color.Black,
)

// Apple Music light scheme: pure white background (#FFFFFF), #F2F2F7 grouped surfaces,
// #1D1D1F primary ink, #6E6E73 secondary ink, and the #FA2D48 accent.
private val LightColorScheme = lightColorScheme(
    primary = AppleMusicRed,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFEE3E8),
    onPrimaryContainer = AppleLightInk,
    secondary = PurpleGrey40,
    onSecondary = Color.White,
    secondaryContainer = AppleLightGrouped,
    onSecondaryContainer = AppleLightInk,
    tertiary = Pink80,
    onTertiary = Color.White,
    tertiaryContainer = AppleLightGrouped,
    onTertiaryContainer = AppleLightInk,
    background = Color.White,
    onBackground = AppleLightInk,
    surface = Color.White,
    onSurface = AppleLightInk,
    surfaceVariant = AppleLightGrouped,
    onSurfaceVariant = AppleLightSecondary,
    outline = Color(0xFFC6C6C8),
    outlineVariant = AppleLightDivider,
    error = Color(0xFFD70015),
    onError = Color.White,
    errorContainer = Color(0xFFFFE5E3),
    onErrorContainer = AppleLightInk,
    scrim = Color.Black,
)

@Composable
fun SpotuiTheme(
    darkTheme: Boolean = false,
    // Off by default so the Apple Music palette stays consistent on every device.
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    AppleThemeController.init(context)
    val systemDark = isSystemInDarkTheme()
    val effectiveDark = when (AppleThemeController.mode) {
        AppleThemeMode.LIGHT -> false
        AppleThemeMode.DARK -> true
        AppleThemeMode.SYSTEM -> systemDark
    }

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (effectiveDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        effectiveDark -> DarkColorScheme
        else -> LightColorScheme
    }
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = Color.Transparent.toArgb()
            window.navigationBarColor = Color.Transparent.toArgb()
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !effectiveDark
            controller.isAppearanceLightNavigationBars = !effectiveDark
        }
    }

    CompositionLocalProvider(LocalAppleDark provides effectiveDark) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
        ) {
            androidx.compose.material3.ProvideTextStyle(
                value = androidx.compose.material3.LocalTextStyle.current.copy(
                    fontFamily = SFProText,
                    letterSpacing = (-0.2).sp,
                ),
                content = content,
            )
        }
    }
}
