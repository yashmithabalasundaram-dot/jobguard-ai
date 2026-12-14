package com.jobguardai.jobguardai.ai

import com.jobguardai.jobguardai.data.local.SessionManager
import com.jobguardai.jobguardai.data.model.Resume
import com.jobguardai.jobguardai.data.remote.EmployerFieldDto

/**
 * Structured application requirements model derived from employer ATS/API metadata.
 */
data class ApplicationRequirements(
    val fullName: String = "",
    val email: String = "",
    val phoneNumber: String = "",
    val dateOfBirth: String = "",
    val address: String = "",
    val education: String = "",
    val technicalSkills: String = "",
    val workExperience: String = "",
    val expectedSalary: String = "",
    val noticePeriod: String = "",
    val workAuthorisation: String = "",
    val coverLetter: String = "",
    val resumeAttachment: String = "",
    val employerQuestions: List<EmployerFieldDto> = emptyList()
)

/**
 * Maps employer application field names to verified JobGuard AI user profile,
 * education, skills, and resume records without inventing unverified data.
 */
object ApplicationFieldMapper {

    private val aliasMap = mapOf(
        "applicant_name" to "full_name",
        "full_name" to "full_name",
        "name" to "full_name",
        "applicant_email" to "email",
        "email" to "email",
        "email_address" to "email",
        "mobile_number" to "phone_number",
        "phone_number" to "phone_number",
        "phone" to "phone_number",
        "dob" to "date_of_birth",
        "date_of_birth" to "date_of_birth",
        "address" to "address",
        "location" to "address",
        "city" to "address",
        "education" to "education",
        "technical_skills" to "technical_skills",
        "skills" to "technical_skills",
        "work_experience" to "work_experience",
        "experience" to "work_experience",
        "expected_salary" to "expected_salary",
        "notice_period" to "notice_period",
        "work_authorisation" to "work_authorisation",
        "cover_letter" to "cover_letter",
        "resume" to "resume_attachment",
        "resume_attachment" to "resume_attachment",
        "cv" to "resume_attachment"
    )

    fun canonicalKey(employerFieldKey: String): String {
        val norm = employerFieldKey.lowercase().replace(Regex("[^a-z0-9_]"), "_").trim('_')
        return aliasMap[norm] ?: norm
    }

    /**
     * Merges backend-mapped fields with verified local SessionManager + Resume data
     * so no already-known verified info is asked again.
     */
    fun mergeWithLocalProfile(
        fields: List<EmployerFieldDto>,
        session: SessionManager,
        selectedResume: Resume?
    ): List<EmployerFieldDto> {
        return fields.map { field ->
            val canonical = canonicalKey(field.canonical_key.ifBlank { field.key })
            val currentVal = field.value.trim()
            if (currentVal.isNotEmpty()) {
                field.copy(canonical_key = canonical, is_missing = false)
            } else {
                val localFallback = when (canonical) {
                    "full_name" -> session.getUserName().trim()
                    "email" -> session.getUserEmail().trim()
                    "phone_number" -> session.getUserPhone().trim()
                    "address" -> session.getUserLocation().trim()
                    "technical_skills" -> selectedResume?.extractedSkills?.joinToString(", ") ?: ""
                    "education" -> selectedResume?.extractedEducation?.joinToString("; ") ?: ""
                    "work_experience" -> selectedResume?.extractedExperience?.joinToString("; ") ?: ""
                    "cover_letter" -> session.getDraftCoverLetter().trim()
                    "resume_attachment" -> selectedResume?.fileName?.trim() ?: ""
                    else -> ""
                }
                field.copy(
                    canonical_key = canonical,
                    value = localFallback,
                    source = if (localFallback.isNotEmpty()) "local_verified" else field.source,
                    is_missing = localFallback.isEmpty() && field.required
                )
            }
        }
    }

    fun buildMappingLog(fields: List<EmployerFieldDto>): Map<String, String> {
        return fields.associate { it.key to it.canonical_key }
    }
}
