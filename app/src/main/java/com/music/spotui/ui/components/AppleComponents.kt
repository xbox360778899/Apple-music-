package com.music.spotui.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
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
import com.music.spotui.ui.theme.AppPalette
import com.music.spotui.ui.theme.SFProDisplay
import com.music.spotui.ui.theme.SFProText

// Authentic iOS Apple Music UI building blocks (12dp corner radius, #FA2D48 red, SF Pro scale).

/** Large Apple Music page title (34pt bold), e.g. "Listen Now", "New", "Radio", "Library", "Search". */
@Composable
fun AppleLargeTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        color = MaterialTheme.colorScheme.onBackground,
        fontFamily = SFProDisplay,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.8).sp,
        modifier = modifier.padding(horizontal = 20.dp, vertical = 10.dp),
    )
}

/** Clean SF Symbol person.circle profile button (replaces generic initial letter avatars). */
@Composable
fun AppleProfileIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = AppPalette,
    size: Dp = 32.dp,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(36.dp)
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            ),
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_sf_person_circle),
            contentDescription = "Profile",
            tint = tint,
            modifier = Modifier.size(size),
        )
    }
}

/** Apple Music section header with an optional red "See All" action. */
@Composable
fun AppleSectionHeader(
    title: String,
    onSeeAllClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 10.dp),
    ) {
        Text(
            text = title,
            color = MaterialTheme.colorScheme.onBackground,
            fontFamily = SFProDisplay,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.5).sp,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (onSeeAllClick != null) {
            Text(
                text = "See All",
                color = AppPalette,
                fontFamily = SFProText,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { onSeeAllClick() }
                    .padding(horizontal = 6.dp, vertical = 4.dp),
            )
        }
    }
}

/** Apple Music list row: 12dp rounded artwork, SF Pro Text title & subtitle. */
@OptIn(ExperimentalGlideComposeApi::class)
@Composable
fun AppleListRow(
    imageUrl: String,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    circleArtwork: Boolean = false,
    placeholderColor: Color = MaterialTheme.colorScheme.surfaceVariant,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { onClick() }
            .padding(horizontal = 20.dp, vertical = 7.dp),
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(
                    if (circleArtwork) CircleShape
                    else RoundedCornerShape(12.dp)
                )
                .background(placeholderColor),
        ) {
            if (imageUrl.isNotBlank()) {
                GlideImage(
                    model = imageUrl,
                    contentScale = ContentScale.Crop,
                    contentDescription = "",
                    loading = placeholder(R.drawable.placeholder),
                    failure = placeholder(R.drawable.placeholder),
                    modifier = Modifier.size(56.dp),
                )
            }
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = MaterialTheme.colorScheme.onBackground,
                fontFamily = SFProText,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = SFProText,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
    }
}

/** Apple Music artwork card used in carousels: 12dp rounded cover + SF Pro Text labels. */
@OptIn(ExperimentalGlideComposeApi::class)
@Composable
fun AppleArtworkCard(
    imageUrl: String,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 172.dp,
    circleArtwork: Boolean = false,
) {
    Column(
        horizontalAlignment = if (circleArtwork) Alignment.CenterHorizontally else Alignment.Start,
        modifier = modifier
            .width(size)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { onClick() },
    ) {
        GlideImage(
            model = imageUrl,
            contentScale = ContentScale.Crop,
            contentDescription = "",
            loading = placeholder(R.drawable.placeholder),
            failure = placeholder(R.drawable.placeholder),
            modifier = Modifier
                .size(size)
                .clip(
                    if (circleArtwork) CircleShape
                    else RoundedCornerShape(12.dp)
                )
                .background(MaterialTheme.colorScheme.surfaceVariant),
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = title,
            color = MaterialTheme.colorScheme.onBackground,
            fontFamily = SFProText,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = if (circleArtwork) TextAlign.Center else TextAlign.Start,
        )
        if (subtitle.isNotBlank()) {
            Text(
                text = subtitle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontFamily = SFProText,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = if (circleArtwork) TextAlign.Center else TextAlign.Start,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}

/** Small icon tile (history, local files, etc.) in Apple Music 12dp style. */
@Composable
fun AppleIconTile(
    painter: Painter,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    containerColor: Color = AppPalette,
    iconTint: Color = Color.White,
    size: Dp = 56.dp,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(containerColor),
    ) {
        Icon(
            painter = painter,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(size * 0.45f),
        )
    }
}
