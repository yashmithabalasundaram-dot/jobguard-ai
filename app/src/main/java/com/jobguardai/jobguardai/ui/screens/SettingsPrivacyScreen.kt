package com.jobguardai.jobguardai.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.jobguardai.jobguardai.data.local.SessionManager
import com.jobguardai.jobguardai.data.remote.RetrofitClient
import kotlinx.coroutines.launch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.jobguardai.jobguardai.ui.components.InputField
import com.jobguardai.jobguardai.ui.components.PasswordInputField
import com.jobguardai.jobguardai.ui.components.PrimaryButton
import com.jobguardai.jobguardai.ui.navigation.ScreenRoutes
import com.jobguardai.jobguardai.ui.theme.BackgroundLight
import com.jobguardai.jobguardai.ui.theme.DeepTealPrimary
import com.jobguardai.jobguardai.ui.theme.EmeraldSecondary
import com.jobguardai.jobguardai.ui.theme.MutedGreyGreenText
import com.jobguardai.jobguardai.ui.theme.TextPrimary
import com.jobguardai.jobguardai.ui.theme.TextSecondary
import com.jobguardai.jobguardai.ui.theme.WarningRed
import com.jobguardai.jobguardai.viewmodel.AuthViewModel
import com.jobguardai.jobguardai.viewmodel.NotificationsViewModel
import kotlinx.coroutines.launch

