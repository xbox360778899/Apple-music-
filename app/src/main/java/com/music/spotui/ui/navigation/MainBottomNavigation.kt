package com.music.spotui.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.Interaction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.music.spotui.ui.components.MiniPlayer
import com.music.spotui.ui.theme.AppPalette
import com.music.spotui.ui.theme.LocalAppleDark
import com.music.spotui.ui.theme.SFProText
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

class NoRippleInteractionSource : MutableInteractionSource {
    override val interactions: Flow<Interaction> = emptyFlow()
    override suspend fun emit(interaction: Interaction) {}
    override fun tryEmit(interaction: Interaction) = true
}

/**
 * Authentic floating rounded pill 5-tab navigation bar matching the real Apple Music
 * Android app: frosted dark/light capsule with soft active highlight + floating mini-player above.
 */
@Composable
fun MainBottomNavigation(
    navController: NavHostController,
    bottomBarState: MutableState<Boolean>,
    bottomBarPlayerState: MutableState<Boolean>,
) {
    val isDark = LocalAppleDark.current
    val navItems = listOf(
        Routes.Home,
        Routes.Browse,
        Routes.Radio,
        Routes.Library,
        Routes.Search,
    )

    val pillBg = if (isDark) Color(0xF01C1C1E) else Color(0xF7F7F7F8)
    val pillBorder = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f)
    val activeTint = if (isDark) Color(0xFF0A84FF) else Color(0xFF007AFF)
    val inactiveTint = if (isDark) Color.White else Color.Black
    val pillShape = RoundedCornerShape(50)

    AnimatedVisibility(
        visible = bottomBarState.value,
        enter = slideInVertically(initialOffsetY = { it }),
        exit = slideOutVertically(targetOffsetY = { it }),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp),
        ) {
            AnimatedVisibility(
                visible = bottomBarPlayerState.value,
                enter = slideInVertically(initialOffsetY = { it }),
                exit = slideOutVertically(targetOffsetY = { it }),
            ) {
                Box(modifier = Modifier.padding(bottom = 8.dp)) {
                    MiniPlayer(navController)
                }
            }

            // Floating full-pill tab bar — 1:1 replica of Apple Music 7.1.0 screenshot
            Row(
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .shadow(
                        elevation = if (isDark) 14.dp else 10.dp,
                        shape = pillShape,
                        ambientColor = Color.Black.copy(alpha = if (isDark) 0.55f else 0.08f),
                        spotColor = Color.Black.copy(alpha = if (isDark) 0.55f else 0.10f),
                    )
                    .clip(pillShape)
                    .background(pillBg)
                    .border(0.75.dp, pillBorder, pillShape)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            ) {
                val navStack by navController.currentBackStackEntryAsState()
                val currentRoute = navStack?.destination?.route

                navItems.forEach { item ->
                    val selected = currentRoute == item.route
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clickable(
                                interactionSource = NoRippleInteractionSource(),
                                indication = null,
                            ) {
                                navController.navigate(item.route) {
                                    navController.graph.startDestinationRoute?.let {
                                        popUpTo(item.route)
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                    ) {
                        Icon(
                            painter = painterResource(id = item.icon),
                            contentDescription = item.label,
                            tint = if (selected) activeTint else inactiveTint,
                            modifier = Modifier.size(24.dp),
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = item.label,
                            color = if (selected) activeTint else inactiveTint,
                            fontFamily = SFProText,
                            fontSize = 10.5.sp,
                            letterSpacing = 0.1.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.navigationBarsPadding())
        }
    }
}
