package com.jobguardai.jobguardai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.jobguardai.jobguardai.ui.components.PrimaryButton
import com.jobguardai.jobguardai.ui.theme.BackgroundLight
import com.jobguardai.jobguardai.ui.theme.DeepTealPrimary
import com.jobguardai.jobguardai.ui.theme.TextPrimary
import com.jobguardai.jobguardai.ui.theme.TextSecondary
import com.jobguardai.jobguardai.viewmodel.JobViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun JobFiltersScreen(
    navController: NavController,
    jobViewModel: JobViewModel = viewModel()
) {
    val currentFilter by jobViewModel.filterRole.collectAsState()
    val currentMode by jobViewModel.filterWorkMode.collectAsState()
    val currentSource by jobViewModel.filterSource.collectAsState()
    val currentSalary by jobViewModel.filterMinSalary.collectAsState()
    val filterOptions by jobViewModel.filterOptions.collectAsState()

    var selectedType by remember { mutableStateOf(if (currentFilter.isNotBlank()) currentFilter else "All") }
    var selectedMode by remember { mutableStateOf(if (currentMode.isNotBlank()) currentMode else "All") }
    var selectedSource by remember { mutableStateOf(if (currentSource.isNotBlank()) currentSource else "All") }
    var selectedMinSalary by remember { mutableStateOf(currentSalary) }

    val workModes = listOf("All", "Remote", "Hybrid", "Onsite")
    val jobTypes = listOf("All", "Full-Time", "Contract", "Internship", "Part-Time")
    val salaryOptions = listOf(
        "Any" to null,
        "$50k+" to 50000,
        "$80k+" to 80000,
        "$100k+" to 100000,
        "$125k+" to 125000,
        "$150k+" to 150000
    )

    val supportedSources = listOf(
        "All" to "All",
        "Canonical" to "src_greenhouse_canonical",
        "Arbeitnow" to "src_arbeitnow",
        "RemoteOK" to "src_remoteok",
        "Jobicy" to "src_jobicy",
        "WeWorkRemotely" to "src_weworkremotely"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundLight)
            .padding(20.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { navController.popBackStack() }) {
                    Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Job Filters",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }

            TextButton(
                onClick = {
                    selectedType = "All"
                    selectedMode = "All"
                    selectedSource = "All"
                    selectedMinSalary = null
                    jobViewModel.setFilterRole("All")
                    jobViewModel.setFilterWorkMode("All")
                    jobViewModel.setFilterSource("All")
                    jobViewModel.setFilterMinSalary(null)
                }
            ) {
                Text(text = "Reset", color = DeepTealPrimary, fontWeight = FontWeight.SemiBold)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Work Mode Filter Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "Work Mode (Real-Time Classified)",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(12.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    workModes.forEach { mode ->
                        val isSelected = selectedMode.equals(mode, ignoreCase = true)
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedMode = mode },
                            label = { Text(text = mode, fontSize = 13.sp) },
                            leadingIcon = if (isSelected) {
                                {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            } else null,
                            shape = RoundedCornerShape(20.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = DeepTealPrimary.copy(alpha = 0.15f),
                                selectedLabelColor = DeepTealPrimary
                            )
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Employment Type Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "Employment Type",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(12.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    jobTypes.forEach { type ->
                        val isSelected = selectedType.equals(type, ignoreCase = true)
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedType = type },
                            label = { Text(text = type, fontSize = 13.sp) },
                            leadingIcon = if (isSelected) {
                                {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            } else null,
                            shape = RoundedCornerShape(20.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = DeepTealPrimary.copy(alpha = 0.15f),
                                selectedLabelColor = DeepTealPrimary
                            )
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Source Filter Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "Job Source & Career Board",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(12.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    supportedSources.forEach { (label, srcId) ->
                        val isSelected = selectedSource.equals(srcId, ignoreCase = true)
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedSource = srcId },
                            label = { Text(text = label, fontSize = 13.sp) },
                            leadingIcon = if (isSelected) {
                                {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            } else null,
                            shape = RoundedCornerShape(20.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = DeepTealPrimary.copy(alpha = 0.15f),
                                selectedLabelColor = DeepTealPrimary
                            )
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Minimum Salary Filter Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "Minimum Annual Salary",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(12.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    salaryOptions.forEach { (label, minVal) ->
                        val isSelected = selectedMinSalary == minVal
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedMinSalary = minVal },
                            label = { Text(text = label, fontSize = 13.sp) },
                            leadingIcon = if (isSelected) {
                                {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            } else null,
                            shape = RoundedCornerShape(20.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = DeepTealPrimary.copy(alpha = 0.15f),
                                selectedLabelColor = DeepTealPrimary
                            )
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        PrimaryButton(
            text = "Apply Filters",
            onClick = {
                jobViewModel.setFilterRole(if (selectedType == "All") "" else selectedType)
                jobViewModel.setFilterWorkMode(selectedMode)
                jobViewModel.setFilterSource(selectedSource)
                jobViewModel.setFilterMinSalary(selectedMinSalary)
                navController.popBackStack()
            }
        )

        Spacer(modifier = Modifier.height(16.dp))
    }
}
