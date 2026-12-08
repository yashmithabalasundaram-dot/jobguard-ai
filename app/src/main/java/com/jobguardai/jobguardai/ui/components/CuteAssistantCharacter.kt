package com.jobguardai.jobguardai.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

enum class AssistantAction {
    IDLE,
    TYPING,
    JUMPING,
    RUNNING,
    ROLL_CHAIR
}

/**
 * 3D-shaded chibi Career Assistant rendered with volumetric radial/linear lighting,
 * specular hair & eye highlights, 3D suit & laptop depth, and ground contact shadows.
 */
@Composable
fun CuteAssistantCharacter(
    action: AssistantAction,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    chairTiltDeg: Float = 0f,
    wheelPhase: Float = 0f
) {
    val infinite = rememberInfiniteTransition(label = "assistant3dAnim")

    val fastCycle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (action == AssistantAction.RUNNING) 380 else 520, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "fastCycle"
    )

    val breath by infinite.animateFloat(
        initialValue = -1.4f,
        targetValue = 1.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath"
    )

    val blink by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "blink"
    )

    val jumpOffset by animateFloatAsState(
        targetValue = if (action == AssistantAction.JUMPING) -12f else 0f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = 420f),
        label = "jumpOffset"
    )

    val tilt by animateFloatAsState(
        targetValue = when (action) {
            AssistantAction.RUNNING -> 10f
            AssistantAction.ROLL_CHAIR -> chairTiltDeg.coerceIn(-12f, 12f)
            else -> 0f
        },
        animationSpec = spring(stiffness = 380f),
        label = "tilt"
    )

    val spinDeg = if (action == AssistantAction.ROLL_CHAIR) (wheelPhase * 360f) else 0f

    Canvas(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                rotationY = spinDeg
                cameraDistance = 12f * density
            }
    ) {
        val w = this.size.width
        val h = this.size.height
        val s = w / 100f

        val bobY = when (action) {
            AssistantAction.RUNNING -> -kotlin.math.abs(sin(fastCycle)) * 6f * s
            AssistantAction.JUMPING -> jumpOffset * s
            AssistantAction.ROLL_CHAIR -> breath * 0.6f * s
            else -> breath * s
        }

        // 3D Ground Contact Shadow
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x55000000), Color.Transparent),
                center = Offset(50f * s, 94f * s),
                radius = 28f * s
            ),
            topLeft = Offset(24f * s, 89f * s),
            size = Size(52f * s, 9f * s)
        )

        rotate(degrees = tilt, pivot = Offset(w * 0.5f, h * 0.72f)) {
            when (action) {
                AssistantAction.ROLL_CHAIR -> draw3DRollChairWithLaptop(s, bobY, wheelPhase, fastCycle, blink)
                AssistantAction.TYPING -> draw3DSideProfileTyping(s, bobY, fastCycle, blink)
                else -> draw3DStandingAssistant(action, s, bobY, fastCycle, blink)
            }
        }
    }
}

