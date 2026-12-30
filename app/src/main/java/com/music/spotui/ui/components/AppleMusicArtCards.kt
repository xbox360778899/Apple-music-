package com.music.spotui.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bumptech.glide.integration.compose.ExperimentalGlideComposeApi
import com.bumptech.glide.integration.compose.GlideImage
import com.bumptech.glide.integration.compose.placeholder
import com.music.spotui.R
import com.music.spotui.ui.theme.AppleMusicRed
import com.music.spotui.ui.theme.LocalAppleDark
import com.music.spotui.ui.theme.SFProDisplay
import com.music.spotui.ui.theme.SFProText
import kotlin.math.cos
import kotlin.math.sin

/**
 * Crisp 2x3 Apple Music Radio station logo tiles matching the real iOS/Android Apple Music app:
 * 1, HITS, COUNTRY, MÚSICA UNO, club, Chill.
 */
@Composable
fun AppleRadioLogoTile(
    kind: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalAppleDark.current
    val tileBg = Color.White
    val borderColor = if (isDark) Color.Transparent else Color.Black.copy(alpha = 0.08f)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .aspectRatio(1f)
            .shadow(
                elevation = if (isDark) 0.dp else 4.dp,
                shape = RoundedCornerShape(14.dp),
                ambientColor = Color.Black.copy(alpha = 0.08f),
                spotColor = Color.Black.copy(alpha = 0.10f),
            )
            .clip(RoundedCornerShape(14.dp))
            .background(tileBg)
            .border(0.5.dp, borderColor, RoundedCornerShape(14.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 6.dp, vertical = 10.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            when (kind) {
                "1" -> Text(
                    text = "1",
                    color = AppleMusicRed,
                    fontFamily = SFProDisplay,
                    fontSize = 54.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = (-2).sp,
                )
                "hits" -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    listOf(Color(0xFF007AFF), Color(0xFF00A8FF), Color(0xFF34C8FF)).forEach { c ->
                        Text(
                            text = "HITS",
                            color = c,
                            fontFamily = SFProDisplay,
                            fontSize = 18.sp,
                            lineHeight = 16.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = (-0.5).sp,
                        )
                    }
                }
                "country" -> Box(contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.size(56.dp)) {
                        val path = Path()
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val outer = size.minDimension * 0.48f
                        val inner = outer * 0.40f
                        for (i in 0 until 10) {
                            val angle = Math.toRadians((i * 36 - 90).toDouble())
                            val r = if (i % 2 == 0) outer else inner
                            val x = cx + (r * cos(angle)).toFloat()
                            val y = cy + (r * sin(angle)).toFloat()
                            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        }
                        path.close()
                        drawPath(path, color = Color(0xFFFFC400))
                    }
                    Text(
                        text = "COUNTRY",
                        color = Color(0xFF0057E7),
                        fontFamily = SFProDisplay,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = (-0.5).sp,
                    )
                }
                "musica" -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "MÚSICA",
                        color = Color(0xFFE91E8C),
                        fontFamily = SFProDisplay,
                        fontSize = 17.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.Black,
                    )
                    Text(
                        text = "UNO",
                        color = Color(0xFFE91E8C),
                        fontFamily = SFProDisplay,
                        fontSize = 20.sp,
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.Black,
                    )
                }
                "club" -> Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .border(2.5.dp, Color(0xFF1D1D1F), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "club",
                        color = Color(0xFF1D1D1F),
                        fontFamily = SFProDisplay,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = (-1).sp,
                    )
                }
                else -> Text(
                    text = "Chill",
                    color = Color(0xFF00A8FF),
                    fontFamily = SFProDisplay,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = (-1).sp,
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "♪music ",
                color = Color(0xFF1D1D1F),
                fontFamily = SFProText,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.2).sp,
            )
            Text(
                text = "radio",
                color = accent,
                fontFamily = SFProText,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.2).sp,
            )
        }
    }
}

