package com.jobguardai.jobguardai.utils

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsIntent
import androidx.core.content.ContextCompat

object CustomWebTabHelper {

    private const val DEEP_TEAL_HEX = 0xFF004D40.toInt()

    fun normalizeUrl(rawUrl: String?): String {
        if (rawUrl.isNullOrBlank()) return "https://google.com"
        val trimmed = rawUrl.trim()
        return if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) {
            "https://$trimmed"
        } else {
            trimmed
        }
    }

    /**
     * Attempts to open the URL in Chrome Custom Tabs first.
     * If Chrome/CustomTabs is unavailable, falls back to standard ACTION_VIEW intent.
     */
    fun openCustomTab(context: Context, url: String?) {
        val cleanUrl = normalizeUrl(url)
        val uri = Uri.parse(cleanUrl)

        try {
            val colorSchemeParams = CustomTabColorSchemeParams.Builder()
                .setToolbarColor(DEEP_TEAL_HEX)
                .setNavigationBarColor(DEEP_TEAL_HEX)
                .build()

            val customTabsIntent = CustomTabsIntent.Builder()
                .setDefaultColorSchemeParams(colorSchemeParams)
                .setShowTitle(true)
                .setUrlBarHidingEnabled(false)
                .setShareState(CustomTabsIntent.SHARE_STATE_ON)
                .build()

            // Try to set Chrome package if installed, or allow system custom tab chooser
            customTabsIntent.intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            customTabsIntent.launchUrl(context, uri)
        } catch (e: Exception) {
            // Fallback to standard external browser intent
            openExternalBrowser(context, cleanUrl)
        }
    }

    /**
     * Fallback standard external browser intent with new task flags.
     */
    fun openExternalBrowser(context: Context, url: String?) {
        val cleanUrl = normalizeUrl(url)
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(cleanUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(context, "Cannot open browser for: $cleanUrl", Toast.LENGTH_SHORT).show()
        }
    }
}
