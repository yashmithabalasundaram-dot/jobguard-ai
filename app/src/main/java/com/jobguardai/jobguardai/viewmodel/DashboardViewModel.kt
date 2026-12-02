package com.jobguardai.jobguardai.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jobguardai.jobguardai.data.model.Job
import com.jobguardai.jobguardai.data.remote.DashboardStatsData
import com.jobguardai.jobguardai.data.repository.DashboardRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class DashboardUiState {
    object Loading : DashboardUiState()
    data class Success(
        val stats: DashboardStatsData,
        val recommendedJobs: List<Job>
    ) : DashboardUiState()
    data class Error(val message: String) : DashboardUiState()
}

class DashboardViewModel(
    private val repository: DashboardRepository = DashboardRepository()
) : ViewModel() {

    companion object {
        private var cachedSuccessState: DashboardUiState.Success? = null
        private var lastFetchTimeMs: Long = 0L
    }

    private val _uiState = MutableStateFlow<DashboardUiState>(cachedSuccessState ?: DashboardUiState.Loading)
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    init {
        loadDashboard()
    }

    fun refreshStats() {
        val now = System.currentTimeMillis()
        if (cachedSuccessState != null && (now - lastFetchTimeMs) < 5_000L) return
        loadDashboard()
    }

    fun loadDashboard() {
        lastFetchTimeMs = System.currentTimeMillis()
        viewModelScope.launch {
            if (_uiState.value !is DashboardUiState.Success && cachedSuccessState == null) {
                _uiState.value = DashboardUiState.Loading
            }
            val result = repository.getDashboardStats()
            result.onSuccess { data ->
                val mappedJobs = data.recommendedJobs.map { dto ->
                    Job(
                        id = if (dto.id.isNotBlank()) dto.id else "job_${System.currentTimeMillis()}",
                        title = dto.title ?: "Software Engineer",
                        company = dto.company ?: "Verified Partner",
                        companyWebsite = dto.companyWebsite ?: "",
                        companyEmail = dto.companyEmail ?: "",
                        companyPhone = dto.companyPhone ?: "",
                        companyLogo = dto.companyLogo ?: "",
                        location = dto.location ?: "Remote",
                        type = dto.type ?: "Full-Time",
                        salary = dto.salary ?: "Competitive",
                        experience = dto.experience ?: "Not Specified",
                        description = dto.description ?: "",
                        requirements = dto.requirements ?: emptyList(),
                        skills = dto.skills ?: emptyList(),
                        isSaved = dto.isSaved,
                        isScamFlagged = dto.isScamFlagged,
                        scamReason = dto.scamReason,
                        matchScore = dto.matchScore,
                        deadline = dto.deadline ?: "",
                        externalUrl = dto.externalUrl ?: "",
                        workMode = dto.workMode ?: "Remote",
                        sourceName = dto.sourceName ?: "Verified Partner",
                        sourceId = dto.sourceId ?: "",
                        salaryMin = dto.salaryMin,
                        salaryMax = dto.salaryMax,
                        postedDate = dto.postedDate
                    )
                }
                val success = DashboardUiState.Success(data, mappedJobs)
                cachedSuccessState = success
                _uiState.value = success
            }.onFailure {
                if (_uiState.value !is DashboardUiState.Success) {
                    _uiState.value = DashboardUiState.Error(it.message ?: "Failed to load dashboard")
                }
            }
        }
    }
}
