package com.jobguardai.jobguardai.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.jobguardai.jobguardai.ui.theme.EmeraldSecondary
import com.jobguardai.jobguardai.ui.theme.ThemeManager

/**
 * 2026 Trending Aurora Mesh-Gradient Ambient Background supporting both Dark & Light themes.
 */
@Composable
fun TrendingAppBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark by ThemeManager.isDarkTheme.collectAsState()

    val baseColors = if (isDark) {
        listOf(Color(0xFF0A1128), Color(0xFF131E46), Color(0xFF1B194B))
    } else {
        listOf(Color(0xFFE4E9FF), Color(0xFFEDE9FE), Color(0xFFE0F2FE))
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(colors = baseColors))
            .drawWithCache {
                val w = size.width
                val h = size.height

                val topRightCenter = Offset(w * 0.90f, h * 0.22f)
                val topRightRadius = w * 0.88f
                val topRightBrush = Brush.radialGradient(
                    colors = if (isDark) listOf(
                        Color(0xFF2563EB).copy(alpha = 0.45f),
                        Color(0xFF1D4ED8).copy(alpha = 0.18f),
                        Color.Transparent
                    ) else listOf(
                        EmeraldSecondary.copy(alpha = 0.28f),
                        EmeraldSecondary.copy(alpha = 0.10f),
                        Color.Transparent
                    ),
                    center = topRightCenter,
                    radius = topRightRadius
                )

                val midLeftCenter = Offset(w * 0.08f, h * 0.54f)
                val midLeftRadius = w * 0.82f
                val midLeftBrush = Brush.radialGradient(
                    colors = if (isDark) listOf(
                        Color(0xFFA78BFA).copy(alpha = 0.40f),
                        Color(0xFF8B5CF6).copy(alpha = 0.16f),
                        Color.Transparent
                    ) else listOf(
                        Color(0xFF7C3AED).copy(alpha = 0.24f),
                        Color(0xFF8B5CF6).copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = midLeftCenter,
                    radius = midLeftRadius
                )

                val bottomRightCenter = Offset(w * 0.85f, h * 0.88f)
                val bottomRightRadius = w * 0.84f
                val bottomRightBrush = Brush.radialGradient(
                    colors = if (isDark) listOf(
                        Color(0xFFC4B5FD).copy(alpha = 0.30f),
                        Color(0xFF4F46E5).copy(alpha = 0.16f),
                        Color.Transparent
                    ) else listOf(
                        Color(0xFF06B6D4).copy(alpha = 0.24f),
                        Color(0xFF10B981).copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = bottomRightCenter,
                    radius = bottomRightRadius
                )

                onDrawBehind {
                    drawCircle(brush = topRightBrush, center = topRightCenter, radius = topRightRadius)
                    drawCircle(brush = midLeftBrush, center = midLeftCenter, radius = midLeftRadius)
                    drawCircle(brush = bottomRightBrush, center = bottomRightCenter, radius = bottomRightRadius)
                }
            }
    ) {
        content()
    }
}
