package com.jobguardai.jobguardai.data.local

import android.content.Context
import android.content.SharedPreferences

class SessionManager(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("jobguard_ai_session", Context.MODE_PRIVATE)
    // Separate persistent store so saved login ID & password survive logout when user opts in
    private val savedCredsPrefs: SharedPreferences = context.getSharedPreferences("jobguard_ai_saved_creds", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_AUTH_TOKEN = "auth_token"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_USER_NAME = "user_name"
        private const val KEY_USER_EMAIL = "user_email"
        private const val KEY_USER_PHONE = "user_phone"
        private const val KEY_IS_VERIFIED = "is_verified"

        private const val KEY_SAVED_LOGIN_ID = "saved_login_id"
        private const val KEY_SAVED_LOGIN_PASS = "saved_login_pass"
        private const val KEY_REMEMBER_LOGIN = "remember_login"

        @Volatile
        private var instance: SessionManager? = null

        fun getInstance(context: Context): SessionManager {
            return instance ?: synchronized(this) {
                instance ?: SessionManager(context.applicationContext).also { instance = it }
            }
        }
    }

    fun saveLoginCredentials(identifier: String, password: String, remember: Boolean) {
        if (remember) {
            savedCredsPrefs.edit()
                .putString(KEY_SAVED_LOGIN_ID, identifier.trim())
                .putString(KEY_SAVED_LOGIN_PASS, password)
                .putBoolean(KEY_REMEMBER_LOGIN, true)
                .apply()
        } else {
            savedCredsPrefs.edit().clear().putBoolean(KEY_REMEMBER_LOGIN, false).apply()
        }
    }

    fun getSavedLoginIdentifier(): String = savedCredsPrefs.getString(KEY_SAVED_LOGIN_ID, "") ?: ""
    fun getSavedLoginPassword(): String = savedCredsPrefs.getString(KEY_SAVED_LOGIN_PASS, "") ?: ""
    fun isRememberLoginEnabled(): Boolean = savedCredsPrefs.getBoolean(KEY_REMEMBER_LOGIN, true)

    fun saveAuthToken(token: String) {
        prefs.edit().putString(KEY_AUTH_TOKEN, token).apply()
    }

    fun getAuthToken(): String? {
        return prefs.getString(KEY_AUTH_TOKEN, null)
    }

    fun saveUser(id: String, name: String, email: String, phone: String?, isVerified: Boolean) {
        prefs.edit()
            .putString(KEY_USER_ID, id)
            .putString(KEY_USER_NAME, name)
            .putString(KEY_USER_EMAIL, email)
            .putString(KEY_USER_PHONE, phone)
            .putBoolean(KEY_IS_VERIFIED, isVerified)
            .apply()
    }

    fun getUserId(): String? = prefs.getString(KEY_USER_ID, null)
    fun getUserName(): String = prefs.getString(KEY_USER_NAME, "") ?: ""
    fun getUserEmail(): String = prefs.getString(KEY_USER_EMAIL, "") ?: ""
    fun getUserPhone(): String = prefs.getString(KEY_USER_PHONE, "") ?: ""
    fun isUserVerified(): Boolean = prefs.getBoolean(KEY_IS_VERIFIED, false)
    fun isLoggedIn(): Boolean = !getAuthToken().isNullOrBlank()

    fun clearSession() {
        val savedIp = getServerIp()
        prefs.edit().clear().apply()
        if (savedIp.isNotBlank()) {
            saveServerIp(savedIp)
        }
    }

    fun saveServerIp(ip: String) {
        prefs.edit().putString("custom_server_ip", ip.trim()).apply()
        com.jobguardai.jobguardai.data.remote.RetrofitClient.resetWorkingHost()
    }

    fun getServerIp(): String = prefs.getString("custom_server_ip", "") ?: ""

    // --- AI Activity Tracking & Notification Consent ---
    fun setActivityTrackingConsent(notifications: Boolean, activityTracking: Boolean) {
        prefs.edit()
            .putBoolean("has_seen_tracking_consent", true)
            .putBoolean("notifications_enabled", notifications)
            .putBoolean("activity_tracking_enabled", activityTracking)
            .apply()
    }

    fun hasSeenTrackingConsent(): Boolean = prefs.getBoolean("has_seen_tracking_consent", false)
    fun isActivityTrackingEnabled(): Boolean = prefs.getBoolean("activity_tracking_enabled", true)
    fun isNotificationsEnabled(): Boolean = prefs.getBoolean("notifications_enabled", true)
    fun setActivityTrackingEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("activity_tracking_enabled", enabled).apply()
    }

    // --- Smart Application Autofill Profile ---
    fun saveAutofillDetails(
        fullName: String,
        email: String,
        phone: String,
        age: String,
        location: String,
        coverLetter: String
    ) {
        prefs.edit()
            .putString(KEY_USER_NAME, fullName.trim())
            .putString(KEY_USER_EMAIL, email.trim())
            .putString(KEY_USER_PHONE, phone.trim())
            .putString("autofill_age", age.trim())
            .putString("autofill_location", location.trim())
            .putString("autofill_cover_letter", coverLetter.trim())
            .apply()
    }

    fun getUserAge(): String = prefs.getString("autofill_age", "") ?: ""
    fun getUserLocation(): String = prefs.getString("autofill_location", "") ?: ""
    fun getDraftCoverLetter(): String = prefs.getString("autofill_cover_letter", "") ?: ""

    // --- App Theme (Dark / Light) ---
    fun isDarkTheme(): Boolean = prefs.getBoolean("is_dark_theme", true)
    fun setDarkTheme(enabled: Boolean) {
        prefs.edit().putBoolean("is_dark_theme", enabled).apply()
    }
}