private fun DrawScope.draw3DChibiHeadAndSuit(
    s: Float,
    offsetX: Float,
    offsetY: Float,
    blink: Float,
    isHappy: Boolean = false
) {
    val cx = (50f + offsetX) * s
    val headY = (29f + offsetY) * s

    // 3D Volumetric Chestnut-Brown Bob Hair
    val hairBack = Path().apply {
        moveTo(cx - 24.5f * s, headY + 14f * s)
        cubicTo(cx - 26.5f * s, headY - 14f * s, cx - 14f * s, headY - 23.5f * s, cx, headY - 23.5f * s)
        cubicTo(cx + 14f * s, headY - 23.5f * s, cx + 26.5f * s, headY - 14f * s, cx + 24.5f * s, headY + 14f * s)
        quadraticTo(cx + 18f * s, headY + 20.5f * s, cx + 11f * s, headY + 16f * s)
        lineTo(cx - 11f * s, headY + 16f * s)
        quadraticTo(cx - 18f * s, headY + 20.5f * s, cx - 24.5f * s, headY + 14f * s)
        close()
    }
    drawPath(
        path = hairBack,
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFA4643E), Color(0xFF6B3B1E), Color(0xFF33180A)),
            center = Offset(cx - 7f * s, headY - 14f * s),
            radius = 36f * s
        )
    )

    // 3D Ears with soft depth
    drawCircle(
        brush = Brush.radialGradient(listOf(Color(0xFFFFE5D0), Color(0xFFE0A784))),
        radius = 4.3f * s,
        center = Offset(cx - 17.5f * s, headY + 4f * s)
    )
    drawCircle(
        brush = Brush.radialGradient(listOf(Color(0xFFFFE5D0), Color(0xFFE0A784))),
        radius = 4.3f * s,
        center = Offset(cx + 17.5f * s, headY + 4f * s)
    )

    // 3D Spherical Chibi Face (lit from top-left)
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFEFE2), Color(0xFFFFD5B8), Color(0xFFE4A784)),
            center = Offset(cx - 6f * s, headY - 5f * s),
            radius = 24f * s
        ),
        topLeft = Offset(cx - 17.5f * s, headY - 14f * s),
        size = Size(35f * s, 31f * s)
    )

    // 3D Side-swept Bangs + Specular Hair Gloss Arc
    val bangs = Path().apply {
        moveTo(cx - 19f * s, headY - 2f * s)
        cubicTo(cx - 16f * s, headY - 20f * s, cx + 14f * s, headY - 22f * s, cx + 19f * s, headY - 1f * s)
        quadraticTo(cx + 7f * s, headY - 6f * s, cx + 2f * s, headY - 11f * s)
        quadraticTo(cx - 5f * s, headY - 4f * s, cx - 19f * s, headY - 2f * s)
        close()
    }
    drawPath(
        path = bangs,
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFF8C502E), Color(0xFF542C15)),
            start = Offset(cx - 12f * s, headY - 18f * s),
            end = Offset(cx + 12f * s, headY)
        )
    )
    // Glossy 3D hair highlight arc
    drawArc(
        color = Color(0x66FFE4C4),
        startAngle = 210f,
        sweepAngle = 70f,
        useCenter = false,
        topLeft = Offset(cx - 14f * s, headY - 20f * s),
        size = Size(28f * s, 16f * s),
        style = Stroke(width = 2.2f * s, cap = StrokeCap.Round)
    )

    // 3D Peach Hair Clip with top highlight
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFFFED7AA), Color(0xFFEA580C))),
        topLeft = Offset(cx - 16.5f * s, headY - 11.5f * s),
        size = Size(6.8f * s, 4.2f * s),
        cornerRadius = CornerRadius(2.1f * s)
    )

    // Soft 3D Rosy Cheeks
    drawOval(
        brush = Brush.radialGradient(listOf(Color(0x77FB7185), Color.Transparent)),
        topLeft = Offset(cx - 14.5f * s, headY + 5.5f * s),
        size = Size(8f * s, 5f * s)
    )
    drawOval(
        brush = Brush.radialGradient(listOf(Color(0x77FB7185), Color.Transparent)),
        topLeft = Offset(cx + 6.5f * s, headY + 5.5f * s),
        size = Size(8f * s, 5f * s)
    )

    // 3D Glossy Chibi Eyes
    if (blink > 0.92f) {
        drawLine(Color(0xFF3E2212), Offset(cx - 11f * s, headY + 3f * s), Offset(cx - 5f * s, headY + 3f * s), strokeWidth = 2.2f * s, cap = StrokeCap.Round)
        drawLine(Color(0xFF3E2212), Offset(cx + 5f * s, headY + 3f * s), Offset(cx + 11f * s, headY + 3f * s), strokeWidth = 2.2f * s, cap = StrokeCap.Round)
    } else {
        listOf(cx - 8f * s, cx + 8f * s).forEach { ex ->
            val ey = headY + 2.8f * s
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF452412), Color(0xFF140904)),
                    center = Offset(ex, ey + 1f * s),
                    radius = 4.6f * s
                ),
                radius = 4.4f * s,
                center = Offset(ex, ey)
            )
            drawCircle(Color(0xFF78350F), 2.3f * s, Offset(ex, ey + 1.2f * s))
            drawCircle(Color.White, 1.6f * s, Offset(ex - 1.4f * s, ey - 1.4f * s))
            drawCircle(Color.White, 0.7f * s, Offset(ex + 1.4f * s, ey + 1.5f * s))
        }
    }

    // 3D Cheerful Smile
    val mouth = Path().apply {
        moveTo(cx - 4.5f * s, headY + 8.5f * s)
        lineTo(cx + 4.5f * s, headY + 8.5f * s)
        quadraticTo(cx, headY + (if (isHappy) 15.5f else 13.5f) * s, cx - 4.5f * s, headY + 8.5f * s)
        close()
    }
    drawPath(
        path = mouth,
        brush = Brush.verticalGradient(listOf(Color(0xFFF43F5E), Color(0xFF9F1239)))
    )

    // 3D Tailored Navy Business Blazer + White Blouse
    val torsoTop = headY + 16.5f * s
    val suit = Path().apply {
        moveTo(cx - 11.5f * s, torsoTop)
        lineTo(cx + 11.5f * s, torsoTop)
        lineTo(cx + 15f * s, torsoTop + 23.5f * s)
        lineTo(cx - 15f * s, torsoTop + 23.5f * s)
        close()
    }
    drawPath(
        path = suit,
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFF334155), Color(0xFF1E293B), Color(0xFF0F172A)),
            start = Offset(cx - 12f * s, torsoTop),
            end = Offset(cx + 14f * s, torsoTop + 24f * s)
        )
    )
    // 3D White Collar
    val blouse = Path().apply {
        moveTo(cx - 5.5f * s, torsoTop)
        lineTo(cx + 5.5f * s, torsoTop)
        lineTo(cx, torsoTop + 10.5f * s)
        close()
    }
    drawPath(blouse, brush = Brush.verticalGradient(listOf(Color.White, Color(0xFFE2E8F0))))
    // 3D Gold Button
    drawCircle(
        brush = Brush.radialGradient(listOf(Color(0xFFFEF08A), Color(0xFFD97706))),
        radius = 1.6f * s,
        center = Offset(cx + 2.5f * s, torsoTop + 13f * s)
    )
}

