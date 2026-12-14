package com.jobguardai.jobguardai.data.remote

import com.google.gson.annotations.SerializedName

data class ApiResponse<T>(
    val success: Boolean,
    val status: Int,
    val message: String? = null,
    val data: T? = null,
    val errors: Any? = null
)

data class AuthData(
    val token: String? = null,
    val user: UserDto? = null,
    val otp_code: String? = null,
    val message: String? = null
)

data class UserDto(
    val id: String,
    val full_name: String,
    val email: String,
    val phone: String? = null,
    val is_verified: Boolean = false,
    val headline: String? = null,
    val bio: String? = null,
    val location: String? = null,
    val profile_completion_pct: Int = 20
)

data class UserProfileData(
    val user: UserDto,
    val profile: ProfileDto? = null,
    val skills: List<String> = emptyList(),
    val preferences: PreferencesDto? = null,
    val education: List<com.jobguardai.jobguardai.data.model.Education> = emptyList(),
    val default_resume: DefaultResumeDto? = null
)

data class ProfileDto(
    val headline: String? = "",
    val bio: String? = "",
    val location: String? = "",
    val profile_image_url: String? = "",
    val profile_completion_pct: Int = 20
)

data class PreferencesDto(
    val preferred_roles: String? = "",
    val preferred_locations: String? = "",
    val preferred_types: String? = "",
    val expected_salary: String? = "",
    val consent_shared_with_companies: Boolean = true,
    val notifications_enabled: Boolean = true
)

data class DefaultResumeDto(
    val id: String,
    val file_name: String,
    val file_size: String,
    val upload_date: String
)

data class JobSearchData(
    val total: Int,
    val page: Int,
    val pages: Int,
    val limit: Int,
    val count: Int,
    val jobs: List<JobDto>
)

data class JobDto(
    val id: String = "",
    val title: String = "",
    val company: String = "",
    val companyWebsite: String? = "",
    val companyEmail: String? = "",
    val companyPhone: String? = "",
    val companyLogo: String = "",
    val location: String = "Remote",
    val type: String = "Full-Time",
    val salary: String = "Competitive",
    val experience: String = "Not Specified",
    val description: String = "",
    val requirements: List<String> = emptyList(),
    val skills: List<String> = emptyList(),
    val isSaved: Boolean = false,
    val isScamFlagged: Boolean = false,
    val scamReason: String? = null,
    val matchScore: Int = 85,
    val deadline: String = "",
    val externalUrl: String = "",
    val workMode: String? = "Remote",
    val sourceName: String? = "Verified Partner",
    val sourceId: String? = "",
    val salaryMin: Int? = null,
    val salaryMax: Int? = null,
    val postedDate: String? = null
)

// --- Dynamic Search Filters DTOs ---
data class JobFiltersData(
    val locations: List<String> = emptyList(),
    val workModes: List<String> = emptyList(),
    val jobTypes: List<String> = emptyList(),
    val topSkills: List<String> = emptyList(),
    val sources: List<JobSourceDto> = emptyList(),
    val salaryRanges: List<SalaryRangeDto> = emptyList()
)

data class JobSourceDto(
    val id: String,
    val source_name: String = "",
    val source_type: String = "",
    val total_collected: Int = 0
)

data class SalaryRangeDto(
    val label: String,
    val min: Int
)

// --- Admin Scraping & Crawler Monitor DTOs ---
data class AdminScrapingStatusData(
    val overview: ScrapingOverviewDto,
    val sources: List<AdminJobSourceDto> = emptyList(),
    @SerializedName("recent_logs", alternate = ["recentLogs"]) val recent_logs: List<ScrapingLogDto> = emptyList()
)

data class ScrapingOverviewDto(
    @SerializedName("total_vacancies", alternate = ["totalVacancies"]) val totalVacancies: Int = 0,
    @SerializedName("active_vacancies", alternate = ["activeVacancies"]) val activeVacancies: Int = 0,
    @SerializedName("expired_vacancies", alternate = ["expiredVacancies"]) val expiredVacancies: Int = 0,
    @SerializedName("flagged_suspicious", alternate = ["flaggedSuspicious"]) val flaggedSuspicious: Int = 0,
    @SerializedName("supported_sources_count", alternate = ["supportedSourcesCount"]) val supportedSourcesCount: Int = 0,
    @SerializedName("total_duplicates_resolved", alternate = ["totalDuplicatesResolved"]) val totalDuplicatesResolved: Int = 0,
    @SerializedName("system_status", alternate = ["systemStatus"]) val systemStatus: String = "Operational",
    @SerializedName("last_updated", alternate = ["lastUpdated"]) val lastUpdated: String = ""
)

