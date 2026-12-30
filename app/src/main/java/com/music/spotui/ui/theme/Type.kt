package com.music.spotui.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * SF Pro Display / SF Pro Text typographic scale using the clean system sans-serif
 * family (no bundled third-party/Spotify font files).
 */
val SFProDisplay = FontFamily.SansSerif
val SFProText = FontFamily.SansSerif

// Compatibility aliases: existing screens (including Wrapped) still refer to
// the old names. Keep them mapped to the Apple/SF Pro families so the UI
// redesign does not break compilation or change any behavior.
val SpotifyMix = SFProText
val SpotifyMixTitle = SFProDisplay
val Montserrat = SFProText

private val textBase = TextStyle(
    fontFamily = SFProText,
    letterSpacing = (-0.2).sp,
)
private val displayBase = TextStyle(
    fontFamily = SFProDisplay,
    fontWeight = FontWeight.Bold,
    letterSpacing = (-0.7).sp,
)

val Typography = Typography(
    displayLarge = displayBase.copy(fontSize = 34.sp, lineHeight = 41.sp),
    displayMedium = displayBase.copy(fontSize = 28.sp, lineHeight = 34.sp),
    displaySmall = displayBase.copy(fontSize = 24.sp, lineHeight = 30.sp),
    headlineLarge = displayBase.copy(fontSize = 34.sp, lineHeight = 41.sp),
    headlineMedium = displayBase.copy(fontSize = 24.sp, lineHeight = 30.sp),
    headlineSmall = displayBase.copy(fontSize = 22.sp, lineHeight = 28.sp),
    titleLarge = displayBase.copy(fontSize = 22.sp, lineHeight = 28.sp),
    titleMedium = textBase.copy(fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold),
    titleSmall = textBase.copy(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = textBase.copy(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.Normal),
    bodyMedium = textBase.copy(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Normal),
    bodySmall = textBase.copy(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Normal),
    labelLarge = textBase.copy(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold),
    labelMedium = textBase.copy(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium),
    labelSmall = textBase.copy(fontSize = 10.sp, lineHeight = 12.sp, fontWeight = FontWeight.Medium),
)
