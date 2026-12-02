package com.jobguardai.jobguardai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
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

@Composable
fun CreateAccountScreen(
    navController: NavController,
    authViewModel: AuthViewModel = viewModel()
) {
    var firstName by remember { mutableStateOf("") }
    var secondName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    val uiState by authViewModel.uiState.collectAsState()

    LaunchedEffect(uiState) {
        if (uiState is AuthUiState.Success) {
            authViewModel.resetUiState()
            navController.navigate(ScreenRoutes.HomeDashboard.route) {
                popUpTo(ScreenRoutes.CreateAccount.route) { inclusive = true }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundLight)
            .padding(24.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Create Account",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )
        Text(
            text = "Join JobGuard AI to unlock personalized job recommendations and AI resume tools.",
            fontSize = 14.sp,
            color = TextSecondary
        )

        Spacer(modifier = Modifier.height(28.dp))

        InputField(
            value = firstName,
            onValueChange = { firstName = it },
            label = "First Name *",
            placeholder = "Enter your first name"
        )

        Spacer(modifier = Modifier.height(14.dp))

        InputField(
            value = secondName,
            onValueChange = { secondName = it },
            label = "Second Name (Optional)",
            placeholder = "Enter your last / second name (optional)"
        )

        Spacer(modifier = Modifier.height(14.dp))

        InputField(
            value = email,
            onValueChange = { email = it },
            label = "Email Address *",
            placeholder = "name@example.com",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
        )

        Spacer(modifier = Modifier.height(14.dp))

        val livePhoneCheck = remember(phone) {
            if (phone.isNotBlank()) com.jobguardai.jobguardai.utils.ValidationHelper.validatePhoneNumber(phone) else null
        }

        InputField(
            value = phone,
            onValueChange = { phone = it },
            label = "Phone Number *",
            placeholder = "+91 9876543210 or 10-digit number",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
        )
        if (livePhoneCheck != null && !livePhoneCheck.isValid) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = livePhoneCheck.error ?: "Invalid phone number",
                color = Color(0xFFDC2626),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        PasswordInputField(
            value = password,
            onValueChange = { password = it },
            label = "Password",
            placeholder = "••••••••"
        )

        Spacer(modifier = Modifier.height(16.dp))

        PasswordInputField(
            value = confirmPassword,
            onValueChange = { confirmPassword = it },
            label = "Confirm Password",
            placeholder = "••••••••"
        )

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

        Spacer(modifier = Modifier.height(28.dp))

        val isLoading = uiState is AuthUiState.Loading

        PrimaryButton(
            text = if (isLoading) "Creating Account..." else "Create Account",
            enabled = !isLoading,
            containerColor = EmeraldSecondary,
            onClick = {
                val phoneRes = com.jobguardai.jobguardai.utils.ValidationHelper.validatePhoneNumber(phone)
                val emailRes = com.jobguardai.jobguardai.utils.ValidationHelper.validateEmail(email)
                val combinedName = if (secondName.isBlank()) firstName.trim() else "${firstName.trim()} ${secondName.trim()}"

                if (firstName.isBlank() || email.isBlank() || phone.isBlank() || password.isBlank() || confirmPassword.isBlank()) {
                    localError = "Please fill in all required details (only Second Name is optional)."
                } else if (!emailRes.isValid) {
                    localError = emailRes.error
                } else if (!phoneRes.isValid) {
                    localError = phoneRes.error
                } else if (password.length < 6) {
                    localError = "Password must be at least 6 characters long."
                } else if (password != confirmPassword) {
                    localError = "Passwords do not match."
                } else {
                    localError = null
                    com.jobguardai.jobguardai.data.remote.RetrofitClient.getSessionManager()
                        ?.saveLoginCredentials(email.trim(), password, true)
                    authViewModel.register(combinedName, email.trim(), phone.trim(), password)
                }
            }
        )

        Spacer(modifier = Modifier.height(20.dp))

        Row(
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Text(text = "Already have an account? ", fontSize = 14.sp, color = TextSecondary)
            Text(
                text = "Log In",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = DeepTealPrimary,
                modifier = Modifier.clickable { navController.navigate(ScreenRoutes.Login.route) }
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun CreateAccountScreenPreview() {
    JobguardAiTheme {
        CreateAccountScreen(rememberNavController())
    }
}
