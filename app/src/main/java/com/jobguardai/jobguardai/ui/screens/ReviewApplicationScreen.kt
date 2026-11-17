package com.jobguardai.jobguardai.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.jobguardai.jobguardai.ui.components.InputField
import com.jobguardai.jobguardai.ui.components.PrimaryButton
import com.jobguardai.jobguardai.ui.navigation.ScreenRoutes
import com.jobguardai.jobguardai.ui.theme.AccentGreen
import com.jobguardai.jobguardai.ui.theme.BackgroundLight
import com.jobguardai.jobguardai.ui.theme.DeepTealPrimary
import com.jobguardai.jobguardai.ui.theme.EmeraldSecondary
import com.jobguardai.jobguardai.ui.theme.JobguardAiTheme
import com.jobguardai.jobguardai.ui.theme.TextPrimary
import com.jobguardai.jobguardai.ui.theme.TextSecondary
import com.jobguardai.jobguardai.ui.theme.WarningOrange
import com.jobguardai.jobguardai.viewmodel.ApplicationViewModel
import com.jobguardai.jobguardai.viewmodel.JobViewModel
import com.jobguardai.jobguardai.viewmodel.ResumeViewModel

@Composable
fun ReviewApplicationScreen(
    navController: NavController,
    jobId: String = "job_1",
    applicationViewModel: ApplicationViewModel = viewModel(),
    resumeViewModel: ResumeViewModel = viewModel(),
    jobViewModel: JobViewModel = viewModel()
) {
    val context = LocalContext.current
    var coverNote by remember { mutableStateOf("") }
    var useCustomizedResume by remember { mutableStateOf(true) }
    var includeCoverLetter by remember { mutableStateOf(true) }
    var explicitConsentConfirmed by remember { mutableStateOf(false) }

    val resume by resumeViewModel.selectedResume.collectAsState()
    val customizedResume by applicationViewModel.customizedResume.collectAsState()
    val coverLetter by applicationViewModel.coverLetter.collectAsState()
    val applyAiResult by applicationViewModel.applyAiResult.collectAsState()
    val isApplyingAi by applicationViewModel.isApplyingAi.collectAsState()
    val applyAiError by applicationViewModel.applyAiError.collectAsState()

    val allJobs by jobViewModel.allJobs.collectAsState()
    val selectedJobState by jobViewModel.selectedJob.collectAsState()
    val selectedJob = selectedJobState ?: allJobs.find { it.id == jobId }

    LaunchedEffect(jobId) {
        jobViewModel.selectJob(jobId)
        applicationViewModel.loadCustomizedResume(jobId)
    }

    LaunchedEffect(applyAiResult) {
        if (applyAiResult != null) {
            val redirectUrl = applyAiResult!!.redirect_url
            if (!redirectUrl.isNullOrBlank()) {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(redirectUrl))
                context.startActivity(intent)
            }
            navController.navigate(ScreenRoutes.ApplicationSubmitted.route)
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
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { navController.popBackStack() }) {
                Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
            }
            Spacer(modifier = Modifier.width(4.dp))
            Column {
                Text(
                    text = "Apply with AI Assistant",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = "Review verified application details before submission",
                    fontSize = 12.sp,
                    color = TextSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Vacancy Summary Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = selectedJob?.title ?: "Mobile Software Engineer",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${selectedJob?.company ?: "Company"} • ${selectedJob?.location ?: "Location"}",
                    fontSize = 13.sp,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(AccentGreen.copy(alpha = 0.15f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "${selectedJob?.matchScore ?: 85}% Compatible",
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = AccentGreen
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "• ${selectedJob?.type ?: "Full-Time"}", fontSize = 12.sp, color = TextSecondary)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Section: Resume Selection (Original vs Customized)
        Card(
            modifier = Modifier.fillMaxWidth(),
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.Description, contentDescription = null, tint = DeepTealPrimary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = "Resume for this Opening", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TextPrimary)
                    }

                    OutlinedButton(
                        onClick = { navController.navigate(ScreenRoutes.CustomizedResume.createRoute(jobId)) }
                    ) {
                        Text("Customize ›", fontSize = 11.sp)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (customizedResume != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = useCustomizedResume,
                            onCheckedChange = { useCustomizedResume = it },
                            colors = CheckboxDefaults.colors(checkedColor = DeepTealPrimary)
                        )
                        Column {
                            Text(text = "Use Tailored Resume (${customizedResume!!.target_company})", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = TextPrimary)
                            Text(text = "Highlights matching skills without altering factual history.", fontSize = 11.sp, color = TextSecondary)
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = !useCustomizedResume || customizedResume == null,
                        onCheckedChange = { if (it) useCustomizedResume = false },
                        colors = CheckboxDefaults.colors(checkedColor = DeepTealPrimary)
                    )
                    Column {
                        Text(text = "Use Standard Profile Resume (${resume?.fileName ?: "resume.pdf"})", fontSize = 13.sp, color = TextPrimary)
                        Text(text = "Default ATS evaluated resume on file.", fontSize = 11.sp, color = TextSecondary)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Cover Letter Option
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = includeCoverLetter,
                        onCheckedChange = { includeCoverLetter = it },
                        colors = CheckboxDefaults.colors(checkedColor = DeepTealPrimary)
                    )
                    Text(text = "Attach AI-Crafted Cover Letter", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TextPrimary)
                }

                if (includeCoverLetter && coverLetter != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(BackgroundLight)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = coverLetter!!.letter_content.take(220) + "...",
                            fontSize = 12.sp,
                            color = TextSecondary,
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Optional Recruiter Note
        InputField(
            value = coverNote,
            onValueChange = { coverNote = it },
            label = "Personal Note to Recruiter (Optional)",
            placeholder = "Add a quick personalized note...",
            singleLine = false
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Application Method Notice
        val isExternal = !selectedJob?.externalUrl.isNullOrBlank()
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = if (isExternal) Color(0xFFEFF6FF) else Color(0xFFF0FDF4))
        ) {
            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (isExternal) Icons.Default.OpenInNew else Icons.Default.Shield,
                    contentDescription = null,
                    tint = if (isExternal) Color(0xFF2563EB) else AccentGreen,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isExternal)
                        "Method B: External Opening — JobGuard AI will open the official portal and assist you in submitting your approved details."
                    else
                        "Method A: Direct Integrated Submission — Application will be transmitted securely to the company.",
                    fontSize = 11.sp,
                    color = TextPrimary,
                    lineHeight = 15.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Explicit User Consent Checkbox (Mandatory)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = explicitConsentConfirmed,
                onCheckedChange = { explicitConsentConfirmed = it },
                colors = CheckboxDefaults.colors(checkedColor = DeepTealPrimary)
            )
            Text(
                text = "I have reviewed my application details and explicitly approve submitting this application.",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = TextPrimary
            )
        }

        if (!applyAiError.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = applyAiError!!, color = Color.Red, fontSize = 12.sp)
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Final "Apply with AI" Button
        PrimaryButton(
            text = if (isApplyingAi) "Submitting Application with AI..." else "Apply with AI Now",
            enabled = explicitConsentConfirmed && !isApplyingAi,
            onClick = {
                val chosenCustId = if (useCustomizedResume) customizedResume?.id else null
                applicationViewModel.confirmApplyWithAI(
                    jobId = jobId,
                    customizedResumeId = chosenCustId,
                    includeCoverLetter = includeCoverLetter,
                    coverNote = coverNote
                )
            }
        )

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Preview(showBackground = true)
@Composable
fun ReviewApplicationScreenPreview() {
    JobguardAiTheme {
        ReviewApplicationScreen(rememberNavController())
    }
}
