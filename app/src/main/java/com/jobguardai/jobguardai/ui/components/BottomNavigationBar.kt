package com.jobguardai.jobguardai.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.ManageSearch
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.jobguardai.jobguardai.ui.navigation.MainTabCoordinator
import com.jobguardai.jobguardai.ui.navigation.ScreenRoutes
import com.jobguardai.jobguardai.ui.theme.BorderColor
import com.jobguardai.jobguardai.ui.theme.DeepTealPrimary
import com.jobguardai.jobguardai.ui.theme.EmeraldSecondary
import com.jobguardai.jobguardai.ui.theme.MintGreenHighlight
import com.jobguardai.jobguardai.ui.theme.MutedGreyGreenText
import com.jobguardai.jobguardai.ui.theme.PureWhiteCard
import kotlin.math.abs
import kotlin.math.roundToInt

data class BottomNavItem(
    val title: String,
    val route: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

val bottomNavItems = listOf(
    BottomNavItem("Home", ScreenRoutes.HomeDashboard.route, Icons.Rounded.Home, Icons.Outlined.Home),
    BottomNavItem("Search", ScreenRoutes.SearchJobs.route, Icons.Rounded.ManageSearch, Icons.Rounded.Search),
    BottomNavItem("Saved", ScreenRoutes.SavedJobs.route, Icons.Rounded.Bookmark, Icons.Outlined.BookmarkBorder),
    BottomNavItem("Tracker", ScreenRoutes.ApplicationTracker.route, Icons.Rounded.FactCheck, Icons.Outlined.FactCheck),
    BottomNavItem("Vault", ScreenRoutes.OfficeVault.route, Icons.Rounded.Lock, Icons.Outlined.Lock),
    BottomNavItem("Profile", ScreenRoutes.MyProfile.route, Icons.Rounded.Person, Icons.Outlined.Person)
)

@Composable
fun BottomNavigationBar(navController: NavController) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    // Only show bottom nav on primary tab destinations
    val mainRoutes = bottomNavItems.map { it.route }
    if (currentRoute !in mainRoutes) return

    val currentTabIndex by MainTabCoordinator.currentTab.collectAsState()
    val pagerPosition by MainTabCoordinator.pagerPosition.collectAsState()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Cute small assistant rolling in an office chair with laptop above the active tab
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
                    .height(42.dp)
            ) {
                val tabW = constraints.maxWidth / bottomNavItems.size.toFloat()
                val charSizePx = with(androidx.compose.ui.platform.LocalDensity.current) { 40.dp.toPx() }
                val tiltDeg = ((pagerPosition - currentTabIndex) * 18f).coerceIn(-12f, 12f)
                CuteAssistantCharacter(
                    action = AssistantAction.ROLL_CHAIR,
                    size = 40.dp,
                    wheelPhase = pagerPosition,
                    chairTiltDeg = tiltDeg,
                    modifier = Modifier.offset {
                        val centerOffset = (tabW - charSizePx) / 2f
                        IntOffset((pagerPosition * tabW + centerOffset).roundToInt(), 0)
                    }
                )
            }

            Surface(
            modifier = Modifier
                .fillMaxWidth()
                // Unified touch & drag handler: tap snaps smoothly, drag slides both pill & pager 1:1
                .pointerInput(bottomNavItems.size) {
                    val touchSlop = viewConfiguration.touchSlop
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val tabWidth = size.width / bottomNavItems.size.toFloat()
                        val startX = down.position.x
                        var lastX = startX
                        var isDragging = false

                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id }
                                    ?: event.changes.firstOrNull()
                                    ?: break
                                lastX = change.position.x

                                if (!isDragging && abs(lastX - startX) > touchSlop) {
                                    isDragging = true
                                }

                                if (!change.pressed) {
                                    break
                                }

                                if (isDragging) {
                                    change.consume()
                                    val fraction = ((lastX / tabWidth) - 0.5f)
                                        .coerceIn(0f, bottomNavItems.lastIndex.toFloat())
                                    MainTabCoordinator.dragToFraction(fraction)
                                }
                            }
                        } finally {
                            val targetTab = (lastX / tabWidth)
                                .toInt()
                                .coerceIn(0, bottomNavItems.lastIndex)
                            MainTabCoordinator.selectTab(targetTab)
                        }
                    }
                },
            shape = RoundedCornerShape(26.dp),
            color = Color.White.copy(alpha = 0.72f),
            border = BorderStroke(
                width = 1.3.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.92f),
                        Color(0x66A5B4FC)
                    )
                )
            ),
            shadowElevation = 10.dp
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.42f),
                                Color(0x22E0E7FF)
                            )
                        )
                    )
                    .padding(horizontal = 8.dp, vertical = 8.dp)
            ) {
                val tabWidthPx = constraints.maxWidth / bottomNavItems.size.toFloat()
                val tabWidthDp = maxWidth / bottomNavItems.size

                // Continuously sliding pill indicator behind the icons
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset((pagerPosition * tabWidthPx).roundToInt(), 0)
                        }
                        .width(tabWidthDp)
                        .height(34.dp)
                        .padding(horizontal = 6.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF4F46E5).copy(alpha = 0.14f))
                        .border(1.dp, Color.White.copy(alpha = 0.75f), RoundedCornerShape(16.dp))
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    bottomNavItems.forEachIndexed { index, item ->
                        val isSelected = currentTabIndex == index
                        val iconTint by animateColorAsState(
                            targetValue = if (isSelected) EmeraldSecondary else MutedGreyGreenText,
                            label = "NavIconTint"
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(vertical = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier.height(30.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = item.title,
                                    tint = iconTint,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = item.title,
                                fontSize = 10.sp,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                color = if (isSelected) DeepTealPrimary else MutedGreyGreenText,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
        }
    }
}
