package com.jobguardai.jobguardai.data.remote

import com.jobguardai.jobguardai.data.model.Company
import com.jobguardai.jobguardai.data.model.Course
import com.jobguardai.jobguardai.data.model.Education
import com.jobguardai.jobguardai.data.model.Job
import com.jobguardai.jobguardai.data.model.JobApplication
import com.jobguardai.jobguardai.data.model.NotificationItem
import com.jobguardai.jobguardai.data.model.Placement
import com.jobguardai.jobguardai.data.model.Resume
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Query
import retrofit2.http.Streaming

interface ApiService {

    // --- Authentication ---
    @POST("auth/register.php")
    suspend fun register(@Body request: RegisterRequest): Response<ApiResponse<AuthData>>

    @POST("auth/login.php")
    suspend fun login(@Body request: LoginRequest): Response<ApiResponse<AuthData>>

    @POST("auth/google_login.php")
    suspend fun loginWithGoogle(@Body request: GoogleLoginRequest): Response<ApiResponse<AuthData>>

    @POST("auth/verify_email.php")
    suspend fun verifyEmail(@Body request: VerifyEmailRequest): Response<ApiResponse<Map<String, Any>>>

    @POST("auth/resend_otp.php")
    suspend fun resendOtp(@Body request: ResendOtpRequest): Response<ApiResponse<Map<String, String>>>

    @POST("auth/forgot_password.php")
    suspend fun forgotPassword(@Body request: ForgotPasswordRequest): Response<ApiResponse<Map<String, String>>>

    @POST("auth/reset_password.php")
    suspend fun resetPassword(@Body request: ResetPasswordRequest): Response<ApiResponse<Any>>

    @POST("auth/change_password.php")
    suspend fun changePassword(@Body request: ChangePasswordRequest): Response<ApiResponse<Any>>

    @GET("auth/me.php")
    suspend fun getCurrentUser(): Response<ApiResponse<UserProfileData>>

    @POST("auth/logout.php")
    suspend fun logout(): Response<ApiResponse<Any>>

    @POST("auth/delete_account.php")
    suspend fun deleteAccount(): Response<ApiResponse<Any>>

    // --- Profile & Personal Details ---
    @GET("profile/get.php")
    suspend fun getProfile(): Response<ApiResponse<Map<String, Any>>>

    @POST("profile/update.php")
    suspend fun updateProfile(@Body request: UpdateProfileRequest): Response<ApiResponse<Map<String, Any>>>

    @GET("profile/preferences.php")
    suspend fun getPreferences(): Response<ApiResponse<PreferencesDto>>

    @POST("profile/preferences.php")
    suspend fun updatePreferences(@Body request: UpdatePreferencesRequest): Response<ApiResponse<PreferencesDto>>

    // --- Education ---
    @GET("education/list.php")
    suspend fun getEducationList(): Response<ApiResponse<List<Education>>>

    @POST("education/save.php")
    suspend fun saveEducation(@Body request: SaveEducationRequest): Response<ApiResponse<Education>>

    @POST("education/delete.php")
    suspend fun deleteEducation(@Body request: IdRequest): Response<ApiResponse<Any>>

    // --- Skills ---
    @GET("skills/list.php")
    suspend fun getSkills(): Response<ApiResponse<Map<String, Any>>>

    @POST("skills/update.php")
    suspend fun updateSkills(@Body request: UpdateSkillsRequest): Response<ApiResponse<Map<String, Any>>>

    @GET("skills/available.php")
    suspend fun getAvailableSkills(): Response<ApiResponse<List<String>>>

    // --- Jobs ---
    @GET("jobs/search.php")
    suspend fun searchJobs(
        @Query("q") query: String? = null,
        @Query("type") type: String? = null,
        @Query("location") location: String? = null,
        @Query("experience") experience: String? = null,
        @Query("work_mode") workMode: String? = null,
        @Query("source_id") sourceId: String? = null,
        @Query("min_salary") minSalary: Int? = null,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 50
    ): Response<ApiResponse<JobSearchData>>

    @GET("jobs/detail.php")
    suspend fun getJobById(@Query("id") id: String): Response<ApiResponse<Job>>

    @GET("jobs/filters.php")
    suspend fun getJobFilters(): Response<ApiResponse<JobFiltersData>>

    @GET("admin/scraping_status.php")
    suspend fun getAdminScrapingStatus(): Response<ApiResponse<AdminScrapingStatusData>>

    @POST("admin/trigger_scrape.php")
    suspend fun triggerScrapeCycle(@Body request: TriggerScrapeRequest): Response<ApiResponse<TriggerScrapeResponseData>>

    @GET("jobs/recommendations.php")
    suspend fun getRecommendedJobs(): Response<ApiResponse<List<Job>>>

    @GET("jobs/match_resume.php")
    suspend fun matchResume(): Response<ApiResponse<JobMatchResponseData>>

