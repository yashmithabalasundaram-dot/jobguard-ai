package com.jobguardai.jobguardai.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.jobguardai.jobguardai.data.local.SessionManager
import com.jobguardai.jobguardai.ui.components.AIActivityConsentDialog
import com.jobguardai.jobguardai.ui.components.JobCard
import com.jobguardai.jobguardai.ui.navigation.MainTabCoordinator
import com.jobguardai.jobguardai.ui.navigation.ScreenRoutes
import com.jobguardai.jobguardai.ui.theme.BackgroundLight
import com.jobguardai.jobguardai.ui.theme.DarkCharcoalText
import com.jobguardai.jobguardai.ui.theme.DeepTealPrimary
import com.jobguardai.jobguardai.ui.theme.EmeraldSecondary
import com.jobguardai.jobguardai.ui.theme.FreshTealAccent
import com.jobguardai.jobguardai.ui.theme.GlassWhite
import com.jobguardai.jobguardai.ui.theme.HeroGradientEnd
import com.jobguardai.jobguardai.ui.theme.HeroGradientStart
import com.jobguardai.jobguardai.ui.theme.JobguardAiTheme
import com.jobguardai.jobguardai.ui.theme.MintGreenHighlight
import com.jobguardai.jobguardai.ui.theme.MutedGreyGreenText
import com.jobguardai.jobguardai.ui.theme.SoftAmberTint
import com.jobguardai.jobguardai.ui.theme.SoftSkyTint
import com.jobguardai.jobguardai.ui.theme.SubtleGreyGreenBorder
import com.jobguardai.jobguardai.viewmodel.DashboardUiState
import com.jobguardai.jobguardai.viewmodel.DashboardViewModel

