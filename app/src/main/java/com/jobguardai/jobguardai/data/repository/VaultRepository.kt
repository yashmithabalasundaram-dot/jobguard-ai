package com.jobguardai.jobguardai.data.repository

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.jobguardai.jobguardai.data.remote.ApiService
import com.jobguardai.jobguardai.data.remote.IdRequest
import com.jobguardai.jobguardai.data.remote.OfficeDocumentDto
import com.jobguardai.jobguardai.data.remote.RetrofitClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody
import java.io.File

class VaultRepository(
    private val apiService: ApiService = RetrofitClient.getApiService()
) {
    suspend fun getDocuments(category: String = ""): Result<List<OfficeDocumentDto>> {
        return try {
            val res = apiService.getVaultDocuments(category)
            val data = res.body()?.data
            if (res.isSuccessful && res.body()?.success == true && data != null) {
                Result.success(data)
            } else {
                val rawErr = try { res.errorBody()?.string() } catch (_: Exception) { null }
                val msg = if (!rawErr.isNullOrBlank()) {
                    try { org.json.JSONObject(rawErr).optString("message", "") } catch (_: Exception) { "" }
                } else ""
                Result.failure(Exception(msg.ifBlank { res.body()?.message ?: "Failed to load Office Vault (HTTP ${res.code()})" }))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun uploadDocument(
        context: Context,
        uri: Uri,
        title: String,
        category: String,
        notes: String
    ): Result<OfficeDocumentDto> = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            var fileName = "office_document.pdf"
            resolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && cursor.moveToFirst()) {
                    fileName = cursor.getString(idx) ?: fileName
                }
            }
            val mimeType = resolver.getType(uri) ?: "application/pdf"
            if (!fileName.contains('.')) {
                val extFromMime = when {
                    mimeType.contains("pdf", ignoreCase = true) -> "pdf"
                    mimeType.contains("wordprocessingml", ignoreCase = true) -> "docx"
                    mimeType.contains("msword", ignoreCase = true) -> "doc"
                    mimeType.contains("png", ignoreCase = true) -> "png"
                    mimeType.contains("jpeg", ignoreCase = true) || mimeType.contains("jpg", ignoreCase = true) -> "jpg"
                    else -> "pdf"
                }
                fileName = "$fileName.$extFromMime"
            }
            val safeTempName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val tempFile = File(context.cacheDir, "vault_upload_${System.currentTimeMillis()}_$safeTempName")
            resolver.openInputStream(uri)?.use { input ->
                tempFile.outputStream().use { output -> input.copyTo(output) }
            } ?: return@withContext Result.failure(Exception("Could not read selected file"))

            val filePart = MultipartBody.Part.createFormData(
                "document",
                fileName,
                RequestBody.create(MediaType.parse(mimeType), tempFile)
            )
            val textMedia = MediaType.parse("text/plain")
            val titleBody = RequestBody.create(textMedia, title)
            val catBody = RequestBody.create(textMedia, category)
            val notesBody = RequestBody.create(textMedia, notes)

            val res = apiService.uploadVaultDocument(filePart, titleBody, catBody, notesBody)
            tempFile.delete()

            val data = res.body()?.data
            if (res.isSuccessful && res.body()?.success == true && data != null) {
                Result.success(data)
            } else {
                val rawErr = try { res.errorBody()?.string() } catch (_: Exception) { null }
                val msg = if (!rawErr.isNullOrBlank()) {
                    try { org.json.JSONObject(rawErr).optString("message", "") } catch (_: Exception) { "" }
                } else ""
                Result.failure(Exception(msg.ifBlank { res.body()?.message ?: "Upload failed (HTTP ${res.code()})" }))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun downloadDecryptedFile(context: Context, doc: OfficeDocumentDto): Result<File> = withContext(Dispatchers.IO) {
        try {
            val res = apiService.downloadVaultDocument(doc.id)
            if (!res.isSuccessful || res.body() == null) {
                return@withContext Result.failure(Exception("Failed to decrypt & download document"))
            }
            val vaultDir = File(context.cacheDir, "vault_docs").apply { mkdirs() }
            val safeName = doc.original_filename.ifBlank { "${doc.title}.pdf" }.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val outFile = File(vaultDir, safeName)
            res.body()!!.byteStream().use { input ->
                outFile.outputStream().use { output -> input.copyTo(output) }
            }
            Result.success(outFile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteDocument(docId: String): Result<Unit> {
        return try {
            val res = apiService.deleteVaultDocument(IdRequest(docId))
            if (res.isSuccessful && res.body()?.success == true) {
                Result.success(Unit)
            } else {
                Result.failure(Exception(res.body()?.message ?: "Failed to delete document"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