    @POST("jobs/match.php")
    suspend fun getSingleJobMatch(@Body body: Map<String, String>): Response<ApiResponse<SingleJobMatchData>>

    // --- Saved Jobs ---
    @GET("saved_jobs/list.php")
    suspend fun getSavedJobs(): Response<ApiResponse<List<Job>>>

    @POST("saved_jobs/toggle.php")
    suspend fun toggleSaveJob(@Body request: ToggleSaveRequest): Response<ApiResponse<SavedToggleData>>

    @POST("saved_jobs/remove.php")
    suspend fun removeSavedJob(@Body request: ToggleSaveRequest): Response<ApiResponse<SavedToggleData>>

    // --- Applications ---
    @POST("applications/submit.php")
    suspend fun submitApplication(@Body request: ApplyJobRequest): Response<ApiResponse<JobApplication>>

    @GET("applications/list.php")
    suspend fun getApplications(): Response<ApiResponse<List<JobApplication>>>

    @POST("applications/update_status.php")
    suspend fun updateApplicationStatus(@Body request: UpdateApplicationStatusRequest): Response<ApiResponse<JobApplication>>

    // --- Companies ---
    @GET("companies/detail.php")
    suspend fun getCompanyById(@Query("id") id: String): Response<ApiResponse<Company>>

    // --- Placements ---
    @GET("placements/list.php")
    suspend fun getPlacements(): Response<ApiResponse<List<Placement>>>

    @GET("placements/detail.php")
    suspend fun getPlacementById(@Query("id") id: String): Response<ApiResponse<Placement>>

    // --- Resume & AI ---
    @POST("resume/upload.php")
    suspend fun uploadResumeJson(@Body request: UploadResumeJsonRequest): Response<ApiResponse<Resume>>

    @Multipart
    @POST("resume/upload.php")
    suspend fun uploadResumeFile(@Part file: MultipartBody.Part): Response<ApiResponse<Resume>>

    @GET("resume/default.php")
    suspend fun getDefaultResume(): Response<ApiResponse<Resume>>

    @POST("resume/update_parsed.php")
    suspend fun updateParsedResume(@Body request: UpdateParsedResumeRequest): Response<ApiResponse<Map<String, Any>>>

    @POST("resume/customize.php?action=generate")
    suspend fun customizeResume(@Body request: CustomizeResumeRequest): Response<ApiResponse<CustomizationResponseData>>

    @GET("resume/customize.php?action=get")
    suspend fun getCustomizedResume(@Query("job_id") jobId: String): Response<ApiResponse<CustomizationResponseData>>

    @POST("resume/customize.php?action=update")
    suspend fun updateCustomizedResume(@Body request: UpdateCustomizedResumeRequest): Response<ApiResponse<Map<String, Any>>>

    @GET("resume/customize.php?action=export_text")
    suspend fun exportCustomizedResume(@Query("id") id: String): Response<ApiResponse<Map<String, String>>>

    // --- AI Application Assistant ---
    @POST("applications/apply_ai.php")
    suspend fun applyWithAI(@Body request: ApplyWithAIRequest): Response<ApiResponse<ApplyAIResponseData>>

    @GET("applications/requirements.php")
    suspend fun getApplicationRequirements(@Query("job_id") jobId: String): Response<ApiResponse<ApplicationRequirementsData>>

    @POST("applications/submit_assistant.php")
    suspend fun submitAssistantApplication(@Body request: SubmitAssistantRequest): Response<ApiResponse<SubmitAssistantResponseData>>

    @Multipart
    @POST("applications/submit_assistant.php")
    suspend fun submitAssistantWithFile(
        @Part("job_id") jobId: okhttp3.RequestBody,
        @Part("resume_id") resumeId: okhttp3.RequestBody,
        @Part("answers_json") answersJson: okhttp3.RequestBody,
        @Part("field_mappings_json") fieldMappingsJson: okhttp3.RequestBody,
        @Part("user_confirmed") userConfirmed: okhttp3.RequestBody,
        @Part("save_to_profile") saveToProfile: okhttp3.RequestBody,
        @Part resume_file: okhttp3.MultipartBody.Part
    ): Response<ApiResponse<SubmitAssistantResponseData>>

    @GET("jobs/monitor_alerts.php")
    suspend fun monitorJobAlerts(): Response<ApiResponse<Map<String, Any>>>

    // --- AI Career Growth & Skill Development ---
    @GET("ai/skill_gap.php")
    suspend fun getSkillGapAnalysis(@Query("target_role") targetRole: String? = null): Response<ApiResponse<SkillGapData>>

    @GET("ai/roadmap.php")
    suspend fun getRoadmap(
        @Query("action") action: String = "current",
        @Query("type") type: String? = null
    ): Response<ApiResponse<RoadmapResponseData>>

