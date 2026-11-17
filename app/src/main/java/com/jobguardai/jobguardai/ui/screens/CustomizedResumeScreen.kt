package com.jobguardai.jobguardai.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.jobguardai.jobguardai.ui.components.InputField
import com.jobguardai.jobguardai.ui.components.PrimaryButton
import com.jobguardai.jobguardai.ui.navigation.ScreenRoutes
import com.jobguardai.jobguardai.ui.theme.AccentGreen
import com.jobguardai.jobguardai.ui.theme.BackgroundLight
import com.jobguardai.jobguardai.ui.theme.DeepTealPrimary
import com.jobguardai.jobguardai.ui.theme.EmeraldSecondary
import com.jobguardai.jobguardai.ui.theme.TextPrimary
import com.jobguardai.jobguardai.ui.theme.TextSecondary
import com.jobguardai.jobguardai.ui.theme.WarningOrange
import com.jobguardai.jobguardai.viewmodel.ApplicationViewModel
import com.jobguardai.jobguardai.viewmodel.ResumeViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomizedResumeScreen(
    navController: NavController,
    jobId: String,
    applicationViewModel: ApplicationViewModel = viewModel(),
    resumeViewModel: ResumeViewModel = viewModel()
) {
    val context = LocalContext.current
    val originalResume by resumeViewModel.selectedResume.collectAsState()
    val customizedResume by applicationViewModel.customizedResume.collectAsState()
    val coverLetter by applicationViewModel.coverLetter.collectAsState()
    val isLoading by applicationViewModel.isLoadingCustomization.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) } // 0: Customized, 1: Original Compare, 2: Cover Letter
    var isEditingSummary by remember { mutableStateOf(false) }
    var editedSummary by remember { mutableStateOf("") }

    LaunchedEffect(jobId) {
        applicationViewModel.loadCustomizedResume(jobId)
    }

    LaunchedEffect(customizedResume) {
        if (customizedResume != null && editedSummary.isBlank()) {
            editedSummary = customizedResume!!.customized_summary
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundLight)
            .padding(20.dp)
            .verticalScroll(rememberScrollState())
    ) {
        // Top Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { navController.popBackStack() }) {
                    Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
                Spacer(modifier = Modifier.width(4.dp))
                Column {
                    Text(
                        text = "AI Resume Customization",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = customizedResume?.target_company?.let { "Tailored for $it" } ?: "Vacancy-Specific Resume",
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                }
            }

            IconButton(onClick = { applicationViewModel.generateCustomizedResume(jobId) }) {
                Icon(imageVector = Icons.Default.Refresh, contentDescription = "Regenerate", tint = DeepTealPrimary)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Tabs: Customized vs Original vs Cover Letter
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = Color.White,
            contentColor = DeepTealPrimary,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Customized", fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Normal, fontSize = 12.sp) }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Compare Original", fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Normal, fontSize = 12.sp) }
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("Cover Letter", fontWeight = if (selectedTab == 2) FontWeight.Bold else FontWeight.Normal, fontSize = 12.sp) }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = DeepTealPrimary)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(text = "AI is aligning your verified skills with this vacancy...", fontSize = 13.sp, color = TextSecondary)
                }
            }
        } else if (customizedResume == null) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = "No tailored resume generated yet.", fontSize = 14.sp, color = TextSecondary)
                    Spacer(modifier = Modifier.height(12.dp))
                    PrimaryButton(text = "Generate Tailored Resume", onClick = { applicationViewModel.generateCustomizedResume(jobId) })
                }
            }
        } else {
            val cr = customizedResume!!

            // Status & Truthfulness Notice Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = "Status: ", fontSize = 12.sp, color = TextSecondary)
                            Text(
                                text = cr.status.uppercase(),
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = if (cr.status == "approved") AccentGreen else WarningOrange
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "100% Truthful: Preserves your actual employment & credentials without fabrication.",
                            fontSize = 11.sp,
                            color = TextSecondary
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        IconButton(
                            onClick = {
                                applicationViewModel.updateCustomizedResumeStatus(cr.id, "approved", editedSummary)
                                Toast.makeText(context, "Customized resume approved!", Toast.LENGTH_SHORT).show()
                            }
                        ) {
                            Icon(imageVector = Icons.Default.CheckCircle, contentDescription = "Approve", tint = AccentGreen)
                        }

                        IconButton(
                            onClick = {
                                applicationViewModel.updateCustomizedResumeStatus(cr.id, "rejected")
                                Toast.makeText(context, "Changes rejected. Original remains default.", Toast.LENGTH_SHORT).show()
                            }
                        ) {
                            Icon(imageVector = Icons.Default.Close, contentDescription = "Reject", tint = WarningOrange)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            when (selectedTab) {
                0 -> {
                    // Customized Resume View
                    // Professional Summary
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = null, tint = DeepTealPrimary, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(text = "Tailored Professional Summary", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TextPrimary)
                                }
                                IconButton(onClick = { isEditingSummary = !isEditingSummary }) {
                                    Icon(imageVector = Icons.Default.Edit, contentDescription = "Edit", tint = DeepTealPrimary, modifier = Modifier.size(16.dp))
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            if (isEditingSummary) {
                                InputField(
                                    value = editedSummary,
                                    onValueChange = { editedSummary = it },
                                    label = "Edit Summary",
                                    singleLine = false
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = {
                                        isEditingSummary = false
                                        applicationViewModel.updateCustomizedResumeStatus(cr.id, cr.status, editedSummary)
                                    }
                                ) {
                                    Text("Save Summary")
                                }
                            } else {
                                Text(
                                    text = editedSummary.ifBlank { cr.customized_summary },
                                    fontSize = 13.sp,
                                    color = TextPrimary,
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Highlighted Matching Skills
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(text = "Highlighted Matching Competencies", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TextPrimary)
                            Spacer(modifier = Modifier.height(10.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                cr.highlighted_skills.forEach { skill ->
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(DeepTealPrimary.copy(alpha = 0.12f))
                                            .padding(horizontal = 10.dp, vertical = 5.dp)
                                    ) {
                                        Text(text = "★ $skill", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = DeepTealPrimary)
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Suggested Improvements
                    if (cr.suggested_improvements.isNotEmpty()) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(imageVector = Icons.Default.Lightbulb, contentDescription = null, tint = WarningOrange, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(text = "Suggested Genuine Improvements", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TextPrimary)
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                cr.suggested_improvements.forEach { tip ->
                                    Text(text = "• $tip", fontSize = 12.sp, color = TextSecondary, modifier = Modifier.padding(vertical = 3.dp))
                                }
                            }
                        }
                    }
                }

                1 -> {
                    // Comparison with Original Resume
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(text = "Original Resume: ${originalResume?.fileName ?: "Profile Resume"}", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TextPrimary)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(text = "ATS Rating: ${originalResume?.overallScore ?: 80}%", fontSize = 12.sp, color = DeepTealPrimary, fontWeight = FontWeight.SemiBold)
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(text = "Extracted Skills:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                            Text(text = originalResume?.extractedSkills?.joinToString(", ") ?: "None listed", fontSize = 12.sp, color = TextSecondary)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(text = "Notice: Customization reorders emphasis to match ${cr.target_company} without altering your academic or employment history.", fontSize = 11.sp, color = TextSecondary)
                        }
                    }
                }

                2 -> {
                    // Cover Letter Tab
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(text = "Tailored Cover Letter", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = TextPrimary)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(text = "Addressed to: ${coverLetter?.company_name ?: cr.target_company}", fontSize = 12.sp, color = TextSecondary)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = coverLetter?.letter_content ?: "Cover letter generation in progress...",
                                fontSize = 13.sp,
                                color = TextPrimary,
                                lineHeight = 19.sp
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    modifier = Modifier.weight(1f),
                    onClick = {
                        Toast.makeText(context, "Exporting tailored resume as text...", Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Icon(imageVector = Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "Download", fontSize = 12.sp)
                }

                PrimaryButton(
                    text = "Apply with AI ›",
                    modifier = Modifier.weight(1.5f),
                    onClick = {
                        navController.navigate(ScreenRoutes.ReviewApplication.createRoute(jobId))
                    }
                )
            }
        }
    }
}