data class AdminJobSourceDto(
    val id: String,
    @SerializedName("source_name", alternate = ["sourceName"]) val source_name: String = "",
    @SerializedName("source_type", alternate = ["sourceType"]) val source_type: String = "",
    @SerializedName("base_url", alternate = ["baseUrl"]) val base_url: String? = null,
    val enabled: Int = 1,
    @SerializedName("scraping_status", alternate = ["scrapingStatus"]) val scraping_status: String = "idle",
    @SerializedName("last_scraped_at", alternate = ["lastScrapedAt"]) val last_scraped_at: String? = null,
    @SerializedName("total_collected", alternate = ["totalCollected"]) val total_collected: Int = 0,
    @SerializedName("scrape_interval_minutes", alternate = ["scrapeIntervalMinutes"]) val scrape_interval_minutes: Int = 360,
    @SerializedName("error_message", alternate = ["errorMessage"]) val error_message: String? = null
)

data class ScrapingLogDto(
    val id: String,
    @SerializedName("source_id", alternate = ["sourceId"]) val source_id: String = "",
    @SerializedName("source_name", alternate = ["sourceName"]) val source_name: String? = null,
    @SerializedName("started_at", alternate = ["startedAt"]) val started_at: String = "",
    @SerializedName("completed_at", alternate = ["completedAt"]) val completed_at: String? = null,
    @SerializedName("collected_count", alternate = ["collectedCount"]) val collected_count: Int = 0,
    @SerializedName("updated_count", alternate = ["updatedCount"]) val updated_count: Int = 0,
    @SerializedName("duplicate_count", alternate = ["duplicateCount"]) val duplicate_count: Int = 0,
    val status: String = "success",
    @SerializedName("error_message", alternate = ["errorMessage"]) val error_message: String? = null
)

data class TriggerScrapeResponseData(
    val triggered_source: String = "all",
    val return_code: Int = 0,
    val console_output: List<String> = emptyList()
)

data class JobMatchDto(
    val id: String,
    val title: String,
    val company: String,
    val companyLogo: String = "",
    val location: String,
    val type: String,
    val salary: String,
    val experience: String,
    val description: String,
    val requirements: List<String> = emptyList(),
    val skills: List<String> = emptyList(),
    val matchedSkills: List<String> = emptyList(),
    val missingSkills: List<String> = emptyList(),
    val matchScore: Int = 85,
    val explanation: String = "",
    val isSaved: Boolean = false,
    val isScamFlagged: Boolean = false,
    val scamReason: String? = null,
    val deadline: String = "",
    val externalUrl: String = "",
    val lastVerifiedDate: String = ""
)

data class JobMatchResponseData(
    val totalMatched: Int = 0,
    val userSkills: List<String> = emptyList(),
    val resumeOverallScore: Int? = null,
    val recommendations: List<JobMatchDto> = emptyList()
)

data class SingleJobMatchData(
    val job_id: String = "",
    val job_title: String = "",
    val company_name: String = "",
    val compatibility_score: Int = 80,
    val recommendation_choice: String = "Recommended Match",
    val matched_skills: List<String> = emptyList(),
    val missing_skills: List<String> = emptyList(),
    val mandatory_passed: Boolean = true,
    val explanation: String = "",
    val application_url: String = "",
    val ai_application_pitch: String = "",
    val key_advice: List<String> = emptyList()
)

data class DashboardStatsData(
    val greeting: String,
    val userName: String,
    val profileCompletion: Int,
    val resumeScore: Int,
    val hasResume: Boolean,
    val resumeFileName: String? = null,
    val totalSavedJobs: Int,
    val totalApplications: Int,
    val totalPlacements: Int,
    val unreadNotifications: Int,
    val recommendedJobs: List<JobDto> = emptyList()
)

data class UserChoiceDto(
    val id: String,
    val title: String,
    val description: String,
    val badge: String = "",
    val targetRoute: String = ""
)

data class SkillGapData(
    val targetRole: String,
    val userSkills: List<String> = emptyList(),
    val matchedSkills: List<String> = emptyList(),
    val missingSkills: List<String> = emptyList(),
    val readinessPercentage: Int = 0,
    val recommendedCourses: List<CourseDto> = emptyList(),
    val userChoices: List<UserChoiceDto> = emptyList()
)

data class CourseDto(
    val id: String,
    val title: String,
    val provider: String,
    val duration: String,
    val level: String,
    val skillCategory: String,
    val progressPercent: Int = 0,
    val url: String = "",
    val description: String = "",
    val modules: List<String> = emptyList(),
    val isCompleted: Boolean = false
)

data class SavedToggleData(
    val job_id: String,
    val is_saved: Boolean
)

// --- Roadmap DTOs ---

