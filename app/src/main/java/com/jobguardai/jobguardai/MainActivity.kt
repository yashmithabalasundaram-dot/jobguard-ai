package com.jobguardai.jobguardai

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import com.jobguardai.jobguardai.data.remote.RetrofitClient
import com.jobguardai.jobguardai.ui.navigation.AppNavigation
import com.jobguardai.jobguardai.ui.theme.JobguardAiTheme

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        RetrofitClient.initialize(applicationContext)
        enableEdgeToEdge()
        setContent {
            JobguardAiTheme {
                AppNavigation()
            }
        }
    }
}
