package com.jobguardai.jobguardai.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jobguardai.jobguardai.data.model.Education
import com.jobguardai.jobguardai.data.model.JobSeeker
import com.jobguardai.jobguardai.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class JobSeekerViewModel(private val repository: AuthRepository = AuthRepository.instance) : ViewModel() {

    val userProfile: StateFlow<JobSeeker?> = repository.currentUser

    private val _saveStatus = MutableStateFlow<String?>(null)
    val saveStatus: StateFlow<String?> = _saveStatus.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    init {
        refreshProfile()
    }

    fun refreshProfile() {
        viewModelScope.launch {
            repository.refreshUserProfile()
        }
    }

    suspend fun updatePersonalDetailsSync(
        name: String,
        email: String,
        phone: String,
        bio: String,
        headline: String,
        location: String
    ): Result<Boolean> {
        _isSaving.value = true
        return try {
            val current = userProfile.value ?: JobSeeker()
            val updated = current.copy(
                fullName = name.ifBlank { current.fullName },
                email = email.ifBlank { current.email },
                phone = phone.ifBlank { current.phone },
                bio = bio,
                headline = headline,
                location = location
            )
            val res = repository.updateProfile(updated)
            if (res.isSuccess) {
                _saveStatus.value = "Personal details updated successfully"
            }
            res
        } finally {
            _isSaving.value = false
        }
    }

    fun updatePersonalDetails(name: String, email: String, phone: String, bio: String, headline: String, location: String) {
        viewModelScope.launch {
            updatePersonalDetailsSync(name, email, phone, bio, headline, location)
        }
    }

    suspend fun updateEducationSync(educationList: List<Education>): Result<Boolean> {
        _isSaving.value = true
        return try {
            var lastResult: Result<Boolean> = Result.success(true)
            for (edu in educationList) {
                val res = repository.saveEducation(edu)
                if (res.isFailure) {
                    lastResult = res
                    break
                }
            }
            if (lastResult.isSuccess) {
                _saveStatus.value = "Education details saved successfully"
            }
            lastResult
        } finally {
            _isSaving.value = false
        }
    }

    fun updateEducation(educationList: List<Education>) {
        viewModelScope.launch {
            updateEducationSync(educationList)
        }
    }

    suspend fun updateSkillsAndPreferencesSync(
        skills: List<String>,
        roles: List<String>,
        locations: List<String>
    ): Result<Boolean> {
        _isSaving.value = true
        return try {
            val skRes = repository.updateSkills(skills)
            if (skRes.isFailure) return skRes

            val prefRes = repository.updatePreferences(roles, locations)
            if (prefRes.isFailure) return prefRes

            _saveStatus.value = "Skills & Preferences saved successfully"
            Result.success(true)
        } finally {
            _isSaving.value = false
        }
    }

    fun updateSkillsAndPreferences(skills: List<String>, roles: List<String>, locations: List<String>) {
        viewModelScope.launch {
            updateSkillsAndPreferencesSync(skills, roles, locations)
        }
    }
}
