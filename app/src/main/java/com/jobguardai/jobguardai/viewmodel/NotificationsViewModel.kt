package com.jobguardai.jobguardai.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jobguardai.jobguardai.data.model.NotificationItem
import com.jobguardai.jobguardai.data.remote.ActivityHistoryData
import com.jobguardai.jobguardai.data.remote.NotificationPreferencesDto
import com.jobguardai.jobguardai.data.repository.NotificationRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class NotificationsViewModel(
    private val repository: NotificationRepository = NotificationRepository()
) : ViewModel() {

    val notifications: StateFlow<List<NotificationItem>> = repository.getNotifications()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    private val _preferences = MutableStateFlow<NotificationPreferencesDto?>(null)
    val preferences: StateFlow<NotificationPreferencesDto?> = _preferences.asStateFlow()

    private val _activityHistory = MutableStateFlow<ActivityHistoryData?>(null)
    val activityHistory: StateFlow<ActivityHistoryData?> = _activityHistory.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    init {
        loadPreferences()
        loadActivityHistory()
    }

    fun markAsRead(id: String) {
        viewModelScope.launch {
            repository.markAsRead(id)
        }
    }

    fun loadPreferences() {
        viewModelScope.launch {
            repository.getPreferences().onSuccess {
                _preferences.value = it
            }
        }
    }

    fun updatePreferences(
        emailAlerts: Boolean,
        whatsappAlerts: Boolean,
        inAppAlerts: Boolean,
        preferredRoles: String,
        whatsappNumber: String,
        onComplete: (Boolean) -> Unit = {}
    ) {
        _isSaving.value = true
        viewModelScope.launch {
            val req = NotificationPreferencesDto(
                email_alerts_enabled = emailAlerts,
                whatsapp_alerts_enabled = whatsappAlerts,
                in_app_alerts_enabled = inAppAlerts,
                preferred_roles = preferredRoles,
                whatsapp_number = whatsappNumber
            )
            val res = repository.updatePreferences(req)
            _isSaving.value = false
            res.onSuccess {
                _preferences.value = it
                onComplete(true)
            }.onFailure {
                onComplete(false)
            }
        }
    }

    fun loadActivityHistory() {
        viewModelScope.launch {
            repository.getActivityHistory().onSuccess {
                _activityHistory.value = it
            }
        }
    }

    fun clearSearchHistory(onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.clearSearchHistory().onSuccess {
                loadActivityHistory()
                onComplete()
            }
        }
    }

    fun recordJobView(jobId: String) {
        viewModelScope.launch {
            repository.recordJobView(jobId)
        }
    }

    fun sendTestAlert(
        onResult: (summary: String, waLink: String?) -> Unit
    ) {
        viewModelScope.launch {
            val res = repository.dispatchAlert(
                title = "JobGuard AI Test Alert",
                message = "Your Email & WhatsApp alerts are active! You will receive instant updates here for job matches, interview shortlists, and status changes.",
                type = "test_alert"
            )
            res.onSuccess { data ->
                @Suppress("UNCHECKED_CAST")
                val channels = data["channels"] as? Map<String, Any> ?: emptyMap()
                @Suppress("UNCHECKED_CAST")
                val emailMap = channels["email"] as? Map<String, Any>
                @Suppress("UNCHECKED_CAST")
                val waMap = channels["whatsapp"] as? Map<String, Any>

                val emailMsg = emailMap?.get("reason")?.toString() ?: "Email alerts disabled or skipped"
                val waMsg = waMap?.get("reason")?.toString() ?: "WhatsApp alerts disabled or no number"
                val waLink = waMap?.get("wa_link")?.toString()?.takeIf { it.isNotBlank() }

                onResult("Email: $emailMsg\nWhatsApp: $waMsg", waLink)
            }.onFailure { err ->
                onResult("Alert dispatch failed: ${err.message}", null)
            }
        }
    }
}