/**
 * Authentic Apple Music "Music That Never Stops" concentric ripple circle station card.
 * Drawn via Compose Canvas so artwork is razor sharp immediately with zero loading failures.
 */
@Composable
fun AppleConcentricStationCard(
    genreTitle: String,
    subtitle: String = "Radio Station",
    baseColor: Color,
    ringColor: Color,
    size: Dp = 166.dp,
    onClick: () -> Unit,
) {
    val onBg = MaterialTheme.colorScheme.onBackground
    val secondary = MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = Modifier
            .width(size)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            ),
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(14.dp))
                .background(baseColor),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(this.size.width / 2f, this.size.height / 2f)
                val maxR = this.size.maxDimension * 0.78f
                val step = this.size.minDimension * 0.055f
                var r = step
                var idx = 0
                while (r <= maxR) {
                    drawCircle(
                        color = ringColor.copy(alpha = if (idx % 2 == 0) 0.50f else 0.22f),
                        radius = r,
                        center = center,
                        style = Stroke(width = step * 0.48f),
                    )
                    r += step
                    idx++
                }
            }
            Text(
                text = "♪music",
                color = Color.White.copy(alpha = 0.92f),
                fontFamily = SFProText,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp),
            )
            Text(
                text = genreTitle,
                color = Color.White,
                fontFamily = SFProDisplay,
                fontSize = if (genreTitle.length > 9) 21.sp else 26.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.6).sp,
                textAlign = TextAlign.Center,
                maxLines = 2,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 10.dp),
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = genreTitle,
            color = onBg,
            fontFamily = SFProText,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = subtitle,
            color = secondary,
            fontFamily = SFProText,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Authentic Apple Music "Daily Top 100" chart card featuring the crisp white header
 * and colorful pixelated mosaic block grid drawn on Canvas.
 */
