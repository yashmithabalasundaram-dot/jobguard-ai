package com.jobguardai.jobguardai.data.repository

import com.jobguardai.jobguardai.data.remote.AIChatData
import com.jobguardai.jobguardai.data.remote.AIChatMessageDto
import com.jobguardai.jobguardai.data.remote.ApiService
import com.jobguardai.jobguardai.data.remote.RetrofitClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AIChatRepository(
    private val apiService: ApiService = RetrofitClient.getApiService()
) {
    private val _messages = MutableStateFlow<List<AIChatMessageDto>>(emptyList())
    val messages: StateFlow<List<AIChatMessageDto>> = _messages.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    suspend fun loadMessages(): Result<AIChatData> {
        _isLoading.value = true
        return try {
            val response = apiService.getChatMessages()
            _isLoading.value = false
            val data = response.body()?.data
            if (response.isSuccessful && response.body()?.success == true && data != null) {
                _messages.value = data.messages
                Result.success(data)
            } else {
                Result.failure(Exception(response.body()?.message ?: "Failed to load chat history"))
            }
        } catch (e: Exception) {
            _isLoading.value = false
            Result.failure(e)
        }
    }

    suspend fun sendMessage(messageText: String): Result<AIChatData> {
        _isLoading.value = true
        return try {
            val response = apiService.sendChatMessage(mapOf("message" to messageText))
            _isLoading.value = false
            val data = response.body()?.data
            if (response.isSuccessful && response.body()?.success == true && data != null) {
                _messages.value = data.messages
                Result.success(data)
            } else {
                Result.failure(Exception(response.body()?.message ?: "Failed to send message to AI"))
            }
        } catch (e: Exception) {
            _isLoading.value = false
            Result.failure(e)
        }
    }

    suspend fun clearMessages(): Result<AIChatData> {
        _isLoading.value = true
        return try {
            val response = apiService.clearChatMessages()
            _isLoading.value = false
            val data = response.body()?.data
            if (response.isSuccessful && response.body()?.success == true && data != null) {
                _messages.value = data.messages
                Result.success(data)
            } else {
                Result.failure(Exception(response.body()?.message ?: "Failed to clear chat"))
            }
        } catch (e: Exception) {
            _isLoading.value = false
            Result.failure(e)
        }
    }
}
