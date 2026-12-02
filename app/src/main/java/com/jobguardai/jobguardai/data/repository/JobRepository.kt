package com.jobguardai.jobguardai.data.repository

import com.jobguardai.jobguardai.JobGuardApplication
import com.jobguardai.jobguardai.data.local.JobDao
import com.jobguardai.jobguardai.data.model.Job
import com.jobguardai.jobguardai.data.remote.ApiService
import com.jobguardai.jobguardai.data.remote.RetrofitClient
import com.jobguardai.jobguardai.data.remote.ToggleSaveRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext

class JobRepository(
    private val jobDao: JobDao? = try { JobGuardApplication.instance.database.jobDao() } catch (e: Exception) { null },
    private val apiService: ApiService = RetrofitClient.getApiService()
) {

    private val fallbackJobs = listOf(
        Job(
            id = "job_1",
            title = "Senior Android Developer",
            company = "TechCorp Solutions",
            location = "San Francisco, CA (Hybrid)",
            type = "Full-Time",
            salary = "$130k - $160k",
            experience = "3-5 yrs",
            description = "We are seeking a talented Senior Android Developer to lead our mobile team in building next-gen AI driven mobile applications using Jetpack Compose, Kotlin Coroutines, and Clean MVVM Architecture.",
            requirements = listOf(
                "3+ years of native Android development using Kotlin",
                "Strong experience with Jetpack Compose & Material 3",
                "Proficiency in MVVM, Dependency Injection, Room & Coroutines"
            ),
            skills = listOf("Kotlin", "Jetpack Compose", "Coroutines", "MVVM", "Room", "REST API"),
            isSaved = false,
            matchScore = 94,
            deadline = "15 Nov 2025"
        )
    )

    companion object {
        private val cachedLiveJobs = MutableStateFlow<List<Job>>(emptyList())
        private val cachedSavedJobs = MutableStateFlow<List<Job>>(emptyList())
    }

    val liveJobs = cachedLiveJobs.asStateFlow()
    val savedJobsList = cachedSavedJobs.asStateFlow()

    fun getJobs(): Flow<List<Job>> = flow {
        // 1. Emit in-memory cached jobs instantly (0ms delay)
        if (cachedLiveJobs.value.isNotEmpty()) {
            emit(cachedLiveJobs.value)
        } else {
            // 2. Emit Room-persisted jobs immediately so cold start never blocks on network
            val local = withContext(Dispatchers.IO) {
                try { jobDao?.getAllJobs()?.firstOrNull() } catch (_: Exception) { null }
            }
            if (!local.isNullOrEmpty()) {
                cachedLiveJobs.value = local
                emit(local)
            }
        }

        // 3. Refresh from network in background and persist to Room
        try {
            val response = withContext(Dispatchers.IO) { apiService.searchJobs(limit = 50) }
            if (response.isSuccessful && response.body()?.success == true) {
                val dtoList = response.body()!!.data?.jobs ?: emptyList()
                val mapped = dtoList.map { dto ->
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
                if (mapped.isNotEmpty()) {
                    cachedLiveJobs.value = mapped
                    emit(mapped)
                    withContext(Dispatchers.IO) {
                        try { jobDao?.insertJobs(mapped) } catch (_: Exception) {}
                    }
                    return@flow
                }
            }
        } catch (_: Exception) {
            // Network fallback below
        }

        if (cachedLiveJobs.value.isEmpty()) {
            cachedLiveJobs.value = fallbackJobs
            emit(fallbackJobs)
        }
    }

    suspend fun searchJobs(
        query: String? = null,
        role: String? = null,
        workMode: String? = null,
        sourceId: String? = null,
        minSalary: Int? = null
    ): List<Job> {
        return try {
            val response = apiService.searchJobs(
                query = query,
                type = if (role == "All") null else role,
                workMode = if (workMode == "All") null else workMode,
                sourceId = if (sourceId == "All" || sourceId.isNullOrBlank()) null else sourceId,
                minSalary = minSalary
            )
            if (response.isSuccessful && response.body()?.success == true) {
                val dtoList = response.body()!!.data?.jobs ?: emptyList()
                dtoList.map { dto ->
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
            } else {
                filterLocalJobs(query, role)
            }
        } catch (e: Exception) {
            filterLocalJobs(query, role)
        }
    }

    suspend fun getJobFilters() = apiService.getJobFilters()

    suspend fun getAdminScrapingStatus() = apiService.getAdminScrapingStatus()

    suspend fun triggerScrapeCycle(sourceId: String = "all") =
        apiService.triggerScrapeCycle(com.jobguardai.jobguardai.data.remote.TriggerScrapeRequest(sourceId))

    private fun filterLocalJobs(query: String?, role: String?): List<Job> {
        return cachedLiveJobs.value.filter { job ->
            val matchesQuery = query.isNullOrBlank() ||
                    job.title.contains(query, ignoreCase = true) ||
                    job.effectiveCompany.contains(query, ignoreCase = true) ||
                    job.description.contains(query, ignoreCase = true)
            val matchesRole = role == null || role == "All" || job.type.contains(role, ignoreCase = true)
            matchesQuery && matchesRole
        }
    }

    fun getSavedJobs(): Flow<List<Job>> = flow {
        if (cachedSavedJobs.value.isNotEmpty()) {
            emit(cachedSavedJobs.value)
        }
        try {
            val response = apiService.getSavedJobs()
            if (response.isSuccessful && response.body()?.success == true) {
                val jobs = response.body()!!.data ?: emptyList()
                cachedSavedJobs.value = jobs
                emit(jobs)
                return@flow
            }
        } catch (e: Exception) {
            // Fallback
        }
        emit(cachedSavedJobs.value)
    }

    suspend fun getJobById(id: String): Job? {
        try {
            val response = apiService.getJobById(id)
            if (response.isSuccessful && response.body()?.success == true) {
                return response.body()!!.data
            }
        } catch (e: Exception) {
            // Fallback
        }
        return cachedLiveJobs.value.find { it.id == id } ?: fallbackJobs.find { it.id == id }
    }

    suspend fun toggleSaveJob(jobId: String, currentSavedState: Boolean) {
        val newSaved = !currentSavedState
        cachedLiveJobs.value = cachedLiveJobs.value.map {
            if (it.id == jobId) it.copy(isSaved = newSaved) else it
        }

        if (newSaved) {
            val jobToAdd = cachedLiveJobs.value.find { it.id == jobId }
            if (jobToAdd != null && cachedSavedJobs.value.none { it.id == jobId }) {
                cachedSavedJobs.value = cachedSavedJobs.value + jobToAdd.copy(isSaved = true)
            }
        } else {
            cachedSavedJobs.value = cachedSavedJobs.value.filter { it.id != jobId }
        }

        try {
            apiService.toggleSaveJob(ToggleSaveRequest(jobId))
        } catch (e: Exception) {
            // Local fallback already handled
        }
    }

    suspend fun getSingleJobMatch(jobId: String): com.jobguardai.jobguardai.data.remote.SingleJobMatchData? {
        return try {
            val response = apiService.getSingleJobMatch(mapOf("job_id" to jobId))
            if (response.isSuccessful && response.body()?.success == true) {
                response.body()!!.data
            } else null
        } catch (e: Exception) {
            null
        }
    }
}
