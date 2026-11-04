package com.jobguardai.jobguardai.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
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

@Composable
fun PersonalDetailsScreen(
    navController: NavController,
    viewModel: JobSeekerViewModel = viewModel()
) {
    LaunchedEffect(Unit) {
        viewModel.refreshProfile()
    }

    val userProfile by viewModel.userProfile.collectAsState()

    var headline by remember(userProfile?.headline) {
        mutableStateOf(userProfile?.headline ?: "")
    }
    var location by remember(userProfile?.location) {
        mutableStateOf(userProfile?.location ?: "")
    }
    var bio by remember(userProfile?.bio) {
        mutableStateOf(userProfile?.bio ?: "")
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
            text = "Personal Details",
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )
        Text(
            text = "Step 1 of 4: Help recruiters know your professional identity.",
            fontSize = 14.sp,
            color = TextSecondary
        )

        Spacer(modifier = Modifier.height(20.dp))

        // Authenticated User Identity Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = EmeraldSecondary.copy(alpha = 0.15f),
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = "User",
                            tint = DeepTealPrimary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = userProfile?.fullName?.ifBlank { "Registered Member" } ?: "Registered Member",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = TextPrimary
                    )
                    Text(
                        text = userProfile?.email ?: "",
                        fontSize = 13.sp,
                        color = TextSecondary
                    )
                    if (!userProfile?.phone.isNullOrBlank()) {
                        Text(
                            text = "Phone: ${userProfile?.phone}",
                            fontSize = 12.sp,
                            color = TextSecondary
                        )
                    }
                }
                if (userProfile?.isVerified == true) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Verified",
                        tint = AccessibleSuccessGreen,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        InputField(
            value = headline,
            onValueChange = { headline = it },
            label = "Professional Headline",
            placeholder = "e.g. Senior Android Engineer"
        )

        Spacer(modifier = Modifier.height(16.dp))

        InputField(
            value = location,
            onValueChange = { location = it },
            label = "Current Location",
            placeholder = "City, State / Country"
        )

        Spacer(modifier = Modifier.height(16.dp))

        InputField(
            value = bio,
            onValueChange = { bio = it },
            label = "Brief Bio",
            placeholder = "Tell recruiters about your background...",
            singleLine = false
        )

        Spacer(modifier = Modifier.height(32.dp))

        PrimaryButton(
            text = "Save & Next",
            onClick = {
                val current = userProfile
                viewModel.updatePersonalDetails(
                    name = current?.fullName ?: "",
                    email = current?.email ?: "",
                    phone = current?.phone ?: "",
                    bio = bio.trim(),
                    headline = headline.trim(),
                    location = location.trim()
                )
                navController.navigate(ScreenRoutes.EducationDetails.route)
            }
        )
    }
}

@Preview(showBackground = true)
@Composable
fun PersonalDetailsScreenPreview() {
    JobguardAiTheme {
        PersonalDetailsScreen(rememberNavController())
    }
}
