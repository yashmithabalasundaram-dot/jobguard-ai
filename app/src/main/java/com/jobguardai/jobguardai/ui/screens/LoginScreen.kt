package com.jobguardai.jobguardai.ui.screens

import android.accounts.AccountManager
import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.jobguardai.jobguardai.data.local.SessionManager
import com.jobguardai.jobguardai.ui.components.InputField
import com.jobguardai.jobguardai.ui.components.PasswordInputField
import com.jobguardai.jobguardai.ui.components.PrimaryButton
import com.jobguardai.jobguardai.ui.navigation.ScreenRoutes
import com.jobguardai.jobguardai.ui.theme.BackgroundLight
import com.jobguardai.jobguardai.ui.theme.DeepTealPrimary
import com.jobguardai.jobguardai.ui.theme.EmeraldSecondary
import com.jobguardai.jobguardai.ui.theme.JobguardAiTheme
import com.jobguardai.jobguardai.ui.theme.TextPrimary
import com.jobguardai.jobguardai.ui.theme.TextSecondary
import com.jobguardai.jobguardai.viewmodel.AuthUiState
import com.jobguardai.jobguardai.viewmodel.AuthViewModel

/**
 * Authentic 4-color Google "G" Icon drawn cleanly with Compose Canvas.
 */
@Composable
fun GoogleLogo(modifier: Modifier = Modifier.size(24.dp)) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = size.width * 0.22f
            val radius = (size.width - stroke) / 2f
            val center = Offset(size.width / 2f, size.height / 2f)

            // Red arc (top / top-left)
            drawArc(
                color = Color(0xFFEA4335),
                startAngle = 180f,
                sweepAngle = 110f,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            // Blue arc (top-right / right)
            drawArc(
                color = Color(0xFF4285F4),
                startAngle = 290f,
                sweepAngle = 100f,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            // Green arc (bottom / bottom-right)
            drawArc(
                color = Color(0xFF34A853),
                startAngle = 30f,
                sweepAngle = 110f,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            // Yellow arc (bottom-left)
            drawArc(
                color = Color(0xFFFBBC05),
                startAngle = 140f,
                sweepAngle = 40f,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            // Blue horizontal bar
            drawLine(
                color = Color(0xFF4285F4),
                start = Offset(center.x - stroke * 0.15f, center.y),
                end = Offset(center.x + radius, center.y),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
fun LoginScreen(
    navController: NavController,
    authViewModel: AuthViewModel = viewModel()
) {
    val context = LocalContext.current
    val sessionManager = remember { SessionManager.getInstance(context) }

    // Automatically pre-fill saved email/phone & password after logout if the user saved them
    var email by remember { mutableStateOf(sessionManager.getSavedLoginIdentifier()) }
    var password by remember { mutableStateOf(sessionManager.getSavedLoginPassword()) }
    var rememberMe by remember { mutableStateOf(sessionManager.isRememberLoginEnabled()) }
    var localError by remember { mutableStateOf<String?>(null) }
    var showGoogleDialog by remember { mutableStateOf(false) }
    var isGoogleLoggingIn by remember { mutableStateOf(false) }

    // Custom Google account input state in fallback dialog
    var showCustomGoogleInput by remember { mutableStateOf(false) }
    var customGoogleEmail by remember { mutableStateOf("") }
    var customGoogleName by remember { mutableStateOf("") }

    // Native Android System Google Account Picker (shows ONLY Google accounts saved on this phone)
    val googleAccountPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val pickedEmail = result.data?.getStringExtra(AccountManager.KEY_ACCOUNT_NAME)?.trim()
            if (!pickedEmail.isNullOrBlank()) {
                val derivedName = pickedEmail.substringBefore("@")
                    .split(".", "_", "-")
                    .filter { it.isNotBlank() }
                    .joinToString(" ") { part ->
                        part.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
                    }
                    .ifBlank { pickedEmail.substringBefore("@") }
                isGoogleLoggingIn = true
                authViewModel.loginWithGoogle(
                    email = pickedEmail,
                    fullName = derivedName,
                    googleId = "g_${pickedEmail.hashCode()}"
                )
            }
        }
    }

    val uiState by authViewModel.uiState.collectAsState()

    LaunchedEffect(uiState) {
        if (uiState is AuthUiState.Success) {
            val user = (uiState as AuthUiState.Success).user
            if (rememberMe) {
                sessionManager.saveLoginCredentials(user.email, password, true)
            }
            authViewModel.resetUiState()
            isGoogleLoggingIn = false
            showGoogleDialog = false
            // Navigate directly to Home Dashboard (No OTP phase)
            navController.navigate(ScreenRoutes.HomeDashboard.route) {
                popUpTo(ScreenRoutes.Login.route) { inclusive = true }
            }
        } else if (uiState is AuthUiState.Error) {
            isGoogleLoggingIn = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundLight)
            .padding(24.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Welcome Back",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )
        Text(
            text = "Log in with your registered email, mobile number, or Google.",
            fontSize = 14.sp,
            color = TextSecondary
        )

        Spacer(modifier = Modifier.height(28.dp))

        InputField(
            value = email,
            onValueChange = { email = it },
            label = "Email Address or Mobile Number",
            placeholder = "name@example.com or 9876543210",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
        )

        Spacer(modifier = Modifier.height(18.dp))

        PasswordInputField(
            value = password,
            onValueChange = { password = it },
            label = "Password",
            placeholder = "••••••••"
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable { rememberMe = !rememberMe }
            ) {
                Checkbox(
                    checked = rememberMe,
                    onCheckedChange = { rememberMe = it },
                    colors = CheckboxDefaults.colors(checkedColor = DeepTealPrimary)
                )
                Text(
                    text = "Save login & autofill",
                    fontSize = 13.sp,
                    color = TextPrimary
                )
            }

            Text(
                text = "Forgot Password?",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = DeepTealPrimary,
                modifier = Modifier.clickable { navController.navigate(ScreenRoutes.ResetPassword.route) }
            )
        }

        val errorMessage = localError ?: (uiState as? AuthUiState.Error)?.message
        if (!errorMessage.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = errorMessage,
                color = Color.Red,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        val isLoading = uiState is AuthUiState.Loading && !isGoogleLoggingIn

        // Standard Login Button
        PrimaryButton(
            text = if (isLoading) "Logging In..." else "Log In",
            enabled = !isLoading && !isGoogleLoggingIn,
            containerColor = EmeraldSecondary,
            onClick = {
                if (email.isBlank() || password.isBlank()) {
                    localError = "Email and password cannot be empty"
                } else {
                    localError = null
                    authViewModel.login(email.trim(), password)
                }
            }
        )

        Spacer(modifier = Modifier.height(20.dp))

        // Divider: or continue with
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HorizontalDivider(
                modifier = Modifier.weight(1f),
                color = Color(0xFFE2E8F0)
            )
            Text(
                text = "  or continue with  ",
                fontSize = 13.sp,
                color = TextSecondary,
                fontWeight = FontWeight.Medium
            )
            HorizontalDivider(
                modifier = Modifier.weight(1f),
                color = Color(0xFFE2E8F0)
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // ====================================================================
        // LOGIN WITH GOOGLE OPTION
        // ====================================================================
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(enabled = !isLoading && !isGoogleLoggingIn) {
                    try {
                        val intent = AccountManager.newChooseAccountIntent(
                            null,
                            null,
                            arrayOf("com.google"),
                            null,
                            null,
                            null,
                            null
                        )
                        googleAccountPickerLauncher.launch(intent)
                    } catch (_: Exception) {
                        showCustomGoogleInput = true
                        showGoogleDialog = true
                    }
                },
            shape = RoundedCornerShape(12.dp),
            color = Color.White,
            border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
            shadowElevation = 1.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (isGoogleLoggingIn) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = Color(0xFF4285F4)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Signing in with Google...",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF374151)
                    )
                } else {
                    GoogleLogo(modifier = Modifier.size(22.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Login with Google",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF1F2937)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(26.dp))

        Row(
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Text(text = "Don't have an account? ", fontSize = 14.sp, color = TextSecondary)
            Text(
                text = "Sign Up",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = DeepTealPrimary,
                modifier = Modifier.clickable { navController.navigate(ScreenRoutes.CreateAccount.route) }
            )
        }
    }

    // ====================================================================
    // GOOGLE SIGN-IN FALLBACK DIALOG (No hardcoded or other users' emails)
    // ====================================================================
    if (showGoogleDialog) {
        AlertDialog(
            onDismissRequest = {
                if (!isGoogleLoggingIn) {
                    showGoogleDialog = false
                    showCustomGoogleInput = false
                }
            },
            containerColor = Color.White,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    GoogleLogo(modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Sign in with Google",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )
                        Text(
                            text = "Enter your Google account email",
                            fontSize = 12.sp,
                            color = Color(0xFF64748B)
                        )
                    }
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                ) {
                    OutlinedTextField(
                        value = customGoogleEmail,
                        onValueChange = { customGoogleEmail = it },
                        label = { Text("Google Email") },
                        placeholder = { Text("you@gmail.com") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = customGoogleName,
                        onValueChange = { customGoogleName = it },
                        label = { Text("Display Name (Optional)") },
                        placeholder = { Text("Your Name") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (customGoogleEmail.isNotBlank() && customGoogleEmail.contains("@")) {
                            isGoogleLoggingIn = true
                            showGoogleDialog = false
                            authViewModel.loginWithGoogle(
                                email = customGoogleEmail.trim(),
                                fullName = customGoogleName.trim().ifBlank { null }
                            )
                        }
                    }
                ) {
                    Text("Continue", color = DeepTealPrimary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showGoogleDialog = false
                        showCustomGoogleInput = false
                    }
                ) {
                    Text("Cancel", color = Color(0xFF64748B))
                }
            }
        )
    }
}

@Preview(showBackground = true)
@Composable
fun LoginScreenPreview() {
    JobguardAiTheme {
        LoginScreen(rememberNavController())
    }
}