data class RoadmapTaskDto(
    val id: String,
    val roadmapId: String,
    val weekNumber: Int = 1,
    val priorityOrder: Int = 1,
    val skillName: String,
    val title: String,
    val learningObjective: String,
    val beginnerExplanation: String,
    val practiceProject: String,
    val estimatedHours: Int = 4,
    val resourceTitle: String = "",
    val resourceUrl: String = "",
    val isCheckpoint: Boolean = false,
    val status: String = "not_started",
    val completedAt: String? = null
)

data class RoadmapDto(
    val id: String,
    val targetRole: String,
    val roadmapType: String, // "before_applying" or "while_working"
    val weeklyHours: Int = 10,
    val status: String = "active", // "active", "paused", "completed"
    val readinessScore: Int = 50,
    val completionPct: Int = 0,
    val completedTasks: Int = 0,
    val totalTasks: Int = 0,
    val completedHours: Int = 0,
    val totalHours: Int = 0,
    val createdAt: String? = null,
    val updatedAt: String? = null
)

data class RoadmapResponseData(
    val hasRoadmap: Boolean = false,
    val roadmap: RoadmapDto? = null,
    val tasks: List<RoadmapTaskDto> = emptyList()
)

// --- Notification Preferences & Advanced Feature DTOs ---

data class NotificationPreferencesDto(
    val user_id: String? = null,
    val email_alerts_enabled: Boolean = true,
    val whatsapp_alerts_enabled: Boolean = false,
    val in_app_alerts_enabled: Boolean = true,
    val preferred_roles: String? = "",
    val preferred_locations: String? = "",
    val min_salary: String? = "",
    val whatsapp_number: String? = "",
    val whatsapp_verified: Boolean = false,
    val consent_given_at: String? = null
)

data class ActivityHistoryData(
    val searches: List<SearchHistoryDto> = emptyList(),
    val recently_viewed_jobs: List<ViewedJobDto> = emptyList(),
    val applications: List<ApplicationWithHistoryDto> = emptyList(),
    val resumes: List<ResumeHistoryDto> = emptyList()
)

data class SearchHistoryDto(
    val query: String,
    val last_searched_at: String,
    val search_count: Int = 1
)

data class ViewedJobDto(
    val job_id: String,
    val viewed_at: String,
    val title: String,
    val company_name: String,
    val location: String,
    val job_type: String,
    val salary_range: String,
    val company_logo: String = ""
)

data class ApplicationWithHistoryDto(
    val id: String,
    val job_id: String,
    val status: String,
    val applied_date: String,
    val title: String,
    val company_name: String,
    val location: String,
    val company_logo: String = "",
    val history_timeline: List<StatusHistoryItemDto> = emptyList()
)

data class StatusHistoryItemDto(
    val status: String,
    val created_at: String,
    val notes: String? = null
)

data class ResumeHistoryDto(
    val id: String,
    val file_name: String,
    val file_size: String,
    val is_primary: Boolean,
    val uploaded_at: String,
    val ats_score: Int? = null
)

data class AIChatData(
    val conversation_id: String,
    val title: String = "Career Assistant Chat",
    val messages: List<AIChatMessageDto> = emptyList(),
    val latest_response: String? = null
)

data class AIChatMessageDto(
    val id: String,
    val sender: String, // "user", "ai", "system"
    val message: String,
    val created_at: String
)

// --- Smart Job Application DTOs ---

data class CustomizedResumeDto(
    val id: String,
    val job_id: String,
    val original_resume_id: String,
    val original_file_name: String = "",
    val target_job_title: String,
    val target_company: String,
    val customized_summary: String,
    val highlighted_skills: List<String> = emptyList(),
    val reordered_experience: List<Any> = emptyList(),
    val tailored_projects: List<Any> = emptyList(),
    val suggested_improvements: List<String> = emptyList(),
    val status: String = "draft",
    val user_notes: String? = "",
    val created_at: String? = null,
    val updated_at: String? = null
)

data class CoverLetterDto(
    val id: String,
    val company_name: String,
    val job_title: String,
    val recipient_name: String? = "Hiring Team",
    val letter_content: String,
    val created_at: String? = null
)

data class CustomizationResponseData(
    val has_customization: Boolean = false,
    val customized_resume: CustomizedResumeDto? = null,
    val cover_letter: CoverLetterDto? = null
)

data class ApplyAIResponseData(
    val ready_for_review: Boolean? = false,
    val requires_confirmation: Boolean? = false,
    val application_method: String = "integrated",
    val job_summary: Map<String, Any>? = null,
    val applicant_summary: Map<String, Any>? = null,
    val resume_details: Map<String, Any>? = null,
    val cover_letter_details: Map<String, Any>? = null,
    val notice: String? = null,
    val application_id: String? = null,
    val external_reference_id: String? = null,
    val status: String? = null,
    val redirect_url: String? = null
)