    @POST("ai/roadmap.php?action=generate")
    suspend fun generateRoadmap(@Body request: GenerateRoadmapRequest): Response<ApiResponse<RoadmapResponseData>>

    @POST("ai/roadmap.php?action=update_task")
    suspend fun updateRoadmapTask(@Body request: UpdateRoadmapTaskRequest): Response<ApiResponse<Map<String, Any>>>

    @POST("ai/roadmap.php?action=toggle_status")
    suspend fun toggleRoadmapStatus(@Body request: ToggleRoadmapStatusRequest): Response<ApiResponse<Map<String, Any>>>

    // --- Free Courses & Learning Guides ---
    @GET("courses/free_recommendations.php")
    suspend fun getFreeCourseRecommendations(
        @Query("skills") skills: String? = null,
        @Query("level") level: String? = null
    ): Response<ApiResponse<FreeCoursesResponseData>>

    @GET("courses/detail.php")
    suspend fun getCourseById(@Query("id") id: String): Response<ApiResponse<Course>>

    @GET("ai/skill_guide.php")
    suspend fun getSkillLearningGuide(@Query("skill") skill: String): Response<ApiResponse<SkillLearningGuideDto>>

    // --- Skill Assessment & Resume Re-Evaluation ---
    @GET("ai/skill_assessment.php?action=get")
    suspend fun getSkillAssessment(@Query("skill") skill: String): Response<ApiResponse<SkillAssessmentDto>>

    @POST("ai/skill_assessment.php?action=submit")
    suspend fun submitSkillAssessment(@Body request: SubmitAssessmentRequest): Response<ApiResponse<AssessmentResultDto>>

    @POST("ai/skill_assessment.php?action=confirm_skill")
    suspend fun confirmVerifiedSkill(@Body request: ConfirmSkillRequest): Response<ApiResponse<Map<String, Any>>>

    @POST("resume/re_evaluate.php")
    suspend fun reEvaluateResume(@Body request: ReEvaluateResumeRequest): Response<ApiResponse<ReEvaluationResponseData>>

    // --- Dashboard & Notifications ---
    @GET("dashboard/stats.php")
    suspend fun getDashboardStats(): Response<ApiResponse<DashboardStatsData>>

    @GET("notifications/list.php")
    suspend fun getNotifications(): Response<ApiResponse<List<NotificationItem>>>

    @POST("notifications/mark_read.php")
    suspend fun markNotificationRead(@Body request: IdRequest? = null): Response<ApiResponse<Any>>

    @GET("notifications/preferences.php")
    suspend fun getNotificationPreferences(): Response<ApiResponse<NotificationPreferencesDto>>

    @POST("notifications/preferences.php")
    suspend fun updateNotificationPreferences(@Body request: NotificationPreferencesDto): Response<ApiResponse<NotificationPreferencesDto>>

    @POST("notifications/dispatch.php")
    suspend fun dispatchNotification(@Body body: Map<String, @JvmSuppressWildcards Any>): Response<ApiResponse<Map<String, @JvmSuppressWildcards Any>>>

    // --- User Activity & History ---
    @GET("history/activity.php")
    suspend fun getUserActivity(@Query("section") section: String = "all"): Response<ApiResponse<ActivityHistoryData>>

    @POST("history/activity.php?action=record_view")
    suspend fun recordJobView(@Body body: Map<String, String>): Response<ApiResponse<Any>>

    @POST("history/activity.php?action=clear_search_history")
    suspend fun clearSearchHistory(): Response<ApiResponse<Any>>

    // --- AI Career Help Assistant Chat ---
    @GET("ai/chat.php")
    suspend fun getChatMessages(): Response<ApiResponse<AIChatData>>

    @POST("ai/chat.php")
    suspend fun sendChatMessage(@Body request: Map<String, String>): Response<ApiResponse<AIChatData>>

    @POST("ai/chat.php?action=clear")
    suspend fun clearChatMessages(): Response<ApiResponse<AIChatData>>

    // --- Encrypted Office Document Vault ---
    @GET("vault/list.php")
    suspend fun getVaultDocuments(@Query("category") category: String = ""): Response<ApiResponse<List<OfficeDocumentDto>>>

    @Multipart
    @POST("vault/upload.php")
    suspend fun uploadVaultDocument(
        @Part document: MultipartBody.Part,
        @Part("title") title: RequestBody,
        @Part("category") category: RequestBody,
        @Part("notes") notes: RequestBody
    ): Response<ApiResponse<OfficeDocumentDto>>

    @GET("vault/download.php")
    @Streaming
    suspend fun downloadVaultDocument(@Query("id") id: String): Response<okhttp3.ResponseBody>

    @POST("vault/delete.php")
    suspend fun deleteVaultDocument(@Body request: IdRequest): Response<ApiResponse<Any>>
}
