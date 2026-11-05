package com.jobguardai.jobguardai.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jobguardai.jobguardai.ai.SkillGapAnalyzer
import com.jobguardai.jobguardai.ai.SkillGapResult
import com.jobguardai.jobguardai.data.model.Course
import com.jobguardai.jobguardai.data.remote.ApiService
import com.jobguardai.jobguardai.data.remote.GenerateRoadmapRequest
import com.jobguardai.jobguardai.data.remote.JobMatchDto
import com.jobguardai.jobguardai.data.remote.RetrofitClient
import com.jobguardai.jobguardai.data.remote.RoadmapResponseData
import com.jobguardai.jobguardai.data.remote.ToggleRoadmapStatusRequest
import com.jobguardai.jobguardai.data.remote.UpdateRoadmapTaskRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class CareerCoachViewModel(
    private val apiService: ApiService = RetrofitClient.getApiService()
) : ViewModel() {

    private val _skillGapResult = MutableStateFlow<SkillGapResult?>(null)
    val skillGapResult: StateFlow<SkillGapResult?> = _skillGapResult.asStateFlow()

    private val _selectedCourse = MutableStateFlow<Course?>(null)
    val selectedCourse: StateFlow<Course?> = _selectedCourse.asStateFlow()

    private val _roadmapState = MutableStateFlow<RoadmapResponseData?>(null)
    val roadmapState: StateFlow<RoadmapResponseData?> = _roadmapState.asStateFlow()

    private val _isLoadingRoadmap = MutableStateFlow(false)
    val isLoadingRoadmap: StateFlow<Boolean> = _isLoadingRoadmap.asStateFlow()

    private val _roadmapErrorMessage = MutableStateFlow<String?>(null)
    val roadmapErrorMessage: StateFlow<String?> = _roadmapErrorMessage.asStateFlow()

    private val _matchedJobs = MutableStateFlow<List<JobMatchDto>>(emptyList())
    val matchedJobs: StateFlow<List<JobMatchDto>> = _matchedJobs.asStateFlow()

    private val _isLoadingMatches = MutableStateFlow(false)
    val isLoadingMatches: StateFlow<Boolean> = _isLoadingMatches.asStateFlow()

    private val _selectedRoadmapType = MutableStateFlow("before_applying")
    val selectedRoadmapType: StateFlow<String> = _selectedRoadmapType.asStateFlow()

    private val _weeklyHours = MutableStateFlow(10)
    val weeklyHours: StateFlow<Int> = _weeklyHours.asStateFlow()

    fun setRoadmapType(type: String) {
        _selectedRoadmapType.value = type
        if (type == "while_working" && _weeklyHours.value > 8) {
            _weeklyHours.value = 6
        } else if (type == "before_applying" && _weeklyHours.value < 10) {
            _weeklyHours.value = 12
        }
    }

    fun setWeeklyHours(hours: Int) {
        _weeklyHours.value = hours.coerceIn(2, 40)
    }

    fun analyzeSkillGaps(userSkills: List<String>, requiredSkills: List<String>, targetRole: String = "Senior Android Developer") {
        viewModelScope.launch {
            try {
                val res = apiService.getSkillGapAnalysis(targetRole)
                if (res.isSuccessful && res.body()?.success == true) {
                    val data = res.body()!!.data
                    if (data != null) {
                        val mappedCourses = data.recommendedCourses.map { dto ->
                            Course(
                                id = dto.id,
                                title = dto.title,
                                provider = dto.provider,
                                duration = dto.duration,
                                level = dto.level,
                                skillCategory = dto.skillCategory,
                                progressPercent = dto.progressPercent,
                                url = dto.url,
                                description = dto.description,
                                modules = dto.modules,
                                isCompleted = dto.isCompleted
                            )
                        }
                        _skillGapResult.value = SkillGapResult(
                            matchedSkills = data.matchedSkills,
                            missingSkills = data.missingSkills,
                            readinessPercentage = data.readinessPercentage,
                            recommendedCourses = mappedCourses,
                            targetRole = data.targetRole,
                            userChoices = if (data.userChoices.isNotEmpty()) data.userChoices else SkillGapResult(emptyList(), emptyList(), 0, emptyList()).userChoices
                        )
                        return@launch
                    }
                }
            } catch (e: Exception) {
                // Fallback to local analyzer
            }
            val result = SkillGapAnalyzer.analyze(userSkills, requiredSkills, targetRole)
            _skillGapResult.value = result
        }
    }

    fun loadCurrentRoadmap(type: String? = null) {
        viewModelScope.launch {
            _isLoadingRoadmap.value = true
            _roadmapErrorMessage.value = null
            try {
                val reqType = type ?: _selectedRoadmapType.value
                val res = apiService.getRoadmap(action = "current", type = reqType)
                if (res.isSuccessful && res.body()?.success == true) {
                    val bodyData = res.body()!!.data
                    if (bodyData != null && bodyData.hasRoadmap) {
                        _roadmapState.value = bodyData
                        bodyData.roadmap?.roadmapType?.let { _selectedRoadmapType.value = it }
                        bodyData.roadmap?.weeklyHours?.let { _weeklyHours.value = it }
                    } else {
                        // Automatically generate if none exists for this type
                        generateRoadmap(reqType, "Senior Android Developer", _weeklyHours.value)
                    }
                }
            } catch (e: Exception) {
                _roadmapErrorMessage.value = e.message
            } finally {
                _isLoadingRoadmap.value = false
            }
        }
    }

    fun generateRoadmap(type: String = _selectedRoadmapType.value, targetRole: String = "Senior Android Developer", hours: Int = _weeklyHours.value) {
        viewModelScope.launch {
            _isLoadingRoadmap.value = true
            _roadmapErrorMessage.value = null
            try {
                val res = apiService.generateRoadmap(
                    GenerateRoadmapRequest(
                        roadmap_type = type,
                        target_role = targetRole,
                        weekly_hours = hours
                    )
                )
                if (res.isSuccessful && res.body()?.success == true) {
                    val bodyData = res.body()!!.data
                    _roadmapState.value = bodyData
                    _selectedRoadmapType.value = type
                } else {
                    _roadmapErrorMessage.value = res.body()?.message ?: "Failed to generate roadmap"
                }
            } catch (e: Exception) {
                _roadmapErrorMessage.value = e.message ?: "Network error while generating roadmap"
            } finally {
                _isLoadingRoadmap.value = false
            }
        }
    }

    fun updateTaskStatus(taskId: String, currentStatus: String) {
        val newStatus = when (currentStatus) {
            "not_started" -> "in_progress"
            "in_progress" -> "completed"
            "completed" -> "not_started"
            else -> "completed"
        }

        viewModelScope.launch {
            try {
                val res = apiService.updateRoadmapTask(UpdateRoadmapTaskRequest(task_id = taskId, status = newStatus))
                if (res.isSuccessful && res.body()?.success == true) {
                    // Update local state smoothly
                    val current = _roadmapState.value
                    if (current != null) {
                        val updatedTasks = current.tasks.map { task ->
                            if (task.id == taskId) {
                                task.copy(status = newStatus)
                            } else task
                        }
                        val completedCount = updatedTasks.count { it.status == "completed" }
                        val total = updatedTasks.size
                        val newPct = if (total > 0) (completedCount * 100) / total else 0
                        val updatedRoadmap = current.roadmap?.copy(
                            completionPct = newPct,
                            completedTasks = completedCount
                        )
                        _roadmapState.value = current.copy(roadmap = updatedRoadmap, tasks = updatedTasks)
                    }
                }
            } catch (e: Exception) {
                // Handled
            }
        }
    }

    fun toggleRoadmapPause() {
        val roadmapId = _roadmapState.value?.roadmap?.id ?: return
        viewModelScope.launch {
            try {
                val res = apiService.toggleRoadmapStatus(ToggleRoadmapStatusRequest(roadmap_id = roadmapId))
                if (res.isSuccessful && res.body()?.success == true) {
                    val cur = _roadmapState.value
                    if (cur?.roadmap != null) {
                        val nextStatus = if (cur.roadmap.status == "active") "paused" else "active"
                        _roadmapState.value = cur.copy(roadmap = cur.roadmap.copy(status = nextStatus))
                    }
                }
            } catch (e: Exception) {
                // Handled
            }
        }
    }

    fun loadMatchedJobs() {
        viewModelScope.launch {
            _isLoadingMatches.value = true
            try {
                val res = apiService.matchResume()
                if (res.isSuccessful && res.body()?.success == true) {
                    val matchData = res.body()!!.data
                    if (matchData != null) {
                        _matchedJobs.value = matchData.recommendations
                    }
                }
            } catch (e: Exception) {
                // Handled
            } finally {
                _isLoadingMatches.value = false
            }
        }
    }

    fun selectCourse(course: Course) {
        _selectedCourse.value = course
    }

    fun loadCourseById(courseId: String) {
        viewModelScope.launch {
            try {
                val res = apiService.getCourseById(courseId)
                if (res.isSuccessful && res.body()?.success == true) {
                    val cr = res.body()!!.data
                    if (cr != null) {
                        _selectedCourse.value = cr
                        return@launch
                    }
                }
            } catch (e: Exception) {
                // Fallback
            }
            if (_selectedCourse.value == null) {
                _selectedCourse.value = Course(
                    id = courseId,
                    title = "Mastering Jetpack Compose UI",
                    provider = "JobGuard AI Academy",
                    duration = "6 Hours",
                    level = "Intermediate",
                    skillCategory = "Jetpack Compose",
                    progressPercent = 35,
                    description = "Comprehensive practical course covering Jetpack Compose with hands-on Kotlin exercises."
                )
            }
        }
    }
}
