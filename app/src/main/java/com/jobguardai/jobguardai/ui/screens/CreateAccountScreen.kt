package com.jobguardai.jobguardai.ui.screens

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import com.jobguardai.jobguardai.R
import com.jobguardai.jobguardai.ui.components.AssistantAction
import com.jobguardai.jobguardai.ui.components.CuteAssistantCharacter
import com.jobguardai.jobguardai.ui.components.TrendingAppBackground
import kotlinx.coroutines.delay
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

    val isLoading = uiState is AuthUiState.Loading
    var focusedField by remember { mutableStateOf(0) }
    var isTyping by remember { mutableStateOf(false) }
    var isJumping by remember { mutableStateOf(false) }

    LaunchedEffect(focusedField) {
        isJumping = true
        delay(360)
        isJumping = false
    }

    LaunchedEffect(firstName, secondName, email, phone, password, confirmPassword) {
        if (firstName.isNotEmpty() || secondName.isNotEmpty() || email.isNotEmpty() || phone.isNotEmpty() || password.isNotEmpty() || confirmPassword.isNotEmpty()) {
            isTyping = true
            delay(500)
            isTyping = false
        }
    }

    val assistantAction = when {
        isLoading -> AssistantAction.RUNNING
        isJumping -> AssistantAction.JUMPING
        isTyping -> AssistantAction.TYPING
        else -> AssistantAction.TYPING
    }
    val assistantXOffset by animateDpAsState(
        targetValue = if (isLoading) 180.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 320f),
        label = "regAssistantX"
    )

    fun companionFor(index: Int): (@Composable () -> Unit)? =
        if ((focusedField == index && !isLoading) || (index == 0 && isLoading)) {
            {
                CuteAssistantCharacter(
                    action = assistantAction,
                    size = 42.dp,
                    modifier = Modifier.offset(x = assistantXOffset)
                )
            }
        } else null

    TrendingAppBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF070D22), Color(0xFF231F5E))))
                        .border(1.dp, Color(0x66A5B4FC), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_launcher_foreground),
                        contentDescription = "JobGuard AI Logo",
                        modifier = Modifier.size(44.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Create Account",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                    Text(
                        text = "Join JobGuard AI for verified career protection",
                        fontSize = 13.sp,
                        color = Color(0xFFC7D2FE)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                color = Color.White.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, Color(0xFFE0E7FF)),
                shadowElevation = 12.dp
            ) {
                Column(modifier = Modifier.padding(20.dp)) {

        InputField(
            value = firstName,
            onValueChange = { firstName = it },
            label = "First Name *",
            placeholder = "Enter your first name",
            onFocused = { focusedField = 0 },
            topCompanion = companionFor(0),
            leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null, tint = DeepTealPrimary) }
        )

        Spacer(modifier = Modifier.height(14.dp))

        InputField(
            value = secondName,
            onValueChange = { secondName = it },
            label = "Second Name (Optional)",
            placeholder = "Enter your last / second name (optional)",
            onFocused = { focusedField = 1 },
            topCompanion = companionFor(1),
            leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null, tint = DeepTealPrimary) }
        )

        Spacer(modifier = Modifier.height(14.dp))

        InputField(
            value = email,
            onValueChange = { email = it },
            label = "Email Address *",
            placeholder = "name@example.com",
            onFocused = { focusedField = 2 },
            topCompanion = companionFor(2),
            leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null, tint = DeepTealPrimary) },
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
            onFocused = { focusedField = 3 },
            topCompanion = companionFor(3),
            leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null, tint = DeepTealPrimary) },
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
            placeholder = "••••••••",
            onFocused = { focusedField = 4 },
            topCompanion = companionFor(4),
            leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null, tint = DeepTealPrimary) }
        )

        Spacer(modifier = Modifier.height(16.dp))

        PasswordInputField(
            value = confirmPassword,
            onValueChange = { confirmPassword = it },
            label = "Confirm Password",
            placeholder = "••••••••",
            onFocused = { focusedField = 5 },
            topCompanion = companionFor(5),
            leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null, tint = DeepTealPrimary) }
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
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text(text = "Already have an account? ", fontSize = 14.sp, color = Color(0xFFE0E7FF))
                Text(
                    text = "Log In",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF34D399),
                    modifier = Modifier.clickable { navController.navigate(ScreenRoutes.Login.route) }
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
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
