package com.jobguardai.jobguardai.ai

import com.jobguardai.jobguardai.data.model.Course
import com.jobguardai.jobguardai.data.remote.UserChoiceDto

data class SkillGapResult(
    val matchedSkills: List<String>,
    val missingSkills: List<String>,
    val readinessPercentage: Int,
    val recommendedCourses: List<Course>,
    val targetRole: String = "Senior Android Developer",
    val userChoices: List<UserChoiceDto> = listOf(
        UserChoiceDto(
            id = "improve_before_applying",
            title = "Improve my skills before applying",
            description = "Follow an intensive, structured learning roadmap to close critical skill gaps before submitting job applications.",
            badge = "Recommended",
            targetRoute = "ai_learning_roadmap?type=before_applying"
        ),
        UserChoiceDto(
            id = "apply_with_current_skills",
            title = "Find jobs I can apply for with my current skills",
            description = "Explore live positions where your existing skills match right now with minimal gaps.",
            badge = "Direct Match",
            targetRoute = "search_jobs"
        ),
        UserChoiceDto(
            id = "improve_while_working",
            title = "Improve my skills while working",
            description = "A flexible weekly schedule (e.g. 5-8 hrs/week) designed for working professionals to upskill alongside their current job.",
            badge = "Flexible Pace",
            targetRoute = "ai_learning_roadmap?type=while_working"
        ),
        UserChoiceDto(
            id = "review_resume_recommendations",
            title = "Review my resume and recommendations",
            description = "Review ATS scoring details, suggested bullet point revisions, and evidence-based improvements.",
            badge = "Resume Focus",
            targetRoute = "resume_analysis_results"
        )
    )
)

object SkillGapAnalyzer {
    fun analyze(userSkills: List<String>, requiredSkills: List<String>, targetRole: String = "Senior Android Developer"): SkillGapResult {
        val lowerUserSkills = userSkills.map { it.lowercase() }
        val matched = mutableListOf<String>()
        val missing = mutableListOf<String>()

        val effectiveRequired = if (requiredSkills.isNotEmpty()) requiredSkills else listOf(
            "Kotlin", "Jetpack Compose", "Coroutines", "MVVM",
            "StateFlow", "Room", "Hilt DI", "Retrofit", "Unit Testing", "CI/CD"
        )

        effectiveRequired.forEach { skill ->
            if (lowerUserSkills.contains(skill.lowercase())) {
                matched.add(skill)
            } else {
                missing.add(skill)
            }
        }

        val total = effectiveRequired.size.coerceAtLeast(1)
        val readinessPercent = ((matched.size.toFloat() / total.toFloat()) * 100).toInt().coerceIn(20, 100)

        val courses = missing.mapIndexed { index, skill ->
            Course(
                id = "course_$index",
                title = "Mastering $skill for Modern Android",
                provider = "JobGuard AI Academy",
                duration = "4 Hours",
                level = "Intermediate",
                skillCategory = skill,
                progressPercent = 0,
                description = "Comprehensive practical course covering $skill with hands-on Kotlin exercises."
            )
        }

        return SkillGapResult(
            matchedSkills = matched,
            missingSkills = missing,
            readinessPercentage = readinessPercent,
            recommendedCourses = courses,
            targetRole = targetRole
        )
    }
}
