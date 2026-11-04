package com.jobguardai.jobguardai.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jobguardai.jobguardai.ai.ScamDetectionEngine
import com.jobguardai.jobguardai.data.model.Job
import com.jobguardai.jobguardai.data.repository.JobRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class JobViewModel(private val repository: JobRepository = JobRepository()) : ViewModel() {

    val allJobs: StateFlow<List<Job>> = repository.liveJobs
    val savedJobs: StateFlow<List<Job>> = repository.savedJobsList

    private val _selectedJob = MutableStateFlow<Job?>(null)
    val selectedJob: StateFlow<Job?> = _selectedJob.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _filterRole = MutableStateFlow("All")
    val filterRole: StateFlow<String> = _filterRole.asStateFlow()

    init {
        refreshAllJobs()
        refreshSavedJobs()
    }

    fun refreshAllJobs() {
        viewModelScope.launch {
            repository.getJobs().collect { }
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
            try {
                com.jobguardai.jobguardai.data.remote.RetrofitClient.getApiService().recordJobView(mapOf("job_id" to jobId))
            } catch (e: Exception) {
                // Ignore view recording errors
            }
        }
    }

    suspend fun searchJobsOnline(query: String?): List<Job> {
        return repository.searchJobs(query = query, role = _filterRole.value)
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
