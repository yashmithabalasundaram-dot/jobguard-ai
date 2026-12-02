package com.jobguardai.jobguardai

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.UpdateAvailability
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.jobguardai.jobguardai.data.remote.RetrofitClient
import com.jobguardai.jobguardai.ui.navigation.AppNavigation
import com.jobguardai.jobguardai.ui.theme.JobguardAiTheme
import com.jobguardai.jobguardai.ui.theme.ThemeManager

class MainActivity : AppCompatActivity() {

    private var appUpdateManager: AppUpdateManager? = null

    private val updateLauncher = registerForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { _ ->
        // Play Store handles update download/install automatically while preserving user data
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ThemeManager.init(applicationContext)
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        RetrofitClient.initialize(applicationContext)
        checkForPlayStoreUpdates()
        enableEdgeToEdge()
        setContent {
            val isDark by ThemeManager.isDarkTheme.collectAsState()
            JobguardAiTheme(darkTheme = isDark) {
                AppNavigation()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Resume any in-progress Play Store update automatically
        try {
            appUpdateManager?.appUpdateInfo?.addOnSuccessListener { info ->
                if (info.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS) {
                    appUpdateManager?.startUpdateFlowForResult(
                        info,
                        updateLauncher,
                        AppUpdateOptions.newBuilder(AppUpdateType.IMMEDIATE).build()
                    )
                }
            }
        } catch (_: Exception) {
            // Safe ignore on local/emulator builds outside Play Store
        }
    }

    private fun checkForPlayStoreUpdates() {
        try {
            val manager = AppUpdateManagerFactory.create(applicationContext)
            appUpdateManager = manager
            manager.appUpdateInfo.addOnSuccessListener { info ->
                if (info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE &&
                    info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE)
                ) {
                    manager.startUpdateFlowForResult(
                        info,
                        updateLauncher,
                        AppUpdateOptions.newBuilder(AppUpdateType.IMMEDIATE).build()
                    )
                }
            }
        } catch (_: Exception) {
            // Safe ignore when running debug APK outside Play Store
        }
    }
}
