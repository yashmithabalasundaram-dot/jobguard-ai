package com.jobguardai.jobguardai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.jobguardai.jobguardai.data.model.Job
import com.jobguardai.jobguardai.ui.components.JobCard
import com.jobguardai.jobguardai.ui.navigation.ScreenRoutes
import com.jobguardai.jobguardai.ui.theme.BackgroundLight
import com.jobguardai.jobguardai.ui.theme.BluePrimary
import com.jobguardai.jobguardai.ui.theme.BorderColor
import com.jobguardai.jobguardai.ui.theme.JobguardAiTheme
import com.jobguardai.jobguardai.ui.theme.TextPrimary
import com.jobguardai.jobguardai.ui.theme.TextSecondary
import com.jobguardai.jobguardai.ui.theme.TypedBlackText
import com.jobguardai.jobguardai.viewmodel.JobViewModel
import kotlinx.coroutines.launch

@Composable
fun SearchJobsScreen(
    navController: NavController,
    jobViewModel: JobViewModel = viewModel()
) {
    var searchQuery by remember { mutableStateOf("") }
    val allJobs by jobViewModel.allJobs.collectAsState()
    val currentTab by com.jobguardai.jobguardai.ui.navigation.MainTabCoordinator.currentTab.collectAsState()
    LaunchedEffect(currentTab) {
        if (currentTab == 1) {
            jobViewModel.refreshAllJobs()
        }
    }
    val isGlobalLoading by jobViewModel.isLoading.collectAsState()
    var displayJobs by remember(allJobs) { mutableStateOf(allJobs) }
    var isSearching by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(allJobs, searchQuery) {
        if (searchQuery.isBlank()) {
            displayJobs = allJobs
        } else {
            // Instant local filter while debounced online search runs
            val q = searchQuery.trim()
            displayJobs = allJobs.filter { job ->
                job.title.contains(q, ignoreCase = true) ||
                    job.effectiveCompany.contains(q, ignoreCase = true) ||
                    job.location.contains(q, ignoreCase = true) ||
                    job.skills.any { it.contains(q, ignoreCase = true) }
            }
            kotlinx.coroutines.delay(220)
            isSearching = displayJobs.isEmpty()
            displayJobs = jobViewModel.searchJobsOnline(q)
            isSearching = false
        }
    }

    val shouldShowLoading = (isSearching && displayJobs.isEmpty()) || (isGlobalLoading && allJobs.isEmpty())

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
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val isDark by com.jobguardai.jobguardai.ui.theme.ThemeManager.isDarkTheme.collectAsState()
                val titleClr = if (isDark) Color.White else TextPrimary
                IconButton(onClick = {
                    if (!navController.popBackStack()) {
                        com.jobguardai.jobguardai.ui.navigation.MainTabCoordinator.selectTab(0)
                    }
                }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = titleClr
                    )
                }
                Text(text = "Search Job Roles", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = titleClr)
            }
            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { query ->
                        searchQuery = query
                    },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text(text = "Search by role, company, skills...", color = TextSecondary) },
                    leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = null, tint = TextSecondary) },
                    shape = RoundedCornerShape(16.dp),
                    singleLine = true,
                    textStyle = TextStyle(color = TypedBlackText, fontSize = 14.sp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TypedBlackText,
                        unfocusedTextColor = TypedBlackText,
                        focusedBorderColor = BluePrimary.copy(alpha = 0.85f),
                        unfocusedBorderColor = Color.White.copy(alpha = 0.88f),
                        focusedContainerColor = Color.White.copy(alpha = 0.86f),
                        unfocusedContainerColor = Color.White.copy(alpha = 0.76f)
                    )
                )

                Spacer(modifier = Modifier.size(8.dp))

                IconButton(
                    onClick = { navController.navigate(ScreenRoutes.JobFilters.route) },
                    modifier = Modifier
                        .size(50.dp)
                        .background(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    BluePrimary.copy(alpha = 0.88f),
                                    Color(0xCC6366F1)
                                )
                            ),
                            shape = RoundedCornerShape(14.dp)
                        )
                        .border(1.2.dp, Color.White.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                ) {
                    Icon(imageVector = Icons.Default.FilterList, contentDescription = "Filters", tint = Color.White)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (shouldShowLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(
                            color = BluePrimary,
                            strokeWidth = 3.dp
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Loading verified job vacancies...",
                            color = TextSecondary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            } else if (displayJobs.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Text(
                            text = "No matching job roles found",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Try searching for a different skill, title, or company.",
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 13.sp
                        )
                    }
                }
            } else {
                Text(text = "Results (${displayJobs.size})", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color.White.copy(alpha = 0.85f))
                Spacer(modifier = Modifier.height(8.dp))

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(displayJobs, key = { it.id }) { job ->
                        JobCard(
                            job = job,
                            onClick = { navController.navigate(ScreenRoutes.JobDetails.createRoute(job.id)) },
                            onSaveClick = { jobViewModel.toggleSave(job) }
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun SearchJobsScreenPreview() {
    JobguardAiTheme {
        SearchJobsScreen(rememberNavController())
    }
}
