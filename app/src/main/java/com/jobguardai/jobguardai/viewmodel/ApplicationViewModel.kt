package com.jobguardai.jobguardai.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jobguardai.jobguardai.data.model.Job
import com.jobguardai.jobguardai.data.model.JobApplication
import com.jobguardai.jobguardai.data.remote.ApiService
import com.jobguardai.jobguardai.data.remote.ApplicationRequirementsData
import com.jobguardai.jobguardai.data.remote.ApplyAIResponseData
import com.jobguardai.jobguardai.data.remote.ApplyWithAIRequest
import com.jobguardai.jobguardai.data.remote.CoverLetterDto
import com.jobguardai.jobguardai.data.remote.CustomizeResumeRequest
import com.jobguardai.jobguardai.data.remote.CustomizedResumeDto
import com.jobguardai.jobguardai.data.remote.RetrofitClient
import com.jobguardai.jobguardai.data.remote.SubmitAssistantRequest
import com.jobguardai.jobguardai.data.remote.SubmitAssistantResponseData
import com.jobguardai.jobguardai.data.remote.UpdateCustomizedResumeRequest
import okhttp3.MediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody
import java.io.File
import com.jobguardai.jobguardai.data.repository.ApplicationRepository
import com.jobguardai.jobguardai.domain.usecase.ApplyForJobUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class ApplicationState {
    object Idle : ApplicationState()
    object Submitting : ApplicationState()
    data class Submitted(val application: JobApplication) : ApplicationState()
    data class Error(val message: String) : ApplicationState()
}

