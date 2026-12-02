package com.jobguardai.jobguardai.ui.navigation

import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

object MainTabCoordinator {
    private val _currentTab = MutableStateFlow(0)
    val currentTab = _currentTab.asStateFlow()

    // Continuous fractional page position (0.0f..5.0f) for smooth 1:1 sliding indicator
    private val _pagerPosition = MutableStateFlow(0f)
    val pagerPosition = _pagerPosition.asStateFlow()

    private val _isDraggingBar = MutableStateFlow(false)
    val isDraggingBar = _isDraggingBar.asStateFlow()

    private val _tabScrollRequest = MutableSharedFlow<Int>(
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val tabScrollRequest = _tabScrollRequest.asSharedFlow()

    // Continuous drag request while user slides finger along the bottom bar
    private val _continuousDragRequest = MutableSharedFlow<Float>(
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val continuousDragRequest = _continuousDragRequest.asSharedFlow()

    fun selectTab(index: Int) {
        val clamped = index.coerceIn(0, 5)
        _isDraggingBar.value = false
        _currentTab.value = clamped
        _tabScrollRequest.tryEmit(clamped)
    }

    fun dragToFraction(fraction: Float) {
        val clamped = fraction.coerceIn(0f, 5f)
        _isDraggingBar.value = true
        _pagerPosition.value = clamped
        _currentTab.value = kotlin.math.round(clamped).toInt().coerceIn(0, 5)
        _continuousDragRequest.tryEmit(clamped)
    }

    fun onPageChanged(page: Int) {
        val clamped = page.coerceIn(0, 5)
        _currentTab.value = clamped
    }

    fun onPagerScrolled(position: Float) {
        if (!_isDraggingBar.value) {
            _pagerPosition.value = position.coerceIn(0f, 5f)
        }
    }
}
