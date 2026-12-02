package com.jobguardai.jobguardai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import com.jobguardai.jobguardai.ui.components.PrimaryButton
import com.jobguardai.jobguardai.ui.navigation.ScreenRoutes
import com.jobguardai.jobguardai.ui.theme.BackgroundLight
import com.jobguardai.jobguardai.ui.theme.JobguardAiTheme
import com.jobguardai.jobguardai.ui.theme.TextPrimary
import com.jobguardai.jobguardai.ui.theme.TextSecondary
import com.jobguardai.jobguardai.viewmodel.PlacementViewModel

@Composable
fun PlacementDriveDetailsScreen(
    navController: NavController,
    driveId: String = "place_1",
    viewModel: PlacementViewModel = viewModel()
) {
    LaunchedEffect(driveId) {
        viewModel.selectPlacement(driveId)
    }

    val selectedDrive by viewModel.selectedPlacement.collectAsState()

    val company = selectedDrive?.companyName ?: "Microsoft University Recruitment 2027"
    val role = selectedDrive?.role ?: "Software Development Engineer (Cloud & AI Systems)"
    val criteria = selectedDrive?.eligibilityCriteria ?: "Students from ANY recognized college or university: CGPA 7.5+ in B.Tech / M.Tech / MCA (Batch 2026 / 2027) with no active backlogs."
    val packageAmount = selectedDrive?.packageAmount ?: "$135,000 / annum (₹28 LPA)"
    val driveDate = selectedDrive?.driveDate ?: "15 Dec 2026"
    val deadline = selectedDrive?.registrationDeadline ?: "08 Dec 2026"
    val location = selectedDrive?.location ?: "Virtual & On-Campus Assessment"
    val collegeEligibility = selectedDrive?.collegeEligibility ?: "Open to All Colleges"
    val targetAudience = selectedDrive?.targetAudience ?: "Students & Freshers from ANY college (Batch 2026/2027)"
    val rounds = selectedDrive?.rounds ?: listOf(
        "Online Aptitude & Coding Assessment",
        "Technical Interview 1: Data Structures & Algorithms",
        "Technical Interview 2: System Architecture & Problem Solving",
        "AA (As Appropriate) Leadership & Culture Fit Round"
    )

    val isOpenToAll = collegeEligibility.contains("All Colleges", ignoreCase = true) ||
            collegeEligibility.contains("Anyone", ignoreCase = true)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundLight)
            .padding(20.dp)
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
            Text(text = "Placement Drive Details", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
        }
        Spacer(modifier = Modifier.height(12.dp))

        Text(text = company, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = "Role: $role", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
        Spacer(modifier = Modifier.height(2.dp))
        Text(text = "Package: $packageAmount • Date: $driveDate", fontSize = 13.sp, color = TextSecondary)
        Spacer(modifier = Modifier.height(2.dp))
        Text(text = "Assessment Mode: $location • Deadline: $deadline", fontSize = 12.sp, color = TextSecondary)

        Spacer(modifier = Modifier.height(16.dp))

        // Prominent College Eligibility Box
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (isOpenToAll) Color(0xFFF0FDF4) else Color(0xFFFFFBEB)
            ),
            border = androidx.compose.foundation.BorderStroke(
                1.dp,
                if (isOpenToAll) Color(0xFFBBF7D0) else Color(0xFFFDE68A)
            )
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (isOpenToAll) Color(0xFFDCFCE7) else Color(0xFFFEF3C7)
                ) {
                    Text(
                        text = if (isOpenToAll) "🌐 COLLEGE ELIGIBILITY: OPEN TO ALL COLLEGES" else "🏛️ RESTRICTED: RESPECTIVE COLLEGE STUDENTS ONLY",
                        color = if (isOpenToAll) Color(0xFF15803D) else Color(0xFFB45309),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (isOpenToAll) {
                    Text(
                        text = "✓ Anyone from ANY college or university can apply for this drive.\n✓ Students from all accredited universities (Tier-1, 2, 3 & autonomous) are eligible.\n✓ Target Group: $targetAudience",
                        fontSize = 12.sp,
                        color = Color(0xFF166534),
                        lineHeight = 17.sp
                    )
                } else {
                    Text(
                        text = "⚠ RESTRICTED PROGRAM: Only officially registered students of the host college can apply.\n⚠ Students from other institutions cannot apply for this specific on-campus drive.\n⚠ Target Group: $targetAudience",
                        fontSize = 12.sp,
                        color = Color(0xFF92400E),
                        lineHeight = 17.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Text(text = "Academic & Candidate Eligibility", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
        Spacer(modifier = Modifier.height(6.dp))
        Text(text = criteria, fontSize = 13.sp, color = TextPrimary, lineHeight = 18.sp)

        Spacer(modifier = Modifier.height(18.dp))

        Text(text = "Selection Rounds", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
        Spacer(modifier = Modifier.height(6.dp))
        val roundsText = rounds.mapIndexed { idx, r -> "${idx + 1}. $r" }.joinToString("\n")
        Text(text = roundsText, fontSize = 13.sp, color = TextSecondary, lineHeight = 20.sp)

        Spacer(modifier = Modifier.height(28.dp))

        PrimaryButton(
            text = if (isOpenToAll) "Register for Campus Drive" else "Register via College Placement Cell",
            onClick = { navController.navigate(ScreenRoutes.ApplicationSubmitted.route) }
        )
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Preview(showBackground = true)
@Composable
fun PlacementDriveDetailsScreenPreview() {
    JobguardAiTheme {
        PlacementDriveDetailsScreen(rememberNavController())
    }
}
