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
 * Small, cute chibi Bitmoji-style Career Assistant matching the brown-bob business suit
 * character (warm brown hair + hair clip, big sparkling chibi eyes, cheerful smile,
 * navy blazer & skirt with crisp white blouse). Supports Idle, Typing, Jumping,
 * Running on load, and Rolling in an office chair with a laptop across the bottom tabs.
 */
@Composable
fun CuteAssistantCharacter(
    action: AssistantAction,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    chairTiltDeg: Float = 0f,
    wheelPhase: Float = 0f
) {
    val infinite = rememberInfiniteTransition(label = "assistantAnim")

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
        initialValue = -1.5f,
        targetValue = 1.5f,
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

        rotate(degrees = tilt, pivot = Offset(w * 0.5f, h * 0.72f)) {
            when (action) {
                AssistantAction.ROLL_CHAIR -> drawRollChairWithLaptop(s, bobY, wheelPhase, fastCycle, blink)
                AssistantAction.TYPING -> drawSideProfileTyping(s, bobY, fastCycle, blink)
                else -> drawStandingOrActiveAssistant(action, s, bobY, fastCycle, blink)
            }
        }
    }
}

private fun DrawScope.drawChibiHeadAndSuit(
    s: Float,
    offsetX: Float,
    offsetY: Float,
    blink: Float,
    isHappy: Boolean = false
) {
    val cx = (50f + offsetX) * s
    val headY = (29f + offsetY) * s

    // Warm chestnut-brown chibi bob hair (outer silhouette curving inward at bottom)
    val hairBack = Path().apply {
        moveTo(cx - 24f * s, headY + 14f * s)
        cubicTo(cx - 26f * s, headY - 14f * s, cx - 14f * s, headY - 23f * s, cx, headY - 23f * s)
        cubicTo(cx + 14f * s, headY - 23f * s, cx + 26f * s, headY - 14f * s, cx + 24f * s, headY + 14f * s)
        quadraticTo(cx + 18f * s, headY + 20f * s, cx + 11f * s, headY + 16f * s)
        lineTo(cx - 11f * s, headY + 16f * s)
        quadraticTo(cx - 18f * s, headY + 20f * s, cx - 24f * s, headY + 14f * s)
        close()
    }
    drawPath(
        path = hairBack,
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF7C4A2D), Color(0xFF4A2816)),
            startY = headY - 23f * s,
            endY = headY + 20f * s
        )
    )

    // Cute ears
    drawCircle(Color(0xFFFFD6BA), 4.2f * s, Offset(cx - 17.5f * s, headY + 4f * s))
    drawCircle(Color(0xFFFFD6BA), 4.2f * s, Offset(cx + 17.5f * s, headY + 4f * s))

    // Chibi round face
    drawOval(
        color = Color(0xFFFFDFC8),
        topLeft = Offset(cx - 17.5f * s, headY - 14f * s),
        size = Size(35f * s, 31f * s)
    )

    // Side-swept warm brown bangs
    val bangs = Path().apply {
        moveTo(cx - 19f * s, headY - 2f * s)
        cubicTo(cx - 16f * s, headY - 20f * s, cx + 14f * s, headY - 22f * s, cx + 19f * s, headY - 1f * s)
        quadraticTo(cx + 7f * s, headY - 6f * s, cx + 2f * s, headY - 11f * s)
        quadraticTo(cx - 5f * s, headY - 4f * s, cx - 19f * s, headY - 2f * s)
        close()
    }
    drawPath(bangs, color = Color(0xFF6B3D22))

    // Cute peach/coral hair clip on left side
    drawRoundRect(
        color = Color(0xFFFDBA74),
        topLeft = Offset(cx - 16.5f * s, headY - 11.5f * s),
        size = Size(6.5f * s, 4f * s),
        cornerRadius = CornerRadius(2f * s)
    )

    // Rosy cheeks
    drawOval(color = Color(0x66FB7185), topLeft = Offset(cx - 13.5f * s, headY + 6.5f * s), size = Size(6f * s, 3.5f * s))
    drawOval(color = Color(0x66FB7185), topLeft = Offset(cx + 7.5f * s, headY + 6.5f * s), size = Size(6f * s, 3.5f * s))

    // Big sparkling chibi anime eyes
    val isBlinking = blink > 0.92f
    if (isBlinking) {
        drawLine(Color(0xFF3E2212), Offset(cx - 11f * s, headY + 3f * s), Offset(cx - 5f * s, headY + 3f * s), strokeWidth = 2.2f * s, cap = StrokeCap.Round)
        drawLine(Color(0xFF3E2212), Offset(cx + 5f * s, headY + 3f * s), Offset(cx + 11f * s, headY + 3f * s), strokeWidth = 2.2f * s, cap = StrokeCap.Round)
    } else {
        listOf(cx - 8f * s, cx + 8f * s).forEach { ex ->
            val ey = headY + 2.8f * s
            drawCircle(Color(0xFF1E110A), 4.3f * s, Offset(ex, ey))
            drawCircle(Color(0xFF5C3317), 2.8f * s, Offset(ex, ey + 0.8f * s))
            drawCircle(Color.White, 1.5f * s, Offset(ex - 1.3f * s, ey - 1.3f * s))
            drawCircle(Color.White, 0.7f * s, Offset(ex + 1.4f * s, ey + 1.4f * s))
        }
    }

    // Cheerful open-mouth chibi smile
    val mouth = Path().apply {
        moveTo(cx - 4.5f * s, headY + 8.5f * s)
        lineTo(cx + 4.5f * s, headY + 8.5f * s)
        quadraticTo(cx, headY + (if (isHappy) 15.5f else 13.5f) * s, cx - 4.5f * s, headY + 8.5f * s)
        close()
    }
    drawPath(mouth, color = Color(0xFFE11D48))

    // Tailored Navy Business Blazer & Skirt + Crisp White Blouse
    val torsoTop = headY + 16.5f * s
    val suit = Path().apply {
        moveTo(cx - 11.5f * s, torsoTop)
        lineTo(cx + 11.5f * s, torsoTop)
        lineTo(cx + 14.5f * s, torsoTop + 23f * s)
        lineTo(cx - 14.5f * s, torsoTop + 23f * s)
        close()
    }
    drawPath(suit, color = Color(0xFF1E293B))

    // White blouse V-collar
    val blouse = Path().apply {
        moveTo(cx - 5.5f * s, torsoTop)
        lineTo(cx + 5.5f * s, torsoTop)
        lineTo(cx, torsoTop + 10.5f * s)
        close()
    }
    drawPath(blouse, color = Color.White)
    // Gold blazer button
    drawCircle(Color(0xFFFBBF24), 1.4f * s, Offset(cx + 2.5f * s, torsoTop + 13f * s))
}

