package com.jobguardai.jobguardai.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.jobguardai.jobguardai.ui.components.PrimaryButton
import com.jobguardai.jobguardai.ui.navigation.ScreenRoutes
import com.jobguardai.jobguardai.ui.theme.AccentGreen
import com.jobguardai.jobguardai.ui.theme.BackgroundLight
import com.jobguardai.jobguardai.ui.theme.BorderColor
import com.jobguardai.jobguardai.ui.theme.DeepTealPrimary
import com.jobguardai.jobguardai.ui.theme.EmeraldSecondary
import com.jobguardai.jobguardai.ui.theme.TextPrimary
import com.jobguardai.jobguardai.ui.theme.TextSecondary
import com.jobguardai.jobguardai.ui.theme.WarningOrange
import com.jobguardai.jobguardai.viewmodel.CareerCoachViewModel
import com.jobguardai.jobguardai.viewmodel.ResumeViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ResumeAnalysisResultsScreen(
    navController: NavController,
    resumeViewModel: ResumeViewModel = viewModel(),
    careerCoachViewModel: CareerCoachViewModel = viewModel()
) {
    val context = LocalContext.current
    val resume by resumeViewModel.selectedResume.collectAsState()
    val matchedJobs by careerCoachViewModel.matchedJobs.collectAsState()
    val isLoadingMatches by careerCoachViewModel.isLoadingMatches.collectAsState()

    LaunchedEffect(resume) {
        careerCoachViewModel.loadMatchedJobs()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundLight)
            .padding(20.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { navController.popBackStack() }) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = TextPrimary
                )
            }
            Text(
                text = "AI Resume Insights & Matching",
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        }

        if (resume == null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "No resume uploaded yet. Upload your PDF or DOCX resume to analyze your skills and match with verified vacancies.",
                fontSize = 14.sp,
                color = TextSecondary
            )

            Spacer(modifier = Modifier.height(32.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.UploadFile,
                        contentDescription = null,
                        tint = DeepTealPrimary,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Upload Your Resume",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Our AI parses your skills, compares them against real job requirements, and identifies areas for growth.",
                        fontSize = 13.sp,
                        color = TextSecondary,
                        lineHeight = 18.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            PrimaryButton(
                text = "Upload Resume Now",
                onClick = { navController.navigate(ScreenRoutes.UploadResume.route) }
            )
        } else {
            val score = resume!!.overallScore
            val skills = resume!!.extractedSkills
            val suggestions = resume!!.improvementSuggestions
            val education = resume!!.extractedEducation
            val experience = resume!!.extractedExperience

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "File: ${resume!!.fileName} • Analyzed on ${resume!!.uploadDate}",
                fontSize = 13.sp,
                color = TextSecondary
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Score Banner Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ATS Readiness Score",
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (score >= 80) "Excellent profile match for mobile roles"
                            else "Good foundation; some key skills can be strengthened",
                            fontSize = 12.sp,
                            color = TextSecondary
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .clip(CircleShape)
                            .background(if (score >= 80) AccentGreen.copy(alpha = 0.15f) else WarningOrange.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$score%",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 20.sp,
                            color = if (score >= 80) AccentGreen else WarningOrange
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Extracted Skills
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, tint = AccentGreen, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Extracted Technical Skills (${skills.size})",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = TextPrimary
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (skills.isEmpty()) {
                        Text(text = "No explicit technical skills identified in text.", fontSize = 13.sp, color = TextSecondary)
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            skills.forEach { skill ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(AccentGreen.copy(alpha = 0.12f))
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Text(text = "✓ $skill", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = AccentGreen)
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Evidence-based AI Recommendations
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.Lightbulb, contentDescription = null, tint = WarningOrange, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "AI Improvement Suggestions",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = TextPrimary
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (suggestions.isEmpty()) {
                        Text(text = "Your resume meets all core formatting standards.", fontSize = 13.sp, color = TextSecondary)
                    } else {
                        suggestions.forEach { tip ->
                            Row(modifier = Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.Top) {
                                Text(text = "•", fontSize = 16.sp, color = WarningOrange, modifier = Modifier.padding(end = 8.dp))
                                Text(text = tip, fontSize = 13.sp, color = TextPrimary, lineHeight = 18.sp)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Section 3: The 4 Clear Choices
            Text(
                text = "Next Steps — Choose Your Path",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Select what you would like to do based on your analysis results:",
                fontSize = 13.sp,
                color = TextSecondary
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Choice 1: Improve Before Applying
            ChoiceCard(
                title = "1. Improve my skills before applying",
                subtitle = "Intensive personalized roadmap prioritizing critical skills to maximize interview success.",
                badge = "Recommended",
                onClick = {
                    careerCoachViewModel.setRoadmapType("before_applying")
                    navController.navigate(ScreenRoutes.AILearningRoadmap.route)
                }
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Choice 2: Find jobs I can apply for with current skills
            ChoiceCard(
                title = "2. Find jobs I can apply for with current skills",
                subtitle = "Browse live vacancies where your existing skills match right now with minimal gap.",
                badge = "Direct Match",
                onClick = { navController.navigate(ScreenRoutes.SearchJobs.route) }
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Choice 3: Improve my skills while working
            ChoiceCard(
                title = "3. Improve my skills while working",
                subtitle = "Flexible weekly tasks (5-8 hrs/week) designed for working professionals to upskill alongside a job.",
                badge = "Flexible Pace",
                onClick = {
                    careerCoachViewModel.setRoadmapType("while_working")
                    navController.navigate(ScreenRoutes.AILearningRoadmap.route)
                }
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Choice 4: Review my skill gaps & benchmark
            ChoiceCard(
                title = "4. Review skill gaps & detailed benchmark",
                subtitle = "See an interactive side-by-side gap analysis comparing your profile to target role benchmarks.",
                badge = "Gap Analysis",
                onClick = { navController.navigate(ScreenRoutes.SkillGapAnalysis.route) }
            )

            Spacer(modifier = Modifier.height(26.dp))

            // Section 2: Matched Real Available Jobs from MySQL
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Matched Available Vacancies",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                if (isLoadingMatches) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = DeepTealPrimary)
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Verified job listings from our database ranked by skill compatibility:",
                fontSize = 13.sp,
                color = TextSecondary
            )

            Spacer(modifier = Modifier.height(14.dp))

            if (matchedJobs.isEmpty() && !isLoadingMatches) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Text(
                        text = "No matching jobs found right now. You can adjust your target role or search filters.",
                        modifier = Modifier.padding(16.dp),
                        fontSize = 13.sp,
                        color = TextSecondary
                    )
                }
            } else {
                matchedJobs.take(5).forEach { job ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        shape = RoundedCornerShape(14.dp),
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
                                        text = job.title,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "${job.company} • ${job.location}",
                                        fontSize = 12.sp,
                                        color = TextSecondary
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(AccentGreen.copy(alpha = 0.15f))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "${job.matchScore}% Match",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = AccentGreen
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = job.explanation,
                                fontSize = 12.sp,
                                color = TextPrimary,
                                lineHeight = 16.sp
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            // Matched skills row
                            if (job.matchedSkills.isNotEmpty()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(text = "Matches: ", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = AccentGreen)
                                    Text(text = job.matchedSkills.joinToString(", "), fontSize = 11.sp, color = TextPrimary)
                                }
                            }

                            // Missing skills row
                            if (job.missingSkills.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(3.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(text = "Gaps: ", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = WarningOrange)
                                    Text(text = job.missingSkills.take(3).joinToString(", "), fontSize = 11.sp, color = TextSecondary)
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Verified: ${job.lastVerifiedDate}",
                                    fontSize = 10.sp,
                                    color = TextSecondary
                                )

                                if (job.externalUrl.isNotBlank()) {
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable {
                                                navController.navigate(
                                                    ScreenRoutes.CareerPortalViewer.createRoute(
                                                        url = job.externalUrl,
                                                        jobId = job.id,
                                                        title = job.title,
                                                        company = job.company
                                                    )
                                                )
                                            }
                                            .padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(text = "Apply on Source", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = DeepTealPrimary)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(imageVector = Icons.Default.OpenInNew, contentDescription = null, tint = DeepTealPrimary, modifier = Modifier.size(12.dp))
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(DeepTealPrimary.copy(alpha = 0.08f))
                                        .clickable {
                                            navController.navigate(ScreenRoutes.CustomizedResume.createRoute(job.id))
                                        }
                                        .padding(vertical = 7.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Tailor Resume",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = DeepTealPrimary
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(EmeraldSecondary)
                                        .clickable {
                                            navController.navigate(ScreenRoutes.ReviewApplication.createRoute(job.id))
                                        }
                                        .padding(vertical = 7.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Apply with AI",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ChoiceCard(
    title: String,
    subtitle: String,
    badge: String,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(DeepTealPrimary.copy(alpha = 0.1f))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = badge,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = DeepTealPrimary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = TextSecondary,
                    lineHeight = 16.sp
                )
            }

            Spacer(modifier = Modifier.width(12.dp))
            Icon(
                imageVector = Icons.Default.ArrowForward,
                contentDescription = null,
                tint = DeepTealPrimary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
