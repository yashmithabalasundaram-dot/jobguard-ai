package com.jobguardai.jobguardai.ai

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.jobguardai.jobguardai.MainActivity
import com.jobguardai.jobguardai.R
import com.jobguardai.jobguardai.data.local.SessionManager
import com.jobguardai.jobguardai.data.remote.RetrofitClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object AppNotificationHelper {
    private const val CHANNEL_TRACKING_ID = "jobguard_activity_moves"
    private const val CHANNEL_TRACKING_NAME = "JobGuard AI Tracking & Status"
    private const val CHANNEL_VACANCY_ID = "jobguard_vacancies"
    private const val CHANNEL_VACANCY_NAME = "JobGuard AI Vacancy Alerts"
    private const val PREF_NOTIFIED = "jobguard_notified_ids"

    fun showNotification(
        context: Context,
        title: String,
        message: String,
        notificationId: Int = (System.currentTimeMillis() % 100000).toInt(),
        isVacancy: Boolean = false
    ) {
        val session = SessionManager.getInstance(context)
        if (!session.isNotificationsEnabled()) return

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val channelId = if (isVacancy) CHANNEL_VACANCY_ID else CHANNEL_TRACKING_ID
        val channelName = if (isVacancy) CHANNEL_VACANCY_NAME else CHANNEL_TRACKING_NAME

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                channelName,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = if (isVacancy) {
                    "Alerts for new verified vacancies matching your target job role"
                } else {
                    "Real-time alerts for application tracking, portal submissions, and interview updates"
                }
                enableVibration(true)
            }
            notificationManager.createNotificationChannel(channel)
        }

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)

        try {
            notificationManager.notify(notificationId, builder.build())
        } catch (_: SecurityException) {
            // Ignored if POST_NOTIFICATIONS permission not granted
        }
    }

    /**
     * Syncs unread tracking/application notifications and top matching vacancy alerts
     * from the backend and posts Android system notifications without duplicates.
     */
    suspend fun syncAndNotifyVacanciesAndTracking(context: Context) = withContext(Dispatchers.IO) {
        val session = SessionManager.getInstance(context)
        if (!session.isLoggedIn() || !session.isNotificationsEnabled()) return@withContext

        val prefs = context.getSharedPreferences(PREF_NOTIFIED, Context.MODE_PRIVATE)
        val seenIds = prefs.getStringSet("ids", emptySet())?.toMutableSet() ?: mutableSetOf()
        val api = RetrofitClient.getApiService()

        // 1. Tracking & application lifecycle notifications from backend
        try {
            val notifRes = api.getNotifications()
            if (notifRes.isSuccessful && notifRes.body()?.success == true) {
                val list = notifRes.body()?.data ?: emptyList()
                list.filter { !it.isRead && !seenIds.contains("n_${it.id}") }
                    .take(3)
                    .forEach { item ->
                        val isVac = item.type.contains("Job", ignoreCase = true) || item.type.contains("Vacancy", ignoreCase = true)
                        showNotification(
                            context = context,
                            title = item.title,
                            message = item.message,
                            notificationId = item.id.hashCode(),
                            isVacancy = isVac
                        )
                        seenIds.add("n_${item.id}")
                    }
            }
        } catch (_: Exception) {}

        // 2. Top matching upcoming vacancy alert
        try {
            val dashRes = api.getDashboardStats()
            if (dashRes.isSuccessful && dashRes.body()?.success == true) {
                val topJob = dashRes.body()?.data?.recommendedJobs?.firstOrNull()
                if (topJob != null && !seenIds.contains("v_${topJob.id}")) {
                    val comp = topJob.company?.ifBlank { "Verified Partner" } ?: "Verified Partner"
                    val deadlineLabel = topJob.deadline?.ifBlank { "Open Now" } ?: "Open Now"
                    val title = "New Vacancy Match (${topJob.matchScore}%)"
                    val msg = "${topJob.title} at $comp • $deadlineLabel"
                    showNotification(
                        context = context,
                        title = title,
                        message = msg,
                        notificationId = ("v_${topJob.id}").hashCode(),
                        isVacancy = true
                    )
                    seenIds.add("v_${topJob.id}")
                }
            }
        } catch (_: Exception) {}

        // Keep set bounded
        if (seenIds.size > 100) {
            val trimmed = seenIds.toList().takeLast(60).toSet()
            prefs.edit().putStringSet("ids", trimmed).apply()
        } else {
            prefs.edit().putStringSet("ids", seenIds).apply()
        }
    }
}
