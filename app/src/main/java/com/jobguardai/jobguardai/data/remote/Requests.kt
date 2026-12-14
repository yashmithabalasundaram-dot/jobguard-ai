package com.jobguardai.jobguardai.data.remote

data class RegisterRequest(
    val full_name: String,
    val email: String,
    val phone: String,
    val password: String
)

data class LoginRequest(
    val email: String,
    val password: String
)

data class GoogleLoginRequest(
    val email: String,
    val full_name: String? = null,
    val google_id: String? = null,
    val id_token: String? = null
)

data class VerifyEmailRequest(
    val otp_code: String,
    val email: String? = null
)

data class ResendOtpRequest(
    val email: String? = null
)

data class ForgotPasswordRequest(
    val email: String
)

data class ResetPasswordRequest(
    val token: String,
    val new_password: String
)

data class ChangePasswordRequest(
    val current_password: String,
    val new_password: String
)

data class UpdateProfileRequest(
    val full_name: String? = null,
    val phone: String? = null,
    val headline: String? = null,
    val bio: String? = null,
    val location: String? = null
)

data class UpdatePreferencesRequest(
    val preferred_roles: String? = null,
    val preferred_locations: String? = null,
    val preferred_types: String? = null,
    val expected_salary: String? = null,
    val consent_shared_with_companies: Boolean = true,
    val notifications_enabled: Boolean = true
)

data class SaveEducationRequest(
    val id: String? = null,
    val degree: String,
    val institution: String,
    val field_of_study: String? = null,
    val start_year: String? = null,
    val end_year: String? = null,
    val grade: String? = null
)

data class IdRequest(
    val id: String
)

data class UpdateSkillsRequest(
    val skills: List<String>
)

data class ToggleSaveRequest(
    val job_id: String
)

data class ApplyJobRequest(
    val job_id: String,
    val resume_id: String? = null,
    val cover_note: String? = null
)

data class UploadResumeJsonRequest(
    val file_name: String,
    val parsed_text: String
)

data class GenerateRoadmapRequest(
    val roadmap_type: String = "before_applying",
    val target_role: String = "Senior Android Developer",
    val weekly_hours: Int = 10
)

data class UpdateRoadmapTaskRequest(
    val task_id: String,
    val status: String
)

data class ToggleRoadmapStatusRequest(
    val roadmap_id: String
)

// --- Smart Job Application Requests ---

data class UpdateParsedResumeRequest(
    val resume_id: String? = null,
    val extracted_skills: List<String> = emptyList(),
    val extracted_education: List<String> = emptyList(),
    val extracted_experience: List<String> = emptyList(),
    val target_role: String = "Senior Android Developer"
)

data class CustomizeResumeRequest(
    val job_id: String
)

data class UpdateCustomizedResumeRequest(
    val id: String,
    val status: String = "approved",
    val customized_summary: String? = null,
    val user_notes: String? = null
)

data class ApplyWithAIRequest(
    val job_id: String,
    val customized_resume_id: String? = null,
    val include_cover_letter: Boolean = true,
    val cover_note: String? = null,
    val confirm_submission: Boolean = false
)

// --- Skill Assessment & Re-Evaluation Requests ---

data class SubmitAssessmentRequest(
    val assessment_id: String,
    val answers: Map<String, Int> = emptyMap(),
    val project_submission_link: String? = null,
    val project_description: String? = null
)

data class ConfirmSkillRequest(
    val attempt_id: String
)

data class ReEvaluateResumeRequest(
    val new_skills: List<String> = emptyList(),
    val new_project_title: String? = null,
    val new_project_desc: String? = null,
    val new_certification: String? = null
)

// --- Admin Scraping Request ---
data class TriggerScrapeRequest(
    val source_id: String = "all"
)

// --- Application Status Update Request ---
data class UpdateApplicationStatusRequest(
    val application_id: String,
    val status: String,
    val interview_date: String? = null,
    val status_notes: String? = null
)

data class SubmitAssistantRequest(
    val job_id: String,
    val resume_id: String? = null,
    val answers: Map<String, String> = emptyMap(),
    val field_mappings: Map<String, String> = emptyMap(),
    val user_confirmed: Boolean = false,
    val save_to_profile: Boolean = false
)
