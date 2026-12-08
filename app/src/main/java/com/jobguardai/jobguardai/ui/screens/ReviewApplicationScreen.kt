package com.jobguardai.jobguardai.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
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
    val clipboardManager = LocalClipboardManager.current
    val session = remember { com.jobguardai.jobguardai.data.local.SessionManager.getInstance(context) }

    var firstName by remember { mutableStateOf(session.getUserName().substringBefore(" ").trim()) }
    var secondName by remember { mutableStateOf(session.getUserName().substringAfter(" ", "").trim()) }
    var applicantEmail by remember { mutableStateOf(session.getUserEmail()) }
    var applicantPhone by remember { mutableStateOf(session.getUserPhone()) }
    var applicantAge by remember { mutableStateOf(session.getUserAge()) }
    var applicantLocation by remember { mutableStateOf(session.getUserLocation()) }
    var editableCoverLetter by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    var coverNote by remember { mutableStateOf("") }
    var useCustomizedResume by remember { mutableStateOf(true) }
    var includeCoverLetter by remember { mutableStateOf(true) }
    var explicitConsentConfirmed by remember { mutableStateOf(false) }
    var showSubmissionConfirmationDialog by remember { mutableStateOf(false) }
    var pendingApplicationId by remember { mutableStateOf("") }

    val resume by resumeViewModel.selectedResume.collectAsState()
    val customizedResume by applicationViewModel.customizedResume.collectAsState()
    val coverLetter by applicationViewModel.coverLetter.collectAsState()

    LaunchedEffect(coverLetter) {
        if (editableCoverLetter.isBlank() && coverLetter != null) {
            editableCoverLetter = coverLetter!!.letter_content
        }
    }
    val applyAiResult by applicationViewModel.applyAiResult.collectAsState()
    val isApplyingAi by applicationViewModel.isApplyingAi.collectAsState()
    val applyAiError by applicationViewModel.applyAiError.collectAsState()

    val allJobs by jobViewModel.allJobs.collectAsState()
    val selectedJobState by jobViewModel.selectedJob.collectAsState()
    val selectedJob = selectedJobState ?: allJobs.find { it.id == jobId }
    val currentJobMatch by jobViewModel.currentJobMatch.collectAsState()

    LaunchedEffect(jobId) {
        jobViewModel.selectJob(jobId)
        applicationViewModel.loadCustomizedResume(jobId)
    }

    LaunchedEffect(applyAiResult) {
        val result = applyAiResult
        if (result != null) {
            val redirectUrl = result.redirect_url
            if (!redirectUrl.isNullOrBlank()) {
                pendingApplicationId = result.application_id ?: ""
                navController.navigate(
                    ScreenRoutes.CareerPortalViewer.createRoute(
                        url = redirectUrl,
                        jobId = jobId,
                        title = selectedJob?.title ?: "Career Portal",
                        company = selectedJob?.effectiveCompany ?: ""
                    )
                ) {
                    popUpTo(ScreenRoutes.JobDetails.route) { inclusive = false }
                }
            } else {
                navController.navigate(ScreenRoutes.ApplicationSubmitted.route)
            }
        }
    }

    if (showSubmissionConfirmationDialog) {
        AlertDialog(
            onDismissRequest = {
                showSubmissionConfirmationDialog = false
                navController.navigate(ScreenRoutes.ApplicationTracker.route) {
                    popUpTo(ScreenRoutes.JobDetails.route) { inclusive = false }
                }
            },
            title = {
                Text(
                    text = "Application Status Confirmation",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = TextPrimary
                )
            },
            text = {
                Column {
                    Text(
                        text = "JobGuard AI redirected you to the company's official career portal and saved this vacancy in your Application Tracker as \"Portal Visited\".",
                        fontSize = 13.sp,
                        color = TextSecondary,
                        lineHeight = 18.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Did you complete and submit your application and resume on their official portal?",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary,
                        lineHeight = 18.sp
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSubmissionConfirmationDialog = false
                        if (pendingApplicationId.isNotBlank()) {
                            applicationViewModel.updateStatus(
                                applicationId = pendingApplicationId,
                                status = "Submitted",
                                interviewDate = "",
                                statusNotes = "Application submitted on official company careers portal."
                            ) { ok, msg ->
                                Toast.makeText(context, if (ok) "Status updated to Submitted!" else msg, Toast.LENGTH_SHORT).show()
                            }
                        }
                        navController.navigate(ScreenRoutes.ApplicationSubmitted.route)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepTealPrimary)
                ) {
                    Text("Yes, I Submitted", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showSubmissionConfirmationDialog = false
                        Toast.makeText(
                            context,
                            "Saved as 'Portal Visited'. Confirm anytime in Application Tracker once you submit.",
                            Toast.LENGTH_LONG
                        ).show()
                        navController.navigate(ScreenRoutes.ApplicationTracker.route) {
                            popUpTo(ScreenRoutes.JobDetails.route) { inclusive = false }
                        }
                    }
                ) {
                    Text("Still Filling / Later", color = TextSecondary)
                }
            }
        )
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

        Spacer(modifier = Modifier.height(14.dp))

        // AI Best Choice Guidance & Application Assistant Card
        if (currentJobMatch != null) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFF0FDF4)),
                border = BorderStroke(1.dp, AccentGreen.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = null, tint = AccentGreen, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "AI Best Choice Fit & Guidance",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = DeepTealPrimary
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(AccentGreen)
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "${currentJobMatch!!.compatibility_score}% Match",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = currentJobMatch!!.recommendation_choice.ifBlank { "Recommended match based on your resume profile." },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = DeepTealPrimary
                    )

                    if (currentJobMatch!!.ai_application_pitch.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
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
                                        text = "AI Tailored Application Pitch:",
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
                                        Icon(imageVector = Icons.Default.ContentCopy, contentDescription = null, tint = DeepTealPrimary, modifier = Modifier.size(12.dp))
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(text = "Copy Pitch", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = DeepTealPrimary)
                                    }
                                }
                                Text(
                                    text = currentJobMatch!!.ai_application_pitch,
                                    fontSize = 11.sp,
                                    color = TextPrimary,
                                    lineHeight = 15.sp
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }

        // Section: Editable Applicant Details (shown before applying & synced to portal keyboard autofill)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Your Details (Review & Edit Before Applying)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = DeepTealPrimary
                )
                Text(
                    text = "These details & your resume will appear as quick-fill suggestions above your keyboard on the company website.",
                    fontSize = 11.sp,
                    color = TextSecondary
                )
                InputField(value = firstName, onValueChange = { firstName = it }, label = "First Name *", placeholder = "Your first name")
                InputField(value = secondName, onValueChange = { secondName = it }, label = "Second Name (Optional)", placeholder = "Your second / last name (optional)")
                InputField(value = applicantEmail, onValueChange = { applicantEmail = it }, label = "Email Address *", placeholder = "you@email.com")

                val livePhoneCheck = remember(applicantPhone) {
                    if (applicantPhone.isNotBlank()) com.jobguardai.jobguardai.utils.ValidationHelper.validatePhoneNumber(applicantPhone) else null
                }
                InputField(value = applicantPhone, onValueChange = { applicantPhone = it }, label = "Phone Number *", placeholder = "+91 9876543210")
                if (livePhoneCheck != null && !livePhoneCheck.isValid) {
                    Text(
                        text = livePhoneCheck.error ?: "Invalid phone number",
                        color = Color(0xFFDC2626),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Box(modifier = Modifier.weight(0.45f)) {
                        InputField(value = applicantAge, onValueChange = { applicantAge = it }, label = "Age *", placeholder = "22")
                    }
                    Box(modifier = Modifier.weight(0.55f)) {
                        InputField(value = applicantLocation, onValueChange = { applicantLocation = it }, label = "Location *", placeholder = "City, Country")
                    }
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

                if (includeCoverLetter) {
                    Spacer(modifier = Modifier.height(6.dp))
                    androidx.compose.material3.OutlinedTextField(
                        value = editableCoverLetter,
                        onValueChange = { editableCoverLetter = it },
                        label = { Text("Edit Cover Letter (Optional)", fontSize = 12.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        maxLines = 6,
                        shape = RoundedCornerShape(10.dp),
                        textStyle = androidx.compose.ui.text.TextStyle(
                            color = Color(0xFF0F172A),
                            fontSize = 14.sp
                        ),
                        colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color(0xFF0F172A),
                            unfocusedTextColor = Color(0xFF0F172A),
                            cursorColor = DeepTealPrimary,
                            focusedBorderColor = DeepTealPrimary,
                            unfocusedBorderColor = Color(0xFFCBD5E1),
                            focusedLabelColor = DeepTealPrimary,
                            unfocusedLabelColor = TextSecondary,
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color(0xFFF8FAFC)
                        )
                    )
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

        // Application Method & Official Company Delivery Notice
        val isExternal = !selectedJob?.externalUrl.isNullOrBlank()
        val companyEmail = selectedJob?.companyEmail?.trim() ?: ""
        val companyPhone = selectedJob?.companyPhone?.trim() ?: ""
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = if (isExternal) Color(0xFFEFF6FF) else Color(0xFFF0FDF4))
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (isExternal) Icons.Default.OpenInNew else Icons.Default.Shield,
                        contentDescription = null,
                        tint = if (isExternal) Color(0xFF2563EB) else AccentGreen,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isExternal)
                            "Official Portal Delivery — Submitting records your application in Tracker and opens ${selectedJob?.effectiveCompany ?: "the company"}'s official website to complete resume delivery."
                        else
                            "Direct Authorized Submission — Your application will be delivered to the verified employer.",
                        fontSize = 11.sp,
                        color = TextPrimary,
                        lineHeight = 15.sp
                    )
                }

                if (companyEmail.isNotBlank() || companyPhone.isNotBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        if (companyEmail.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    val subject = "Job Application: ${selectedJob?.title ?: "Position"}"
                                    val body = buildString {
                                        append("Dear ${selectedJob?.effectiveCompany ?: "Hiring Team"},\n\n")
                                        append("I am applying for the ${selectedJob?.title ?: "position"} via JobGuard AI.\n\n")
                                        if (coverNote.isNotBlank()) append("$coverNote\n\n")
                                        resume?.let { append("Resume on file: ${it.fileName}\n") }
                                    }
                                    val intent = Intent(Intent.ACTION_SENDTO).apply {
                                        data = Uri.parse("mailto:$companyEmail?subject=${Uri.encode(subject)}&body=${Uri.encode(body)}")
                                    }
                                    try { context.startActivity(intent) } catch (_: Exception) {
                                        Toast.makeText(context, "Email: $companyEmail", Toast.LENGTH_LONG).show()
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(text = "Email HR ($companyEmail)", fontSize = 11.sp, color = DeepTealPrimary, maxLines = 1)
                            }
                        }
                        if (companyPhone.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    val dial = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$companyPhone"))
                                    try { context.startActivity(dial) } catch (_: Exception) { }
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(text = "Call $companyPhone", fontSize = 11.sp, color = DeepTealPrimary, maxLines = 1)
                            }
                        }
                    }
                }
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

        if (!validationError.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = validationError!!, color = Color(0xFFDC2626), fontSize = 12.sp, fontWeight = FontWeight.Medium)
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
                val phoneRes = com.jobguardai.jobguardai.utils.ValidationHelper.validatePhoneNumber(applicantPhone)
                val emailRes = com.jobguardai.jobguardai.utils.ValidationHelper.validateEmail(applicantEmail)
                val ageInt = applicantAge.trim().toIntOrNull()
                if (firstName.isBlank() || applicantEmail.isBlank() || applicantPhone.isBlank() || applicantAge.isBlank() || applicantLocation.isBlank()) {
                    validationError = "Please enter all required details (only Second Name is optional)."
                    return@PrimaryButton
                }
                if (!emailRes.isValid) {
                    validationError = emailRes.error
                    return@PrimaryButton
                }
                if (!phoneRes.isValid) {
                    validationError = phoneRes.error
                    return@PrimaryButton
                }
                if (ageInt == null || ageInt !in 16..80) {
                    validationError = "Please enter a valid age (16–80)."
                    return@PrimaryButton
                }
                validationError = null
                val combinedName = if (secondName.isBlank()) firstName.trim() else "${firstName.trim()} ${secondName.trim()}"
                session.saveAutofillDetails(
                    fullName = combinedName,
                    email = applicantEmail,
                    phone = applicantPhone,
                    age = applicantAge,
                    location = applicantLocation,
                    coverLetter = editableCoverLetter
                )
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
