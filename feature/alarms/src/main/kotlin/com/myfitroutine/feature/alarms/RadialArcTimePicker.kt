package com.myfitroutine.feature.alarms

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.myfitroutine.core.designsystem.theme.FitGreen
import com.myfitroutine.core.designsystem.theme.FitOrange
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class ActiveDialRing { NONE, HOUR, MINUTE }

/**
 * Dual concentric radial arc time picker modeled after a rotary alarm dial:
 * - Outer curved ring: Hours (00..23)
 * - Inner curved ring: Minutes (00..59)
 * Supports smooth drag rotation around the dial center, tap-to-nudge, haptic ticks,
 * and spring-snapped centering animation.
 */
@Composable
fun RadialArcTimePicker(
    hour: Int,
    minute: Int,
    onTimeChange: (hour: Int, minute: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current

    val hourAnim = remember { Animatable(hour.toFloat()) }
    val minuteAnim = remember { Animatable(minute.toFloat()) }

    var lastHapticHour by remember { mutableIntStateOf(hour) }
    var lastHapticMinute by remember { mutableIntStateOf(minute) }

    // Keep animatables in sync if caller updates externally
    LaunchedEffect(hour) {
        val currentMod = positiveMod(hourAnim.value.roundToInt(), 24)
        if (currentMod != hour) {
            hourAnim.animateTo(hour.toFloat(), spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow))
            lastHapticHour = hour
        }
    }
    LaunchedEffect(minute) {
        val currentMod = positiveMod(minuteAnim.value.roundToInt(), 60)
        if (currentMod != minute) {
            minuteAnim.animateTo(minute.toFloat(), spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow))
            lastHapticMinute = minute
        }
    }

    val surfaceBandColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val innerBandColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val holeColor = MaterialTheme.colorScheme.surface
    val mutedTextColor = MaterialTheme.colorScheme.onSurfaceVariant

    val hourPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }
    val minutePaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }

    val hourStepDeg = 22f
    val minuteStepDeg = 21f
    val maxOuterPx = with(density) { 155.dp.toPx() }
    val hourBaseSize = with(density) { 27.dp.toPx() }
    val minuteBaseSize = with(density) { 19.dp.toPx() }

    Box(modifier = modifier.fillMaxWidth().height(225.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(225.dp)
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val w = size.width.toFloat()
                        val h = size.height.toFloat()
                        val cx = w / 2f
                        val cy = h * 0.90f
                        val outerR = minOf(w * 0.44f, h * 0.72f, maxOuterPx)
                        val innerR = outerR * 0.56f
                        val midR = (outerR + innerR) / 2f
                        val holeR = outerR * 0.25f

                        val dist = hypot(down.position.x - cx, down.position.y - cy)
                        val ring = when {
                            dist < holeR * 0.9f -> ActiveDialRing.NONE
                            dist <= midR -> ActiveDialRing.MINUTE
                            dist <= outerR * 1.30f -> ActiveDialRing.HOUR
                            else -> ActiveDialRing.NONE
                        }
                        if (ring == ActiveDialRing.NONE) return@awaitEachGesture

                        var lastAngle = angleDeg(down.position.x - cx, down.position.y - cy)
                        var dragged = false

                        val finished = drag(down.id) { change ->
                            change.consume()
                            val currentAngle = angleDeg(change.position.x - cx, change.position.y - cy)
                            var deltaDeg = currentAngle - lastAngle
                            if (deltaDeg > 180f) deltaDeg -= 360f
                            if (deltaDeg < -180f) deltaDeg += 360f
                            if (abs(deltaDeg) > 0.35f) dragged = true
                            lastAngle = currentAngle

                            if (ring == ActiveDialRing.HOUR) {
                                // Dragging clockwise (positive delta) shifts items right, revealing lower values
                                val nextVal = hourAnim.value - (deltaDeg / hourStepDeg)
                                scope.launch { hourAnim.snapTo(nextVal) }
                                val snapped = positiveMod(nextVal.roundToInt(), 24)
                                if (snapped != lastHapticHour) {
                                    lastHapticHour = snapped
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onTimeChange(snapped, positiveMod(minuteAnim.value.roundToInt(), 60))
                                }
                            } else {
                                val nextVal = minuteAnim.value - (deltaDeg / minuteStepDeg)
                                scope.launch { minuteAnim.snapTo(nextVal) }
                                val snapped = positiveMod(nextVal.roundToInt(), 60)
                                if (snapped != lastHapticMinute) {
                                    lastHapticMinute = snapped
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onTimeChange(positiveMod(hourAnim.value.roundToInt(), 24), snapped)
                                }
                            }
                        }

                        if (!dragged) {
                            // Tap directly on a curved neighbor number to smoothly spin it to center
                            val tappedFromTop = wrapDeltaDeg(lastAngle - (-90f))
                            if (ring == ActiveDialRing.HOUR) {
                                val steps = (tappedFromTop / hourStepDeg).roundToInt().coerceIn(-3, 3)
                                val target = hourAnim.value.roundToInt() + steps
                                val finalHour = positiveMod(target, 24)
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onTimeChange(finalHour, positiveMod(minuteAnim.value.roundToInt(), 60))
                                scope.launch {
                                    hourAnim.animateTo(
                                        target.toFloat(),
                                        spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow)
                                    )
                                    hourAnim.snapTo(finalHour.toFloat())
                                }
                            } else {
                                val steps = (tappedFromTop / minuteStepDeg).roundToInt().coerceIn(-3, 3)
                                val target = minuteAnim.value.roundToInt() + steps
                                val finalMin = positiveMod(target, 60)
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onTimeChange(positiveMod(hourAnim.value.roundToInt(), 24), finalMin)
                                scope.launch {
                                    minuteAnim.animateTo(
                                        target.toFloat(),
                                        spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow)
                                    )
                                    minuteAnim.snapTo(finalMin.toFloat())
                                }
                            }
                        } else if (finished) {
                            // Smooth spring settle onto nearest integer value
                            if (ring == ActiveDialRing.HOUR) {
                                val target = hourAnim.value.roundToInt()
                                val finalHour = positiveMod(target, 24)
                                onTimeChange(finalHour, positiveMod(minuteAnim.value.roundToInt(), 60))
                                scope.launch {
                                    hourAnim.animateTo(
                                        target.toFloat(),
                                        spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow)
                                    )
                                    hourAnim.snapTo(finalHour.toFloat())
                                }
                            } else {
                                val target = minuteAnim.value.roundToInt()
                                val finalMin = positiveMod(target, 60)
                                onTimeChange(positiveMod(hourAnim.value.roundToInt(), 24), finalMin)
                                scope.launch {
                                    minuteAnim.animateTo(
                                        target.toFloat(),
                                        spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow)
                                    )
                                    minuteAnim.snapTo(finalMin.toFloat())
                                }
                            }
                        }
                    }
                }
        ) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h * 0.90f
            val outerR = minOf(w * 0.44f, h * 0.72f, maxOuterPx)
            val innerR = outerR * 0.56f
            val holeR = outerR * 0.25f

            // Outer donut band (Hours)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        surfaceBandColor.copy(alpha = 0.0f),
                        surfaceBandColor.copy(alpha = 0.65f),
                        surfaceBandColor.copy(alpha = 0.85f),
                        surfaceBandColor.copy(alpha = 0.0f)
                    ),
                    center = Offset(cx, cy),
                    radius = outerR * 1.28f
                ),
                radius = outerR * 1.28f,
                center = Offset(cx, cy)
            )

            // Subtle outer track rim
            drawArc(
                color = FitGreen.copy(alpha = 0.16f),
                startAngle = 190f,
                sweepAngle = 160f,
                useCenter = false,
                topLeft = Offset(cx - outerR * 1.18f, cy - outerR * 1.18f),
                size = androidx.compose.ui.geometry.Size(outerR * 2.36f, outerR * 2.36f),
                style = Stroke(width = 3f, cap = StrokeCap.Round)
            )

            // Inner donut band (Minutes)
            drawCircle(
                color = innerBandColor.copy(alpha = 0.78f),
                radius = innerR * 1.26f,
                center = Offset(cx, cy)
            )
            drawArc(
                color = FitOrange.copy(alpha = 0.20f),
                startAngle = 195f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(cx - innerR * 1.26f, cy - innerR * 1.26f),
                size = androidx.compose.ui.geometry.Size(innerR * 2.52f, innerR * 2.52f),
                style = Stroke(width = 2.5f, cap = StrokeCap.Round)
            )

            // Top center focus pills for active Hour & Minute
            drawCircle(
                color = FitGreen.copy(alpha = 0.18f),
                radius = hourBaseSize * 0.92f,
                center = Offset(cx, cy - outerR)
            )
            drawCircle(
                color = FitGreen.copy(alpha = 0.50f),
                radius = hourBaseSize * 0.92f,
                center = Offset(cx, cy - outerR),
                style = Stroke(width = 2f)
            )
            drawCircle(
                color = FitOrange.copy(alpha = 0.18f),
                radius = minuteBaseSize * 1.02f,
                center = Offset(cx, cy - innerR)
            )
            drawCircle(
                color = FitOrange.copy(alpha = 0.50f),
                radius = minuteBaseSize * 1.02f,
                center = Offset(cx, cy - innerR),
                style = Stroke(width = 1.8f)
            )

            // Draw curved Hours along outer arc
            val hVal = hourAnim.value
            val hBase = hVal.roundToInt()
            drawIntoCanvas { canvas ->
                for (offset in -4..4) {
                    val idx = hBase + offset
                    val delta = idx - hVal
                    val angleD = -90f + delta * hourStepDeg
                    if (abs(delta * hourStepDeg) > 88f) continue

                    val rad = angleD * PI.toFloat() / 180f
                    val tx = cx + outerR * cos(rad)
                    val ty = cy + outerR * sin(rad)
                    val proximity = (1f - (abs(delta) / 4.2f)).coerceIn(0f, 1f)
                    val isCenter = abs(delta) < 0.45f

                    hourPaint.textSize = hourBaseSize * (0.62f + 0.42f * proximity)
                    hourPaint.color = if (isCenter) {
                        FitGreen.copy(alpha = 1f).toArgb()
                    } else {
                        mutedTextColor.copy(alpha = (proximity * proximity * 0.85f).coerceIn(0.08f, 0.85f)).toArgb()
                    }

                    val label = positiveMod(idx, 24).toString().padStart(2, '0')
                    canvas.nativeCanvas.save()
                    canvas.nativeCanvas.translate(tx, ty)
                    canvas.nativeCanvas.rotate(angleD + 90f)
                    val baselineOffset = (hourPaint.descent() + hourPaint.ascent()) / 2f
                    canvas.nativeCanvas.drawText(label, 0f, -baselineOffset, hourPaint)
                    canvas.nativeCanvas.restore()
                }
            }

            // Draw curved Minutes along inner arc
            val mVal = minuteAnim.value
            val mBase = mVal.roundToInt()
            drawIntoCanvas { canvas ->
                for (offset in -4..4) {
                    val idx = mBase + offset
                    val delta = idx - mVal
                    val angleD = -90f + delta * minuteStepDeg
                    if (abs(delta * minuteStepDeg) > 86f) continue

                    val rad = angleD * PI.toFloat() / 180f
                    val tx = cx + innerR * cos(rad)
                    val ty = cy + innerR * sin(rad)
                    val proximity = (1f - (abs(delta) / 4.2f)).coerceIn(0f, 1f)
                    val isCenter = abs(delta) < 0.45f

                    minutePaint.textSize = minuteBaseSize * (0.64f + 0.38f * proximity)
                    minutePaint.color = if (isCenter) {
                        FitOrange.copy(alpha = 1f).toArgb()
                    } else {
                        mutedTextColor.copy(alpha = (proximity * proximity * 0.82f).coerceIn(0.08f, 0.82f)).toArgb()
                    }

                    val label = positiveMod(idx, 60).toString().padStart(2, '0')
                    canvas.nativeCanvas.save()
                    canvas.nativeCanvas.translate(tx, ty)
                    canvas.nativeCanvas.rotate(angleD + 90f)
                    val baselineOffset = (minutePaint.descent() + minutePaint.ascent()) / 2f
                    canvas.nativeCanvas.drawText(label, 0f, -baselineOffset, minutePaint)
                    canvas.nativeCanvas.restore()
                }
            }

            // Center cutout hub matching reference donut silhouette
            drawCircle(color = holeColor, radius = holeR, center = Offset(cx, cy))
            drawCircle(
                color = FitGreen.copy(alpha = 0.14f),
                radius = holeR,
                center = Offset(cx, cy),
                style = Stroke(width = 2f)
            )
        }
    }
}

private fun angleDeg(dx: Float, dy: Float): Float =
    (atan2(dy.toDouble(), dx.toDouble()) * 180.0 / PI).toFloat()

private fun wrapDeltaDeg(delta: Float): Float {
    var d = delta % 360f
    if (d > 180f) d -= 360f
    if (d < -180f) d += 360f
    return d
}

private fun positiveMod(value: Int, mod: Int): Int {
    val r = value % mod
    return if (r < 0) r + mod else r
}