private fun DrawScope.draw3DStandingAssistant(
    action: AssistantAction,
    s: Float,
    bobY: Float,
    fastCycle: Float,
    blink: Float
) {
    val cx = 50f * s
    val hipY = (68f * s) + bobY

    val legSwing = if (action == AssistantAction.RUNNING) sin(fastCycle) * 14f * s else 0f
    drawLine(Color(0xFFE8B494), Offset(cx - 5.5f * s, hipY), Offset(cx - 5.5f * s - legSwing, hipY + 17f * s), strokeWidth = 5.6f * s, cap = StrokeCap.Round)
    drawLine(Color(0xFFE8B494), Offset(cx + 5.5f * s, hipY), Offset(cx + 5.5f * s + legSwing, hipY + 17f * s), strokeWidth = 5.6f * s, cap = StrokeCap.Round)
    drawOval(Color(0xFF0F172A), topLeft = Offset(cx - 9.5f * s - legSwing, hipY + 15f * s), size = Size(8.2f * s, 5.2f * s))
    drawOval(Color(0xFF0F172A), topLeft = Offset(cx + 1.5f * s + legSwing, hipY + 15f * s), size = Size(8.2f * s, 5.2f * s))

    draw3DChibiHeadAndSuit(
        s = s,
        offsetX = 0f,
        offsetY = bobY / s,
        blink = blink,
        isHappy = action == AssistantAction.JUMPING || action == AssistantAction.RUNNING
    )

    val shoulderY = (48f * s) + bobY
    when (action) {
        AssistantAction.JUMPING -> {
            drawLine(Color(0xFF1E293B), Offset(cx - 11.5f * s, shoulderY), Offset(cx - 22f * s, shoulderY - 12f * s), strokeWidth = 5f * s, cap = StrokeCap.Round)
            drawLine(Color(0xFF1E293B), Offset(cx + 11.5f * s, shoulderY), Offset(cx + 22f * s, shoulderY - 12f * s), strokeWidth = 5f * s, cap = StrokeCap.Round)
            drawCircle(Color(0xFFFFDFC8), 3.5f * s, Offset(cx - 22f * s, shoulderY - 12f * s))
            drawCircle(Color(0xFFFFDFC8), 3.5f * s, Offset(cx + 22f * s, shoulderY - 12f * s))
        }
        AssistantAction.RUNNING -> {
            val armSwing = sin(fastCycle) * 11f * s
            drawLine(Color(0xFF1E293B), Offset(cx - 11.5f * s, shoulderY), Offset(cx - 18f * s + armSwing, shoulderY + 12f * s), strokeWidth = 5f * s, cap = StrokeCap.Round)
            drawLine(Color(0xFF1E293B), Offset(cx + 11.5f * s, shoulderY), Offset(cx + 18f * s - armSwing, shoulderY + 12f * s), strokeWidth = 5f * s, cap = StrokeCap.Round)
            drawLine(Color(0x88818CF8), Offset(8f * s, 45f * s), Offset(20f * s, 45f * s), strokeWidth = 2f * s, cap = StrokeCap.Round)
            drawLine(Color(0x8838BDF8), Offset(4f * s, 56f * s), Offset(18f * s, 56f * s), strokeWidth = 2f * s, cap = StrokeCap.Round)
        }
        else -> {
            drawLine(Color(0xFF1E293B), Offset(cx - 11.5f * s, shoulderY), Offset(cx - 16f * s, shoulderY + 12f * s), strokeWidth = 5f * s, cap = StrokeCap.Round)
            drawRoundRect(
                brush = Brush.linearGradient(listOf(Color(0xFFD97706), Color(0xFF78350F))),
                topLeft = Offset(cx - 15f * s, shoulderY + 5f * s),
                size = Size(11.5f * s, 14.5f * s),
                cornerRadius = CornerRadius(2.8f * s)
            )
            drawLine(Color(0xFF1E293B), Offset(cx + 11.5f * s, shoulderY), Offset(cx + 22f * s, shoulderY - 6f * s), strokeWidth = 5f * s, cap = StrokeCap.Round)
            drawCircle(Color(0xFFFFDFC8), 3.4f * s, Offset(cx + 22f * s, shoulderY - 6f * s))
        }
    }
}

