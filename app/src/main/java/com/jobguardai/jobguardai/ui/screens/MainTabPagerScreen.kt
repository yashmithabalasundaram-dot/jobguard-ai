package com.jobguardai.jobguardai.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.navigation.NavController
import com.jobguardai.jobguardai.ui.navigation.MainTabCoordinator
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun MainTabPagerScreen(
    navController: NavController,
    initialTab: Int = 0
) {
    val coroutineScope = rememberCoroutineScope()
    val pagerState = rememberPagerState(initialPage = initialTab) { 6 }
    val isDraggingBar by MainTabCoordinator.isDraggingBar.collectAsState()

    BackHandler(enabled = pagerState.currentPage > 0) {
        coroutineScope.launch {
            pagerState.animateScrollToPage(
                page = 0,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
            )
        }
    }

    // Sync continuous page + offset to Coordinator so the bottom pill glides 1:1 with finger swipes
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage + pagerState.currentPageOffsetFraction }
            .collect { position ->
                MainTabCoordinator.onPagerScrolled(position)
                if (!MainTabCoordinator.isDraggingBar.value) {
                    MainTabCoordinator.onPageChanged(position.roundToInt())
                }
            }
    }

    // Smooth 1:1 continuous scroll ONLY while user is actively dragging across the bottom bar
    LaunchedEffect(Unit) {
        MainTabCoordinator.continuousDragRequest.collectLatest { fraction ->
            if (MainTabCoordinator.isDraggingBar.value) {
                val nearest = fraction.roundToInt().coerceIn(0, 5)
                val offset = (fraction - nearest).coerceIn(-0.5f, 0.5f)
                pagerState.scrollToPage(nearest, offset)
            }
        }
    }

    // Smooth spring snap when a tab is tapped or finger is released after dragging
    LaunchedEffect(Unit) {
        MainTabCoordinator.tabScrollRequest.collectLatest { targetPage ->
            pagerState.animateScrollToPage(
                page = targetPage.coerceIn(0, 5),
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
    }

    // Safety net: never allow the pager to stay settled between two pages
    LaunchedEffect(pagerState.isScrollInProgress, isDraggingBar) {
        if (!pagerState.isScrollInProgress && !isDraggingBar && abs(pagerState.currentPageOffsetFraction) > 0.01f) {
            val snapPage = (pagerState.currentPage + pagerState.currentPageOffsetFraction)
                .roundToInt()
                .coerceIn(0, 5)
            pagerState.animateScrollToPage(
                page = snapPage,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
    }

    // When initialTab changes from external navigation route
    LaunchedEffect(initialTab) {
        if (pagerState.currentPage != initialTab) {
            pagerState.animateScrollToPage(
                page = initialTab,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
    }

    HorizontalPager(
        state = pagerState,
        modifier = Modifier.fillMaxSize(),
        beyondViewportPageCount = 1,
        userScrollEnabled = true
    ) { page ->
        when (page) {
            0 -> HomeDashboardScreen(navController = navController)
            1 -> SearchJobsScreen(navController = navController)
            2 -> SavedJobsScreen(navController = navController)
            3 -> ApplicationTrackerScreen(navController = navController)
            4 -> OfficeVaultScreen(navController = navController)
            5 -> MyProfileScreen(navController = navController)
        }
    }
}
