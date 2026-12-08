package com.jobguardai.jobguardai.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.jobguardai.jobguardai.ui.components.PrimaryButton
import com.jobguardai.jobguardai.ui.navigation.ScreenRoutes
import com.jobguardai.jobguardai.ui.theme.AccessibleSuccessGreen
import com.jobguardai.jobguardai.ui.theme.BackgroundLight
import com.jobguardai.jobguardai.ui.theme.DeepTealPrimary
import com.jobguardai.jobguardai.ui.theme.EmeraldSecondary
import com.jobguardai.jobguardai.ui.theme.JobguardAiTheme
import com.jobguardai.jobguardai.ui.theme.TextPrimary
import com.jobguardai.jobguardai.ui.theme.TextSecondary
import java.io.BufferedReader
import java.io.InputStreamReader

@Composable
fun UploadResumeScreen(
    navController: NavController,
    resumeViewModel: com.jobguardai.jobguardai.viewmodel.ResumeViewModel = viewModel()
) {
    LaunchedEffect(Unit) {
        resumeViewModel.loadDefaultResume()
    }

    val context = LocalContext.current
    val existingResume by resumeViewModel.selectedResume.collectAsState()

    var consentChecked by remember { mutableStateOf(true) }
    var selectedFileName by remember { mutableStateOf<String?>(null) }
    var selectedFileUri by remember { mutableStateOf<Uri?>(null) }
    var extractedFileText by remember { mutableStateOf("") }
    var fileValidationError by remember { mutableStateOf<String?>(null) }

    val allowedResumeMimeTypes = remember {
        arrayOf(
            "application/pdf",
            "application/msword",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        )
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            fileValidationError = null
            var displayName = "Resume.pdf"
            val mimeType = context.contentResolver.getType(uri)?.lowercase() ?: ""
            try {
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIndex != -1 && cursor.moveToFirst()) {
                        displayName = cursor.getString(nameIndex) ?: displayName
                    }
                }

                val ext = displayName.substringAfterLast('.', "").lowercase()
                val isAllowedExt = ext in listOf("pdf", "doc", "docx")
                val isImageOrOtherMime = mimeType.startsWith("image/") || mimeType.startsWith("video/") || mimeType.startsWith("audio/")

                if (!isAllowedExt || isImageOrOtherMime) {
                    selectedFileUri = null
                    selectedFileName = null
                    extractedFileText = ""
                    fileValidationError = "Only PDF or Word (.doc, .docx) resumes are allowed. Photos and other files are not supported."
                    Toast.makeText(context, fileValidationError, Toast.LENGTH_LONG).show()
                    return@rememberLauncherForActivityResult
                }

                // Verify file header magic bytes (blocks renamed photos/random files)
                val header = ByteArray(8)
                var readCount = 0
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    readCount = stream.read(header)
                }
                val isPdfMagic = readCount >= 4 && header[0] == 0x25.toByte() && header[1] == 0x50.toByte() && header[2] == 0x44.toByte() && header[3] == 0x46.toByte() // %PDF
                val isDocxMagic = readCount >= 2 && header[0] == 0x50.toByte() && header[1] == 0x4B.toByte() // PK (ZIP)
                val isDocMagic = readCount >= 4 && header[0] == 0xD0.toByte() && header[1] == 0xCF.toByte() && header[2] == 0x11.toByte() && header[3] == 0xE0.toByte() // OLE2

                if ((ext == "pdf" && !isPdfMagic) || (ext == "docx" && !isDocxMagic) || (ext == "doc" && !isDocMagic && !isDocxMagic)) {
                    selectedFileUri = null
                    selectedFileName = null
                    extractedFileText = ""
                    fileValidationError = "Invalid file content. Please select a genuine PDF or Word resume (not a renamed photo or other file)."
                    Toast.makeText(context, fileValidationError, Toast.LENGTH_LONG).show()
                    return@rememberLauncherForActivityResult
                }

                // Read readable text content for resume verification
                var readText = ""
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val reader = BufferedReader(InputStreamReader(stream))
                    val sb = StringBuilder()
                    var line: String? = reader.readLine()
                    var count = 0
                    while (line != null && count < 200) {
                        sb.append(line).append(" ")
                        line = reader.readLine()
                        count++
                    }
                    readText = sb.toString().trim()
                }

                // Check plain-text resume signals when readable ASCII text is present
                val readableAscii = readText.replace(Regex("[^A-Za-z0-9@.\\s]"), " ").trim()
                val resumeKeywords = listOf(
                    "resume", "curriculum vitae", "education", "experience", "skills",
                    "projects", "summary", "objective", "internship", "university",
                    "college", "degree", "certification", "work", "email", "linkedin", "github"
                )
                val keywordHits = resumeKeywords.count { readableAscii.contains(it, ignoreCase = true) }
                // If substantial plain text was extracted (e.g. uncompressed PDF) and has 0 resume signals, reject
                if (readableAscii.length > 250 && !readText.startsWith("%PDF") && keywordHits < 2) {
                    selectedFileUri = null
                    selectedFileName = null
                    extractedFileText = ""
                    fileValidationError = "This file does not appear to be a resume. Please insert an appropriate PDF or Word resume."
                    Toast.makeText(context, fileValidationError, Toast.LENGTH_LONG).show()
                    return@rememberLauncherForActivityResult
                }

                selectedFileUri = uri
                selectedFileName = displayName
                extractedFileText = readText

                // Auto-start upload & AI analysis immediately once a valid resume is picked
                if (consentChecked) {
                    val textToSend = if (readText.isNotBlank()) readText else "Uploaded Resume: $displayName"
                    resumeViewModel.analyzeSelectedResume(
                        fileName = displayName,
                        uriString = uri.toString(),
                        rawContent = textToSend
                    )
                    selectedFileUri = null
                    selectedFileName = null
                    navController.navigate(ScreenRoutes.AIAnalysisProgress.route)
                }
            } catch (e: Exception) {
                selectedFileUri = null
                selectedFileName = null
                fileValidationError = "Unable to read file. Please insert an appropriate PDF or Word resume."
                Toast.makeText(context, fileValidationError, Toast.LENGTH_LONG).show()
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundLight)
    ) {
        val maxContainerWidth = if (maxWidth > 600.dp) 650.dp else maxWidth

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
                .widthIn(max = maxContainerWidth)
                .align(Alignment.TopCenter)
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
                    text = "Upload Resume",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }
            Text(
                text = "Step 4 of 4: Select your actual PDF or DOCX resume for AI parsing and job matching.",
                fontSize = 14.sp,
                color = TextSecondary
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Show active saved resume from database if exists
            if (existingResume != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = DeepTealPrimary.copy(alpha = 0.12f),
                                modifier = Modifier.size(42.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Description,
                                        contentDescription = "Resume",
                                        tint = DeepTealPrimary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = existingResume!!.fileName,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Uploaded: ${existingResume!!.uploadDate} • Size: ${existingResume!!.fileSize}",
                                    fontSize = 12.sp,
                                    color = TextSecondary
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Active",
                                tint = AccessibleSuccessGreen,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "ATS Score: ${existingResume!!.overallScore}%",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldSecondary
                            )
                            OutlinedButton(
                                onClick = {
                                    navController.navigate(ScreenRoutes.ResumeAnalysisResults.route)
                                }
                            ) {
                                Text(text = "View AI Report", fontSize = 12.sp)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))

                PrimaryButton(
                    text = "Done • Go to Dashboard",
                    onClick = {
                        navController.navigate(ScreenRoutes.HomeDashboard.route) {
                            popUpTo(ScreenRoutes.CreateAccount.route) { inclusive = true }
                        }
                    }
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedButton(
                    onClick = { filePickerLauncher.launch(allowedResumeMimeTypes) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.UploadFile,
                        contentDescription = null,
                        tint = DeepTealPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Replace Resume",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = DeepTealPrimary
                    )
                }
            }

            if (!fileValidationError.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = fileValidationError!!,
                    color = Color(0xFFDC2626),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (existingResume == null || selectedFileUri != null) {
                Spacer(modifier = Modifier.height(12.dp))

                // Dashed Drag & Drop Box
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.5.dp, DeepTealPrimary.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                        .background(Color.White)
                        .clickable {
                            filePickerLauncher.launch(allowedResumeMimeTypes)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(DeepTealPrimary.copy(alpha = 0.1f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.UploadFile,
                                contentDescription = null,
                                tint = DeepTealPrimary,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = selectedFileName ?: "Tap to choose your PDF or Word resume",
                            fontWeight = FontWeight.Bold,
                            color = if (selectedFileName != null) DeepTealPrimary else TextPrimary,
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (selectedFileName != null) "Resume selected • Ready for AI analysis" else "Only PDF, DOC, DOCX resumes allowed (Max 5MB)",
                            fontSize = 12.sp,
                            color = TextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = consentChecked,
                        onCheckedChange = { consentChecked = it },
                        colors = CheckboxDefaults.colors(checkedColor = DeepTealPrimary)
                    )
                    Text(
                        text = "I consent to saving my resume in JobGuard AI and matching it against verified vacancies.",
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                PrimaryButton(
                    text = if (selectedFileName != null) "Start AI Resume Analysis" else "Select PDF or Word Resume",
                    onClick = {
                        val fileName = selectedFileName
                        if (fileName.isNullOrBlank() || selectedFileUri == null) {
                            filePickerLauncher.launch(allowedResumeMimeTypes)
                            return@PrimaryButton
                        }

                        val textToSend = if (extractedFileText.isNotBlank()) extractedFileText else "Uploaded Resume: $fileName"

                        resumeViewModel.analyzeSelectedResume(
                            fileName = fileName,
                            uriString = selectedFileUri?.toString() ?: "",
                            rawContent = textToSend
                        )
                        selectedFileUri = null
                        selectedFileName = null
                        navController.navigate(ScreenRoutes.AIAnalysisProgress.route)
                    }
                )

                Spacer(modifier = Modifier.height(14.dp))

                androidx.compose.material3.TextButton(
                    onClick = {
                        navController.navigate(ScreenRoutes.HomeDashboard.route) {
                            popUpTo(ScreenRoutes.CreateAccount.route) { inclusive = true }
                        }
                    },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(
                        text = "Go to Dashboard ›",
                        fontSize = 14.sp,
                        color = TextSecondary,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun UploadResumeScreenPreview() {
    JobguardAiTheme {
        UploadResumeScreen(rememberNavController())
    }
}