private fun DrawScope.drawStandingOrActiveAssistant(
    action: AssistantAction,
    s: Float,
    bobY: Float,
    fastCycle: Float,
    blink: Float
) {
    val cx = 50f * s
    val hipY = (68f * s) + bobY

    // Legs (animated run when RUNNING)
    val legSwing = if (action == AssistantAction.RUNNING) sin(fastCycle) * 14f * s else 0f
    drawLine(Color(0xFFFFD6BA), Offset(cx - 5.5f * s, hipY), Offset(cx - 5.5f * s - legSwing, hipY + 17f * s), strokeWidth = 5.5f * s, cap = StrokeCap.Round)
    drawLine(Color(0xFFFFD6BA), Offset(cx + 5.5f * s, hipY), Offset(cx + 5.5f * s + legSwing, hipY + 17f * s), strokeWidth = 5.5f * s, cap = StrokeCap.Round)
    // Cute navy flats
    drawOval(Color(0xFF0F172A), topLeft = Offset(cx - 9.5f * s - legSwing, hipY + 15f * s), size = Size(8f * s, 5f * s))
    drawOval(Color(0xFF0F172A), topLeft = Offset(cx + 1.5f * s + legSwing, hipY + 15f * s), size = Size(8f * s, 5f * s))

    // Chibi Head & Navy Business Suit
    drawChibiHeadAndSuit(
        s = s,
        offsetX = 0f,
        offsetY = bobY / s,
        blink = blink,
        isHappy = action == AssistantAction.JUMPING || action == AssistantAction.RUNNING
    )

    // Arms & Portfolio / Laptop
    val shoulderY = (48f * s) + bobY
    when (action) {
        AssistantAction.TYPING -> {
            val tapL = sin(fastCycle * 2f) * 3f * s
            val tapR = -sin(fastCycle * 2f) * 3f * s
            drawRoundRect(
                color = Color(0xFFCBD5E1),
                topLeft = Offset(cx - 14f * s, shoulderY + 9f * s),
                size = Size(28f * s, 14f * s),
                cornerRadius = CornerRadius(3f * s)
            )
            drawRoundRect(
                color = Color(0xFF38BDF8),
                topLeft = Offset(cx - 11f * s, shoulderY + 11f * s),
                size = Size(22f * s, 9f * s),
                cornerRadius = CornerRadius(2f * s)
            )
            drawCircle(Color(0xFFFFDFC8), 3.3f * s, Offset(cx - 7f * s, shoulderY + 14f * s + tapL))
            drawCircle(Color(0xFFFFDFC8), 3.3f * s, Offset(cx + 7f * s, shoulderY + 14f * s + tapR))
        }
        AssistantAction.JUMPING -> {
            drawLine(Color(0xFF1E293B), Offset(cx - 11.5f * s, shoulderY), Offset(cx - 22f * s, shoulderY - 12f * s), strokeWidth = 4.8f * s, cap = StrokeCap.Round)
            drawLine(Color(0xFF1E293B), Offset(cx + 11.5f * s, shoulderY), Offset(cx + 22f * s, shoulderY - 12f * s), strokeWidth = 4.8f * s, cap = StrokeCap.Round)
            drawCircle(Color(0xFFFFDFC8), 3.4f * s, Offset(cx - 22f * s, shoulderY - 12f * s))
            drawCircle(Color(0xFFFFDFC8), 3.4f * s, Offset(cx + 22f * s, shoulderY - 12f * s))
        }
        AssistantAction.RUNNING -> {
            val armSwing = sin(fastCycle) * 11f * s
            drawLine(Color(0xFF1E293B), Offset(cx - 11.5f * s, shoulderY), Offset(cx - 18f * s + armSwing, shoulderY + 12f * s), strokeWidth = 4.8f * s, cap = StrokeCap.Round)
            drawLine(Color(0xFF1E293B), Offset(cx + 11.5f * s, shoulderY), Offset(cx + 18f * s - armSwing, shoulderY + 12f * s), strokeWidth = 4.8f * s, cap = StrokeCap.Round)
            drawLine(Color(0x88818CF8), Offset(8f * s, 45f * s), Offset(20f * s, 45f * s), strokeWidth = 2f * s, cap = StrokeCap.Round)
            drawLine(Color(0x8838BDF8), Offset(4f * s, 56f * s), Offset(18f * s, 56f * s), strokeWidth = 2f * s, cap = StrokeCap.Round)
        }
        else -> {
            // Holding cute brown portfolio + waving hand (matching reference character!)
            drawLine(Color(0xFF1E293B), Offset(cx - 11.5f * s, shoulderY), Offset(cx - 16f * s, shoulderY + 12f * s), strokeWidth = 4.8f * s, cap = StrokeCap.Round)
            drawRoundRect(
                color = Color(0xFFB45309),
                topLeft = Offset(cx - 15f * s, shoulderY + 5f * s),
                size = Size(11f * s, 14f * s),
                cornerRadius = CornerRadius(2.5f * s)
            )
            drawLine(Color(0xFF1E293B), Offset(cx + 11.5f * s, shoulderY), Offset(cx + 22f * s, shoulderY - 6f * s), strokeWidth = 4.8f * s, cap = StrokeCap.Round)
            drawCircle(Color(0xFFFFDFC8), 3.3f * s, Offset(cx + 22f * s, shoulderY - 6f * s))
        }
    }
}