@Composable
fun AppleTop100MosaicCard(
    region: String,
    palette: List<Color>,
    size: Dp = 160.dp,
    onClick: () -> Unit,
) {
    val isDark = LocalAppleDark.current
    val onBg = MaterialTheme.colorScheme.onBackground
    val secondary = MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = Modifier
            .width(size)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            ),
    ) {
        Column(
            modifier = Modifier
                .size(size)
                .shadow(
                    elevation = if (isDark) 0.dp else 6.dp,
                    shape = RoundedCornerShape(14.dp),
                    ambientColor = Color.Black.copy(alpha = 0.08f),
                    spotColor = Color.Black.copy(alpha = 0.12f),
                )
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White)
                .padding(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "Top 100",
                    color = Color(0xFF1D1D1F),
                    fontFamily = SFProDisplay,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.3).sp,
                )
                Text(
                    text = "♪music",
                    color = Color(0xFF1D1D1F),
                    fontFamily = SFProText,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            Text(
                text = region,
                color = Color(0xFF1D1D1F),
                fontFamily = SFProDisplay,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.3).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(10.dp))
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(4.dp)),
            ) {
                val cols = 6
                val rows = 4
                val cellW = this.size.width / cols
                val cellH = this.size.height / rows
                for (r in 0 until rows) {
                    for (c in 0 until cols) {
                        val t = (c.toFloat() / (cols - 1))
                        val base = palette[(r * 2 + c) % palette.size]
                        val alpha = 0.45f + 0.55f * (1f - (r.toFloat() / rows) * 0.45f)
                        drawRect(
                            color = base.copy(alpha = (alpha * (0.78f + t * 0.22f)).coerceIn(0.35f, 1f)),
                            topLeft = Offset(c * cellW, r * cellH),
                            size = Size(cellW + 0.8f, cellH + 0.8f),
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Top 100: $region",
            color = onBg,
            fontFamily = SFProText,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = "Apple Music",
            color = secondary,
            fontFamily = SFProText,
            fontSize = 13.sp,
            maxLines = 1,
        )
    }
}

/**
 * Authentic Apple Music "City Charts" Top 25 card with crisp white header and rounded photo/gradient panel.
 */
@OptIn(ExperimentalGlideComposeApi::class)
@Composable
fun AppleCityChartCard(
    city: String,
    gradientColors: List<Color>,
    imageUrl: String = "",
    size: Dp = 160.dp,
    onClick: () -> Unit,
) {
    val isDark = LocalAppleDark.current
    val onBg = MaterialTheme.colorScheme.onBackground
    val secondary = MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = Modifier
            .width(size)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            ),
    ) {
        Column(
            modifier = Modifier
                .size(size)
                .shadow(
                    elevation = if (isDark) 0.dp else 6.dp,
                    shape = RoundedCornerShape(14.dp),
                    ambientColor = Color.Black.copy(alpha = 0.08f),
                    spotColor = Color.Black.copy(alpha = 0.12f),
                )
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White)
                .padding(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "Top 25",
                    color = Color(0xFF1D1D1F),
                    fontFamily = SFProDisplay,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "♪music",
                    color = Color(0xFF1D1D1F),
                    fontFamily = SFProText,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            Text(
                text = city,
                color = Color(0xFF1D1D1F),
                fontFamily = SFProDisplay,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Brush.linearGradient(gradientColors)),
            ) {
                if (imageUrl.isNotBlank()) {
                    GlideImage(
                        model = imageUrl,
                        contentDescription = city,
                        contentScale = ContentScale.Crop,
                        loading = placeholder(R.drawable.placeholder),
                        failure = placeholder(R.drawable.placeholder),
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Top 25: $city",
            color = onBg,
            fontFamily = SFProText,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = "Apple Music",
            color = secondary,
            fontFamily = SFProText,
            fontSize = 13.sp,
        )
    }
}

/**
 * Authentic Apple Music "Replay All Time" editorial hero card seen on the real Home screen.
 */
@Composable
fun AppleReplayHeroCard(
    title: String = "All Time",
    eyebrow: String = "Replay",
    subtitle: String = "Your most played songs, artists, and mixes.",
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .width(236.dp)
            .height(292.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF00D2B8),
                        Color(0xFFFF2D7A),
                        Color(0xFFFF6B00),
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(700f, 900f),
                ),
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(18.dp),
    ) {
        Text(
            text = "♪music",
            color = Color.White.copy(alpha = 0.95f),
            fontFamily = SFProText,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.TopEnd),
        )
        Column(modifier = Modifier.align(Alignment.CenterStart)) {
            Text(
                text = eyebrow,
                color = Color.White,
                fontFamily = SFProDisplay,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.4).sp,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = title,
                color = Color.White,
                fontFamily = SFProDisplay,
                fontSize = 40.sp,
                lineHeight = 42.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-1.4).sp,
            )
        }
        Column(modifier = Modifier.align(Alignment.BottomStart)) {
            Text(
                text = "Made for You",
                color = Color.White.copy(alpha = 0.92f),
                fontFamily = SFProText,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = Color.White.copy(alpha = 0.88f),
                fontFamily = SFProText,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Authentic Apple Music "More to Explore" row with crisp hairline divider and chevron. */
@Composable
fun AppleExploreListRow(
    title: String,
    showDivider: Boolean,
    onClick: () -> Unit,
) {
    val onBg = MaterialTheme.colorScheme.onBackground
    val secondary = MaterialTheme.colorScheme.onSurfaceVariant
    val dividerColor = MaterialTheme.colorScheme.outlineVariant

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
        ) {
            Text(
                text = title,
                color = onBg,
                fontFamily = SFProText,
                fontSize = 17.sp,
                fontWeight = FontWeight.Medium,
            )
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = secondary.copy(alpha = 0.6f),
                modifier = Modifier.size(20.dp),
            )
        }
        if (showDivider) {
            HorizontalDivider(
                color = dividerColor.copy(alpha = 0.55f),
                thickness = 0.5.dp,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp),
            )
        }
    }
}
