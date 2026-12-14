package com.jobguardai.jobguardai.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.jobguardai.jobguardai.data.model.JobApplication
import com.jobguardai.jobguardai.ui.navigation.ScreenRoutes
import com.jobguardai.jobguardai.ui.theme.AccentGreen
import com.jobguardai.jobguardai.ui.theme.BackgroundLight
import com.jobguardai.jobguardai.ui.theme.DeepTealPrimary
import com.jobguardai.jobguardai.ui.theme.EmeraldSecondary
import com.jobguardai.jobguardai.ui.theme.JobguardAiTheme
import com.jobguardai.jobguardai.ui.theme.PrimaryBlue
import com.jobguardai.jobguardai.ui.theme.TextPrimary
import com.jobguardai.jobguardai.ui.theme.TextSecondary
import com.jobguardai.jobguardai.ui.theme.TypedBlackText
import com.jobguardai.jobguardai.ui.theme.WarningOrange
import com.jobguardai.jobguardai.ui.theme.WarningRed
import com.jobguardai.jobguardai.viewmodel.ApplicationViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ApplicationTrackerScreen(
    navController: NavController,
    applicationViewModel: ApplicationViewModel = viewModel()
) {
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        applicationViewModel.refreshApplications()
    }

    val applications by applicationViewModel.applications.collectAsState()
    val currentTab by com.jobguardai.jobguardai.ui.navigation.MainTabCoordinator.currentTab.collectAsState()
    androidx.compose.runtime.LaunchedEffect(currentTab) {
        if (currentTab == 3) {
            applicationViewModel.refreshApplications()
        }
    }
    var selectedFilter by remember { mutableStateOf("All") }
    var editingApplication by remember { mutableStateOf<JobApplication?>(null) }

    val visitedCount = applications.count {
        it.status.contains("Visited", ignoreCase = true)
    }
    val appliedCount = applications.count {
        it.status.equals("Submitted", ignoreCase = true) || it.status.equals("Applied", ignoreCase = true)
    }
    val interviewCount = applications.count {
        it.status.contains("Interview", ignoreCase = true)
    }
    val offerCount = applications.count {
        it.status.contains("Offer", ignoreCase = true) || it.status.contains("Accepted", ignoreCase = true)
    }
    val rejectedCount = applications.count {
        it.status.contains("Rejected", ignoreCase = true)
    }

    val filteredApps = remember(applications, selectedFilter) {
        when (selectedFilter) {
            "All" -> applications
            "Visited" -> applications.filter {
                it.status.contains("Visited", ignoreCase = true)
            }
            "Applied" -> applications.filter {
                it.status.equals("Submitted", ignoreCase = true) ||
                        it.status.equals("Applied", ignoreCase = true)
            }
            "Under Review" -> applications.filter { it.status.contains("Review", ignoreCase = true) }
            "Interview" -> applications.filter { it.status.contains("Interview", ignoreCase = true) }
            "Offer" -> applications.filter {
                it.status.contains("Offer", ignoreCase = true) || it.status.contains("Accepted", ignoreCase = true)
            }
            "Rejected" -> applications.filter { it.status.contains("Rejected", ignoreCase = true) }
            else -> applications
        }
    }

    // Status Update Dialog
    editingApplication?.let { app ->
        UpdateApplicationStatusDialog(
            application = app,
            onDismiss = { editingApplication = null },
            onSave = { newStatus, interviewDate, notes ->
                applicationViewModel.updateStatus(
                    applicationId = app.id,
                    status = newStatus,
                    interviewDate = interviewDate,
                    statusNotes = notes
                ) { ok, msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    if (ok) editingApplication = null
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // Header Row
        val isDark by com.jobguardai.jobguardai.ui.theme.ThemeManager.isDarkTheme.collectAsState()
        val headerClr = if (isDark) Color.White else TextPrimary
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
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
                    text = "Application Tracker (${applications.size})",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = headerClr
                )
            }

            IconButton(onClick = { applicationViewModel.refreshApplications() }) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Refresh",
                    tint = headerClr
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Summary KPI Cards (Visited, Applied, Interview, Offer, Rejected)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            StatusSummaryCard("Visited", visitedCount, WarningOrange, Modifier.weight(1f)) {
                selectedFilter = "Visited"
            }
            StatusSummaryCard("Applied", appliedCount, DeepTealPrimary, Modifier.weight(1f)) {
                selectedFilter = "Applied"
            }
            StatusSummaryCard("Interview", interviewCount, AccentGreen, Modifier.weight(1f)) {
                selectedFilter = "Interview"
            }
            StatusSummaryCard("Offer", offerCount, EmeraldSecondary, Modifier.weight(1f)) {
                selectedFilter = "Offer"
            }
            StatusSummaryCard("Rejected", rejectedCount, WarningRed, Modifier.weight(1f)) {
                selectedFilter = "Rejected"
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // AI Activity Tracker Active Banner
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = Color(0xFFF0FDF4),
            border = BorderStroke(1.dp, Color(0xFFBBF7D0))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF16A34A))
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "AI Activity Tracker: Active",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF166534)
                        )
                        Text(
                            text = "Auto-monitoring portal moves, submissions & hiring decisions",
                            fontSize = 10.sp,
                            color = Color(0xFF15803D)
                        )
                    }
                }
                OutlinedButton(
                    onClick = {
                        applicationViewModel.runAiActivityTrackerCheck(context) { count ->
                            Toast.makeText(
                                context,
                                if (count > 0) "AI Activity Tracker: $count moves updated!" else "AI Activity Tracker: All moves up-to-date.",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 3.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF166534)),
                    border = BorderStroke(1.dp, Color(0xFF86EFAC))
                ) {
                    Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(13.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "Scan Moves", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Filter Chips
        val filterOptions = listOf("All", "Visited", "Applied", "Under Review", "Interview", "Offer", "Rejected")
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 2.dp)
        ) {
            items(filterOptions) { option ->
                val isSelected = selectedFilter == option
                FilterChip(
                    selected = isSelected,
                    onClick = { selectedFilter = option },
                    label = { Text(text = option, fontSize = 12.sp, fontWeight = FontWeight.Medium) },
                    shape = RoundedCornerShape(20.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = DeepTealPrimary,
                        selectedLabelColor = Color.White,
                        containerColor = Color.White,
                        labelColor = TextPrimary
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (filteredApps.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (applications.isEmpty())
                            "No applications recorded yet."
                        else
                            "No applications with status \"$selectedFilter\".",
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (applications.isEmpty())
                            "Search verified vacancies and visit career portals to track application progress here."
                        else
                            "Tap 'All' to view all your tracked vacancies.",
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 20.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(filteredApps, key = { it.id }) { app ->
                    ApplicationStatusCard(
                        app = app,
                        onViewJob = {
                            navController.navigate(ScreenRoutes.JobDetails.createRoute(app.jobId))
                        },
                        onUpdateStatusClick = {
                            editingApplication = app
                        },
                        onConfirmSubmission = {
                            applicationViewModel.updateStatus(
                                applicationId = app.id,
                                status = "Submitted",
                                interviewDate = "",
                                statusNotes = "Application confirmed submitted on company careers portal."
                            ) { ok, msg ->
                                Toast.makeText(context, if (ok) "Application confirmed as Submitted!" else msg, Toast.LENGTH_SHORT).show()
                            }
                        },
                        onAiAutoDetect = {
                            applicationViewModel.runAiActivityTrackerCheck(context) { count ->
                                Toast.makeText(
                                    context,
                                    if (count > 0) "AI Activity Tracker: Submission verified! Updated to Applied." else "AI Activity Tracker: Monitoring portal activities.",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        onOpenPortal = { url, jId, title, comp ->
                            navController.navigate(ScreenRoutes.CareerPortalViewer.createRoute(url, jId, title, comp))
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusSummaryCard(
    label: String,
    count: Int,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier.clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        color = Color.White,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = count.toString(), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = accent)
            Text(text = label, fontSize = 10.sp, color = TextSecondary, maxLines = 1)
        }
    }
}

@Composable
private fun ApplicationStatusCard(
    app: JobApplication,
    onViewJob: () -> Unit,
    onUpdateStatusClick: () -> Unit,
    onConfirmSubmission: () -> Unit = {},
    onAiAutoDetect: () -> Unit = {},
    onOpenPortal: (String, String, String, String) -> Unit = { _, _, _, _ -> }
) {
    val statusLower = app.status.lowercase()
    val isInterview = statusLower.contains("interview")
    val isOffer = statusLower.contains("offer") || statusLower.contains("accepted")
    val isRejected = statusLower.contains("rejected")
    val isReview = statusLower.contains("review")
    val isPortalVisited = statusLower.contains("visited")

    val statusColor: Color
    val statusIcon: ImageVector
    val outcomeTitle: String
    val outcomeSubtitle: String
    val currentStage: Int // 1=Visited, 2=Applied, 3=Review, 4=Interview, 5=Selected/Decision

    when {
        isOffer -> {
            statusColor = EmeraldSecondary
            statusIcon = Icons.Default.CheckCircle
            outcomeTitle = "Selected! Offer Received"
            outcomeSubtitle = app.safeStatusNotes.ifBlank { "Congratulations on receiving an offer for this position." }
            currentStage = 5
        }
        isInterview -> {
            statusColor = AccentGreen
            statusIcon = Icons.Default.EventAvailable
            outcomeTitle = "Selected for Interview"
            outcomeSubtitle = buildString {
                if (app.safeInterviewDate.isNotBlank()) append("Schedule: ${app.safeInterviewDate}")
                if (app.safeStatusNotes.isNotBlank()) {
                    if (isNotEmpty()) append(" • ")
                    append(app.safeStatusNotes)
                }
                if (isEmpty()) append("Shortlisted by employer. Prepare with AI Career Coach!")
            }
            currentStage = 4
        }
        isRejected -> {
            statusColor = WarningRed
            statusIcon = Icons.Default.Cancel
            outcomeTitle = "Application Rejected"
            outcomeSubtitle = app.safeStatusNotes.ifBlank { "Not selected for this role. Check Skill Gaps to strengthen future matches." }
            currentStage = 5
        }
        isReview -> {
            statusColor = WarningOrange
            statusIcon = Icons.Default.HourglassTop
            outcomeTitle = "Application Under Review"
            outcomeSubtitle = app.safeStatusNotes.ifBlank { "Your resume is being evaluated by the hiring team." }
            currentStage = 3
        }
        isPortalVisited -> {
            statusColor = WarningOrange
            statusIcon = Icons.Default.HourglassTop
            outcomeTitle = "Official Career Portal Visited"
            outcomeSubtitle = app.safeStatusNotes.ifBlank { "You visited this company's official career portal. When you complete and submit your application on their website, AI Activity Tracker will auto-update or tap Confirm below." }
            currentStage = 1
        }
        else -> {
            // Submitted / Applied
            statusColor = DeepTealPrimary
            statusIcon = Icons.Default.CheckCircle
            outcomeTitle = "Application Submitted"
            outcomeSubtitle = app.safeStatusNotes.ifBlank { "Resume successfully delivered to employer portal. Awaiting screening response." }
            currentStage = 2
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Top Row: Job Title + Status Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 10.dp)
                ) {
                    Text(
                        text = app.jobTitle.ifBlank { "Applied Position" },
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = app.companyName.ifBlank { "Verified Employer" },
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextSecondary
                    )
                }

                // Color-coded status pill
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(statusColor.copy(alpha = 0.14f))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Icon(
                        imageVector = statusIcon,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isPortalVisited) "Portal Visited • Awaiting Submit" else if (statusLower == "submitted") "Applied • Verified" else app.status,
                        color = statusColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Location + Work Mode + Salary
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "${app.safeLocation} • ${app.safeWorkMode}",
                    fontSize = 12.sp,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "• ${app.safeSalary}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (isPortalVisited) "Visited on: ${app.appliedDate.ifBlank { "Recently" }}" else "Applied on: ${app.appliedDate.ifBlank { "Recently" }}",
                fontSize = 11.sp,
                color = TextSecondary
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Status Outcome Callout Box
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = statusColor.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.22f))
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = statusIcon,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = outcomeTitle,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = statusColor
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = outcomeSubtitle,
                            fontSize = 11.sp,
                            color = TextPrimary,
                            lineHeight = 16.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 5-Stage Visual Progress Stepper (Visited -> Applied -> Review -> Interview -> Selected)
            ApplicationStageStepper(
                currentStage = currentStage,
                isRejected = isRejected,
                activeColor = statusColor
            )

            if (isPortalVisited) {
                Spacer(modifier = Modifier.height(10.dp))

                // AI Auto-Detect & Confirm Submission Options
                Button(
                    onClick = onAiAutoDetect,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
                    contentPadding = PaddingValues(vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "AI Auto-Detect Resume Submission",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Button(
                    onClick = onConfirmSubmission,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = DeepTealPrimary),
                    contentPadding = PaddingValues(vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Confirm I Submitted on Company Website",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                if (!app.externalUrl.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = {
                            onOpenPortal(app.externalUrl, app.jobId, app.jobTitle, app.companyName)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.OpenInNew,
                            contentDescription = null,
                            tint = DeepTealPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Reopen Company Careers Portal",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = DeepTealPrimary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Action Buttons: View Applied Job & Update Status
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onViewJob,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Visibility,
                        contentDescription = null,
                        tint = DeepTealPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = "View Job", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = DeepTealPrimary)
                }

                Button(
                    onClick = onUpdateStatusClick,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = DeepTealPrimary),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = "Update Status", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun ApplicationStageStepper(
    currentStage: Int,
    isRejected: Boolean,
    activeColor: Color
) {
    val stages = listOf(
        1 to "Visited",
        2 to "Applied",
        3 to "Review",
        4 to "Interview",
        5 to if (isRejected) "Rejected" else "Selected"
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        stages.forEachIndexed { index, (stepNum, label) ->
            val reached = currentStage >= stepNum
            val dotColor = when {
                isRejected && stepNum == 5 -> WarningRed
                reached -> if (isRejected) WarningRed.copy(alpha = 0.7f) else activeColor
                else -> Color(0xFFD1D5DB)
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = label,
                    fontSize = 9.sp,
                    fontWeight = if (reached) FontWeight.Bold else FontWeight.Normal,
                    color = if (reached) dotColor else TextSecondary,
                    maxLines = 1
                )
            }

            if (index < stages.lastIndex) {
                Box(
                    modifier = Modifier
                        .width(12.dp)
                        .height(2.dp)
                        .background(if (currentStage > stepNum) dotColor else Color(0xFFE5E7EB))
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UpdateApplicationStatusDialog(
    application: JobApplication,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    val statusChoices = listOf(
        "Portal Visited",
        "Submitted",
        "Under Review",
        "Interview Selected",
        "Offer Received",
        "Rejected"
    )

    var chosenStatus by remember {
        mutableStateOf(
            if (statusChoices.any { it.equals(application.status, ignoreCase = true) })
                statusChoices.first { it.equals(application.status, ignoreCase = true) }
            else
                "Submitted"
        )
    }
    var interviewDate by remember { mutableStateOf(application.safeInterviewDate) }
    var notes by remember { mutableStateOf(application.safeStatusNotes) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        shape = RoundedCornerShape(16.dp),
        title = {
            Column {
                Text(text = "Update Application Status", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${application.jobTitle} • ${application.companyName}",
                    fontSize = 12.sp,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        text = {
            Column {
                Text(text = "Current Status", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                Spacer(modifier = Modifier.height(8.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    statusChoices.forEach { st ->
                        val isChosen = chosenStatus.equals(st, ignoreCase = true)
                        FilterChip(
                            selected = isChosen,
                            onClick = { chosenStatus = st },
                            label = { Text(text = st, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = DeepTealPrimary,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                if (chosenStatus.contains("Interview", ignoreCase = true)) {
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = interviewDate,
                        onValueChange = { interviewDate = it },
                        label = { Text("Interview Date / Time", fontSize = 12.sp) },
                        placeholder = { Text("e.g. 28 Nov 2026, 11:00 AM", fontSize = 12.sp) },
                        singleLine = true,
                        textStyle = TextStyle(fontSize = 13.sp, color = TypedBlackText),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = DeepTealPrimary,
                            cursorColor = DeepTealPrimary,
                            focusedTextColor = TypedBlackText,
                            unfocusedTextColor = TypedBlackText
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Status Notes / Feedback", fontSize = 12.sp) },
                    placeholder = { Text("e.g. Completed technical round, awaiting HR call.", fontSize = 12.sp) },
                    minLines = 2,
                    maxLines = 3,
                    textStyle = TextStyle(fontSize = 13.sp, color = TypedBlackText),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = DeepTealPrimary,
                        cursorColor = DeepTealPrimary,
                        focusedTextColor = TypedBlackText,
                        unfocusedTextColor = TypedBlackText
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(chosenStatus, interviewDate, notes) },
                colors = ButtonDefaults.buttonColors(containerColor = DeepTealPrimary)
            ) {
                Text(text = "Save Status", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Cancel", color = TextSecondary)
            }
        }
    )
}

@Preview(showBackground = true)
@Composable
fun ApplicationTrackerScreenPreview() {
    JobguardAiTheme {
        ApplicationTrackerScreen(rememberNavController())
    }
}