@Composable
fun SettingsPrivacyScreen(
    navController: NavController,
    authViewModel: AuthViewModel = viewModel(),
    notificationsViewModel: NotificationsViewModel = viewModel()
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // Preferences & Settings State
    val notifPrefs by notificationsViewModel.preferences.collectAsState()
    val activityHistory by notificationsViewModel.activityHistory.collectAsState()
    val isSavingPrefs by notificationsViewModel.isSaving.collectAsState()

    var scamAlerts by remember { mutableStateOf(true) }
    var resumeConsent by remember { mutableStateOf(true) }

    var emailAlerts by remember { mutableStateOf(true) }
    var whatsappAlerts by remember { mutableStateOf(false) }
    var inAppAlerts by remember { mutableStateOf(true) }
    var preferredRoles by remember { mutableStateOf("") }
    var whatsappNumber by remember { mutableStateOf("") }

    // Sync from server preferences once loaded
    LaunchedEffect(notifPrefs) {
        notifPrefs?.let {
            emailAlerts = it.email_alerts_enabled
            whatsappAlerts = it.whatsapp_alerts_enabled
            inAppAlerts = it.in_app_alerts_enabled
            preferredRoles = it.preferred_roles ?: ""
            whatsappNumber = it.whatsapp_number ?: ""
        }
    }

    // Password Form State
    var showPasswordForm by remember { mutableStateOf(false) }
    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmNewPassword by remember { mutableStateOf("") }
    var passwordError by remember { mutableStateOf<String?>(null) }
    var isChangingPassword by remember { mutableStateOf(false) }

    // Logout Confirmation Dialog State
    var showLogoutDialog by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var isDeletingAccount by remember { mutableStateOf(false) }

    // FAQs Expansion State
    var expandedFaqIndex by remember { mutableStateOf<Int?>(null) }

    // Logout Dialog
    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = {
                Text(text = "Are you sure?", fontWeight = FontWeight.Bold, color = TextPrimary)
            },
            text = {
                Text(
                    text = "Do you really want to log out of your JobGuard AI account?",
                    color = TextSecondary,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLogoutDialog = false
                        authViewModel.logout()
                        Toast.makeText(context, "Signed out successfully", Toast.LENGTH_SHORT).show()
                        navController.navigate(ScreenRoutes.Login.route) {
                            popUpTo(ScreenRoutes.HomeDashboard.route) { inclusive = true }
                        }
                    }
                ) {
                    Text(text = "Log Out", color = WarningRed, fontWeight = FontWeight.Bold)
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundLight)
    ) {
        // Pinned / Sticky Header
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = BackgroundLight,
            shadowElevation = 2.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { navController.popBackStack() }) {
                    Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Settings & History",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
        // 0. APPEARANCE (Dark Theme / Light Theme)
        val isDarkTheme by com.jobguardai.jobguardai.ui.theme.ThemeManager.isDarkTheme.collectAsState()
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(text = "App Appearance", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextPrimary)
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = "Choose between Light Theme and Dark Blue & Lavender Theme", fontSize = 12.sp, color = TextSecondary)
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { com.jobguardai.jobguardai.ui.theme.ThemeManager.setDarkTheme(context, false) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (!isDarkTheme) EmeraldSecondary else Color.Transparent,
                            contentColor = if (!isDarkTheme) Color.White else DeepTealPrimary
                        )
                    ) {
                        Text("☀️ Light Theme", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                    OutlinedButton(
                        onClick = { com.jobguardai.jobguardai.ui.theme.ThemeManager.setDarkTheme(context, true) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (isDarkTheme) DeepTealPrimary else Color.Transparent,
                            contentColor = if (isDarkTheme) Color.White else DeepTealPrimary
                        )
                    ) {
                        Text("🌙 Dark Theme", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 1. NOTIFICATION PREFERENCES (Email, WhatsApp, In-App)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Notifications,
                        contentDescription = null,
                        tint = DeepTealPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "Notification & Alert Channels", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextPrimary)
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "Email Alerts", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = TextPrimary)
                        val userEmail = remember { com.jobguardai.jobguardai.data.local.SessionManager.getInstance(context).getUserEmail() }
                        Text(
                            text = if (userEmail.isNotBlank()) "Automated E2E alerts for applied, interview & selected jobs ($userEmail)" else "Automated E2E alerts for applied, interview & selected jobs",
                            fontSize = 12.sp,
                            color = TextSecondary
                        )
                    }
                    Switch(
                        checked = emailAlerts,
                        onCheckedChange = { emailAlerts = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = EmeraldSecondary)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "WhatsApp Alerts", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = TextPrimary)
                        Text(text = "Instant interview shortlists & urgent alerts via WhatsApp", fontSize = 12.sp, color = TextSecondary)
                    }
                    Switch(
                        checked = whatsappAlerts,
                        onCheckedChange = { whatsappAlerts = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = EmeraldSecondary)
                    )
                }

                if (whatsappAlerts) {
                    Spacer(modifier = Modifier.height(10.dp))
                    val liveWaCheck = remember(whatsappNumber) {
                        if (whatsappNumber.isNotBlank()) com.jobguardai.jobguardai.utils.ValidationHelper.validatePhoneNumber(whatsappNumber) else null
                    }
                    InputField(
                        value = whatsappNumber,
                        onValueChange = { whatsappNumber = it },
                        label = "WhatsApp Number *",
                        placeholder = "+91 9876543210"
                    )
                    if (liveWaCheck != null && !liveWaCheck.isValid) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = liveWaCheck.error ?: "Invalid phone number",
                            fontSize = 12.sp,
                            color = Color(0xFFDC2626),
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "By enabling, you consent to receive JobGuard AI notifications via WhatsApp.",
                        fontSize = 11.sp,
                        color = MutedGreyGreenText
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "In-App Push Alerts", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = TextPrimary)
                        Text(text = "Badges and notifications within the JobGuard AI app", fontSize = 12.sp, color = TextSecondary)
                    }
                    Switch(
                        checked = inAppAlerts,
                        onCheckedChange = { inAppAlerts = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = EmeraldSecondary)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                InputField(
                    value = preferredRoles,
                    onValueChange = { preferredRoles = it },
                    label = "Preferred Alert Roles / Keywords",
                    placeholder = "e.g. Android Developer, Kotlin, Cloud"
                )

                Spacer(modifier = Modifier.height(16.dp))

                PrimaryButton(
                    text = if (isSavingPrefs) "Saving Preferences..." else "Save Notification Settings",
                    onClick = {
                        if (whatsappAlerts) {
                            val waCheck = com.jobguardai.jobguardai.utils.ValidationHelper.validatePhoneNumber(whatsappNumber)
                            if (!waCheck.isValid) {
                                Toast.makeText(context, waCheck.error ?: "Invalid phone number", Toast.LENGTH_LONG).show()
                                return@PrimaryButton
                            }
                        }
                        notificationsViewModel.updatePreferences(
                            emailAlerts = emailAlerts,
                            whatsappAlerts = whatsappAlerts,
                            inAppAlerts = inAppAlerts,
                            preferredRoles = preferredRoles,
                            whatsappNumber = whatsappNumber
                        ) { success ->
                            if (success) {
                                Toast.makeText(context, "Automated encrypted alert preferences saved!", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "Failed to save preferences", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                )

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Only JobGuard AI sends automated end-to-end encrypted alerts when you apply, get shortlisted for an interview, or receive a selection update.",
                    fontSize = 11.sp,
                    color = MutedGreyGreenText,
                    lineHeight = 15.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 2. PRIVACY & SECURITY
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Security,
                        contentDescription = null,
                        tint = DeepTealPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "Privacy & Safety", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextPrimary)
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "AI Scam Shield", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = TextPrimary)
                        Text(text = "Actively detect fraudulent recruiters and suspicious postings", fontSize = 12.sp, color = TextSecondary)
                    }
                    Switch(
                        checked = scamAlerts,
                        onCheckedChange = { scamAlerts = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = EmeraldSecondary)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "Verified Employer Visibility", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = TextPrimary)
                        Text(text = "Permit verified employers to browse your resume summary", fontSize = 12.sp, color = TextSecondary)
                    }
                    Switch(
                        checked = resumeConsent,
                        onCheckedChange = { resumeConsent = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = EmeraldSecondary)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 3. ACCOUNT SECURITY (Password Change with Eye Toggle)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = DeepTealPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "Account Security", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextPrimary)
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (!showPasswordForm) {
                    OutlinedButton(
                        onClick = { showPasswordForm = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(text = "Change Password", color = DeepTealPrimary, fontWeight = FontWeight.SemiBold)
                    }
                } else {
                    PasswordInputField(
                        value = currentPassword,
                        onValueChange = {
                            currentPassword = it
                            passwordError = null
                        },
                        label = "Current Password",
                        placeholder = "••••••••"
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    PasswordInputField(
                        value = newPassword,
                        onValueChange = {
                            newPassword = it
                            passwordError = null
                        },
                        label = "New Password",
                        placeholder = "Minimum 8 characters"
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    PasswordInputField(
                        value = confirmNewPassword,
                        onValueChange = {
                            confirmNewPassword = it
                            passwordError = null
                        },
                        label = "Confirm New Password",
                        placeholder = "Re-enter new password"
                    )

                    if (passwordError != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(text = passwordError!!, color = WarningRed, fontSize = 12.sp)
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                showPasswordForm = false
                                currentPassword = ""
                                newPassword = ""
                                confirmNewPassword = ""
                                passwordError = null
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(text = "Cancel", color = TextSecondary)
                        }

                        PrimaryButton(
                            text = if (isChangingPassword) "Updating..." else "Save Password",
                            modifier = Modifier.weight(1f),
                            onClick = {
                                if (currentPassword.isBlank() || newPassword.isBlank()) {
                                    passwordError = "All fields are required"
                                    return@PrimaryButton
                                }
                                if (newPassword.length < 8) {
                                    passwordError = "New password must be at least 8 characters"
                                    return@PrimaryButton
                                }
                                if (confirmNewPassword.isNotBlank() && newPassword != confirmNewPassword) {
                                    passwordError = "New passwords do not match"
                                    return@PrimaryButton
                                }
                                isChangingPassword = true
                                passwordError = null
                                coroutineScope.launch {
                                    val res = authViewModel.changePassword(currentPassword, newPassword)
                                    isChangingPassword = false
                                    res.onSuccess {
                                        Toast.makeText(context, "Password changed successfully!", Toast.LENGTH_SHORT).show()
                                        showPasswordForm = false
                                        currentPassword = ""
                                        newPassword = ""
                                        confirmNewPassword = ""
                                    }.onFailure { e ->
                                        passwordError = e.message ?: "Failed to change password"
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 4. USER HISTORY & RECENT ACTIVITY
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = null,
                            tint = DeepTealPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "Search & Job History", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextPrimary)
                    }

                    val searches = activityHistory?.searches ?: emptyList()
                    if (searches.isNotEmpty()) {
                        TextButton(
                            onClick = {
                                notificationsViewModel.clearSearchHistory {
                                    Toast.makeText(context, "Search history cleared", Toast.LENGTH_SHORT).show()
                                }
                            }
                        ) {
                            Icon(imageVector = Icons.Default.DeleteSweep, contentDescription = null, tint = WarningRed, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = "Clear", color = WarningRed, fontSize = 12.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                val searches = activityHistory?.searches ?: emptyList()
                if (searches.isEmpty()) {
                    Text(
                        text = "No recent searches recorded yet.",
                        fontSize = 13.sp,
                        color = TextSecondary
                    )
                } else {
                    Text(text = "Recent Searches:", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                    Spacer(modifier = Modifier.height(6.dp))
                    searches.take(5).forEach { s ->
                        Text(
                            text = "• ${s.query} (${s.last_searched_at.take(10)})",
                            fontSize = 12.sp,
                            color = TextSecondary,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                val viewedJobs = activityHistory?.recently_viewed_jobs ?: emptyList()
                if (viewedJobs.isNotEmpty()) {
                    Text(text = "Recently Viewed Jobs:", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                    Spacer(modifier = Modifier.height(6.dp))
                    viewedJobs.take(3).forEach { vj ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clickable {
                                    navController.navigate(ScreenRoutes.JobDetails.createRoute(vj.job_id))
                                },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = vj.title, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = TextPrimary)
                                Text(text = "${vj.company_name} • ${vj.location}", fontSize = 11.sp, color = TextSecondary)
                            }
                            Text(text = vj.job_type, fontSize = 11.sp, color = DeepTealPrimary)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 5. HELP, FAQS & AI ASSISTANT
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.HelpOutline,
                        contentDescription = null,
                        tint = DeepTealPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "Help & Support", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextPrimary)
                }

                Spacer(modifier = Modifier.height(12.dp))

                // AI Assistant Link Banner
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = EmeraldSecondary.copy(alpha = 0.12f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            navController.navigate(ScreenRoutes.AIHelpAssistant.route)
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(DeepTealPrimary, RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = "Chat with AI Career Coach", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = DeepTealPrimary)
                            Text(text = "Get real-time resume tips & interview prep", fontSize = 12.sp, color = TextSecondary)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Scraping & Crawler Monitor Link Banner
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = DeepTealPrimary.copy(alpha = 0.08f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            navController.navigate(ScreenRoutes.AdminScrapingStatus.route)
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(DeepTealPrimary, RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(imageVector = Icons.Default.Security, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = "Vacancy Crawler & Scraping Engine", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = DeepTealPrimary)
                            Text(text = "Monitor live sources, run crawls & check deduplication", fontSize = 12.sp, color = TextSecondary)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(text = "Frequently Asked Questions:", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = TextPrimary)
                Spacer(modifier = Modifier.height(8.dp))

                val faqs = listOf(
                    "How does JobGuard AI detect scam jobs?" to "We cross-reference verified employer domains, evaluate salary anomalies, and run AI heuristics against known recruitment scam patterns.",
                    "How is my resume ATS score calculated?" to "The score evaluates keyword matches with target job vacancies, structured headings, parsing clarity, and quantifiable metric impact.",
                    "Is my phone number shared with third parties?" to "No. Your contact number is only used for verified job alerts you explicitly opt into (SMS/WhatsApp)."
                )

                faqs.forEachIndexed { index, (q, a) ->
                    val isExpanded = expandedFaqIndex == index
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clickable {
                                expandedFaqIndex = if (isExpanded) null else index
                            }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(text = q, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = TextPrimary, modifier = Modifier.weight(1f))
                            Icon(
                                imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null,
                                tint = TextSecondary
                            )
                        }
                        AnimatedVisibility(visible = isExpanded) {
                            Text(
                                text = a,
                                fontSize = 12.sp,
                                color = TextSecondary,
                                lineHeight = 18.sp,
                                modifier = Modifier.padding(top = 4.dp, bottom = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        if (!com.jobguardai.jobguardai.BuildConfig.IS_PRODUCTION) {
            Spacer(modifier = Modifier.height(14.dp))

            // 5b. SERVER & PHONE CONNECTION CARD (Development Only)
            Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Wifi,
                        contentDescription = null,
                        tint = DeepTealPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "Phone & Emulator Server Bridge", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextPrimary)
                }

                Spacer(modifier = Modifier.height(8.dp))
                val session = remember { SessionManager.getInstance(context) }
                var customServerInput by remember { mutableStateOf(session.getServerIp()) }
                var testStatus by remember { mutableStateOf<String?>(null) }
                var isTesting by remember { mutableStateOf(false) }

                Text(
                    text = "Connected Server: ${RetrofitClient.currentWorkingHost ?: "Auto-detecting (127.0.0.1 / ${RetrofitClient.LAN_HOST})"}",
                    fontSize = 13.sp,
                    color = DeepTealPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Seamlessly connects on physical phone (via Wi-Fi ADB 127.0.0.1 / LAN ${RetrofitClient.LAN_HOST}) and Android emulator (10.0.2.2).",
                    fontSize = 12.sp,
                    color = TextSecondary,
                    lineHeight = 16.sp
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = customServerInput,
                    onValueChange = {
                        customServerInput = it
                        session.saveServerIp(it)
                        RetrofitClient.currentWorkingHost = if (it.isNotBlank()) it.trim() else null
                    },
                    label = { Text("Custom Server IP (Optional)", fontSize = 12.sp) },
                    placeholder = { Text("e.g. 172.23.54.137 or 192.168.1.100", fontSize = 12.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = {
                            coroutineScope.launch {
                                isTesting = true
                                testStatus = "Testing..."
                                try {
                                    val res = RetrofitClient.getApiService().searchJobs(limit = 1)
                                    if (res.isSuccessful) {
                                        testStatus = " Connected (${RetrofitClient.currentWorkingHost ?: "OK"})"
                                    } else {
                                        testStatus = " Error HTTP ${res.code()}"
                                    }
                                } catch (e: Exception) {
                                    testStatus = " Failed: ${e.message?.take(25)}"
                                } finally {
                                    isTesting = false
                                }
                            }
                        },
                        enabled = !isTesting,
                        colors = ButtonDefaults.buttonColors(containerColor = DeepTealPrimary),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(if (isTesting) "Checking..." else "Test Connection", fontSize = 13.sp)
                    }

                    testStatus?.let {
                        Text(
                            text = it,
                            fontSize = 12.sp,
                            color = if (it.contains("Connected")) EmeraldSecondary else WarningRed,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // 6. LOGOUT BUTTON (Triggers confirmation dialog)
        OutlinedButton(
            onClick = {
                showLogoutDialog = true
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = WarningRed)
        ) {
            Icon(imageVector = Icons.Default.Logout, contentDescription = null, tint = WarningRed)
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = "Sign Out of JobGuard AI", fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 7. PERMANENT ACCOUNT DELETION BUTTON (Play Store Account Deletion Requirement)
        OutlinedButton(
            onClick = { showDeleteAccountDialog = true },
            enabled = !isDeletingAccount,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = WarningRed)
        ) {
            Icon(imageVector = Icons.Default.DeleteSweep, contentDescription = null, tint = WarningRed)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isDeletingAccount) "Deleting Account..." else "Delete Account & All Data",
                fontWeight = FontWeight.Bold
            )
        }

        if (showDeleteAccountDialog) {
            AlertDialog(
                onDismissRequest = { if (!isDeletingAccount) showDeleteAccountDialog = false },
                title = {
                    Text(text = "Delete Account Permanently?", fontWeight = FontWeight.Bold, color = WarningRed)
                },
                text = {
                    Text(
                        text = "This permanently deletes your JobGuard AI account, profile, uploaded resumes, job applications, notifications, and encrypted Vault documents. This action cannot be undone.",
                        color = TextSecondary,
                        fontSize = 14.sp
                    )
                },
                confirmButton = {
                    TextButton(
                        enabled = !isDeletingAccount,
                        onClick = {
                            isDeletingAccount = true
                            authViewModel.deleteAccount { success, msg ->
                                isDeletingAccount = false
                                showDeleteAccountDialog = false
                                if (success) {
                                    Toast.makeText(context, msg ?: "Account deleted permanently", Toast.LENGTH_LONG).show()
                                    navController.navigate(ScreenRoutes.Login.route) {
                                        popUpTo(ScreenRoutes.HomeDashboard.route) { inclusive = true }
                                    }
                                } else {
                                    Toast.makeText(context, msg ?: "Could not delete account", Toast.LENGTH_LONG).show()
                                }
                            }
                        }
                    ) {
                        Text(text = if (isDeletingAccount) "Deleting..." else "Delete Forever", color = WarningRed, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(enabled = !isDeletingAccount, onClick = { showDeleteAccountDialog = false }) {
                        Text(text = "Cancel", color = TextSecondary)
                    }
                },
                containerColor = Color.White,
                shape = RoundedCornerShape(16.dp)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
