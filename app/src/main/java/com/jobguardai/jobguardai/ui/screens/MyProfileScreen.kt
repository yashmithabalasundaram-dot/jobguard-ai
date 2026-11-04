package com.jobguardai.jobguardai.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.jobguardai.jobguardai.ui.components.PrimaryButton
import com.jobguardai.jobguardai.ui.navigation.ScreenRoutes
import com.jobguardai.jobguardai.ui.theme.BackgroundLight
import com.jobguardai.jobguardai.ui.theme.DeepTealPrimary
import com.jobguardai.jobguardai.ui.theme.EmeraldSecondary
import com.jobguardai.jobguardai.ui.theme.JobguardAiTheme
import com.jobguardai.jobguardai.ui.theme.TextPrimary
import com.jobguardai.jobguardai.ui.theme.TextSecondary
import com.jobguardai.jobguardai.viewmodel.AuthViewModel

@Composable
fun MyProfileScreen(
    navController: NavController,
    authViewModel: AuthViewModel = viewModel()
) {
    LaunchedEffect(Unit) {
        authViewModel.refreshUserProfile()
    }

    val user by authViewModel.currentUser.collectAsState()
    var showLogoutDialog by remember { mutableStateOf(false) }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text(text = "Are you sure?", fontWeight = FontWeight.Bold, color = TextPrimary) },
            text = { Text(text = "Do you really want to log out of your JobGuard AI account?", color = TextSecondary) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLogoutDialog = false
                        authViewModel.logout()
                        navController.navigate(ScreenRoutes.Login.route) {
                            popUpTo(ScreenRoutes.HomeDashboard.route) { inclusive = true }
                        }
                    }
                ) {
                    Text(text = "Log Out", color = Color.Red, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text(text = "Cancel", color = TextSecondary)
                }
            },
            containerColor = Color.White,
            shape = RoundedCornerShape(16.dp)
        )
    }

    val name = user?.fullName?.ifBlank { "JobGuard Member" } ?: "JobGuard Member"
    val headline = user?.headline?.ifBlank { "Add your professional headline" } ?: "Add your professional headline"
    val location = user?.location?.ifBlank { "Location not set" } ?: "Location not set"
    val email = user?.email ?: ""
    val completionPct = user?.profileCompletionPct ?: 20

    val skillsSummary = if (!user?.skillsList.isNullOrEmpty()) {
        "${user!!.skillsList.size} skill(s): " + user!!.skillsList.take(3).joinToString(", ")
    } else {
        "Add technical skills & preferences"
    }

    val eduSummary = if (!user?.educationList.isNullOrEmpty()) {
        val first = user!!.educationList.first()
        "${first.degree} at ${first.institution}"
    } else {
        "Add your educational background"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundLight)
            .padding(24.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Spacer(modifier = Modifier.height(10.dp))

        // Profile Header Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = DeepTealPrimary.copy(alpha = 0.12f),
                        modifier = Modifier.size(56.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = "Profile",
                                tint = DeepTealPrimary,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(text = name, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                        Text(text = headline, fontSize = 13.sp, color = TextSecondary)
                        if (email.isNotBlank()) {
                            Text(
                                text = if (location != "Location not set") "$location • $email" else email,
                                fontSize = 12.sp,
                                color = EmeraldSecondary
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Profile Optimization",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextSecondary
                    )
                    Text(
                        text = "$completionPct%",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = DeepTealPrimary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Profile & Account Sections",
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )

        Spacer(modifier = Modifier.height(10.dp))

        ProfileOptionCard(
            title = "Personal Details",
            subtitle = if (headline != "Add your professional headline") headline else "Edit bio, headline & contact info",
            icon = Icons.Default.Person
        ) { navController.navigate(ScreenRoutes.PersonalDetails.route) }

        ProfileOptionCard(
            title = "Education Details",
            subtitle = eduSummary,
            icon = Icons.Default.School
        ) { navController.navigate(ScreenRoutes.EducationDetails.route) }

        ProfileOptionCard(
            title = "Skills & Preferences",
            subtitle = skillsSummary,
            icon = Icons.Default.Psychology
        ) { navController.navigate(ScreenRoutes.SkillsPreferences.route) }

        ProfileOptionCard(
            title = "My Resume & ATS Score",
            subtitle = "Upload PDF/DOCX and inspect AI resume score",
            icon = Icons.Default.Description
        ) { navController.navigate(ScreenRoutes.UploadResume.route) }

        ProfileOptionCard(
            title = "Settings & Privacy",
            subtitle = "Security, email verification & notifications",
            icon = Icons.Default.Settings
        ) { navController.navigate(ScreenRoutes.SettingsPrivacy.route) }

        Spacer(modifier = Modifier.height(24.dp))

        PrimaryButton(
            text = "Log Out",
            onClick = {
                showLogoutDialog = true
            },
            containerColor = Color.Red.copy(alpha = 0.85f)
        )
    }
}

@Composable
fun ProfileOptionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = DeepTealPrimary.copy(alpha = 0.08f),
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = DeepTealPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                Spacer(modifier = Modifier.height(2.dp))
                Text(text = subtitle, fontSize = 12.sp, color = TextSecondary, maxLines = 1)
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = "Navigate",
                tint = TextSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun MyProfileScreenPreview() {
    JobguardAiTheme {
        MyProfileScreen(rememberNavController())
    }
}
