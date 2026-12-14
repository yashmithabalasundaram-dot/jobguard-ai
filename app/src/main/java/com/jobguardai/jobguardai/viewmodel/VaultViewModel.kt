package com.jobguardai.jobguardai.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jobguardai.jobguardai.data.remote.OfficeDocumentDto
import com.jobguardai.jobguardai.data.repository.VaultRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

class VaultViewModel(
    private val repository: VaultRepository = VaultRepository()
) : ViewModel() {

    private val _documents = MutableStateFlow<List<OfficeDocumentDto>>(emptyList())
    val documents: StateFlow<List<OfficeDocumentDto>> = _documents.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isUploading = MutableStateFlow(false)
    val isUploading: StateFlow<Boolean> = _isUploading.asStateFlow()

    private val _selectedCategory = MutableStateFlow("All")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    init {
        loadDocuments()
    }

    fun selectCategory(category: String) {
        _selectedCategory.value = category
        loadDocuments(category)
    }

    fun loadDocuments(category: String = _selectedCategory.value) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            val queryCat = if (category == "All") "" else category
            repository.getDocuments(queryCat).onSuccess {
                _documents.value = it
                _errorMessage.value = null
            }.onFailure { err ->
                _errorMessage.value = err.message ?: "Unable to load Office Vault"
            }
            _isLoading.value = false
        }
    }

    fun uploadDocument(
        context: Context,
        uri: Uri,
        title: String,
        category: String,
        notes: String,
        onResult: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            _isUploading.value = true
            _errorMessage.value = null
            val res = repository.uploadDocument(context, uri, title, category, notes)
            _isUploading.value = false
            res.onSuccess { uploaded ->
                _selectedCategory.value = "All"
                _documents.value = listOf(uploaded) + _documents.value.filterNot { it.id == uploaded.id }
                loadDocuments("All")
                onResult(true, "Saved & encrypted (AES-256-GCM) in your Office Vault!")
            }.onFailure { err ->
                val msg = err.message ?: "Upload failed"
                _errorMessage.value = msg
                onResult(false, msg)
            }
        }
    }

    fun downloadAndOpen(
        context: Context,
        doc: OfficeDocumentDto,
        onReady: (File?, String?) -> Unit
    ) {
        viewModelScope.launch {
            val res = repository.downloadDecryptedFile(context, doc)
            res.onSuccess { file -> onReady(file, null) }
                .onFailure { err -> onReady(null, err.message ?: "Failed to decrypt document") }
        }
    }

    fun deleteDocument(docId: String, onResult: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val res = repository.deleteDocument(docId)
            res.onSuccess {
                loadDocuments()
                onResult(true)
            }.onFailure {
                onResult(false)
            }
        }
    }
}
