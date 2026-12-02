package com.jobguardai.jobguardai.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.jobguardai.jobguardai.ui.components.PrimaryButton
import com.jobguardai.jobguardai.ui.navigation.ScreenRoutes
import com.jobguardai.jobguardai.ui.theme.AccentGreen
import com.jobguardai.jobguardai.ui.theme.BackgroundLight
import com.jobguardai.jobguardai.ui.theme.BorderColor
import com.jobguardai.jobguardai.ui.theme.DeepTealPrimary
import com.jobguardai.jobguardai.ui.theme.JobguardAiTheme
import com.jobguardai.jobguardai.ui.theme.TextPrimary
import com.jobguardai.jobguardai.ui.theme.TextSecondary
import com.jobguardai.jobguardai.ui.theme.WarningRed
import com.jobguardai.jobguardai.viewmodel.JobViewModel

@Composable
fun JobDetailsScreen(
    navController: NavController,
    jobId: String = "job_1",
    jobViewModel: JobViewModel = viewModel()
) {
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    LaunchedEffect(jobId) {
        jobViewModel.selectJob(jobId)
    }

    val selectedJob by jobViewModel.selectedJob.collectAsState()
    val currentJobMatch by jobViewModel.currentJobMatch.collectAsState()

    val title = selectedJob?.title ?: "Senior Android Developer"
    val company = selectedJob?.effectiveCompany ?: "TechCorp Solutions"
    val location = selectedJob?.location ?: "San Francisco, CA"
    val workMode = selectedJob?.effectiveWorkMode ?: "Remote"
    val sourceName = selectedJob?.effectiveSourceName ?: "Verified Partner"
    val salary = selectedJob?.salary ?: "Competitive"
    val description = selectedJob?.description ?: "We are seeking a talented Senior Android Developer to lead our mobile team in building next-gen AI driven mobile applications using Jetpack Compose, Kotlin Coroutines, and Clean MVVM Architecture."
    val isScam = selectedJob?.isScamFlagged ?: (jobId == "job_4")
    val isSaved = selectedJob?.isSaved ?: false
    val scamReason = selectedJob?.scamReason ?: "Requires upfront fee. Do not pay money."
    val externalUrl = selectedJob?.externalUrl ?: ""

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundLight)
            .padding(20.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { navController.popBackStack() }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = TextPrimary
                    )
                }
                Text(text = "Job Details", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            }

            IconButton(onClick = {
                selectedJob?.let { jobViewModel.toggleSave(it) }
            }) {
                Icon(
                    imageVector = if (isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                    contentDescription = "Save Job",
                    tint = if (isSaved) DeepTealPrimary else TextSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Column(modifier = Modifier.fillMaxWidth()) {
            Text(text = title, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = "$company • $location", fontSize = 14.sp, color = TextSecondary)
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Structured Metadata Column - Eliminates horizontal crowding & vertical letter wrap
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(BorderColor.copy(alpha = 0.6f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = workMode,
                        fontSize = 12.sp,
                        color = TextPrimary,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(DeepTealPrimary.copy(alpha = 0.12f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = selectedJob?.type ?: "Full-Time",
                        fontSize = 12.sp,
                        color = DeepTealPrimary,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .clip(RoundedCornerShape(6.dp))
                        .background(AccentGreen.copy(alpha = 0.12f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = salary,
                        fontSize = 12.sp,
                        color = DeepTealPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Clean verified source indicator line
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Shield,
                    contentDescription = null,
                    tint = DeepTealPrimary,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Source: $sourceName",
                    fontSize = 12.sp,
                    color = DeepTealPrimary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (isScam) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = WarningRed.copy(alpha = 0.15f))
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Default.Warning, contentDescription = null, tint = WarningRed)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "SCAM WARNING: $scamReason",
                        color = WarningRed,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }
        } else {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = AccentGreen.copy(alpha = 0.15f))
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Default.Shield, contentDescription = null, tint = AccentGreen)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "AUTHORIZED OFFICIAL LISTING: Verified HTTPS source ($sourceName). Match score: ${selectedJob?.matchScore ?: 85}%.",
                        color = AccentGreen,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // AI Job Advisor & Best Choice Fit Card
        if (currentJobMatch != null) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFF0FDF4)),
                border = BorderStroke(1.dp, AccentGreen.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = null, tint = AccentGreen, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "AI Job Advisor: Best Choice Fit",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = DeepTealPrimary
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(AccentGreen)
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "${currentJobMatch!!.compatibility_score}% Match",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = currentJobMatch!!.recommendation_choice.ifBlank { "Recommended match based on your resume profile." },
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = DeepTealPrimary
                    )

                    if (currentJobMatch!!.explanation.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = currentJobMatch!!.explanation,
                            fontSize = 12.sp,
                            color = TextSecondary,
                            lineHeight = 17.sp
                        )
                    }

                    if (currentJobMatch!!.matched_skills.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Matching Skills Detected: " + currentJobMatch!!.matched_skills.take(5).joinToString(", "),
                            fontSize = 11.sp,
                            color = AccentGreen,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (currentJobMatch!!.ai_application_pitch.isNotBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.White)
                                .padding(10.dp)
                        ) {
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "AI Application Pitch:",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = DeepTealPrimary
                                    )
                                    TextButton(
                                        onClick = {
                                            clipboardManager.setText(AnnotatedString(currentJobMatch!!.ai_application_pitch))
                                            Toast.makeText(context, "AI Pitch copied! You can paste it into the employer portal.", Toast.LENGTH_SHORT).show()
                                        },
                                        contentPadding = PaddingValues(0.dp)
                                    ) {
                                        Icon(imageVector = Icons.Default.ContentCopy, contentDescription = null, tint = DeepTealPrimary, modifier = Modifier.size(13.dp))
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(text = "Copy Pitch", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = DeepTealPrimary)
                                    }
                                }
                                Text(
                                    text = currentJobMatch!!.ai_application_pitch,
                                    fontSize = 12.sp,
                                    color = TextPrimary,
                                    lineHeight = 16.sp
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Official Offer Details & Direct Company Contact Card
        val companyEmail = selectedJob?.companyEmail?.trim() ?: ""
        val companyPhone = selectedJob?.companyPhone?.trim() ?: ""
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(text = "Official Offer & Company Details", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = "• Compensation Offer: $salary", fontSize = 13.sp, color = TextPrimary, fontWeight = FontWeight.Medium)
                Text(text = "• Work Mode & Type: $workMode • ${selectedJob?.type ?: "Full-Time"}", fontSize = 13.sp, color = TextSecondary)
                Text(text = "• Experience Required: ${selectedJob?.experience ?: "Not Specified"}", fontSize = 13.sp, color = TextSecondary)
                if (externalUrl.isNotBlank()) {
                    Text(text = "• Official Portal: ${externalUrl.take(48)}${if (externalUrl.length > 48) "..." else ""}", fontSize = 12.sp, color = DeepTealPrimary)
                }
                if (companyEmail.isNotBlank()) {
                    Text(text = "• Official Company Email: $companyEmail", fontSize = 12.sp, color = DeepTealPrimary, fontWeight = FontWeight.SemiBold)
                }
                if (companyPhone.isNotBlank()) {
                    Text(text = "• Official Company Phone: $companyPhone", fontSize = 12.sp, color = DeepTealPrimary, fontWeight = FontWeight.SemiBold)
                }

                if (companyEmail.isNotBlank() || companyPhone.isNotBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        if (companyEmail.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    try {
                                        uriHandler.openUri("mailto:$companyEmail?subject=${android.net.Uri.encode("Application for $title")}")
                                    } catch (_: Exception) { }
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(text = "Email Company", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = DeepTealPrimary)
                            }
                        }
                        if (companyPhone.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    try {
                                        uriHandler.openUri("tel:$companyPhone")
                                    } catch (_: Exception) { }
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(text = "Call Company", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = DeepTealPrimary)
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(text = "Job Description", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = description,
            fontSize = 14.sp,
            color = TextPrimary,
            lineHeight = 22.sp
        )

        val requirements = selectedJob?.requirements ?: emptyList()
        if (requirements.isNotEmpty()) {
            Spacer(modifier = Modifier.height(18.dp))
            Text(text = "Key Requirements", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Spacer(modifier = Modifier.height(6.dp))
            requirements.forEach { req ->
                Text(text = "• $req", fontSize = 13.sp, color = TextSecondary, lineHeight = 20.sp)
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        // If official external link is available
        if (externalUrl.isNotBlank()) {
            OutlinedButton(
                onClick = {
                    navController.navigate(
                        ScreenRoutes.CareerPortalViewer.createRoute(
                            url = externalUrl,
                            jobId = jobId,
                            title = selectedJob?.title ?: "Career Portal",
                            company = selectedJob?.company ?: ""
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.OpenInBrowser,
                    contentDescription = null,
                    tint = DeepTealPrimary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "View Official Portal Listing",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = DeepTealPrimary
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        OutlinedButton(
            onClick = { navController.navigate(ScreenRoutes.CustomizedResume.createRoute(jobId)) },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = null,
                tint = DeepTealPrimary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Tailor Resume for this Vacancy (AI)",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = DeepTealPrimary
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        PrimaryButton(
            text = "Review & Apply with AI Assistant",
            onClick = { navController.navigate(ScreenRoutes.ReviewApplication.createRoute(jobId)) }
        )
    }
}

@Preview(showBackground = true)
@Composable
fun JobDetailsScreenPreview() {
    JobguardAiTheme {
        JobDetailsScreen(rememberNavController())
    }
}
