package com.jobguardai.jobguardai.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.jobguardai.jobguardai.ui.components.PrimaryButton
import com.jobguardai.jobguardai.ui.navigation.ScreenRoutes
import com.jobguardai.jobguardai.ui.theme.AccentGreen
import com.jobguardai.jobguardai.ui.theme.BackgroundLight
import com.jobguardai.jobguardai.ui.theme.BorderColor
import com.jobguardai.jobguardai.ui.theme.DeepTealPrimary
import com.jobguardai.jobguardai.ui.theme.JobguardAiTheme
import com.jobguardai.jobguardai.ui.theme.PrimaryBlue
import com.jobguardai.jobguardai.ui.theme.TextPrimary
import com.jobguardai.jobguardai.ui.theme.TextSecondary
import com.jobguardai.jobguardai.ui.theme.TypedBlackText
import com.jobguardai.jobguardai.ui.theme.WarningRed
import com.jobguardai.jobguardai.viewmodel.AuthViewModel
import kotlinx.coroutines.launch

@Composable
fun VerifyEmailScreen(
    navController: NavController,
    authViewModel: AuthViewModel = viewModel()
) {
    val context = LocalContext.current
    val currentUser by authViewModel.currentUser.collectAsState()
    val lastOtp by authViewModel.lastGeneratedOtp.collectAsState()

    var otpCode by remember { mutableStateOf(lastOtp ?: "") }
    var isVerifying by remember { mutableStateOf(false) }
    var isResending by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        // OTP phase has been removed - automatically proceed to Home Dashboard
        navController.navigate(ScreenRoutes.HomeDashboard.route) {
            popUpTo(ScreenRoutes.VerifyEmail.route) { inclusive = true }
        }
    }

    LaunchedEffect(lastOtp) {
        if (!lastOtp.isNullOrBlank()) {
            otpCode = lastOtp!!
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundLight)
            .padding(20.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top-left back arrow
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
            Text(
                text = "OTP Verification",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Box(
            modifier = Modifier
                .size(92.dp)
                .clip(CircleShape)
                .background(DeepTealPrimary.copy(alpha = 0.1f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.MarkEmailRead,
                contentDescription = null,
                tint = DeepTealPrimary,
                modifier = Modifier.size(46.dp)
            )
        }

        Spacer(modifier = Modifier.height(22.dp))

        Text(
            text = "Verify Your Mobile & Email",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )
        Spacer(modifier = Modifier.height(8.dp))
        val targetDisplay = when {
            !currentUser?.phone.isNullOrBlank() -> "Mobile: ${currentUser!!.phone}"
            !currentUser?.email.isNullOrBlank() -> "Email: ${currentUser!!.email}"
            else -> "your registered mobile number"
        }
        Text(
            text = "Enter the 4-digit OTP code sent to\n$targetDisplay",
            fontSize = 14.sp,
            color = TextSecondary,
            textAlign = TextAlign.Center,
            lineHeight = 20.sp
        )

        // Show live OTP banner + instant auto-fill
        if (!lastOtp.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(16.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = AccentGreen.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, AccentGreen.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Default.VerifiedUser,
                            contentDescription = null,
                            tint = AccentGreen,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "OTP Auto-Filled: $lastOtp",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = AccentGreen
                            )
                            Text(
                                text = "Issued for ${currentUser?.phone?.ifBlank { currentUser?.email ?: "your account" } ?: "your account"}",
                                fontSize = 11.sp,
                                color = TextSecondary
                            )
                        }
                    }

                    TextButton(onClick = { otpCode = lastOtp!! }) {
                        Text(text = "Auto-Fill", fontWeight = FontWeight.Bold, color = DeepTealPrimary)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(text = "Enter 4-Digit Code", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextPrimary)
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = otpCode,
                    onValueChange = { input ->
                        val digits = input.filter { it.isDigit() }.take(4)
                        otpCode = digits
                        errorMessage = null
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    placeholder = {
                        Text(
                            text = "0000",
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                            color = TextSecondary.copy(alpha = 0.5f)
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    textStyle = TextStyle(
                        color = TypedBlackText,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        letterSpacing = 6.sp
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TypedBlackText,
                        unfocusedTextColor = TypedBlackText,
                        focusedBorderColor = DeepTealPrimary,
                        unfocusedBorderColor = BorderColor,
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                        cursorColor = DeepTealPrimary
                    ),
                    modifier = Modifier.width(190.dp)
                )
            }
        }

        if (!statusMessage.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = statusMessage!!,
                color = AccentGreen,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
        }

        if (!errorMessage.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = errorMessage!!,
                color = WarningRed,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        PrimaryButton(
            text = if (isVerifying) "Verifying..." else "Verify & Continue",
            enabled = !isVerifying && !isResending,
            onClick = {
                if (otpCode.trim().length < 4) {
                    errorMessage = "Please enter the 4-digit verification code."
                } else {
                    errorMessage = null
                    statusMessage = null
                    isVerifying = true
                    scope.launch {
                        val res = authViewModel.verifyEmail(otpCode.trim())
                        isVerifying = false
                        res.onSuccess {
                            Toast.makeText(context, "Email verified successfully!", Toast.LENGTH_SHORT).show()
                            navController.navigate(ScreenRoutes.PersonalDetails.route) {
                                popUpTo(ScreenRoutes.VerifyEmail.route) { inclusive = true }
                            }
                        }.onFailure { err ->
                            errorMessage = err.message ?: "Invalid verification code"
                        }
                    }
                }
            }
        )

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = if (isResending) "Generating new code..." else "Resend Code",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = if (isResending) TextSecondary else PrimaryBlue,
            modifier = Modifier
                .clickable(enabled = !isResending && !isVerifying) {
                    errorMessage = null
                    statusMessage = null
                    isResending = true
                    scope.launch {
                        val res = authViewModel.resendOtp()
                        isResending = false
                        res.onSuccess { newCode ->
                            if (newCode.isNotBlank()) {
                                otpCode = newCode
                                statusMessage = "New 4-digit code generated: $newCode"
                                Toast.makeText(context, "New OTP code: $newCode", Toast.LENGTH_LONG).show()
                            } else {
                                statusMessage = "New verification code sent!"
                                Toast.makeText(context, "New verification code sent!", Toast.LENGTH_SHORT).show()
                            }
                        }.onFailure { err ->
                            errorMessage = err.message ?: "Could not resend verification code"
                        }
                    }
                }
                .padding(8.dp)
        )
    }
}

@Preview(showBackground = true)
@Composable
fun VerifyEmailScreenPreview() {
    JobguardAiTheme {
        VerifyEmailScreen(rememberNavController())
    }
}
