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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.jobguardai.jobguardai.data.model.Education
import com.jobguardai.jobguardai.ui.components.InputField
import com.jobguardai.jobguardai.ui.components.PrimaryButton
import com.jobguardai.jobguardai.ui.navigation.ScreenRoutes
import com.jobguardai.jobguardai.ui.theme.AccessibleSuccessGreen
import com.jobguardai.jobguardai.ui.theme.BackgroundLight
import com.jobguardai.jobguardai.ui.theme.DeepTealPrimary
import com.jobguardai.jobguardai.ui.theme.EmeraldSecondary
import com.jobguardai.jobguardai.ui.theme.JobguardAiTheme
import com.jobguardai.jobguardai.ui.theme.TextPrimary
import com.jobguardai.jobguardai.ui.theme.TextSecondary
import com.jobguardai.jobguardai.viewmodel.JobSeekerViewModel
import kotlinx.coroutines.launch

@Composable
fun EducationDetailsScreen(
    navController: NavController,
    viewModel: JobSeekerViewModel = viewModel()
) {
    val scope = rememberCoroutineScope()
    val isSaving by viewModel.isSaving.collectAsState()
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        viewModel.refreshProfile()
    }

    val userProfile by viewModel.userProfile.collectAsState()
    val savedEducations = userProfile?.educationList ?: emptyList()

    var activeEduId by remember { mutableStateOf<String?>(null) }
    var degree by remember { mutableStateOf("") }
    var college by remember { mutableStateOf("") }
    var gradYear by remember { mutableStateOf("") }
    var grade by remember { mutableStateOf("") }

    // Automatically prefill from saved database record if form is empty
    LaunchedEffect(savedEducations) {
        if (savedEducations.isNotEmpty() && degree.isBlank() && college.isBlank()) {
            val first = savedEducations.first()
            activeEduId = first.id
            degree = first.degree
            college = first.institution
            gradYear = first.endYear
            grade = first.grade
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundLight)
            .padding(24.dp)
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
                text = "Education Details",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        }
        Text(
            text = "Step 2 of 4: Educational qualifications and achievements.",
            fontSize = 14.sp,
            color = TextSecondary
        )

        Spacer(modifier = Modifier.height(20.dp))

        // Display existing saved database education if any
        if (savedEducations.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Saved Qualifications (${savedEducations.size})",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = DeepTealPrimary
                )
                if (activeEduId != null) {
                    OutlinedButton(
                        onClick = {
                            activeEduId = null
                            degree = ""
                            college = ""
                            gradYear = ""
                            grade = ""
                        },
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "New", fontSize = 12.sp)
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))

            savedEducations.forEach { edu ->
                val isSelectedForEdit = (activeEduId == edu.id)
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelectedForEdit) EmeraldSecondary.copy(alpha = 0.08f) else Color.White
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = DeepTealPrimary.copy(alpha = 0.12f),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.School,
                                    contentDescription = "Education",
                                    tint = DeepTealPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = edu.degree,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = TextPrimary
                            )
                            Text(
                                text = edu.institution,
                                fontSize = 13.sp,
                                color = TextSecondary
                            )
                            val details = listOfNotNull(
                                if (edu.endYear.isNotBlank()) "Graduated: ${edu.endYear}" else null,
                                if (edu.grade.isNotBlank()) "Grade: ${edu.grade}" else null
                            ).joinToString(" • ")
                            if (details.isNotBlank()) {
                                Text(
                                    text = details,
                                    fontSize = 12.sp,
                                    color = EmeraldSecondary
                                )
                            }
                        }
                        IconButton(onClick = {
                            activeEduId = edu.id
                            degree = edu.degree
                            college = edu.institution
                            gradYear = edu.endYear
                            grade = edu.grade
                        }) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit",
                                tint = DeepTealPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = if (activeEduId != null) "Edit Qualification" else "Add / Update Qualification",
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(10.dp))
        }

        if (errorMessage != null) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE))
            ) {
                Text(
                    text = errorMessage ?: "",
                    color = Color(0xFFC62828),
                    fontSize = 13.sp,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        InputField(
            value = degree,
            onValueChange = { degree = it },
            label = "Degree / Course",
            placeholder = "e.g. B.Tech Computer Science"
        )

        Spacer(modifier = Modifier.height(16.dp))

        InputField(
            value = college,
            onValueChange = { college = it },
            label = "College / University",
            placeholder = "e.g. Stanford University"
        )

        Spacer(modifier = Modifier.height(16.dp))

        InputField(
            value = gradYear,
            onValueChange = { gradYear = it },
            label = "Graduation Year",
            placeholder = "e.g. 2024"
        )

        Spacer(modifier = Modifier.height(16.dp))

        InputField(
            value = grade,
            onValueChange = { grade = it },
            label = "Grade / Percentage / CGPA",
            placeholder = "e.g. 3.8 / 4.0 GPA or 85%"
        )

        Spacer(modifier = Modifier.height(32.dp))

        PrimaryButton(
            text = if (isSaving) "Saving..." else "Save & Next",
            enabled = !isSaving,
            isLoading = isSaving,
            onClick = {
                scope.launch {
                    errorMessage = null
                    if (degree.isNotBlank() && college.isNotBlank()) {
                        val edu = Education(
                            id = activeEduId,
                            degree = degree.trim(),
                            institution = college.trim(),
                            fieldOfStudy = "Computer Science",
                            startYear = (gradYear.toIntOrNull()?.let { (it - 4).toString() }) ?: "",
                            endYear = gradYear.trim(),
                            grade = grade.trim()
                        )
                        val res = viewModel.updateEducationSync(listOf(edu))
                        if (res.isSuccess) {
                            navController.navigate(ScreenRoutes.SkillsPreferences.route)
                        } else {
                            errorMessage = res.exceptionOrNull()?.message ?: "Failed to save education qualification."
                        }
                    } else {
                        // Empty fields: navigate to next step
                        navController.navigate(ScreenRoutes.SkillsPreferences.route)
                    }
                }
            }
        )
    }
}

@Preview(showBackground = true)
@Composable
fun EducationDetailsScreenPreview() {
    JobguardAiTheme {
        EducationDetailsScreen(rememberNavController())
    }
}
