package com.jobguardai.jobguardai.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import java.io.File
import java.io.FileOutputStream
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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

    val context = LocalContext.current
    val name = user?.fullName?.ifBlank { "JobGuard Member" } ?: "JobGuard Member"
    val headline = user?.headline?.ifBlank { "Add your professional headline" } ?: "Add your professional headline"
    val location = user?.location?.ifBlank { "Location not set" } ?: "Location not set"
    val email = user?.email ?: ""
    val completionPct = user?.profileCompletionPct ?: 20

    val picKey = (user?.id?.ifBlank { email } ?: "default").replace(Regex("[^a-zA-Z0-9_-]"), "_")
    val picFile = remember(picKey) { File(context.filesDir, "profile_pic_$picKey.jpg") }
    var profileBitmap by remember(picKey) {
        mutableStateOf(
            if (picFile.exists()) BitmapFactory.decodeFile(picFile.absolutePath)?.asImageBitmap() else null
        )
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val decoded = BitmapFactory.decodeStream(stream)
                    if (decoded != null) {
                        val maxDim = 512f
                        val scale = minOf(maxDim / decoded.width, maxDim / decoded.height, 1f)
                        val scaled = if (scale < 1f) {
                            Bitmap.createScaledBitmap(
                                decoded,
                                (decoded.width * scale).toInt().coerceAtLeast(1),
                                (decoded.height * scale).toInt().coerceAtLeast(1),
                                true
                            )
                        } else decoded
                        FileOutputStream(picFile).use { out ->
                            scaled.compress(Bitmap.CompressFormat.JPEG, 88, out)
                        }
                        profileBitmap = scaled.asImageBitmap()
                        Toast.makeText(context, "Profile picture updated!", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (_: Exception) {
                Toast.makeText(context, "Could not load selected image", Toast.LENGTH_SHORT).show()
            }
        }
    }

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
            .background(Color.Transparent)
            .padding(20.dp)
            .verticalScroll(rememberScrollState())
    ) {
        val isDark by com.jobguardai.jobguardai.ui.theme.ThemeManager.isDarkTheme.collectAsState()
        val headerClr = if (isDark) Color.White else TextPrimary
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = {
                if (!navController.popBackStack()) {
                    com.jobguardai.jobguardai.ui.navigation.MainTabCoordinator.selectTab(0)
                }
            }) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = headerClr
                )
            }
            Text(
                text = "My Profile",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = headerClr
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Profile Header Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clickable { photoPickerLauncher.launch("image/*") }
                    ) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = DeepTealPrimary.copy(alpha = 0.10f),
                            modifier = Modifier.size(60.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (profileBitmap != null) {
                                    Image(
                                        bitmap = profileBitmap!!,
                                        contentDescription = "Profile Photo",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(18.dp))
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Person,
                                        contentDescription = "Profile",
                                        tint = DeepTealPrimary,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(DeepTealPrimary)
                                .border(1.5.dp, Color.White, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = "Change Profile Photo",
                                tint = Color.White,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(text = name, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = TextPrimary)
                        Text(text = headline, fontSize = 13.sp, color = TextSecondary)
                        if (email.isNotBlank()) {
                            Text(
                                text = if (location != "Location not set") "$location • $email" else email,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = EmeraldSecondary
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Profile Optimization",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextSecondary
                    )
                    Text(
                        text = "$completionPct%",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = EmeraldSecondary
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                androidx.compose.material3.LinearProgressIndicator(
                    progress = { (completionPct.coerceIn(0, 100)) / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp),
                    color = EmeraldSecondary,
                    trackColor = DeepTealPrimary.copy(alpha = 0.10f),
                    strokeCap = androidx.compose.ui.graphics.StrokeCap.Round
                )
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
