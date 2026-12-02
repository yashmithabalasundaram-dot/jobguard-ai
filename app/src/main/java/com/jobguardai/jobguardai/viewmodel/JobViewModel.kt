package com.jobguardai.jobguardai.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jobguardai.jobguardai.ai.ScamDetectionEngine
import com.jobguardai.jobguardai.data.model.Job
import com.jobguardai.jobguardai.data.repository.JobRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class JobViewModel(private val repository: JobRepository = JobRepository()) : ViewModel() {

    val allJobs: StateFlow<List<Job>> = repository.liveJobs
    val savedJobs: StateFlow<List<Job>> = repository.savedJobsList

    private val _isLoading = MutableStateFlow(repository.liveJobs.value.isEmpty())
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _selectedJob = MutableStateFlow<Job?>(null)
    val selectedJob: StateFlow<Job?> = _selectedJob.asStateFlow()

    private val _currentJobMatch = MutableStateFlow<com.jobguardai.jobguardai.data.remote.SingleJobMatchData?>(null)
    val currentJobMatch: StateFlow<com.jobguardai.jobguardai.data.remote.SingleJobMatchData?> = _currentJobMatch.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _filterRole = MutableStateFlow("All")
    val filterRole: StateFlow<String> = _filterRole.asStateFlow()

    private val _filterWorkMode = MutableStateFlow("All")
    val filterWorkMode: StateFlow<String> = _filterWorkMode.asStateFlow()

    private val _filterSource = MutableStateFlow("All")
    val filterSource: StateFlow<String> = _filterSource.asStateFlow()

    private val _filterMinSalary = MutableStateFlow<Int?>(null)
    val filterMinSalary: StateFlow<Int?> = _filterMinSalary.asStateFlow()

    private val _filterOptions = MutableStateFlow<com.jobguardai.jobguardai.data.remote.JobFiltersData?>(null)
    val filterOptions: StateFlow<com.jobguardai.jobguardai.data.remote.JobFiltersData?> = _filterOptions.asStateFlow()

    private val _adminScrapingStatus = MutableStateFlow<com.jobguardai.jobguardai.data.remote.AdminScrapingStatusData?>(null)
    val adminScrapingStatus: StateFlow<com.jobguardai.jobguardai.data.remote.AdminScrapingStatusData?> = _adminScrapingStatus.asStateFlow()

    private val _isScrapingInProgress = MutableStateFlow(false)
    val isScrapingInProgress: StateFlow<Boolean> = _isScrapingInProgress.asStateFlow()

    private val _lastScrapeOutput = MutableStateFlow<List<String>>(emptyList())
    val lastScrapeOutput: StateFlow<List<String>> = _lastScrapeOutput.asStateFlow()

    init {
        refreshAllJobs()
        refreshSavedJobs()
        fetchFilterOptions()
    }

    val filteredJobs: StateFlow<List<Job>> = combine(
        allJobs,
        _searchQuery,
        _filterRole,
        _filterWorkMode
    ) { jobs, query, role, workMode ->
        jobs.filter { job ->
            val matchesQuery = query.isBlank() ||
                    job.title.contains(query, ignoreCase = true) ||
                    job.company.contains(query, ignoreCase = true) ||
                    job.location.contains(query, ignoreCase = true) ||
                    job.skills.any { it.contains(query, ignoreCase = true) }

            val matchesRole = role == "All" || job.type.equals(role, ignoreCase = true)
            val matchesMode = workMode == "All" || job.effectiveWorkMode.equals(workMode, ignoreCase = true)

            matchesQuery && matchesRole && matchesMode
        }
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    fun fetchFilterOptions() {
        viewModelScope.launch {
            try {
                val res = repository.getJobFilters()
                if (res.isSuccessful && res.body()?.success == true) {
                    _filterOptions.value = res.body()!!.data
                }
            } catch (e: Exception) {
                // Fallback handled
            }
        }
    }

    fun fetchAdminStatus() {
        viewModelScope.launch {
            try {
                val res = repository.getAdminScrapingStatus()
                if (res.isSuccessful && res.body()?.success == true) {
                    _adminScrapingStatus.value = res.body()!!.data
                }
            } catch (e: Exception) {
                // Fallback handled
            }
        }
    }

    fun triggerScrapeCycle(sourceId: String = "all", onComplete: (() -> Unit)? = null) {
        viewModelScope.launch {
            _isScrapingInProgress.value = true
            try {
                val res = repository.triggerScrapeCycle(sourceId)
                if (res.isSuccessful && res.body()?.success == true) {
                    val data = res.body()!!.data
                    _lastScrapeOutput.value = data?.console_output ?: emptyList()
                    fetchAdminStatus()
                    refreshAllJobs()
                }
            } catch (e: Exception) {
                _lastScrapeOutput.value = listOf("Error triggering scrape cycle: ${e.message}")
            } finally {
                _isScrapingInProgress.value = false
                onComplete?.invoke()
            }
        }
    }

    fun setFilterWorkMode(mode: String) {
        _filterWorkMode.value = mode
    }

    fun setFilterSource(src: String) {
        _filterSource.value = src
    }

    fun setFilterMinSalary(salary: Int?) {
        _filterMinSalary.value = salary
    }

    fun refreshAllJobs() {
        viewModelScope.launch {
            if (repository.liveJobs.value.isEmpty()) {
                _isLoading.value = true
            }
            try {
                repository.getJobs().collect { jobs ->
                    if (jobs.isNotEmpty()) {
                        _isLoading.value = false
                    }
                }
            } catch (e: Exception) {
                // Ignore
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun refreshSavedJobs() {
        viewModelScope.launch {
            repository.getSavedJobs().collect { }
        }
    }

    fun selectJob(jobId: String) {
        viewModelScope.launch {
            _selectedJob.value = repository.getJobById(jobId)
            loadJobMatch(jobId)
            try {
                com.jobguardai.jobguardai.data.remote.RetrofitClient.getApiService().recordJobView(mapOf("job_id" to jobId))
            } catch (e: Exception) {
                // Ignore view recording errors
            }
        }
    }

    fun loadJobMatch(jobId: String) {
        viewModelScope.launch {
            try {
                _currentJobMatch.value = repository.getSingleJobMatch(jobId)
            } catch (e: Exception) {
                _currentJobMatch.value = null
            }
        }
    }

    suspend fun searchJobsOnline(query: String?): List<Job> {
        return repository.searchJobs(
            query = query,
            role = _filterRole.value,
            workMode = _filterWorkMode.value,
            sourceId = _filterSource.value,
            minSalary = _filterMinSalary.value
        )
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setFilterRole(role: String) {
        _filterRole.value = role
    }

    fun toggleSave(job: Job) {
        viewModelScope.launch {
            val newSaved = !job.isSaved
            _selectedJob.value = _selectedJob.value?.copy(isSaved = newSaved)
            repository.toggleSaveJob(job.id, job.isSaved)
            refreshSavedJobs()
        }
    }

    fun getSafetyReport(job: Job) = ScamDetectionEngine.inspectJobPosting(job)
}