data class FreeCourseDto(
    val id: String,
    val title: String,
    val platformName: String,
    val provider: String,
    val duration: String,
    val level: String,
    val skillCategory: String,
    val contentPricingType: String, // "completely_free", "free_with_paid_certificate", "free_audit"
    val pricingBadge: String = "100% Free",
    val certificateIncluded: Boolean = false,
    val description: String = "",
    val url: String = "",
    val modules: List<String> = emptyList(),
    val skillsCovered: List<String> = emptyList(),
    val relevanceScore: Int = 0
)

data class FreeCoursesResponseData(
    val total_recommended: Int = 0,
    val target_gaps: List<String> = emptyList(),
    val courses: List<FreeCourseDto> = emptyList()
)

data class SkillLearningGuideDto(
    val skillName: String,
    val meaning: String,
    val whyItMatters: String,
    val prerequisites: List<String> = emptyList(),
    val orderedTopics: List<String> = emptyList(),
    val recommendedResources: List<Map<String, String>> = emptyList(),
    val practicalExercises: List<String> = emptyList(),
    val miniProjects: List<String> = emptyList(),
    val portfolioProject: String = "",
    val employerDemonstrationGuide: String = "",
    val resumeAdditionTips: String = ""
)

data class AssessmentQuestionDto(
    val id: String,
    val question: String,
    val options: List<String> = emptyList()
)

data class SkillAssessmentDto(
    val assessment_id: String,
    val skill_name: String,
    val title: String,
    val difficulty_level: String = "Intermediate",
    val passing_score: Int = 70,
    val questions: List<AssessmentQuestionDto> = emptyList(),
    val practical_task: String = "",
    val previous_attempt: Map<String, Any>? = null
)

data class AssessmentResultDto(
    val attempt_id: String,
    val skill_name: String,
    val score_percent: Int,
    val passed: Boolean,
    val feedback: String,
    val can_confirm_skill: Boolean
)

data class ReEvaluationResponseData(
    val previous_score: Int,
    val updated_score: Int,
    val score_gain: Int,
    val total_skills_count: Int,
    val new_skills_added: List<String> = emptyList(),
    val improvement_narrative: String,
    val newly_matched_vacancies: List<Map<String, Any>> = emptyList()
)

data class OfficeDocumentDto(
    val id: String,
    val user_id: String? = null,
    val title: String,
    val category: String = "Other",
    val original_filename: String = "",
    val mime_type: String = "application/octet-stream",
    val file_size: Long = 0L,
    val sha256_hash: String = "",
    val is_encrypted: Boolean = true,
    val notes: String? = null,
    val created_at: String = ""
)

// --- In-App AI Application Assistant DTOs ---

data class IntegrationInfoDto(
    val type: String = "unsupported_external",
    val label: String = "",
    val direct_supported: Boolean = false,
    val reason: String = ""
)

data class EmployerFieldDto(
    val key: String = "",
    val canonical_key: String = "",
    val label: String = "",
    val type: String = "text",
    val required: Boolean = false,
    val reason: String = "",
    val value: String = "",
    val source: String = "missing",
    val is_missing: Boolean = false,
    val is_custom: Boolean = false
)

data class AssistantResumeDto(
    val id: String = "",
    val file_name: String = "",
    val file_size: String = "PDF",
    val file_type: String = "pdf",
    val upload_date: String = "",
    val overall_score: Int = 0,
    val parsed_text: String = ""
)

data class AssistantJobDto(
    val id: String = "",
    val title: String = "",
    val company_name: String = "",
    val location: String = "",
    val work_mode: String = "Remote",
    val external_url: String = "",
    val source_name: String = ""
)

data class ExistingApplicationSummaryDto(
    val id: String = "",
    val status: String = "",
    val applied_date: String = "",
    val external_reference_id: String? = null
)

data class ApplicationRequirementsData(
    val job: AssistantJobDto? = null,
    val integration: IntegrationInfoDto = IntegrationInfoDto(),
    val fields: List<EmployerFieldDto> = emptyList(),
    val resumes: List<AssistantResumeDto> = emptyList(),
    val existing_application: ExistingApplicationSummaryDto? = null
)

data class EmailNotificationStatusDto(
    val id: String? = null,
    val sent: Boolean = false,
    val status: String = "Pending",
    val retries: Int = 0,
    val smtp_response: String? = null,
    val reason: String? = null
)

data class SubmitAssistantResponseData(
    val application_id: String? = null,
    val submission_id: String? = null,
    val status: String = "Ready for Review",
    val direct_submitted: Boolean = false,
    val integration_type: String = "",
    val integration_label: String = "",
    val employer_reference: String? = null,
    val email_notification: EmailNotificationStatusDto? = null,
    val message: String = ""
)
