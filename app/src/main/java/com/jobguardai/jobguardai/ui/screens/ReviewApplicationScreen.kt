package com.jobguardai.jobguardai.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.jobguardai.jobguardai.ai.ApplicationFieldMapper
import com.jobguardai.jobguardai.data.local.SessionManager
import com.jobguardai.jobguardai.data.remote.AssistantResumeDto
import com.jobguardai.jobguardai.data.remote.EmployerFieldDto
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
import com.jobguardai.jobguardai.utils.ValidationHelper
import com.jobguardai.jobguardai.viewmodel.ApplicationViewModel
import com.jobguardai.jobguardai.viewmodel.JobViewModel
import com.jobguardai.jobguardai.viewmodel.ResumeViewModel
import java.io.File

@Composable
fun ReviewApplicationScreen(
    navController: NavController,
    jobId: String = "job_1",
    applicationViewModel: ApplicationViewModel = viewModel(),
    resumeViewModel: ResumeViewModel = viewModel(),
    jobViewModel: JobViewModel = viewModel()
) {
    val context = LocalContext.current
    val session = remember { SessionManager.getInstance(context) }

    val reqData by applicationViewModel.requirementsData.collectAsState()
    val isLoadingReqs by applicationViewModel.isLoadingRequirements.collectAsState()
    val assistantResult by applicationViewModel.assistantResult.collectAsState()
    val isApplyingAi by applicationViewModel.isApplyingAi.collectAsState()
    val applyAiError by applicationViewModel.applyAiError.collectAsState()

    val localResume by resumeViewModel.selectedResume.collectAsState()
    val allJobs by jobViewModel.allJobs.collectAsState()
    val selectedJobState by jobViewModel.selectedJob.collectAsState()
    val selectedJob = selectedJobState ?: allJobs.find { it.id == jobId }

    var currentStep by remember { mutableIntStateOf(1) } // 1=Details, 2=Resume, 3=Review & Confirm, 4=Result
    val answerMap = remember { mutableStateMapOf<String, String>() }
    var mergedFields by remember { mutableStateOf<List<EmployerFieldDto>>(emptyList()) }
    var selectedResumeId by remember { mutableStateOf<String?>(null) }
    var saveToProfilePermission by remember { mutableStateOf(true) }
    var explicitConfirmChecked by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var showResumePreviewDialog by remember { mutableStateOf(false) }

    LaunchedEffect(jobId) {
        applicationViewModel.clearApplyAiState()
        jobViewModel.selectJob(jobId)
        resumeViewModel.loadDefaultResume()
        applicationViewModel.loadApplicationRequirements(jobId)
    }

    DisposableEffect(Unit) {
        onDispose { applicationViewModel.clearApplyAiState() }
    }

    LaunchedEffect(reqData, localResume) {
        val data = reqData ?: return@LaunchedEffect
        val mapped = ApplicationFieldMapper.mergeWithLocalProfile(data.fields, session, localResume)
        mergedFields = mapped
        mapped.forEach { field ->
            if (!answerMap.containsKey(field.key) || answerMap[field.key].isNullOrBlank()) {
                answerMap[field.key] = field.value
            }
        }
        if (selectedResumeId == null) {
            selectedResumeId = data.resumes.firstOrNull()?.id ?: localResume?.id
        }
    }

    LaunchedEffect(assistantResult) {
        if (assistantResult != null) {
            currentStep = 4
        }
    }

    val resumesAvailable: List<AssistantResumeDto> = remember(reqData, localResume) {
        val apiResumes = reqData?.resumes.orEmpty()
        if (apiResumes.isNotEmpty()) apiResumes
        else if (localResume != null) {
            listOf(
                AssistantResumeDto(
                    id = localResume!!.id,
                    file_name = localResume!!.fileName,
                    file_size = localResume!!.fileSize,
                    file_type = "pdf",
                    upload_date = localResume!!.uploadDate,
                    overall_score = localResume!!.overallScore,
                    parsed_text = localResume!!.parsedText
                )
            )
        } else emptyList()
    }

    val activeResume = resumesAvailable.find { it.id == selectedResumeId } ?: resumesAvailable.firstOrNull()

    val missingRequiredFields = mergedFields.filter { field ->
        field.key != "resume_attachment" && field.required && (answerMap[field.key].isNullOrBlank())
    }
    val initialMissingFields = mergedFields.filter { it.key != "resume_attachment" && it.is_missing }
    val populatedFields = mergedFields.filter { it.key != "resume_attachment" && !it.is_missing }

    val assistantStatusLabel = when {
        assistantResult != null -> assistantResult!!.status
        reqData?.existing_application?.status in listOf("Submitted", "Employer Confirmation Pending") ->
            reqData?.existing_application?.status ?: "Submitted"
        missingRequiredFields.isNotEmpty() || activeResume == null -> "Missing Information"
        currentStep == 3 && !explicitConfirmChecked -> "Awaiting Confirmation"
        currentStep == 3 -> "Ready for Review"
        else -> "Draft"
    }

    if (showResumePreviewDialog && activeResume != null) {
        AlertDialog(
            onDismissRequest = { showResumePreviewDialog = false },
            title = { Text(activeResume.file_name, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextPrimary) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("ATS Score: ${activeResume.overall_score}% • ${activeResume.file_size}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = EmeraldSecondary)
                    Text(
                        text = activeResume.parsed_text.ifBlank { "PDF/Word resume verified and ready to transmit." },
                        fontSize = 12.sp,
                        color = TextSecondary,
                        lineHeight = 17.sp
                    )
                }
            },
            confirmButton = {
                Button(onClick = { showResumePreviewDialog = false }, colors = ButtonDefaults.buttonColors(containerColor = DeepTealPrimary)) {
                    Text("Close Preview")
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
        // Header
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { navController.popBackStack() }) {
                Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
            }
            Spacer(modifier = Modifier.width(4.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("In-App AI Application Assistant", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                Text("Complete, review & submit without leaving JobGuard AI", fontSize = 12.sp, color = TextSecondary)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Progress Indicator & Status Chip
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = when (currentStep) {
                    1 -> "Step 1 of 4: Requirements & Missing Info"
                    2 -> "Step 2 of 4: Resume Attachment"
                    3 -> "Step 3 of 4: Review & Confirmation"
                    else -> "Step 4 of 4: Submission Result"
                },
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = DeepTealPrimary
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(DeepTealPrimary.copy(alpha = 0.1f))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(assistantStatusLabel, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = DeepTealPrimary)
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { currentStep / 4f },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50)),
            color = DeepTealPrimary,
            trackColor = Color(0xFFE2E8F0)
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Job & Integration Banner
        val companyTitle = reqData?.job?.company_name ?: selectedJob?.effectiveCompany ?: "Company"
        val jobTitleText = reqData?.job?.title ?: selectedJob?.title ?: "Role"
        val integration = reqData?.integration

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(jobTitleText, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextPrimary)
                Text("$companyTitle • ${reqData?.job?.location ?: selectedJob?.location ?: ""}", fontSize = 12.sp, color = TextSecondary)
                if (integration != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (integration.direct_supported) Icons.Default.CheckCircle else Icons.Default.Info,
                            contentDescription = null,
                            tint = if (integration.direct_supported) AccentGreen else WarningOrange,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = integration.label,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (integration.direct_supported) AccentGreen else WarningOrange
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (isLoadingReqs) {
            Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = DeepTealPrimary)
            }
            return@Column
        }

        // Duplicate prevention banner
        val existingApp = reqData?.existing_application
        if (existingApp != null && existingApp.status in listOf("Submitted", "Employer Confirmation Pending") && assistantResult == null) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFF0FDF4)),
                border = BorderStroke(1.dp, AccentGreen.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Already Applied (${existingApp.status})", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = AccentGreen)
                    Text("Submitted on ${existingApp.applied_date}. Duplicate submissions are prevented.", fontSize = 12.sp, color = TextSecondary)
                    PrimaryButton(text = "View in Application Tracker", onClick = {
                        navController.navigate(ScreenRoutes.ApplicationTracker.route)
                    })
                }
            }
            return@Column
        }

        when (currentStep) {
            1 -> {
                // Step 1: Missing fields first (if any), then auto-populated verified fields
                if (initialMissingFields.isNotEmpty()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFBEB)),
                        border = BorderStroke(1.dp, WarningOrange.copy(alpha = 0.4f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Warning, contentDescription = null, tint = WarningOrange, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Missing Details Needed (${initialMissingFields.size})", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TextPrimary)
                            }
                            initialMissingFields.forEach { field ->
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    InputField(
                                        value = answerMap[field.key] ?: "",
                                        onValueChange = { answerMap[field.key] = it },
                                        label = "${field.label}${if (field.required) " *" else ""}",
                                        placeholder = "Enter ${field.label.lowercase()}",
                                        singleLine = field.type != "textarea"
                                    )
                                    Text(field.reason, fontSize = 11.sp, color = TextSecondary)
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = saveToProfilePermission,
                                    onCheckedChange = { saveToProfilePermission = it },
                                    colors = CheckboxDefaults.colors(checkedColor = DeepTealPrimary)
                                )
                                Text("Save reusable details to my JobGuard AI profile", fontSize = 12.sp, color = TextPrimary)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }

                // Auto-Populated Verified Fields
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = DeepTealPrimary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Auto-Populated from Your Verified Profile", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = DeepTealPrimary)
                        }
                        populatedFields.forEach { field ->
                            InputField(
                                value = answerMap[field.key] ?: "",
                                onValueChange = { answerMap[field.key] = it },
                                label = "${field.label}${if (field.required) " *" else ""}",
                                placeholder = field.label,
                                singleLine = field.type != "textarea"
                            )
                        }

                        // Optional Cover Letter
                        OutlinedTextField(
                            value = answerMap["cover_letter"] ?: "",
                            onValueChange = { answerMap["cover_letter"] = it },
                            label = { Text("Cover Letter / Note (Optional)", fontSize = 12.sp) },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2,
                            maxLines = 5,
                            shape = RoundedCornerShape(10.dp),
                            textStyle = TextStyle(color = Color(0xFF0F172A), fontSize = 14.sp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color(0xFF0F172A),
                                unfocusedTextColor = Color(0xFF0F172A),
                                focusedContainerColor = Color.White,
                                unfocusedContainerColor = Color(0xFFF8FAFC)
                            )
                        )
                    }
                }

                if (!validationError.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(validationError!!, color = Color(0xFFDC2626), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }

                Spacer(modifier = Modifier.height(18.dp))

                PrimaryButton(text = "Next: Attach & Preview Resume", onClick = {
                    val emailVal = answerMap["email"].orEmpty()
                    val phoneVal = answerMap["phone_number"].orEmpty()
                    if (missingRequiredFields.isNotEmpty()) {
                        validationError = "Please complete required field: ${missingRequiredFields.first().label}"
                        return@PrimaryButton
                    }
                    if (emailVal.isNotBlank() && !ValidationHelper.validateEmail(emailVal).isValid) {
                        validationError = "Please enter a valid email address."
                        return@PrimaryButton
                    }
                    if (phoneVal.isNotBlank() && !ValidationHelper.validatePhoneNumber(phoneVal).isValid) {
                        validationError = "Please enter a valid phone number."
                        return@PrimaryButton
                    }
                    validationError = null
                    currentStep = 2
                })
            }

            2 -> {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Select Resume Attachment (PDF / DOCX)", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = TextPrimary)
                        if (resumesAvailable.isEmpty()) {
                            Text("No resume uploaded yet. Please upload your PDF resume before applying.", fontSize = 13.sp, color = Color(0xFFDC2626))
                            PrimaryButton(text = "Upload PDF Resume", onClick = {
                                navController.navigate(ScreenRoutes.UploadResume.route)
                            })
                        } else {
                            resumesAvailable.forEach { res ->
                                val isSel = res.id == activeResume?.id
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .border(1.5.dp, if (isSel) DeepTealPrimary else Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
                                        .background(if (isSel) DeepTealPrimary.copy(alpha = 0.06f) else Color.White)
                                        .clickable { selectedResumeId = res.id }
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Description, contentDescription = null, tint = DeepTealPrimary)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(res.file_name, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TextPrimary)
                                        Text("ATS Score: ${res.overall_score}% • ${res.file_size}", fontSize = 11.sp, color = TextSecondary)
                                    }
                                    if (isSel) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = AccentGreen)
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = { showResumePreviewDialog = true },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Preview Resume", fontSize = 12.sp)
                                }
                                OutlinedButton(
                                    onClick = { navController.navigate(ScreenRoutes.UploadResume.route) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Upload New", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = { currentStep = 1 }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                        Text("Back")
                    }
                    Button(
                        onClick = {
                            if (activeResume == null) {
                                Toast.makeText(context, "Please upload a resume first.", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            currentStep = 3
                        },
                        modifier = Modifier.weight(1.5f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DeepTealPrimary)
                    ) {
                        Text("Review Application", fontWeight = FontWeight.Bold)
                    }
                }
            }

            3 -> {
                // Step 3: Full Review & Explicit Confirmation
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Review Before Submission", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = DeepTealPrimary)
                        Text("Company: $companyTitle", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                        Text("Role: $jobTitleText", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                        Text("Resume: ${activeResume?.file_name ?: "None"}", fontSize = 12.sp, color = EmeraldSecondary, fontWeight = FontWeight.Bold)

                        Spacer(modifier = Modifier.height(4.dp))
                        mergedFields.filter { it.key != "resume_attachment" }.forEach { field ->
                            val ans = answerMap[field.key].orEmpty().ifBlank { "Not provided" }
                            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                                Text(field.label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
                                Text(ans, fontSize = 13.sp, color = TextPrimary)
                            }
                        }

                        if (integration != null && !integration.direct_supported) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFFFFFBEB))
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = "Note: ${integration.reason}",
                                    fontSize = 11.sp,
                                    color = Color(0xFF92400E),
                                    lineHeight = 16.sp
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Checkbox(
                        checked = explicitConfirmChecked,
                        onCheckedChange = { explicitConfirmChecked = it },
                        colors = CheckboxDefaults.colors(checkedColor = DeepTealPrimary)
                    )
                    Text(
                        text = "I have reviewed all my details and explicitly confirm this application.",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextPrimary
                    )
                }

                if (!applyAiError.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(applyAiError!!, color = Color(0xFFDC2626), fontSize = 12.sp)
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = { currentStep = 2 }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                        Text("Back")
                    }
                    Button(
                        onClick = {
                            val pdfFile: File? = try {
                                val uriStr = localResume?.fileUri.orEmpty()
                                if (uriStr.startsWith("content://")) {
                                    val tmp = File(context.cacheDir, activeResume?.file_name ?: "resume.pdf")
                                    context.contentResolver.openInputStream(Uri.parse(uriStr))?.use { inp ->
                                        tmp.outputStream().use { out -> inp.copyTo(out) }
                                    }
                                    tmp
                                } else null
                            } catch (_: Exception) { null }

                            applicationViewModel.submitInAppAssistantApplication(
                                jobId = jobId,
                                resumeId = activeResume?.id,
                                answers = answerMap.toMap(),
                                fieldMappings = ApplicationFieldMapper.buildMappingLog(mergedFields),
                                userConfirmed = explicitConfirmChecked,
                                saveToProfile = saveToProfilePermission,
                                pdfFile = pdfFile
                            )
                        },
                        enabled = explicitConfirmChecked && !isApplyingAi,
                        modifier = Modifier.weight(1.7f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DeepTealPrimary)
                    ) {
                        Text(
                            text = if (isApplyingAi) "Processing..." else if (integration?.direct_supported == true) "Confirm & Submit" else "Confirm & Prepare",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            else -> {
                // Step 4: Honest Submission Result Screen
                val res = assistantResult
                val isDirectSubmitted = res?.direct_submitted == true
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background((if (isDirectSubmitted) AccentGreen else WarningOrange).copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isDirectSubmitted) Icons.Default.CheckCircle else Icons.Default.Info,
                                contentDescription = null,
                                tint = if (isDirectSubmitted) AccentGreen else WarningOrange,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                        Text(
                            text = if (isDirectSubmitted) "Application Submitted!" else "Application Prepared (${res?.status ?: "Ready for Review"})",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp,
                            color = TextPrimary
                        )
                        Text(
                            text = res?.message ?: "Your application is prepared, but direct submission is not supported for this employer yet.",
                            fontSize = 13.sp,
                            color = TextSecondary,
                            lineHeight = 18.sp
                        )
                        if (!res?.employer_reference.isNullOrBlank()) {
                            Text("Reference ID: ${res?.employer_reference}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = DeepTealPrimary)
                        }
                        res?.email_notification?.let { emailInfo ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (emailInfo.sent) Color(0xFFECFDF5) else Color(0xFFFEF2F2))
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = if (emailInfo.sent) {
                                        "Email Status: ${emailInfo.status}"
                                    } else {
                                        "Email Status: ${emailInfo.status} (${emailInfo.reason ?: "SMTP not configured"})"
                                    },
                                    fontSize = 11.sp,
                                    color = if (emailInfo.sent) Color(0xFF065F46) else Color(0xFF991B1B),
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        PrimaryButton(text = "Track Application Status", onClick = {
                            navController.navigate(ScreenRoutes.ApplicationTracker.route) {
                                popUpTo(ScreenRoutes.HomeDashboard.route) { inclusive = false }
                            }
                        })
                    }
                }
            }
        }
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
