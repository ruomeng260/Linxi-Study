package com.apps.adrcotfas.goodtime.main

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.apps.adrcotfas.goodtime.study.studyClockMotionEnabled

@Composable
internal fun rememberClockPhase(isRunning: Boolean, isBreak: Boolean): androidx.compose.runtime.State<Float>? {
    val motionEnabled = studyClockMotionEnabled()
    return if (isRunning && motionEnabled) {
        rememberInfiniteTransition(label = "clock motion").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(if (isBreak) 8_400 else 6_200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "clock motion phase",
        )
    } else null
}

@Composable
internal fun StudyClockRing(
    modifier: Modifier,
    accent: Color,
    isBreak: Boolean,
    phase: androidx.compose.runtime.State<Float>?,
    tickFraction: Float?,
    remainingFraction: (() -> Float)?,
) {
    val isCountUp = remainingFraction == null
    Box(modifier.drawWithCache {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension * .446f
        val width = (radius * .101f).coerceAtMost(14.dp.toPx())
        val origin = center - Offset(radius, radius)
        val bounds = Size(radius * 2, radius * 2)
        val stroke = Stroke(width, cap = StrokeCap.Round)
        val haloStroke = Stroke(width * 1.65f, cap = StrokeCap.Round)
        val light = if (isBreak) Color(0xFFDBF5F1) else Color(0xFFFFEBC7)
        val shade = if (isBreak) Color(0xFF7296BB) else Color(0xFFC78061)
        val face = Brush.radialGradient(
            0f to Color(0x60202C3D), .81f to Color(0x50142132), 1f to accent.copy(alpha = .16f),
            center = center, radius = radius,
        )
        val band = Brush.sweepGradient(
            0f to accent, .23f to shade, .49f to accent, .72f to light, 1f to accent, center = center,
        )
        val glint = Brush.sweepGradient(
            0f to Color.Transparent, .23f to Color.Transparent, .44f to light.copy(alpha = .28f),
            .505f to Color.White.copy(alpha = .9f), .53f to light.copy(alpha = .32f),
            .59f to Color.Transparent, 1f to Color.Transparent, center = center,
        )
        val bead = Brush.radialGradient(listOf(light.copy(alpha = .50f), Color.Transparent),
            center = Offset(center.x, center.y - radius), radius = width * 2.4f)
        onDrawBehind {
            val cycle = phase?.value ?: 0f
            val fraction = if (phase != null) remainingFraction?.invoke() else tickFraction
            val sweep = (fraction ?: 1f).coerceIn(0f, 1f) * 360f
            drawCircle(face, radius)
            drawCircle(light.copy(alpha = .13f), radius, style = stroke)
            if (sweep > 0f) {
                drawArc(accent.copy(alpha = .10f), -90f, sweep, false, origin, bounds, style = haloStroke)
                drawArc(band, -90f, sweep, false, origin, bounds, style = stroke)
                if (phase != null) {
                    val spin = cycle * 360f
                    // Counter-rotate the arc so only its light moves, never the timer endpoint.
                    rotate(spin) {
                        drawArc(glint, -90f - spin, sweep, false, origin, bounds, style = stroke)
                    }
                }
                if (!isCountUp && sweep < 359.9f) {
                    rotate(sweep) {
                        val tip = Offset(center.x, center.y - radius)
                        drawCircle(bead, width * 2.4f, tip)
                        drawCircle(light, width * .48f, tip)
                        drawCircle(Color.White, width * .24f, tip)
                    }
                }
            }
        }
    })
}
