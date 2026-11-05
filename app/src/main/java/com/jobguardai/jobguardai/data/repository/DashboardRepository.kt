package com.jobguardai.jobguardai.data.repository

import com.jobguardai.jobguardai.data.remote.ApiService
import com.jobguardai.jobguardai.data.remote.DashboardStatsData
import com.jobguardai.jobguardai.data.remote.RetrofitClient

class DashboardRepository(
    private val apiService: ApiService = RetrofitClient.getApiService()
) {
    suspend fun getDashboardStats(): Result<DashboardStatsData> {
        return try {
            val response = apiService.getDashboardStats()
            if (response.isSuccessful && response.body()?.success == true) {
                val data = response.body()!!.data
                if (data != null) {
                    Result.success(data)
                } else {
                    Result.failure(Exception("Dashboard data empty"))
                }
            } else {
                Result.failure(Exception(response.body()?.message ?: "Failed to load dashboard"))
            }
        } catch (e: Exception) {
            val session = RetrofitClient.getSessionManager()
            val user = session?.getUserName()?.ifBlank { "Member" } ?: "Member"
            Result.success(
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
                )
            )
        }
    }
}