@Composable
fun HomeDashboardScreen(
    navController: NavController,
    dashboardViewModel: DashboardViewModel = viewModel()
) {
    val context = LocalContext.current
    val isDark by com.jobguardai.jobguardai.ui.theme.ThemeManager.isDarkTheme.collectAsState()
    val headerTextColor = if (isDark) Color.White else DarkCharcoalText
    val session = remember { SessionManager.getInstance(context) }
    var showConsentDialog by remember { mutableStateOf(!session.hasSeenTrackingConsent()) }

    if (showConsentDialog) {
        AIActivityConsentDialog(
            onDismiss = { showConsentDialog = false }
        )
    }

    val uiState by dashboardViewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {
        dashboardViewModel.refreshStats()
    }

    val rawGreeting = when (val state = uiState) {
        is DashboardUiState.Success -> state.stats.greeting
        else -> ""
    }
    val userName = remember(rawGreeting) {
        val afterComma = rawGreeting.substringAfter(",", "").replace("👋", "").trim()
        afterComma.ifBlank { session.getUserName().trim() }
    }
    val currentHour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
    val timeGreeting = when (currentHour) {
        in 5..11 -> "Good Morning"
        in 12..16 -> "Good Afternoon"
        in 17..20 -> "Good Evening"
        else -> "Good Night"
    }
    val greeting = if (userName.isNotBlank()) "$timeGreeting, $userName 👋" else "$timeGreeting 👋"

    val profilePct = when (val state = uiState) {
        is DashboardUiState.Success -> state.stats.profileCompletion
        else -> 0
    }

    val savedCount = when (val state = uiState) {
        is DashboardUiState.Success -> state.stats.totalSavedJobs.toString()
        else -> "0"
    }

    val appCount = when (val state = uiState) {
        is DashboardUiState.Success -> state.stats.totalApplications.toString()
        else -> "0"
    }

    val placementCount = when (val state = uiState) {
        is DashboardUiState.Success -> state.stats.totalPlacements.toString()
        else -> "0"
    }

    val jobsList = when (val state = uiState) {
        is DashboardUiState.Success -> state.recommendedJobs
        else -> emptyList()
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
    ) {
        val maxContainerWidth = if (maxWidth > 600.dp) 650.dp else maxWidth

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = maxContainerWidth)
                .align(Alignment.TopCenter)
        ) {
            // Trending Curved Gradient Header with Glassmorphic Search & Action Pills
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(HeroGradientStart, HeroGradientEnd)
                        )
                    )
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = greeting,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                letterSpacing = (-0.3).sp
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            // Live AI Guard Status Pill
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(GlassWhite)
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(FreshTealAccent)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Default.Shield,
                                    contentDescription = null,
                                    tint = MintGreenHighlight,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "AI Guard Active",
                                    fontSize = 11.sp,
                                    color = MintGreenHighlight,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(GlassWhite),
                                contentAlignment = Alignment.Center
                            ) {
                                IconButton(
                                    onClick = { navController.navigate(ScreenRoutes.Notifications.route) },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Notifications,
                                        contentDescription = "Notifications",
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(GlassWhite),
                                contentAlignment = Alignment.Center
                            ) {
                                IconButton(
                                    onClick = { navController.navigate(ScreenRoutes.SettingsPrivacy.route) },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Settings,
                                        contentDescription = "Settings",
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Integrated Pill Search Bar inside Header
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { MainTabCoordinator.selectTab(1) },
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White.copy(alpha = 0.76f),
                        border = BorderStroke(
                            width = 1.2.dp,
                            brush = androidx.compose.ui.graphics.Brush.linearGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.92f),
                                    Color(0x66A5B4FC)
                                )
                            )
                        ),
                        shadowElevation = 8.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .background(
                                    brush = androidx.compose.ui.graphics.Brush.linearGradient(
                                        colors = listOf(
                                            Color.White.copy(alpha = 0.35f),
                                            Color(0x22E0E7FF)
                                        )
                                    )
                                )
                                .padding(horizontal = 14.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = EmeraldSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Search Android jobs, skills, companies...",
                                color = MutedGreyGreenText,
                                fontSize = 14.sp,
                                modifier = Modifier.weight(1f)
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF4F46E5).copy(alpha = 0.14f))
                                    .border(1.dp, Color.White.copy(alpha = 0.75f), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "AI Filter",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldSecondary
                                )
                            }
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Bento AI Resume Match Hero Card with Circular Progress Ring
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.80f)),
                        border = BorderStroke(
                            width = 1.2.dp,
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.94f),
                                    Color(0x66A5B4FC)
                                )
                            )
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            Color(0x44E0E7FF),
                                            Color.White.copy(alpha = 0.35f)
                                        )
                                    )
                                )
                                .padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = EmeraldSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = "AI MATCH SCORE",
                                        color = EmeraldSecondary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.8.sp
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Profile Optimization",
                                    color = DarkCharcoalText,
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = if (profilePct > 30) "Your profile is optimized for verified engineering vacancies." else "Upload your resume to unlock tailored AI job matches.",
                                    color = MutedGreyGreenText,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp
                                )

                                Spacer(modifier = Modifier.height(14.dp))

                                Button(
                                    onClick = { navController.navigate(ScreenRoutes.UploadResume.route) },
                                    shape = RoundedCornerShape(50),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = DeepTealPrimary,
                                        contentColor = Color.White
                                    )
                                ) {
                                    Text(
                                        text = "Optimize Resume",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                            }

                            // Circular Ring Progress Gauge
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(84.dp)
                            ) {
                                val sweep = (profilePct.coerceIn(0, 100) / 100f) * 360f
                                Canvas(modifier = Modifier.size(84.dp)) {
                                    drawArc(
                                        color = SubtleGreyGreenBorder,
                                        startAngle = -90f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        style = Stroke(width = 9.dp.toPx(), cap = StrokeCap.Round)
                                    )
                                    drawArc(
                                        brush = Brush.sweepGradient(
                                            colors = listOf(EmeraldSecondary, FreshTealAccent, EmeraldSecondary)
                                        ),
                                        startAngle = -90f,
                                        sweepAngle = sweep,
                                        useCenter = false,
                                        style = Stroke(width = 9.dp.toPx(), cap = StrokeCap.Round)
                                    )
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "$profilePct%",
                                        fontSize = 19.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = DeepTealPrimary
                                    )
                                    Text(
                                        text = "Ready",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MutedGreyGreenText
                                    )
                                }
                            }
                        }
                    }
                }

                // Bento Quick Stats Row (Real Backend Counts)
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatCard(
                            label = "Saved",
                            count = savedCount,
                            icon = Icons.Default.Bookmark,
                            tint = EmeraldSecondary,
                            bgTint = MintGreenHighlight,
                            modifier = Modifier.weight(1f)
                        ) { MainTabCoordinator.selectTab(2) }
                        StatCard(
                            label = "Applied",
                            count = appCount,
                            icon = Icons.Default.WorkOutline,
                            tint = Color(0xFF2563EB),
                            bgTint = SoftSkyTint,
                            modifier = Modifier.weight(1f)
                        ) { MainTabCoordinator.selectTab(3) }
                        StatCard(
                            label = "Placements",
                            count = placementCount,
                            icon = Icons.Default.School,
                            tint = Color(0xFFD97706),
                            bgTint = SoftAmberTint,
                            modifier = Modifier.weight(1f)
                        ) { navController.navigate(ScreenRoutes.PlacementOpportunities.route) }
                    }
                }

                // Squircle Quick Actions Row
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        QuickNavChip("Search Jobs", Icons.Default.Search, SoftSkyTint, Color(0xFF2563EB)) {
                            MainTabCoordinator.selectTab(1)
                        }
                        QuickNavChip("Upload Resume", Icons.Default.UploadFile, MintGreenHighlight, EmeraldSecondary) {
                            navController.navigate(ScreenRoutes.UploadResume.route)
                        }
                        QuickNavChip("Free Courses", Icons.Default.School, SoftAmberTint, Color(0xFFD97706)) {
                            navController.navigate(ScreenRoutes.FreeCourses.route)
                        }
                        QuickNavChip("Skill Gaps", Icons.Default.AutoAwesome, Color(0xFFF3E8FF), Color(0xFF7C3AED)) {
                            navController.navigate(ScreenRoutes.SkillGapAnalysis.route)
                        }
                    }
                }

                // Section Header: Recommended Jobs for You
                item {
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Recommended for You",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = headerTextColor,
                            letterSpacing = (-0.2).sp
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.82f))
                                .border(1.dp, Color.White.copy(alpha = 0.92f), RoundedCornerShape(50))
                                .clickable { MainTabCoordinator.selectTab(1) }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "See All ›",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldSecondary
                            )
                        }
                    }
                }

                if (uiState is DashboardUiState.Loading) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = EmeraldSecondary)
                        }
                    }
                } else if (jobsList.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No recommended vacancies found yet.",
                                fontSize = 14.sp,
                                color = MutedGreyGreenText
                            )
                        }
                    }
                } else {
                    items(jobsList, key = { it.id }) { job ->
                        JobCard(
                            job = job,
                            onClick = { navController.navigate(ScreenRoutes.JobDetails.createRoute(job.id)) }
                        )
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
fun StatCard(
    label: String,
    count: String,
    icon: ImageVector = Icons.Default.WorkOutline,
    tint: Color = EmeraldSecondary,
    bgTint: Color = MintGreenHighlight,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.78f)),
        border = BorderStroke(
            width = 1.2.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.94f),
                    Color(0x66A5B4FC)
                )
            )
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.34f),
                            Color(0x22E0E7FF)
                        )
                    )
                )
                .padding(12.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(bgTint),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = tint,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = count,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                color = DarkCharcoalText
            )
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = MutedGreyGreenText
            )
        }
    }
}

@Composable
fun QuickNavChip(
    title: String,
    icon: ImageVector,
    bgTint: Color = MintGreenHighlight,
    iconTint: Color = EmeraldSecondary,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(horizontal = 4.dp, vertical = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(bgTint.copy(alpha = 0.84f))
                .border(1.2.dp, Color.White.copy(alpha = 0.88f), RoundedCornerShape(18.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = iconTint,
                modifier = Modifier.size(24.dp)
            )
        }
        val isDark by com.jobguardai.jobguardai.ui.theme.ThemeManager.isDarkTheme.collectAsState()
        Spacer(modifier = Modifier.height(7.dp))
        Text(
            text = title,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (isDark) Color.White else DarkCharcoalText
        )
    }
}

@Preview(showBackground = true)
@Composable
fun HomeDashboardScreenPreview() {
    JobguardAiTheme {
        HomeDashboardScreen(rememberNavController())
    }
}