class ApplicationViewModel(
    private val repository: ApplicationRepository = ApplicationRepository(),
    private val apiService: ApiService = RetrofitClient.getApiService()
) : ViewModel() {

    private val applyUseCase = ApplyForJobUseCase(repository)

    val applications: StateFlow<List<JobApplication>> = repository.applicationsList

    private val _submissionState = MutableStateFlow<ApplicationState>(ApplicationState.Idle)
    val submissionState: StateFlow<ApplicationState> = _submissionState.asStateFlow()

    // --- Customized Resume State ---
    private val _customizedResume = MutableStateFlow<CustomizedResumeDto?>(null)
    val customizedResume: StateFlow<CustomizedResumeDto?> = _customizedResume.asStateFlow()

    private val _coverLetter = MutableStateFlow<CoverLetterDto?>(null)
    val coverLetter: StateFlow<CoverLetterDto?> = _coverLetter.asStateFlow()

    private val _isLoadingCustomization = MutableStateFlow(false)
    val isLoadingCustomization: StateFlow<Boolean> = _isLoadingCustomization.asStateFlow()

    // --- Apply With AI State ---
    private val _applyAiPreview = MutableStateFlow<ApplyAIResponseData?>(null)
    val applyAiPreview: StateFlow<ApplyAIResponseData?> = _applyAiPreview.asStateFlow()

    private val _requirementsData = MutableStateFlow<ApplicationRequirementsData?>(null)
    val requirementsData: StateFlow<ApplicationRequirementsData?> = _requirementsData.asStateFlow()

    private val _isLoadingRequirements = MutableStateFlow(false)
    val isLoadingRequirements: StateFlow<Boolean> = _isLoadingRequirements.asStateFlow()

    private val _assistantResult = MutableStateFlow<SubmitAssistantResponseData?>(null)
    val assistantResult: StateFlow<SubmitAssistantResponseData?> = _assistantResult.asStateFlow()

    private val _applyAiResult = MutableStateFlow<ApplyAIResponseData?>(null)
    val applyAiResult: StateFlow<ApplyAIResponseData?> = _applyAiResult.asStateFlow()

    private val _isApplyingAi = MutableStateFlow(false)
    val isApplyingAi: StateFlow<Boolean> = _isApplyingAi.asStateFlow()

    private val _applyAiError = MutableStateFlow<String?>(null)
    val applyAiError: StateFlow<String?> = _applyAiError.asStateFlow()

    init {
        refreshApplications()
    }

    fun refreshApplications() {
        viewModelScope.launch {
            repository.getApplications().collect { }
        }
    }

    fun updateStatus(
        applicationId: String,
        status: String,
        interviewDate: String? = null,
        statusNotes: String? = null,
        onResult: (Boolean, String) -> Unit = { _, _ -> }
    ) {
        viewModelScope.launch {
            val result = repository.updateApplicationStatus(
                applicationId = applicationId,
                status = status,
                interviewDate = interviewDate,
                statusNotes = statusNotes
            )
            result.onSuccess {
                refreshApplications()
                onResult(true, "Status updated to $status")
            }.onFailure { err ->
                onResult(false, err.message ?: "Update failed")
            }
        }
    }

    fun runAiActivityTrackerCheck(context: android.content.Context, onComplete: (Int) -> Unit = {}) {
        viewModelScope.launch {
            val currentList = applications.value
            val count = com.jobguardai.jobguardai.ai.AIActivityTrackerEngine.scanAndAutoUpdateMoves(
                context = context,
                applications = currentList
            ) { appId, newStatus, notes, interviewDate ->
                updateStatus(
                    applicationId = appId,
                    status = newStatus,
                    interviewDate = interviewDate,
                    statusNotes = notes
                )
            }
            onComplete(count)
        }
    }

    fun submitApplication(job: Job, resumeId: String, coverNote: String) {
        viewModelScope.launch {
            _submissionState.value = ApplicationState.Submitting
            val result = applyUseCase(job, resumeId, coverNote)
            result.onSuccess {
                _submissionState.value = ApplicationState.Submitted(it)
                refreshApplications()
            }.onFailure {
                _submissionState.value = ApplicationState.Error(it.message ?: "Submission failed")
            }
        }
    }

    fun loadCustomizedResume(jobId: String) {
        viewModelScope.launch {
            _isLoadingCustomization.value = true
            try {
                val res = apiService.getCustomizedResume(jobId)
                if (res.isSuccessful && res.body()?.success == true) {
                    val data = res.body()!!.data
                    if (data != null && data.has_customization) {
                        _customizedResume.value = data.customized_resume
                        _coverLetter.value = data.cover_letter
                        return@launch
                    }
                }
                // Generate if none exists
                generateCustomizedResume(jobId)
            } catch (e: Exception) {
                // Handled
            } finally {
                _isLoadingCustomization.value = false
            }
        }
    }

    fun generateCustomizedResume(jobId: String) {
        viewModelScope.launch {
            _isLoadingCustomization.value = true
            try {
                val res = apiService.customizeResume(CustomizeResumeRequest(job_id = jobId))
                if (res.isSuccessful && res.body()?.success == true) {
                    val data = res.body()!!.data
                    _customizedResume.value = data?.customized_resume
                    _coverLetter.value = data?.cover_letter
                }
            } catch (e: Exception) {
                // Handled
            } finally {
                _isLoadingCustomization.value = false
            }
        }
    }

    fun updateCustomizedResumeStatus(id: String, status: String, summary: String? = null, notes: String? = null) {
        viewModelScope.launch {
            try {
                val res = apiService.updateCustomizedResume(
                    UpdateCustomizedResumeRequest(id = id, status = status, customized_summary = summary, user_notes = notes)
                )
                if (res.isSuccessful && res.body()?.success == true) {
                    val cur = _customizedResume.value
                    if (cur != null) {
                        _customizedResume.value = cur.copy(
                            status = status,
                            customized_summary = summary ?: cur.customized_summary,
                            user_notes = notes ?: cur.user_notes
                        )
                    }
                }
            } catch (e: Exception) {
                // Handled
            }
        }
    }

    fun prepareApplyWithAI(jobId: String, customizedResumeId: String? = null) {
        viewModelScope.launch {
            _isApplyingAi.value = true
            _applyAiError.value = null
            _applyAiPreview.value = null
            try {
                val res = apiService.applyWithAI(
                    ApplyWithAIRequest(
                        job_id = jobId,
                        customized_resume_id = customizedResumeId,
                        include_cover_letter = true,
                        confirm_submission = false
                    )
                )
                if (res.isSuccessful && res.body()?.success == true) {
                    _applyAiPreview.value = res.body()!!.data
                } else {
                    _applyAiError.value = res.body()?.message ?: "Failed to generate application preview"
                }
            } catch (e: Exception) {
                _applyAiError.value = e.message ?: "Network error preparing application preview"
            } finally {
                _isApplyingAi.value = false
            }
        }
    }

    fun confirmApplyWithAI(
        jobId: String,
        customizedResumeId: String? = null,
        includeCoverLetter: Boolean = true,
        coverNote: String? = null
    ) {
        viewModelScope.launch {
            _isApplyingAi.value = true
            _applyAiError.value = null
            try {
                val res = apiService.applyWithAI(
                    ApplyWithAIRequest(
                        job_id = jobId,
                        customized_resume_id = customizedResumeId,
                        include_cover_letter = includeCoverLetter,
                        cover_note = coverNote,
                        confirm_submission = true
                    )
                )
                if (res.isSuccessful && res.body()?.success == true) {
                    _applyAiResult.value = res.body()!!.data
                    refreshApplications()
                } else {
                    val errMsg = res.body()?.message ?: try {
                        val rawErr = res.errorBody()?.string()
                        if (!rawErr.isNullOrBlank()) org.json.JSONObject(rawErr).optString("message", "") else ""
                    } catch (_: Exception) { "" }
                    _applyAiError.value = errMsg.ifBlank { "Unable to submit application (HTTP ${res.code()}). Please try again." }
                }
            } catch (e: Exception) {
                _applyAiError.value = e.message ?: "Network error submitting application"
            } finally {
                _isApplyingAi.value = false
            }
        }
    }

    fun clearApplyAiState() {
        _applyAiPreview.value = null
        _applyAiResult.value = null
        _applyAiError.value = null
        _assistantResult.value = null
    }

    fun loadApplicationRequirements(jobId: String) {
        viewModelScope.launch {
            _isLoadingRequirements.value = true
            _applyAiError.value = null
            try {
                val res = apiService.getApplicationRequirements(jobId)
                if (res.isSuccessful && res.body()?.success == true) {
                    _requirementsData.value = res.body()!!.data
                } else {
                    val rawErr = res.errorBody()?.string()
                    val msg = if (!rawErr.isNullOrBlank()) org.json.JSONObject(rawErr).optString("message", "") else ""
                    _applyAiError.value = msg.ifBlank { "Unable to load application requirements (HTTP ${res.code()})." }
                }
            } catch (e: Exception) {
                _applyAiError.value = e.message ?: "Network error loading application requirements"
            } finally {
                _isLoadingRequirements.value = false
            }
        }
    }

    fun submitInAppAssistantApplication(
        jobId: String,
        resumeId: String?,
        answers: Map<String, String>,
        fieldMappings: Map<String, String>,
        userConfirmed: Boolean,
        saveToProfile: Boolean,
        pdfFile: File? = null
    ) {
        viewModelScope.launch {
            _isApplyingAi.value = true
            _applyAiError.value = null
            try {
                val res = if (pdfFile != null && pdfFile.exists()) {
                    val textType = MediaType.parse("text/plain")
                    val pdfBody = RequestBody.create(MediaType.parse("application/pdf"), pdfFile)
                    val filePart = MultipartBody.Part.createFormData("resume_file", pdfFile.name, pdfBody)
                    apiService.submitAssistantWithFile(
                        jobId = RequestBody.create(textType, jobId),
                        resumeId = RequestBody.create(textType, resumeId ?: ""),
                        answersJson = RequestBody.create(textType, org.json.JSONObject(answers).toString()),
                        fieldMappingsJson = RequestBody.create(textType, org.json.JSONObject(fieldMappings).toString()),
                        userConfirmed = RequestBody.create(textType, userConfirmed.toString()),
                        saveToProfile = RequestBody.create(textType, saveToProfile.toString()),
                        resume_file = filePart
                    )
                } else {
                    apiService.submitAssistantApplication(
                        SubmitAssistantRequest(
                            job_id = jobId,
                            resume_id = resumeId,
                            answers = answers,
                            field_mappings = fieldMappings,
                            user_confirmed = userConfirmed,
                            save_to_profile = saveToProfile
                        )
                    )
                }

                if (res.isSuccessful && res.body()?.success == true) {
                    _assistantResult.value = res.body()!!.data
                    refreshApplications()
                    if (res.body()!!.data?.direct_submitted == true) {
                        DashboardViewModel.invalidateCache()
                        try {
                            com.jobguardai.jobguardai.data.repository.JobRepository().getJobs().collect { }
                        } catch (_: Exception) { }
                    }
                } else {
                    val errMsg = res.body()?.message ?: try {
                        val rawErr = res.errorBody()?.string()
                        if (!rawErr.isNullOrBlank()) org.json.JSONObject(rawErr).optString("message", "") else ""
                    } catch (_: Exception) { "" }
                    _applyAiError.value = errMsg.ifBlank { "Unable to prepare/submit application (HTTP ${res.code()})." }
                }
            } catch (e: Exception) {
                _applyAiError.value = e.message ?: "Network error submitting application"
            } finally {
                _isApplyingAi.value = false
            }
        }
    }
}