private fun DrawScope.draw3DRollChairWithLaptop(
    s: Float,
    bobY: Float,
    wheelPhase: Float,
    fastCycle: Float,
    blink: Float
) {
    val cx = 50f * s
    val seatY = (70f * s) + bobY

    // 3D Chair Backrest
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(Color(0xFF64748B), Color(0xFF334155))),
        topLeft = Offset(cx - 22f * s, seatY - 26f * s),
        size = Size(8.5f * s, 26f * s),
        cornerRadius = CornerRadius(4.2f * s)
    )
    // 3D Seat Cushion
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFF475569), Color(0xFF1E293B))),
        topLeft = Offset(cx - 20f * s, seatY),
        size = Size(34f * s, 7.5f * s),
        cornerRadius = CornerRadius(3.8f * s)
    )
    drawLine(Color(0xFF94A3B8), Offset(cx - 3f * s, seatY + 7f * s), Offset(cx - 3f * s, seatY + 16f * s), strokeWidth = 3.5f * s)
    drawLine(Color(0xFF64748B), Offset(cx - 16f * s, seatY + 16f * s), Offset(cx + 12f * s, seatY + 16f * s), strokeWidth = 3f * s, cap = StrokeCap.Round)

    // 3D Spinning Wheels
    listOf(cx - 15f * s, cx + 11f * s).forEach { wx ->
        val wy = seatY + 20f * s
        drawCircle(
            brush = Brush.radialGradient(listOf(Color(0xFF334155), Color(0xFF020617))),
            radius = 4.4f * s,
            center = Offset(wx, wy)
        )
        drawCircle(Color(0xFF38BDF8), 1.6f * s, Offset(wx, wy))
        rotate(degrees = wheelPhase * 120f, pivot = Offset(wx, wy)) {
            drawLine(Color.White, Offset(wx - 2.5f * s, wy), Offset(wx + 2.5f * s, wy), strokeWidth = 1f * s)
        }
    }

    drawLine(Color(0xFFE8B494), Offset(cx + 4f * s, seatY + 2f * s), Offset(cx + 16f * s, seatY + 4f * s), strokeWidth = 4.8f * s, cap = StrokeCap.Round)
    drawLine(Color(0xFFE8B494), Offset(cx + 16f * s, seatY + 4f * s), Offset(cx + 16f * s, seatY + 15f * s), strokeWidth = 4.8f * s, cap = StrokeCap.Round)

    draw3DChibiHeadAndSuit(
        s = s,
        offsetX = -2f,
        offsetY = (bobY / s) - 2f,
        blink = blink,
        isHappy = true
    )

    // 3D Metallic Laptop + Screen Glow
    val lapY = seatY - 12f * s
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFFF8FAFC), Color(0xFF94A3B8))),
        topLeft = Offset(cx + 4f * s, lapY),
        size = Size(18f * s, 12f * s),
        cornerRadius = CornerRadius(2.8f * s)
    )
    drawRoundRect(
        brush = Brush.linearGradient(listOf(Color(0xFF38BDF8), Color(0xFF4F46E5))),
        topLeft = Offset(cx + 6f * s, lapY + 2f * s),
        size = Size(14f * s, 8f * s),
        cornerRadius = CornerRadius(1.5f * s)
    )
    val tap = sin(fastCycle * 1.5f) * 1.8f * s
    drawCircle(Color(0xFFFFDFC8), 2.8f * s, Offset(cx + 10f * s, lapY + 11f * s + tap))
}

