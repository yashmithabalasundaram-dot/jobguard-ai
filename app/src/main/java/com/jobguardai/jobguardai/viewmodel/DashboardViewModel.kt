package com.jobguardai.jobguardai.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jobguardai.jobguardai.JobGuardApplication
import com.jobguardai.jobguardai.ai.JobRecommendationEngine
import com.jobguardai.jobguardai.data.model.Job
import com.jobguardai.jobguardai.data.remote.DashboardStatsData
import com.jobguardai.jobguardai.data.remote.RetrofitClient
import com.jobguardai.jobguardai.data.repository.DashboardRepository
import com.jobguardai.jobguardai.data.repository.JobRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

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

        fun invalidateCache() {
            cachedSuccessState = null
            lastFetchTimeMs = 0L
        }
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
                val finalJobs = if (mappedJobs.isNotEmpty()) {
                    mappedJobs
                } else {
                    loadResumeMatchedFallbackJobs()
                }
                val success = DashboardUiState.Success(data, finalJobs)
                cachedSuccessState = success
                _uiState.value = success
            }.onFailure {
                val fallbackJobs = loadResumeMatchedFallbackJobs()
                if (fallbackJobs.isNotEmpty() && _uiState.value !is DashboardUiState.Success) {
                    val session = RetrofitClient.getSessionManager()
                    val user = session?.getUserName()?.ifBlank { "Member" } ?: "Member"
                    _uiState.value = DashboardUiState.Success(
                        DashboardStatsData(
                            greeting = "Welcome, $user 👋",
                            userName = user,
                            profileCompletion = 20,
                            resumeScore = 0,
                            hasResume = false,
                            resumeFileName = "",
                            totalSavedJobs = 0,
                            totalApplications = 0,
                            totalPlacements = 0,
                            unreadNotifications = 0
                        ),
                        fallbackJobs
                    )
                } else if (_uiState.value !is DashboardUiState.Success) {
                    _uiState.value = DashboardUiState.Error(it.message ?: "Failed to load dashboard")
                }
            }
        }
    }

    private suspend fun loadResumeMatchedFallbackJobs(): List<Job> {
        return try {
            val allJobs = withTimeoutOrNull(6000L) {
                JobRepository().getJobs().first { it.isNotEmpty() }
            }.orEmpty()
            val resumeSkills = try {
                JobGuardApplication.instance.database.resumeDao().getDefaultResume()?.extractedSkills.orEmpty()
            } catch (_: Exception) {
                emptyList()
            }
            if (resumeSkills.isEmpty()) {
                allJobs.take(10)
            } else {
                allJobs.map { job ->
                    val score = JobRecommendationEngine.calculateMatchScore(resumeSkills, job)
                    job.copy(matchScore = score)
                }.sortedByDescending { it.matchScore }.take(10)
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
