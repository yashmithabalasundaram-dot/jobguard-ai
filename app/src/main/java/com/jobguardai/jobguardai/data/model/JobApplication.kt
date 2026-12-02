package com.jobguardai.jobguardai.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.google.gson.annotations.SerializedName

@Entity(tableName = "job_applications")
data class JobApplication(
    @PrimaryKey val id: String,
    @SerializedName("job_id", alternate = ["jobId"]) val jobId: String,
    @SerializedName("job_title", alternate = ["jobTitle"]) val jobTitle: String = "",
    @SerializedName("company_name", alternate = ["companyName"]) val companyName: String = "",
    @SerializedName("company_logo", alternate = ["companyLogo"]) val companyLogo: String = "",
    val location: String? = "Remote",
    @SerializedName("work_mode", alternate = ["workMode"]) val workMode: String? = "Remote",
    val salary: String? = "Competitive",
    @SerializedName("external_url", alternate = ["externalUrl"]) val externalUrl: String? = "",
    @SerializedName("applied_date", alternate = ["appliedDate"]) val appliedDate: String = "",
    val status: String = "Submitted", // Submitted, Portal Visited, Under Review, Interview Selected, Offer Received, Rejected
    @SerializedName("interview_date", alternate = ["interviewDate"]) val interviewDate: String? = "",
    @SerializedName("status_notes", alternate = ["statusNotes"]) val statusNotes: String? = "",
    @SerializedName("application_method", alternate = ["applicationMethod"]) val applicationMethod: String? = "integrated",
    @SerializedName("updated_at", alternate = ["updatedAt"]) val updatedAt: String? = "",
    @SerializedName("resume_id", alternate = ["resumeId"]) val resumeId: String = "",
    @SerializedName("cover_note", alternate = ["coverNote"]) val coverNote: String = "",
    val isDemo: Boolean = false
) {
    val safeLocation: String get() = location?.takeIf { it.isNotBlank() } ?: "Remote"
    val safeWorkMode: String get() = workMode?.takeIf { it.isNotBlank() } ?: "Remote"
    val safeSalary: String get() = salary?.takeIf { it.isNotBlank() } ?: "Competitive"
    val safeInterviewDate: String get() = interviewDate ?: ""
    val safeStatusNotes: String get() = statusNotes ?: ""
}
