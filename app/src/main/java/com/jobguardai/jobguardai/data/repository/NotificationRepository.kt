package com.jobguardai.jobguardai.data.repository

import com.jobguardai.jobguardai.data.model.NotificationItem
import com.jobguardai.jobguardai.data.remote.ActivityHistoryData
import com.jobguardai.jobguardai.data.remote.ApiService
import com.jobguardai.jobguardai.data.remote.IdRequest
import com.jobguardai.jobguardai.data.remote.NotificationPreferencesDto
import com.jobguardai.jobguardai.data.remote.RetrofitClient
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow

class NotificationRepository(
    private val apiService: ApiService = RetrofitClient.getApiService()
) {
    // Zero hardcoded demo notifications - starts clean and dynamically populated from MySQL
    private val _notifications = MutableStateFlow<List<NotificationItem>>(emptyList())
    val notifications = _notifications.asStateFlow()

    fun getNotifications(): Flow<List<NotificationItem>> = flow {
        try {
            val response = apiService.getNotifications()
            if (response.isSuccessful && response.body()?.success == true) {
                val list = response.body()?.data ?: emptyList()
                _notifications.value = list
                emit(list)
                return@flow
            }
        } catch (e: Exception) {
            // Emits empty list on network error rather than dummy data
        }
        emit(_notifications.value)
    }

    suspend fun markAsRead(id: String) {
        _notifications.value = _notifications.value.map {
            if (it.id == id) it.copy(isRead = true) else it
        }
        try {
            apiService.markNotificationRead(IdRequest(id))
        } catch (e: Exception) {
            // Ignore
        }
    }

    suspend fun getPreferences(): Result<NotificationPreferencesDto> {
        return try {
            val response = apiService.getNotificationPreferences()
            val data = response.body()?.data
            if (response.isSuccessful && response.body()?.success == true && data != null) {
                Result.success(data)
            } else {
                Result.failure(Exception(response.body()?.message ?: "Failed to retrieve notification preferences"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updatePreferences(prefs: NotificationPreferencesDto): Result<NotificationPreferencesDto> {
        return try {
            val response = apiService.updateNotificationPreferences(prefs)
            val data = response.body()?.data
            if (response.isSuccessful && response.body()?.success == true && data != null) {
                Result.success(data)
            } else {
                Result.failure(Exception(response.body()?.message ?: "Failed to update notification preferences"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun dispatchAlert(title: String, message: String, type: String = "test_alert"): Result<Map<String, Any>> {
        return try {
            val payload = mapOf(
                "title" to title,
                "message" to message,
                "type" to type,
                "channels" to listOf("in_app", "email", "whatsapp")
            )
            val response = apiService.dispatchNotification(payload)
            val data = response.body()?.data
            if (response.isSuccessful && response.body()?.success == true && data != null) {
                Result.success(data)
            } else {
                Result.failure(Exception(response.body()?.message ?: "Failed to dispatch alert"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getActivityHistory(): Result<ActivityHistoryData> {
        return try {
            val response = apiService.getUserActivity("all")
            val data = response.body()?.data
            if (response.isSuccessful && response.body()?.success == true && data != null) {
                Result.success(data)
            } else {
                Result.failure(Exception(response.body()?.message ?: "Failed to retrieve activity history"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun clearSearchHistory(): Result<Unit> {
        return try {
            val response = apiService.clearSearchHistory()
            if (response.isSuccessful && response.body()?.success == true) {
                Result.success(Unit)
            } else {
                Result.failure(Exception(response.body()?.message ?: "Failed to clear search history"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun recordJobView(jobId: String): Result<Unit> {
        return try {
            val response = apiService.recordJobView(mapOf("job_id" to jobId))
            if (response.isSuccessful && response.body()?.success == true) {
                Result.success(Unit)
            } else {
                Result.failure(Exception("Failed to record job view"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
