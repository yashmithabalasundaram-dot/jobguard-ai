package com.jobguardai.jobguardai.ui.theme

import android.content.Context
import com.jobguardai.jobguardai.data.local.SessionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

object ThemeManager {
    private val _isDarkTheme = MutableStateFlow(true)
    val isDarkTheme = _isDarkTheme.asStateFlow()

    fun init(context: Context) {
        _isDarkTheme.value = SessionManager.getInstance(context).isDarkTheme()
    }

    fun setDarkTheme(context: Context, dark: Boolean) {
        _isDarkTheme.value = dark
        SessionManager.getInstance(context).setDarkTheme(dark)
    }
}