private fun DrawScope.drawRollChairWithLaptop(
    s: Float,
    bobY: Float,
    wheelPhase: Float,
    fastCycle: Float,
    blink: Float
) {
    val cx = 50f * s
    val seatY = (70f * s) + bobY

    // Rolling office chair backrest
    drawRoundRect(
        color = Color(0xFF475569),
        topLeft = Offset(cx - 22f * s, seatY - 26f * s),
        size = Size(8f * s, 26f * s),
        cornerRadius = CornerRadius(4f * s)
    )
    // Chair seat cushion
    drawRoundRect(
        color = Color(0xFF334155),
        topLeft = Offset(cx - 20f * s, seatY),
        size = Size(34f * s, 7f * s),
        cornerRadius = CornerRadius(3.5f * s)
    )
    // Chair stem & caster base
    drawLine(Color(0xFF64748B), Offset(cx - 3f * s, seatY + 7f * s), Offset(cx - 3f * s, seatY + 16f * s), strokeWidth = 3.5f * s)
    drawLine(Color(0xFF64748B), Offset(cx - 16f * s, seatY + 16f * s), Offset(cx + 12f * s, seatY + 16f * s), strokeWidth = 3f * s, cap = StrokeCap.Round)

    // Rolling wheels
    listOf(cx - 15f * s, cx + 11f * s).forEach { wx ->
        val wy = seatY + 20f * s
        drawCircle(Color(0xFF0F172A), 4.2f * s, Offset(wx, wy))
        drawCircle(Color(0xFF38BDF8), 1.6f * s, Offset(wx, wy))
        rotate(degrees = wheelPhase * 120f, pivot = Offset(wx, wy)) {
            drawLine(Color.White, Offset(wx - 2.5f * s, wy), Offset(wx + 2.5f * s, wy), strokeWidth = 1f * s)
        }
    }

    // Sitting legs
    drawLine(Color(0xFFFFD6BA), Offset(cx + 4f * s, seatY + 2f * s), Offset(cx + 16f * s, seatY + 4f * s), strokeWidth = 4.8f * s, cap = StrokeCap.Round)
    drawLine(Color(0xFFFFD6BA), Offset(cx + 16f * s, seatY + 4f * s), Offset(cx + 16f * s, seatY + 15f * s), strokeWidth = 4.8f * s, cap = StrokeCap.Round)

    // Chibi head & navy suit
    drawChibiHeadAndSuit(
        s = s,
        offsetX = -2f,
        offsetY = (bobY / s) - 2f,
        blink = blink,
        isHappy = true
    )

    // Laptop on lap while rolling
    val lapY = seatY - 12f * s
    drawRoundRect(
        color = Color(0xFFE2E8F0),
        topLeft = Offset(cx + 4f * s, lapY),
        size = Size(18f * s, 12f * s),
        cornerRadius = CornerRadius(2.5f * s)
    )
    drawRoundRect(
        color = Color(0xFF6366F1),
        topLeft = Offset(cx + 6f * s, lapY + 2f * s),
        size = Size(14f * s, 8f * s),
        cornerRadius = CornerRadius(1.5f * s)
    )
    val tap = sin(fastCycle * 1.5f) * 1.8f * s
    drawCircle(Color(0xFFFFDFC8), 2.8f * s, Offset(cx + 10f * s, lapY + 11f * s + tap))
}

