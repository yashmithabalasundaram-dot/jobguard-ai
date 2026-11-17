package com.jobguardai.jobguardai.ui.screens

import android.widget.Toast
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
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
import com.jobguardai.jobguardai.viewmodel.CareerCoachViewModel

@Composable
fun SkillAssessmentScreen(
    navController: NavController,
    skillName: String = "Jetpack Compose",
    viewModel: CareerCoachViewModel = viewModel()
) {
    val context = LocalContext.current
    val assessment by viewModel.currentAssessment.collectAsState()
    val result by viewModel.assessmentResult.collectAsState()
    val isSubmitting by viewModel.isSubmittingAssessment.collectAsState()
    val reEvalResult by viewModel.reEvaluationResult.collectAsState()
    val isReEvaluating by viewModel.isReEvaluating.collectAsState()

    val selectedAnswers = remember { mutableStateMapOf<String, Int>() }
    var projectLink by remember { mutableStateOf("") }
    var projectDesc by remember { mutableStateOf("") }

    var showConfirmDialog by remember { mutableStateOf(false) }
    var skillConfirmedSuccessfully by remember { mutableStateOf(false) }
    var showReEvalDialog by remember { mutableStateOf(false) }

    LaunchedEffect(skillName) {
        viewModel.loadSkillAssessment(skillName)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundLight)
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { navController.popBackStack() }) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = TextPrimary
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = "$skillName Assessment",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = "Interactive verification & hands-on practical task",
                    fontSize = 12.sp,
                    color = TextSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (assessment == null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = DeepTealPrimary)
            }
        } else {
            val a = assessment!!

            // Result Card if already submitted
            if (result != null) {
                val res = result!!
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (res.passed) AccentGreen.copy(alpha = 0.08f) else WarningOrange.copy(alpha = 0.08f)
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (res.passed) Icons.Default.CheckCircle else Icons.Default.Close,
                                    contentDescription = null,
                                    tint = if (res.passed) AccentGreen else WarningOrange,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (res.passed) "Assessment Passed!" else "Needs Revision",
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (res.passed) AccentGreen else WarningOrange
                                )
                            }
                            Text(
                                text = "${res.score_percent}%",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (res.passed) AccentGreen else WarningOrange
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = res.feedback,
                            fontSize = 13.sp,
                            color = TextPrimary,
                            lineHeight = 18.sp
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        if (res.passed) {
                            if (!skillConfirmedSuccessfully) {
                                PrimaryButton(
                                    text = "Confirm & Add to Verified Profile",
                                    onClick = { showConfirmDialog = true },
                                    containerColor = AccentGreen,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Verified,
                                        contentDescription = null,
                                        tint = AccentGreen,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Skill confirmed & updated in your verified profile!",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = AccentGreen
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            OutlinedButton(
                                onClick = { showReEvalDialog = true },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = DeepTealPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Re-Evaluate Resume & Job Matches",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = DeepTealPrimary
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        navController.navigate(ScreenRoutes.SkillGuide.createRoute(skillName))
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(text = "Review Guide", fontSize = 12.sp, color = DeepTealPrimary)
                                }
                                PrimaryButton(
                                    text = "Retake Quiz",
                                    onClick = {
                                        selectedAnswers.clear()
                                        viewModel.loadSkillAssessment(skillName)
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }

            // Overview Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = a.title,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(DeepTealPrimary.copy(alpha = 0.1f))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "Pass: ${a.passing_score}%",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = DeepTealPrimary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Difficulty: ${a.difficulty_level} • Complete all quiz questions and optional practical task before submitting.",
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Section 1: Questions
            Text(
                text = "Part 1: Technical Knowledge Quiz",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))

            a.questions.forEachIndexed { qIdx, question ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.Top) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(DeepTealPrimary.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${qIdx + 1}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = DeepTealPrimary
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = question.question,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextPrimary,
                                lineHeight = 18.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        question.options.forEachIndexed { optIdx, optText ->
                            val isSelected = selectedAnswers[question.id] == optIdx
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) DeepTealPrimary.copy(alpha = 0.08f) else Color.Transparent)
                                    .clickable {
                                        selectedAnswers[question.id] = optIdx
                                    }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = { selectedAnswers[question.id] = optIdx },
                                    colors = RadioButtonDefaults.colors(selectedColor = DeepTealPrimary)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = optText,
                                    fontSize = 12.sp,
                                    color = if (isSelected) DeepTealPrimary else TextPrimary,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Section 2: Practical Task
            Text(
                text = "Part 2: Hands-On Practical Task",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Code,
                            contentDescription = null,
                            tint = DeepTealPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Practical Task Specification",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = if (a.practical_task.isNotBlank()) a.practical_task else "Build a modular application screen showcasing $skillName with clean architectural separation and unit test coverage.",
                        fontSize = 12.sp,
                        color = TextPrimary,
                        lineHeight = 17.sp
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    InputField(
                        value = projectLink,
                        onValueChange = { projectLink = it },
                        placeholder = "GitHub Repository or Live Demo URL...",
                        label = "Project Submission URL"
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    InputField(
                        value = projectDesc,
                        onValueChange = { projectDesc = it },
                        placeholder = "Briefly describe your architecture, state handling, and how you solved the task...",
                        label = "Architecture & Implementation Notes",
                        singleLine = false,
                        maxLines = 4
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Submit Button
            PrimaryButton(
                text = if (isSubmitting) "Evaluating with AI..." else "Submit Assessment",
                onClick = {
                    if (selectedAnswers.size < a.questions.size) {
                        Toast.makeText(context, "Please answer all ${a.questions.size} quiz questions before submitting", Toast.LENGTH_SHORT).show()
                    } else {
                        viewModel.submitSkillAssessment(
                            assessmentId = a.assessment_id,
                            answers = selectedAnswers.toMap(),
                            projectLink = projectLink.ifBlank { null },
                            projectDesc = projectDesc.ifBlank { null }
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !isSubmitting
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    // Confirmation Dialog before adding to verified profile
    if (showConfirmDialog && result != null) {
        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            title = {
                Text(text = "Confirm Skill Addition", fontWeight = FontWeight.Bold)
            },
            text = {
                Text(
                    text = "You scored ${result!!.score_percent}% on the $skillName assessment. Confirming will add $skillName to your verified profile skills and make it visible to matching employers.",
                    fontSize = 13.sp,
                    color = TextPrimary,
                    lineHeight = 18.sp
                )
            },
            confirmButton = {
                PrimaryButton(
                    text = "Yes, Add to Profile",
                    onClick = {
                        viewModel.confirmVerifiedSkill(result!!.attempt_id) {
                            skillConfirmedSuccessfully = true
                            showConfirmDialog = false
                            Toast.makeText(context, "$skillName added to your verified profile!", Toast.LENGTH_LONG).show()
                        }
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDialog = false }) {
                    Text(text = "Cancel", color = TextSecondary)
                }
            }
        )
    }

    // Re-Evaluation Dialog
    if (showReEvalDialog) {
        var reEvalProjectTitle by remember { mutableStateOf("$skillName Showcase") }
        var reEvalProjectDesc by remember { mutableStateOf(projectDesc.ifBlank { "Implemented clean architecture and state management using $skillName." }) }
        var reEvalCertName by remember { mutableStateOf("Verified $skillName Assessment") }

        AlertDialog(
            onDismissRequest = { showReEvalDialog = false },
            title = {
                Text(text = "Re-Evaluate Resume", fontWeight = FontWeight.Bold)
            },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        text = "Recalculate your ATS score and unlock newly matching company vacancies with your verified $skillName credential.",
                        fontSize = 12.sp,
                        color = TextSecondary,
                        lineHeight = 16.sp
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    InputField(
                        value = reEvalProjectTitle,
                        onValueChange = { reEvalProjectTitle = it },
                        label = "Project Title"
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    InputField(
                        value = reEvalProjectDesc,
                        onValueChange = { reEvalProjectDesc = it },
                        label = "Project Description",
                        singleLine = false,
                        maxLines = 3
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    InputField(
                        value = reEvalCertName,
                        onValueChange = { reEvalCertName = it },
                        label = "Certification Name"
                    )

                    if (isReEvaluating) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = DeepTealPrimary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = "Re-evaluating resume...", fontSize = 12.sp, color = DeepTealPrimary)
                        }
                    }

                    if (reEvalResult != null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        val re = reEvalResult!!
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(AccentGreen.copy(alpha = 0.1f))
                                .padding(10.dp)
                        ) {
                            Column {
                                Text(
                                    text = "Score Updated: ${re.previous_score}% -> ${re.updated_score}% (+${re.score_gain}%)",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AccentGreen
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = re.improvement_narrative,
                                    fontSize = 11.sp,
                                    color = TextPrimary
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                PrimaryButton(
                    text = if (isReEvaluating) "Evaluating..." else if (reEvalResult != null) "View Matching Jobs" else "Run Re-Evaluation",
                    onClick = {
                        if (reEvalResult != null) {
                            showReEvalDialog = false
                            navController.navigate(ScreenRoutes.SearchJobs.route)
                        } else {
                            viewModel.reEvaluateResume(
                                newSkills = listOf(skillName),
                                projectTitle = reEvalProjectTitle.ifBlank { null },
                                projectDesc = reEvalProjectDesc.ifBlank { null },
                                certName = reEvalCertName.ifBlank { null }
                            )
                        }
                    },
                    enabled = !isReEvaluating
                )
            },
            dismissButton = {
                TextButton(onClick = { showReEvalDialog = false }) {
                    Text(text = "Close", color = TextSecondary)
                }
            }
        )
    }
}

