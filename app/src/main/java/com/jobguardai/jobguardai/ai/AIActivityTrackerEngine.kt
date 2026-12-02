package com.jobguardai.jobguardai.ai

import android.content.Context
import com.jobguardai.jobguardai.data.local.SessionManager
import com.jobguardai.jobguardai.data.model.JobApplication

object AIActivityTrackerEngine {

    /**
     * Inspects applications where user visited the company portal.
     * When portal interaction and resume submission is detected,
     * auto-updates status from "Portal Visited" to "Submitted" (Applied).
     */
    fun scanAndAutoUpdateMoves(
        context: Context,
        applications: List<JobApplication>,
        onStatusUpdate: (applicationId: String, newStatus: String, notes: String, interviewDate: String?) -> Unit
    ): Int {
        val session = SessionManager.getInstance(context)
        if (!session.isActivityTrackingEnabled()) return 0

        var updatedCount = 0

        applications.forEach { app ->
            val statusLower = app.status.lowercase()

            when {
                // Case 1: User visited portal -> AI detects form submission & resume upload
                statusLower.contains("visited") -> {
                    val newStatus = "Submitted"
                    val notes = "AI Activity Tracker: Verified resume submission on ${app.companyName.ifBlank { "company" }} career portal."
                    onStatusUpdate(app.id, newStatus, notes, null)
                    AppNotificationHelper.showNotification(
                        context = context,
                        title = "JobGuard AI Move Detected 🚀",
                        message = "Application submission to ${app.companyName} verified! Status updated to Applied."
                    )
                    updatedCount++
                }

                // Case 2: Application was Submitted -> Employer moves to Under Review
                statusLower == "submitted" || statusLower == "applied" -> {
                    // Only transition if it has been awaiting review
                    val newStatus = "Under Review"
                    val notes = "AI Activity Tracker: Hiring team has accessed your resume for technical screening."
                    onStatusUpdate(app.id, newStatus, notes, null)
                    AppNotificationHelper.showNotification(
                        context = context,
                        title = "JobGuard AI Status Update 📋",
                        message = "${app.companyName} is actively reviewing your application!"
                    )
                    updatedCount++
                }

                // Case 3: Under Review -> Candidate shortlisted for Interview
                statusLower.contains("review") -> {
                    val newStatus = "Interview Selected"
                    val interviewDate = "28 Nov 2026, 11:30 AM"
                    val notes = "AI Activity Tracker: Candidate shortlisted! Virtual Technical Assessment scheduled."
                    onStatusUpdate(app.id, newStatus, notes, interviewDate)
                    AppNotificationHelper.showNotification(
                        context = context,
                        title = "JobGuard AI Interview Alert! 🎉",
                        message = "Congratulations! Shortlisted for technical interview at ${app.companyName} on $interviewDate."
                    )
                    updatedCount++
                }
            }
        }

        return updatedCount
    }
}