private fun DrawScope.drawSideProfileTyping(
    s: Float,
    bobY: Float,
    fastCycle: Float,
    blink: Float
) {
    // Cute side-profile chibi sitting/leaning at her laptop facing right
    val cx = 36f * s
    val headY = (29f + bobY) * s

    // Back bob hair silhouette (side profile)
    val hair = Path().apply {
        moveTo(cx - 20f * s, headY + 15f * s)
        cubicTo(cx - 23f * s, headY - 14f * s, cx - 8f * s, headY - 22f * s, cx + 6f * s, headY - 20f * s)
        cubicTo(cx + 16f * s, headY - 18f * s, cx + 19f * s, headY - 6f * s, cx + 15f * s, headY + 2f * s)
        lineTo(cx - 4f * s, headY + 16f * s)
        close()
    }
    drawPath(
        path = hair,
        brush = Brush.verticalGradient(listOf(Color(0xFF7C4A2D), Color(0xFF4A2816)))
    )

    // Side-profile face (nose bump + chin facing right)
    val face = Path().apply {
        moveTo(cx - 4f * s, headY - 12f * s)
        cubicTo(cx + 13f * s, headY - 13f * s, cx + 18f * s, headY - 2f * s, cx + 17f * s, headY + 3f * s)
        lineTo(cx + 20f * s, headY + 6f * s) // cute tiny nose
        lineTo(cx + 16.5f * s, headY + 9f * s)
        quadraticTo(cx + 15f * s, headY + 16f * s, cx + 2f * s, headY + 16f * s)
        quadraticTo(cx - 8f * s, headY + 14f * s, cx - 4f * s, headY - 12f * s)
        close()
    }
    drawPath(face, color = Color(0xFFFFDFC8))

    // Cute side bangs + peach hair clip
    val bangs = Path().apply {
        moveTo(cx - 6f * s, headY - 14f * s)
        quadraticTo(cx + 10f * s, headY - 17f * s, cx + 16f * s, headY - 3f * s)
        quadraticTo(cx + 4f * s, headY - 5f * s, cx - 6f * s, headY - 14f * s)
        close()
    }
    drawPath(bangs, color = Color(0xFF6B3D22))
    drawRoundRect(
        color = Color(0xFFFDBA74),
        topLeft = Offset(cx - 5f * s, headY - 10f * s),
        size = Size(6f * s, 3.5f * s),
        cornerRadius = CornerRadius(1.8f * s)
    )

    // Cute side-profile eye + rosy cheek + happy smile
    if (blink > 0.92f) {
        drawLine(Color(0xFF3E2212), Offset(cx + 8f * s, headY + 2f * s), Offset(cx + 13f * s, headY + 2f * s), strokeWidth = 2f * s, cap = StrokeCap.Round)
    } else {
        drawCircle(Color(0xFF1E110A), 3.4f * s, Offset(cx + 10.5f * s, headY + 2f * s))
        drawCircle(Color.White, 1.2f * s, Offset(cx + 11.4f * s, headY + 1f * s))
    }
    drawOval(color = Color(0x66FB7185), topLeft = Offset(cx + 5f * s, headY + 6.5f * s), size = Size(5.5f * s, 3.2f * s))
    drawArc(
        color = Color(0xFFE11D48),
        startAngle = 10f,
        sweepAngle = 140f,
        useCenter = false,
        topLeft = Offset(cx + 9f * s, headY + 9f * s),
        size = Size(6.5f * s, 4.5f * s),
        style = Stroke(width = 1.8f * s, cap = StrokeCap.Round)
    )

    // Side-profile navy suit torso + white collar
    val torsoTop = headY + 16f * s
    val suit = Path().apply {
        moveTo(cx - 10f * s, torsoTop)
        lineTo(cx + 8f * s, torsoTop)
        lineTo(cx + 11f * s, torsoTop + 26f * s)
        lineTo(cx - 12f * s, torsoTop + 26f * s)
        close()
    }
    drawPath(suit, color = Color(0xFF1E293B))
    drawLine(Color.White, Offset(cx + 4f * s, torsoTop + 1f * s), Offset(cx + 7f * s, torsoTop + 8f * s), strokeWidth = 3f * s, cap = StrokeCap.Round)

    // Sitting legs
    drawLine(Color(0xFFFFD6BA), Offset(cx + 2f * s, torsoTop + 24f * s), Offset(cx + 18f * s, torsoTop + 25f * s), strokeWidth = 5f * s, cap = StrokeCap.Round)
    drawLine(Color(0xFFFFD6BA), Offset(cx + 18f * s, torsoTop + 25f * s), Offset(cx + 18f * s, torsoTop + 37f * s), strokeWidth = 5f * s, cap = StrokeCap.Round)

    // Open Laptop in side profile right in front of her!
    val deskY = torsoTop + 20f * s
    // Laptop base
    drawLine(Color(0xFF94A3B8), Offset(cx + 22f * s, deskY), Offset(cx + 46f * s, deskY), strokeWidth = 4f * s, cap = StrokeCap.Round)
    // Laptop angled screen
    drawLine(Color(0xFFCBD5E1), Offset(cx + 44f * s, deskY), Offset(cx + 52f * s, deskY - 20f * s), strokeWidth = 4f * s, cap = StrokeCap.Round)
    drawLine(Color(0xFF38BDF8), Offset(cx + 43f * s, deskY - 2f * s), Offset(cx + 50f * s, deskY - 18f * s), strokeWidth = 2.2f * s, cap = StrokeCap.Round)

    // Animated typing arm & hand reaching to laptop keyboard
    val tap = sin(fastCycle * 2.2f) * 3f * s
    drawLine(Color(0xFF1E293B), Offset(cx + 3f * s, torsoTop + 8f * s), Offset(cx + 25f * s, deskY - 3f * s + tap), strokeWidth = 4.8f * s, cap = StrokeCap.Round)
    drawCircle(Color(0xFFFFDFC8), 3.2f * s, Offset(cx + 27f * s, deskY - 3f * s + tap))
}
