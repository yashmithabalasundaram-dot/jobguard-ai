package com.jobguardai.jobguardai.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.jobguardai.jobguardai.data.remote.RoadmapTaskDto
import com.jobguardai.jobguardai.ui.navigation.ScreenRoutes
import com.jobguardai.jobguardai.ui.theme.AccentGreen
import com.jobguardai.jobguardai.ui.theme.BackgroundLight
import com.jobguardai.jobguardai.ui.theme.DeepTealPrimary
import com.jobguardai.jobguardai.ui.theme.EmeraldSecondary
import com.jobguardai.jobguardai.ui.theme.JobguardAiTheme
import com.jobguardai.jobguardai.ui.theme.TextPrimary
import com.jobguardai.jobguardai.ui.theme.TextSecondary
import com.jobguardai.jobguardai.ui.theme.WarningOrange
import com.jobguardai.jobguardai.viewmodel.CareerCoachViewModel

@Composable
fun AILearningRoadmapScreen(
    navController: NavController,
    viewModel: CareerCoachViewModel = viewModel()
) {
    val context = LocalContext.current
    val roadmapState by viewModel.roadmapState.collectAsState()
    val isLoading by viewModel.isLoadingRoadmap.collectAsState()
    val selectedType by viewModel.selectedRoadmapType.collectAsState()
    val weeklyHours by viewModel.weeklyHours.collectAsState()

    LaunchedEffect(selectedType) {
        viewModel.loadCurrentRoadmap(selectedType)
    }

    val tabs = listOf(
        "before_applying" to "Improve Before Applying",
        "while_working" to "Improve While Working"
    )
    val currentTabIndex = if (selectedType == "while_working") 1 else 0

    val roadmap = roadmapState?.roadmap
    val tasks = roadmapState?.tasks ?: emptyList()
    val isPaused = (roadmap?.status == "paused")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundLight)
            .padding(20.dp)
    ) {
        // Top Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { navController.popBackStack() }) {
                    Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "AI Roadmap",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(DeepTealPrimary.copy(alpha = 0.1f))
                        .clickable { navController.navigate(ScreenRoutes.FreeCourses.route) }
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.MenuBook,
                            contentDescription = null,
                            tint = DeepTealPrimary,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Free Courses",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = DeepTealPrimary
                        )
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                IconButton(onClick = { viewModel.loadCurrentRoadmap(selectedType) }) {
                    Icon(imageVector = Icons.Default.Refresh, contentDescription = "Refresh", tint = DeepTealPrimary)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Tabs to switch mode
        TabRow(
            selectedTabIndex = currentTabIndex,
            containerColor = Color.White,
            contentColor = DeepTealPrimary,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
        ) {
            tabs.forEachIndexed { index, pair ->
                Tab(
                    selected = (currentTabIndex == index),
                    onClick = {
                        viewModel.setRoadmapType(pair.first)
                        viewModel.generateRoadmap(pair.first, "Senior Android Developer", if (pair.first == "while_working") 6 else 12)
                    },
                    text = {
                        Text(
                            text = pair.second,
                            fontWeight = if (currentTabIndex == index) FontWeight.Bold else FontWeight.Normal,
                            fontSize = 13.sp,
                            color = if (currentTabIndex == index) DeepTealPrimary else TextSecondary
                        )
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Mode Explanatory Card & Progress Overview
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (selectedType == "while_working")
                                "Skill Development While Working"
                            else
                                "Skill Development Before Applying",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (selectedType == "while_working")
                                "Paced at $weeklyHours hrs/week • Manageable alongside employment"
                            else
                                "Intensive path • Maximizes job readiness before applying",
                            fontSize = 12.sp,
                            color = TextSecondary
                        )
                    }

                    if (roadmap != null) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isPaused) WarningOrange.copy(alpha = 0.15f) else AccentGreen.copy(alpha = 0.15f))
                                .clickable { viewModel.toggleRoadmapPause() }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                                    contentDescription = null,
                                    tint = if (isPaused) WarningOrange else AccentGreen,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = if (isPaused) "Paused (Resume)" else "Active (Pause)",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isPaused) WarningOrange else AccentGreen
                                )
                            }
                        }
                    }
                }

                // Hours budget selector for While Working
                if (selectedType == "while_working") {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = "Weekly Study Budget: ", fontSize = 12.sp, color = TextSecondary)
                        listOf(4, 6, 8, 12).forEach { hrs ->
                            val isSel = (weeklyHours == hrs)
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 4.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSel) DeepTealPrimary else BackgroundLight)
                                    .clickable {
                                        viewModel.setWeeklyHours(hrs)
                                        viewModel.generateRoadmap("while_working", "Senior Android Developer", hrs)
                                    }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "${hrs}h",
                                    fontSize = 11.sp,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSel) Color.White else TextPrimary
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Progress Bar
                val pct = roadmap?.completionPct ?: 0
                val completed = roadmap?.completedTasks ?: 0
                val total = roadmap?.totalTasks ?: tasks.size

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "Completed: $completed of $total milestones", fontSize = 12.sp, color = TextSecondary)
                    Text(text = "$pct%", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = DeepTealPrimary)
                }

                Spacer(modifier = Modifier.height(6.dp))

                LinearProgressIndicator(
                    progress = { pct / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = EmeraldSecondary,
                    trackColor = BackgroundLight
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = DeepTealPrimary)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(text = "Curating AI roadmap milestones...", fontSize = 13.sp, color = TextSecondary)
                }
            }
        } else if (tasks.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = "No roadmap milestones available.", fontSize = 14.sp, color = TextSecondary)
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = { viewModel.generateRoadmap(selectedType, "Senior Android Developer", weeklyHours) },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = DeepTealPrimary)
                    ) {
                        Text(text = "Generate Roadmap Now")
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(tasks) { task ->
                    TaskCard(
                        task = task,
                        isWhileWorking = (selectedType == "while_working"),
                        onToggleStatus = { viewModel.updateTaskStatus(task.id, task.status) },
                        onOpenUrl = { url ->
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                            context.startActivity(intent)
                        },
                        onOpenGuide = { skill ->
                            navController.navigate(ScreenRoutes.SkillGuide.createRoute(skill))
                        },
                        onTakeAssessment = { skill ->
                            navController.navigate(ScreenRoutes.SkillAssessment.createRoute(skill))
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun TaskCard(
    task: RoadmapTaskDto,
    isWhileWorking: Boolean,
    onToggleStatus: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onOpenGuide: (String) -> Unit,
    onTakeAssessment: (String) -> Unit
) {
    val isCompleted = (task.status == "completed")
    val isInProgress = (task.status == "in_progress")

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            // Header Row: Week/Priority Badge & Estimated Time
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (task.isCheckpoint) EmeraldSecondary.copy(alpha = 0.15f)
                                else DeepTealPrimary.copy(alpha = 0.1f)
                            )
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (task.isCheckpoint) "CHECKPOINT"
                            else if (isWhileWorking) "WEEK ${task.weekNumber}"
                            else "PRIORITY #${task.priorityOrder}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (task.isCheckpoint) EmeraldSecondary else DeepTealPrimary
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Text(
                        text = "Skill: ${task.skillName}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextSecondary
                    )
                }

                // Estimated time label
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Default.Schedule, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(13.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(text = "~${task.estimatedHours} hrs (est.)", fontSize = 11.sp, color = TextSecondary)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Title
            Text(
                text = task.title,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Learning Objective
            Text(
                text = "🎯 Objective: ${task.learningObjective}",
                fontSize = 13.sp,
                color = TextPrimary,
                lineHeight = 18.sp
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Beginner Explanation
            Text(
                text = "💡 Concept: ${task.beginnerExplanation}",
                fontSize = 12.sp,
                color = TextSecondary,
                lineHeight = 17.sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Hands-on Project
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(BackgroundLight)
                    .padding(10.dp)
            ) {
                Text(
                    text = "🛠️ Practice Task: ${task.practiceProject}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextPrimary,
                    lineHeight = 16.sp
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Action row: 10-Point Guide & Take Assessment
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(DeepTealPrimary.copy(alpha = 0.08f))
                        .clickable { onOpenGuide(task.skillName) }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.MenuBook,
                            contentDescription = null,
                            tint = DeepTealPrimary,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "10-Point Guide",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = DeepTealPrimary
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(EmeraldSecondary.copy(alpha = 0.12f))
                        .clickable { onTakeAssessment(task.skillName) }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Quiz,
                            contentDescription = null,
                            tint = EmeraldSecondary,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Take Assessment",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Footer Row: Official Course Link & Interactive Status Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (task.resourceUrl.isNotBlank()) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onOpenUrl(task.resourceUrl) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(imageVector = Icons.Default.MenuBook, contentDescription = null, tint = DeepTealPrimary, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (task.resourceTitle.isNotBlank()) task.resourceTitle else "Official Guide",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = DeepTealPrimary,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Icon(imageVector = Icons.Default.OpenInNew, contentDescription = null, tint = DeepTealPrimary, modifier = Modifier.size(11.dp))
                    }
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }

                // Status Button / Chip
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            when {
                                isCompleted -> AccentGreen.copy(alpha = 0.15f)
                                isInProgress -> WarningOrange.copy(alpha = 0.15f)
                                else -> BackgroundLight
                            }
                        )
                        .clickable { onToggleStatus() }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = when {
                                isCompleted -> Icons.Default.CheckCircle
                                isInProgress -> Icons.Default.HourglassTop
                                else -> Icons.Default.RadioButtonUnchecked
                            },
                            contentDescription = null,
                            tint = when {
                                isCompleted -> AccentGreen
                                isInProgress -> WarningOrange
                                else -> TextSecondary
                            },
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = when {
                                isCompleted -> "Completed ✓"
                                isInProgress -> "In Progress"
                                else -> "Not Started"
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = when {
                                isCompleted -> AccentGreen
                                isInProgress -> WarningOrange
                                else -> TextSecondary
                            }
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun AILearningRoadmapScreenPreview() {
    JobguardAiTheme {
        AILearningRoadmapScreen(rememberNavController())
    }
}
