package com.music.spotui.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.Interaction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
 * Authentic iOS Apple Music 5-tab bar: Home, New, Radio, Library, Search.
 * Translucent backdrop: rgba(255,255,255,0.8) light / rgba(0,0,0,0.8) dark
 * with crisp hairline divider and the floating 64dp mini-player directly above.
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

    // Exact translucent backdrop requested: rgba(255,255,255,0.8) light / rgba(0,0,0,0.8) dark.
    val tabBg = if (isDark) Color(0xCC000000) else Color(0xCCFFFFFF)
    val hairline = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.10f)
    val unselectedTint = if (isDark) Color(0xFF98989F) else Color(0xFF6E6E73)

    AnimatedVisibility(
        visible = bottomBarState.value,
        enter = slideInVertically(initialOffsetY = { it }),
        exit = slideOutVertically(targetOffsetY = { it }),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Floating 64dp mini-player perched right above the translucent tab bar.
            AnimatedVisibility(
                visible = bottomBarPlayerState.value,
                enter = slideInVertically(initialOffsetY = { it }),
                exit = slideOutVertically(targetOffsetY = { it }),
            ) {
                Box(modifier = Modifier.padding(bottom = 8.dp)) {
                    MiniPlayer(navController)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(tabBg),
            ) {
                HorizontalDivider(color = hairline, thickness = 0.5.dp)
                NavigationBar(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp),
                    containerColor = Color.Transparent,
                    tonalElevation = 0.dp,
                    windowInsets = WindowInsets(0, 0, 0, 0),
                ) {
                    val navStack by navController.currentBackStackEntryAsState()
                    val currentRoute = navStack?.destination?.route

                    navItems.forEach { item ->
                        val selected = currentRoute == item.route
                        NavigationBarItem(
                            selected = selected,
                            icon = {
                                Icon(
                                    painter = painterResource(id = item.icon),
                                    contentDescription = item.label,
                                    modifier = Modifier.size(22.dp),
                                )
                            },
                            label = {
                                Text(
                                    text = item.label,
                                    color = if (selected) AppPalette else unselectedTint,
                                    fontFamily = SFProText,
                                    fontSize = 10.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    maxLines = 1,
                                )
                            },
                            onClick = {
                                navController.navigate(item.route) {
                                    navController.graph.startDestinationRoute?.let {
                                        popUpTo(item.route)
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            alwaysShowLabel = true,
                            interactionSource = NoRippleInteractionSource(),
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = AppPalette,
                                unselectedIconColor = unselectedTint,
                                indicatorColor = Color.Transparent,
                            ),
                        )
                    }
                }
                Spacer(modifier = Modifier.navigationBarsPadding())
            }
        }
    }
}
