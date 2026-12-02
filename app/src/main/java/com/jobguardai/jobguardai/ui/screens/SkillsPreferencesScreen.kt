package com.jobguardai.jobguardai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SkillsPreferencesScreen(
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

    val availableCatalog = listOf(
        "Kotlin", "Jetpack Compose", "Android SDK", "MVVM", "Room", 
        "Coroutines", "Retrofit", "Git", "Figma", "UI/UX", 
        "Java", "Python", "SQL", "Unit Testing", "CI/CD", 
        "Docker", "AWS", "REST API"
    )

    val selectedSkills = remember { mutableStateListOf<String>() }

    // Sync from database profile
    LaunchedEffect(userProfile?.skillsList) {
        userProfile?.skillsList?.let { savedList ->
            if (savedList.isNotEmpty() && selectedSkills.isEmpty()) {
                selectedSkills.addAll(savedList)
            }
        }
    }

    var customSkillInput by remember { mutableStateOf("") }

    var preferredRole by remember(userProfile?.preferredRoles) {
        mutableStateOf(userProfile?.preferredRoles?.firstOrNull() ?: "")
    }

    var preferredLocation by remember(userProfile?.preferredLocations) {
        mutableStateOf(userProfile?.preferredLocations?.firstOrNull() ?: "")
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
                text = "Skills & Preferences",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        }
        Text(
            text = "Step 3 of 4: Pick your technical skills and job preferences.",
            fontSize = 14.sp,
            color = TextSecondary
        )

        if (errorMessage != null) {
            Spacer(modifier = Modifier.height(16.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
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

        Spacer(modifier = Modifier.height(24.dp))

        // Selected Skills Display
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "My Skills (${selectedSkills.size})",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = DeepTealPrimary
            )
            if (selectedSkills.isNotEmpty()) {
                Text(
                    text = "Tap X to remove",
                    fontSize = 12.sp,
                    color = TextSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (selectedSkills.isEmpty()) {
            Text(
                text = "No skills selected yet. Select from the suggestions below or enter custom skills.",
                fontSize = 13.sp,
                color = TextSecondary
            )
        } else {
            FlowRow {
                selectedSkills.forEach { skill ->
                    InputChip(
                        selected = true,
                        onClick = { selectedSkills.remove(skill) },
                        label = { Text(text = skill, color = Color.White, fontWeight = FontWeight.Medium) },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Remove",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        colors = InputChipDefaults.inputChipColors(
                            selectedContainerColor = DeepTealPrimary
                        ),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.padding(end = 8.dp, bottom = 8.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Add Custom Skill Input Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            InputField(
                value = customSkillInput,
                onValueChange = { customSkillInput = it },
                label = "Add Custom Skill",
                placeholder = "e.g. GraphQL, Flutter, KMP...",
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = {
                    val trimmed = customSkillInput.trim()
                    if (trimmed.isNotBlank() && !selectedSkills.contains(trimmed)) {
                        selectedSkills.add(trimmed)
                        customSkillInput = ""
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldSecondary),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.padding(top = 22.dp)
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "Add")
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Suggested Skills",
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary
        )
        Spacer(modifier = Modifier.height(8.dp))

        FlowRow {
            availableCatalog.forEach { skill ->
                val isSelected = selectedSkills.contains(skill)
                FilterChip(
                    selected = isSelected,
                    onClick = {
                        if (isSelected) selectedSkills.remove(skill) else selectedSkills.add(skill)
                    },
                    label = { Text(text = skill) },
                    shape = RoundedCornerShape(20.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = EmeraldSecondary.copy(alpha = 0.2f),
                        selectedLabelColor = DeepTealPrimary
                    ),
                    modifier = Modifier.padding(end = 8.dp, bottom = 8.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        InputField(
            value = preferredRole,
            onValueChange = { preferredRole = it },
            label = "Target Job Role",
            placeholder = "e.g. Senior Android Engineer"
        )

        Spacer(modifier = Modifier.height(16.dp))

        InputField(
            value = preferredLocation,
            onValueChange = { preferredLocation = it },
            label = "Preferred Job Location / Mode",
            placeholder = "e.g. Remote, San Francisco, Hybrid"
        )

        Spacer(modifier = Modifier.height(32.dp))

        PrimaryButton(
            text = if (isSaving) "Saving..." else "Save & Next",
            enabled = !isSaving,
            isLoading = isSaving,
            onClick = {
                scope.launch {
                    errorMessage = null
                    val roles = if (preferredRole.isNotBlank()) listOf(preferredRole.trim()) else emptyList()
                    val locs = if (preferredLocation.isNotBlank()) listOf(preferredLocation.trim()) else emptyList()
                    val res = viewModel.updateSkillsAndPreferencesSync(
                        skills = selectedSkills.toList(),
                        roles = roles,
                        locations = locs
                    )
                    if (res.isSuccess) {
                        navController.navigate(ScreenRoutes.UploadResume.route)
                    } else {
                        errorMessage = res.exceptionOrNull()?.message ?: "Failed to save skills and preferences."
                    }
                }
            }
        )
    }
}

@Preview(showBackground = true)
@Composable
fun SkillsPreferencesScreenPreview() {
    JobguardAiTheme {
        SkillsPreferencesScreen(rememberNavController())
    }
}
