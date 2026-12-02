package com.jobguardai.jobguardai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.jobguardai.jobguardai.ui.components.JobCard
import com.jobguardai.jobguardai.ui.navigation.ScreenRoutes
import com.jobguardai.jobguardai.ui.theme.BackgroundLight
import com.jobguardai.jobguardai.ui.theme.JobguardAiTheme
import com.jobguardai.jobguardai.ui.theme.TextPrimary
import com.jobguardai.jobguardai.ui.theme.TextSecondary
import com.jobguardai.jobguardai.viewmodel.JobViewModel

@Composable
fun SavedJobsScreen(
    navController: NavController,
    jobViewModel: JobViewModel = viewModel()
) {
    LaunchedEffect(Unit) {
        jobViewModel.refreshSavedJobs()
    }

    val savedJobs by jobViewModel.savedJobs.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(androidx.compose.ui.graphics.Color.Transparent)
            .padding(16.dp)
    ) {
        val isDark by com.jobguardai.jobguardai.ui.theme.ThemeManager.isDarkTheme.collectAsState()
        val headerClr = if (isDark) androidx.compose.ui.graphics.Color.White else TextPrimary
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = {
                if (!navController.popBackStack()) {
                    com.jobguardai.jobguardai.ui.navigation.MainTabCoordinator.selectTab(0)
                }
            }) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = headerClr
                )
            }
            Text(text = "Saved Jobs (${savedJobs.size})", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = headerClr)
        }
        Spacer(modifier = Modifier.height(16.dp))

        if (savedJobs.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No saved jobs yet.\nBrowse listings and tap bookmark to save vacancies here.",
                    color = TextSecondary,
                    fontSize = 14.sp
                )
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(savedJobs, key = { it.id }) { job ->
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

@Preview(showBackground = true)
@Composable
fun SavedJobsScreenPreview() {
    JobguardAiTheme {
        SavedJobsScreen(rememberNavController())
    }
}