private fun DrawScope.draw3DSideProfileTyping(
    s: Float,
    bobY: Float,
    fastCycle: Float,
    blink: Float
) {
    val cx = 36f * s
    val headY = (29f + bobY) * s

    // 3D Side-profile Hair
    val hair = Path().apply {
        moveTo(cx - 20f * s, headY + 15f * s)
        cubicTo(cx - 23f * s, headY - 14f * s, cx - 8f * s, headY - 22f * s, cx + 6f * s, headY - 20f * s)
        cubicTo(cx + 16f * s, headY - 18f * s, cx + 19f * s, headY - 6f * s, cx + 15f * s, headY + 2f * s)
        lineTo(cx - 4f * s, headY + 16f * s)
        close()
    }
    drawPath(
        path = hair,
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFA4643E), Color(0xFF6B3B1E), Color(0xFF33180A)),
            center = Offset(cx - 5f * s, headY - 12f * s),
            radius = 30f * s
        )
    )

    // 3D Side-profile Face
    val face = Path().apply {
        moveTo(cx - 4f * s, headY - 12f * s)
        cubicTo(cx + 13f * s, headY - 13f * s, cx + 18f * s, headY - 2f * s, cx + 17f * s, headY + 3f * s)
        lineTo(cx + 20f * s, headY + 6f * s)
        lineTo(cx + 16.5f * s, headY + 9f * s)
        quadraticTo(cx + 15f * s, headY + 16f * s, cx + 2f * s, headY + 16f * s)
        quadraticTo(cx - 8f * s, headY + 14f * s, cx - 4f * s, headY - 12f * s)
        close()
    }
    drawPath(
        path = face,
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFEFE2), Color(0xFFFFD5B8), Color(0xFFE4A784)),
            center = Offset(cx + 6f * s, headY - 2f * s),
            radius = 22f * s
        )
    )

    val bangs = Path().apply {
        moveTo(cx - 6f * s, headY - 14f * s)
        quadraticTo(cx + 10f * s, headY - 17f * s, cx + 16f * s, headY - 3f * s)
        quadraticTo(cx + 4f * s, headY - 5f * s, cx - 6f * s, headY - 14f * s)
        close()
    }
    drawPath(bangs, brush = Brush.linearGradient(listOf(Color(0xFF8C502E), Color(0xFF542C15))))
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFFFED7AA), Color(0xFFEA580C))),
        topLeft = Offset(cx - 5f * s, headY - 10f * s),
        size = Size(6f * s, 3.6f * s),
        cornerRadius = CornerRadius(1.8f * s)
    )

    if (blink > 0.92f) {
        drawLine(Color(0xFF3E2212), Offset(cx + 8f * s, headY + 2f * s), Offset(cx + 13f * s, headY + 2f * s), strokeWidth = 2f * s, cap = StrokeCap.Round)
    } else {
        drawCircle(Color(0xFF1E110A), 3.6f * s, Offset(cx + 10.5f * s, headY + 2f * s))
        drawCircle(Color.White, 1.3f * s, Offset(cx + 11.4f * s, headY + 1f * s))
    }
    drawOval(brush = Brush.radialGradient(listOf(Color(0x77FB7185), Color.Transparent)), topLeft = Offset(cx + 4.5f * s, headY + 6f * s), size = Size(6.5f * s, 4f * s))
    drawArc(
        color = Color(0xFFE11D48),
        startAngle = 10f,
        sweepAngle = 140f,
        useCenter = false,
        topLeft = Offset(cx + 9f * s, headY + 9f * s),
        size = Size(6.5f * s, 4.5f * s),
        style = Stroke(width = 1.8f * s, cap = StrokeCap.Round)
    )

    val torsoTop = headY + 16f * s
    val suit = Path().apply {
        moveTo(cx - 10f * s, torsoTop)
        lineTo(cx + 8f * s, torsoTop)
        lineTo(cx + 11f * s, torsoTop + 26f * s)
        lineTo(cx - 12f * s, torsoTop + 26f * s)
        close()
    }
    drawPath(suit, brush = Brush.linearGradient(listOf(Color(0xFF334155), Color(0xFF0F172A))))
    drawLine(Color.White, Offset(cx + 4f * s, torsoTop + 1f * s), Offset(cx + 7f * s, torsoTop + 8f * s), strokeWidth = 3f * s, cap = StrokeCap.Round)

    drawLine(Color(0xFFE8B494), Offset(cx + 2f * s, torsoTop + 24f * s), Offset(cx + 18f * s, torsoTop + 25f * s), strokeWidth = 5f * s, cap = StrokeCap.Round)
    drawLine(Color(0xFFE8B494), Offset(cx + 18f * s, torsoTop + 25f * s), Offset(cx + 18f * s, torsoTop + 37f * s), strokeWidth = 5f * s, cap = StrokeCap.Round)

    // 3D Open Laptop in side profile
    val deskY = torsoTop + 20f * s
    drawLine(Color(0xFFCBD5E1), Offset(cx + 22f * s, deskY), Offset(cx + 46f * s, deskY), strokeWidth = 4.2f * s, cap = StrokeCap.Round)
    drawLine(Color(0xFFE2E8F0), Offset(cx + 44f * s, deskY), Offset(cx + 52f * s, deskY - 20f * s), strokeWidth = 4.2f * s, cap = StrokeCap.Round)
    drawLine(Color(0xFF38BDF8), Offset(cx + 43f * s, deskY - 2f * s), Offset(cx + 50f * s, deskY - 18f * s), strokeWidth = 2.4f * s, cap = StrokeCap.Round)

    val tap = sin(fastCycle * 2.2f) * 3f * s
    drawLine(Color(0xFF1E293B), Offset(cx + 3f * s, torsoTop + 8f * s), Offset(cx + 25f * s, deskY - 3f * s + tap), strokeWidth = 4.8f * s, cap = StrokeCap.Round)
    drawCircle(Color(0xFFFFDFC8), 3.3f * s, Offset(cx + 27f * s, deskY - 3f * s + tap))
}
