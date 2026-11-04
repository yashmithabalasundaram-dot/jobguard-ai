package com.jobguardai.jobguardai.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jobguardai.jobguardai.data.remote.AIChatMessageDto
import com.jobguardai.jobguardai.data.repository.AIChatRepository
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class AIChatViewModel(
    private val repository: AIChatRepository = AIChatRepository()
) : ViewModel() {

    val messages: StateFlow<List<AIChatMessageDto>> = repository.messages
    val isLoading: StateFlow<Boolean> = repository.isLoading

    init {
        loadMessages()
    }

    fun loadMessages() {
        viewModelScope.launch {
            repository.loadMessages()
        }
    }

    fun sendMessage(text: String) {
        if (text.isBlank()) return
        viewModelScope.launch {
            repository.sendMessage(text.trim())
        }
    }

    fun clearChat() {
        viewModelScope.launch {
            repository.clearMessages()
        }
    }
}
