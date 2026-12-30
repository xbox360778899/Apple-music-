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

    val pillBg = if (isDark) Color(0xEC1C1C1E) else Color(0xF0FFFFFF)
    val pillBorder = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f)
    val activeCapsule = if (isDark) Color.White.copy(alpha = 0.14f) else AppPalette.copy(alpha = 0.10f)
    val activeTint = AppPalette
    val inactiveTint = if (isDark) Color(0xFFD1D1D6) else Color(0xFF3C3C43).copy(alpha = 0.72f)

    AnimatedVisibility(
        visible = bottomBarState.value,
        enter = slideInVertically(initialOffsetY = { it }),
        exit = slideOutVertically(targetOffsetY = { it }),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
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

            // Floating rounded pill tab bar (matches real Apple Music Android screenshots)
            Row(
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
                    .shadow(
                        elevation = if (isDark) 10.dp else 14.dp,
                        shape = RoundedCornerShape(34.dp),
                        ambientColor = Color.Black.copy(alpha = if (isDark) 0.45f else 0.12f),
                        spotColor = Color.Black.copy(alpha = if (isDark) 0.45f else 0.14f),
                    )
                    .clip(RoundedCornerShape(34.dp))
                    .background(pillBg)
                    .border(0.6.dp, pillBorder, RoundedCornerShape(34.dp))
                    .padding(horizontal = 6.dp, vertical = 5.dp),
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
                            .height(50.dp)
                            .clip(RoundedCornerShape(26.dp))
                            .background(if (selected) activeCapsule else Color.Transparent)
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
                            modifier = Modifier.size(21.dp),
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = item.label,
                            color = if (selected) activeTint else inactiveTint,
                            fontFamily = SFProText,
                            fontSize = 10.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.navigationBarsPadding())
        }
    }
}
