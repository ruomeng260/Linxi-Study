/**
 *     Goodtime Productivity
 *     Copyright (C) 2025 Adrian Cotfas
 *
 *     This program is free software: you can redistribute it and/or modify
 *     it under the terms of the GNU General Public License as published by
 *     the Free Software Foundation, either version 3 of the License, or
 *     (at your option) any later version.
 *
 *     This program is distributed in the hope that it will be useful,
 *     but WITHOUT ANY WARRANTY; without even the implied warranty of
 *     MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *     GNU General Public License for more details.
 *
 *     You should have received a copy of the GNU General Public License
 *     along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package com.apps.adrcotfas.goodtime.main

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shadow
import goodtime_productivity.shared.generated.resources.nunito
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.apps.adrcotfas.goodtime.bl.DomainLabel
import com.apps.adrcotfas.goodtime.bl.TimeUtils.formatMilliseconds
import com.apps.adrcotfas.goodtime.bl.TimerType
import com.apps.adrcotfas.goodtime.common.formatOverview
import com.apps.adrcotfas.goodtime.data.model.duration
import com.apps.adrcotfas.goodtime.data.settings.TimerStyleData
import com.apps.adrcotfas.goodtime.main.dialcontrol.DialControlState
import com.apps.adrcotfas.goodtime.main.dialcontrol.DialRegion
import com.apps.adrcotfas.goodtime.study.StudyAccent
import com.apps.adrcotfas.goodtime.study.StudyDailyQuote
import com.apps.adrcotfas.goodtime.study.StudyInk
import com.apps.adrcotfas.goodtime.ui.ApplicationTheme
import com.apps.adrcotfas.goodtime.ui.breakColor
import com.apps.adrcotfas.goodtime.ui.getLabelColor
import com.apps.adrcotfas.goodtime.ui.hideUnless
import com.apps.adrcotfas.goodtime.ui.timerFontRobotoMap
import com.apps.adrcotfas.goodtime.ui.timerFontWith
import goodtime_productivity.shared.generated.resources.Res
import goodtime_productivity.shared.generated.resources.ic_break
import goodtime_productivity.shared.generated.resources.ic_status_goodtime
import goodtime_productivity.shared.generated.resources.labels_break_budget
import goodtime_productivity.shared.generated.resources.open_sans
import goodtime_productivity.shared.generated.resources.stats_break
import goodtime_productivity.shared.generated.resources.stats_focus
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration.Companion.minutes

@Composable
fun MainTimerView(
    modifier: Modifier,
    gestureModifier: Modifier,
    state: DialControlState<DialRegion>? = null,
    timerUiState: TimerUiState,
    displayTime: () -> Long,
    timerStyle: TimerStyleData,
    domainLabel: DomainLabel,
    onStart: () -> Unit,
    onToggle: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    onBreakBudgetClick: (() -> Unit)? = null,
    showPrimaryAction: Boolean = false,
    useSceneContrast: Boolean = false,
    progressTime: () -> Long = displayTime,
    onAddOneMinute: (() -> Unit)? = null,
) {
    val label = domainLabel.label
    val labelColorIndex = label.colorIndex
    val labelColor = if (useSceneContrast) Color(0xFFF7F4ED) else MaterialTheme.getLabelColor(labelColorIndex)
    val breakColor = if (useSceneContrast) Color(0xFFF3DFC1) else MaterialTheme.breakColor()
    val isBreak = timerUiState.timerType != TimerType.FOCUS

    val isCountdown = domainLabel.profile.isCountdown
    val quietFocus = showPrimaryAction && timerUiState.isActive && !timerUiState.isPaused && !isBreak
    val ringColor = if (isBreak) Color(0xFF80ABB5) else Color(0xFFD2A16F)

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        CurrentStatusSection(
            Modifier.hideUnless(timerUiState.isActive),
            color = labelColor,
            isBreak = isBreak,
            isActive = timerUiState.isActive,
            isPaused = timerUiState.isPaused,
            isCountdown = isCountdown,
            streak = timerUiState.longBreakData.streak,
            sessionsBeforeLongBreak = timerUiState.sessionsBeforeLongBreak,
            breakBudget = timerUiState.breakBudgetMinutes,
            showStatus = timerStyle.showStatus && !showPrimaryAction,
            showStreak = timerStyle.showStreak,
            showBreakBudget = timerStyle.showBreakBudget && domainLabel.profile.isBreakEnabled && !timerUiState.isBreak,
            onBreakBudgetClick = onBreakBudgetClick,
        )

        val duration = if (timerUiState.isActive || (isBreak && !isCountdown)) {
            timerUiState.endTime - timerUiState.sessionStartTime - timerUiState.timeSpentPaused
        } else {
            domainLabel.profile.duration(timerUiState.timerType).minutes.inWholeMilliseconds
        }
        TimerTextView(
            showRing = showPrimaryAction,
            dialStatus = timerStyle.showStatus,
            paused = timerUiState.isPaused,
            ringColor = ringColor,
            isBreak = isBreak,
            isRunning = timerUiState.isActive && !timerUiState.isPaused && !timerUiState.isFinished,
            remainingFraction = if ((isCountdown || isBreak) && duration > 0L) {
                { (progressTime().toFloat() / duration).coerceIn(0f, 1f) }
            } else null,
            modifier = gestureModifier,
            state = state,
            timerStyle = timerStyle,
            millis = displayTime,
            color = when {
                showPrimaryAction && isBreak -> Color(0xFFE4EAE9)
                showPrimaryAction -> Color(0xFFF0E2CD)
                isBreak -> breakColor
                else -> labelColor
            },
            onClick = {
                onToggle?.let {
                    if (!timerUiState.isActive) {
                        onStart()
                    } else {
                        onToggle()
                    }
                }
            },
            onLongClick = onLongClick,
        )
        if (showPrimaryAction) StudyDailyQuote()

        if (showPrimaryAction && !timerUiState.isFinished) {
            Row(
                modifier = Modifier.padding(top = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilledTonalButton(
                    modifier = Modifier.widthIn(min = 132.dp).height(46.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = if (quietFocus) StudyInk.copy(alpha = 0.52f) else StudyAccent,
                        contentColor = if (quietFocus) StudyAccent else StudyInk,
                    ),
                    onClick = { if (timerUiState.isActive) onToggle?.invoke() else onStart() },
                ) {
                    Text(
                        when {
                            timerUiState.isPaused -> "继续计时"
                            timerUiState.isActive -> "暂停计时"
                            isBreak -> "开始休息"
                            else -> "开始专注"
                        },
                    )
                }
                if (timerUiState.isActive && isCountdown && onAddOneMinute != null) {
                    TextButton(
                        onClick = onAddOneMinute,
                        colors = ButtonDefaults.textButtonColors(containerColor = Color(0x99202A33), contentColor = StudyAccent),
                    ) {
                        Text("加 1 分钟")
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(statusStripHeight()))
    }
}

/**
 * The sizes below are derived from the text they have to contain and are only ever *added* to,
 * never subtracted from a parent height. Deriving them the other way around
 * (chip height minus padding) leaves the content less room than a line of text at small system
 * font scales, which clips the break budget text - see `adb shell settings put system font_scale 0.7`.
 */
@Composable
private fun statusIconSize(): Dp = with(LocalDensity.current) {
    MaterialTheme.typography.labelLarge.lineHeight
        .toDp() * 0.9f
}

/** Same for all indicators, so they line up. */
@Composable
private fun statusChipHeight(): Dp = statusIconSize() + 10.dp

@Composable
private fun statusStripHeight(): Dp = statusChipHeight() + 10.dp

@Composable
fun CurrentStatusSection(
    modifier: Modifier = Modifier,
    color: Color,
    isBreak: Boolean,
    isActive: Boolean,
    isPaused: Boolean,
    isCountdown: Boolean,
    streak: Int,
    sessionsBeforeLongBreak: Int,
    breakBudget: Long,
    showStatus: Boolean,
    showStreak: Boolean,
    showBreakBudget: Boolean,
    onBreakBudgetClick: (() -> Unit)? = null,
) {
    val statusColor = color.copy(alpha = 0.75f)
    val statusBackgroundColor = color.copy(alpha = 0.15f)

    Row(
        modifier =
        modifier
            .fillMaxWidth()
            .height(statusStripHeight())
            .hideUnless(isActive),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        StatusIndicator(
            showStatus = showStatus,
            isPaused = isPaused,
            isBreak = isBreak,
        )
        StreakIndicator(
            showStreak = showStreak && isCountdown,
            isBreak = isBreak,
            streak = streak,
            sessionsBeforeLongBreak = sessionsBeforeLongBreak,
            color = statusColor,
            backgroundColor = statusBackgroundColor,
        )
        BreakBudgetIndicator(
            showBreakBudget = showBreakBudget && !isCountdown,
            breakBudget = breakBudget,
            onClick = onBreakBudgetClick,
        )
    }
}

@Composable
private fun DialCaption(
    isBreak: Boolean, paused: Boolean, running: Boolean, compact: Boolean,
    phase: androidx.compose.runtime.State<Float>?, modifier: Modifier,
) {
    val (label, english) = when {
        paused && isBreak -> "休息暂停" to "Paused"
        paused -> "专注暂停" to "Paused"
        isBreak -> "休息中" to "Rest"
        running -> "专注中" to "Focus"
        else -> "准备专注" to "Ready"
    }
    val tint = if (isBreak) Color(0xFFCCF6EF) else Color(0xFFFFE6BD)
    val shine = if (phase == null) Modifier else Modifier
        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            // Follow the sparkle as it reaches the bottom of the dial. Only the glyphs catch light.
            val progress = (phase.value - .68f) / .28f
            if (progress in 0f..1f) {
                val x = size.width * (progress * 1.8f - .4f)
                drawRect(
                    Brush.linearGradient(
                        listOf(Color.Transparent, Color.White, Color.Transparent),
                        Offset(x - size.width * .32f, 0f), Offset(x + size.width * .32f, size.height * .22f),
                    ),
                    blendMode = BlendMode.SrcAtop,
                )
            }
        }
    val latin = timerFontWith(Res.font.nunito, 650)
    val scale = with(LocalDensity.current) { (if (compact) 11.dp else 15.dp).toSp() }
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        StudyPhaseIcon(isBreak, paused, tint, Modifier.size(if (compact) 14.dp else 19.dp), phase)
        Text(
            buildAnnotatedString {
                append(label)
                withStyle(SpanStyle(
                    fontFamily = latin, fontSize = scale * .93f, letterSpacing = .3.sp,
                    color = if (isBreak) Color(0xFFA9E6E7) else Color(0xFFFFCE92),
                )) { append("  $english") }
            },
            modifier = shine, color = tint, maxLines = 1, softWrap = false,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = scale, fontWeight = FontWeight.SemiBold, lineHeight = scale * 1.35f,
                letterSpacing = if (compact) .3.sp else .9.sp,
                shadow = Shadow(Color(0x801C1729), Offset(0f, 1f), 4f),
            ),
        )
    }
}

@Composable
private fun StudyPhaseIcon(
    isBreak: Boolean,
    paused: Boolean,
    tint: Color,
    modifier: Modifier,
    phase: androidx.compose.runtime.State<Float>? = null,
) {
    Canvas(modifier) {
        val unit = size.minDimension / 24f
        fun pt(x: Float, y: Float) = Offset(x * unit, y * unit)
        fun sparkle(x: Float, y: Float, r: Float, color: Color) {
            val star = Path().apply {
                moveTo(x * unit, (y - r) * unit)
                quadraticTo((x + .15f * r) * unit, (y - .15f * r) * unit, (x + r) * unit, y * unit)
                quadraticTo((x + .15f * r) * unit, (y + .15f * r) * unit, x * unit, (y + r) * unit)
                quadraticTo((x - .15f * r) * unit, (y + .15f * r) * unit, (x - r) * unit, y * unit)
                quadraticTo((x - .15f * r) * unit, (y - .15f * r) * unit, x * unit, (y - r) * unit)
                close()
            }
            drawPath(star, color)
        }
        // The ring's brightest point begins at .505 turns and reaches six o'clock at .745.
        val glow = phase?.let {
            val angle = (it.value - .745f) * 2f * kotlin.math.PI.toFloat()
            val pulse = (.5f + .5f * kotlin.math.cos(angle))
            pulse * pulse * pulse * pulse * pulse * pulse
        } ?: 0f
        val highlight = androidx.compose.ui.graphics.lerp(tint, Color.White, .94f * glow)
        if (glow > .01f) {
            drawCircle(
                androidx.compose.ui.graphics.Brush.radialGradient(
                    listOf(tint.copy(alpha = .72f * glow), Color.Transparent),
                    center = center, radius = 16f * unit,
                ),
                radius = 16f * unit,
            )
        }
        when {
            paused -> {
                drawCircle(tint.copy(alpha = .18f), 11f * unit)
                for (x in listOf(9f, 15f)) {
                    drawLine(tint, pt(x, 7.5f), pt(x, 16.5f), 3.2f * unit, androidx.compose.ui.graphics.StrokeCap.Round)
                }
            }
            isBreak -> {
                val moon = Path().apply {
                    moveTo(11f * unit, 2f * unit)
                    cubicTo(-3f * unit, 5f * unit, .5f * unit, 24f * unit, 14f * unit, 21.5f * unit)
                    quadraticTo(20f * unit, 20f * unit, 22f * unit, 14.5f * unit)
                    cubicTo(13f * unit, 18f * unit, 6f * unit, 10f * unit, 11f * unit, 2f * unit)
                    close()
                }
                drawPath(moon, highlight)
                sparkle(17f, 7f, 4f + 2.5f * glow, androidx.compose.ui.graphics.lerp(Color(0xFFFFE6AE), Color.White, glow))
                drawCircle(Color.White, unit, pt(22f, 11f))
            }
            else -> {
                drawCircle(Color(0xFFF5BD74), 8.6f * unit, style = Stroke(1.65f * unit))
                sparkle(12f, 12f, 10f + 3f * glow, highlight)
                drawCircle(Color(0xFFFFF5D4), (1.4f + glow) * unit)
            }
        }
    }
}

@Composable
fun StatusIndicator(
    showStatus: Boolean,
    isPaused: Boolean,
    isBreak: Boolean,
) {
    val accent = if (isBreak) Color(0xFFB8D9C6) else Color(0xFFFFDEAA)
    AnimatedVisibility(
        showStatus,
        enter = fadeIn() + expandHorizontally(),
        exit = fadeOut() + shrinkHorizontally(),
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 4.dp)
                .clip(androidx.compose.foundation.shape.CircleShape)
                .background(Color(0xCC262323))
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            StudyPhaseIcon(isBreak, isPaused, accent, Modifier.size(17.dp))
            Text(
                text = if (isPaused) "已暂停" else if (isBreak) "休息" else "学习",
                color = accent,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun StreakIndicator(
    showStreak: Boolean,
    isBreak: Boolean,
    streak: Int,
    sessionsBeforeLongBreak: Int,
    color: Color,
    backgroundColor: Color,
) {
    if (sessionsBeforeLongBreak >= 2) {
        AnimatedVisibility(
            showStreak,
            enter = fadeIn() + expandHorizontally(),
            exit = fadeOut() + shrinkHorizontally(),
        ) {
            Box(
                modifier =
                Modifier
                    .padding(horizontal = 4.dp)
                    .size(statusChipHeight())
                    .clip(MaterialTheme.shapes.small)
                    .background(backgroundColor),
            ) {
                val numerator =
                    (streak % sessionsBeforeLongBreak).run {
                        plus(
                            if (!isBreak) {
                                1
                            } else if (this == 0 && streak != 0) {
                                sessionsBeforeLongBreak
                            } else {
                                0
                            },
                        )
                    }
                FractionText(
                    modifier = Modifier.align(Alignment.Center),
                    numerator = numerator,
                    denominator = sessionsBeforeLongBreak,
                    color = color,
                )
            }
        }
    }
}

@Composable
fun BreakBudgetIndicator(
    showBreakBudget: Boolean,
    breakBudget: Long,
    onClick: (() -> Unit)? = null,
) {
    val color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f)
    val backgroundColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.1f)

    AnimatedVisibility(
        showBreakBudget,
        enter = fadeIn() + expandHorizontally(),
        exit = fadeOut() + shrinkHorizontally(),
    ) {
        val iconSize =
            with(LocalDensity.current) {
                MaterialTheme.typography.labelSmall.lineHeight
                    .toDp()
            }
        Box(
            modifier =
            Modifier
                .padding(horizontal = 4.dp)
                .height(statusChipHeight())
                .clip(MaterialTheme.shapes.small)
                .background(backgroundColor)
                .then(onClick?.let { Modifier.clickable(onClick = it) } ?: Modifier)
                .padding(horizontal = 6.dp),
        ) {
            Row(
                modifier = Modifier.align(Alignment.Center),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    modifier = Modifier.size(iconSize),
                    colorFilter = ColorFilter.tint(color),
                    painter = painterResource(Res.drawable.ic_break),
                    contentDescription = stringResource(Res.string.labels_break_budget),
                )
                Text(
                    modifier = Modifier.padding(horizontal = 4.dp),
                    text = breakBudget.minutes.formatOverview(),
                    style =
                    MaterialTheme.typography.labelSmall.copy(
                        color = color,
                    ),
                )
            }
        }
    }
}

private const val SUPERSCRIPTS = "⁰¹²³⁴⁵⁶⁷⁸"
private const val SUBSCRIPTS = "₀₁₂₃₄₅₆₇₈"

@Composable
fun FractionText(
    modifier: Modifier,
    numerator: Int,
    denominator: Int,
    color: Color,
) {
    val baseStyle =
        MaterialTheme.typography.labelLarge
            .copy(
                fontWeight = FontWeight.Bold,
                color = color,
                letterSpacing = TextUnit(0.0f, TextUnitType.Sp),
            ).toSpanStyle()

    val annotatedString =
        buildAnnotatedString {
            withStyle(baseStyle.copy(letterSpacing = TextUnit(-0.1f, TextUnitType.Em))) {
                append(SUPERSCRIPTS[numerator])
            }
            withStyle(baseStyle) {
                append("⁄")
            }
            withStyle(baseStyle.copy(letterSpacing = TextUnit(-0.3f, TextUnitType.Em))) {
                append(SUBSCRIPTS[denominator])
            }
        }

    Text(
        modifier = modifier.then(Modifier.padding(end = 1.dp)),
        text = annotatedString,
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TimerTextView(
    modifier: Modifier,
    state: DialControlState<DialRegion>? = null,
    millis: () -> Long,
    color: Color,
    timerStyle: TimerStyleData,
    showRing: Boolean = false,
    ringColor: Color = StudyAccent,
    isBreak: Boolean = false,
    isRunning: Boolean = false,
    dialStatus: Boolean = false,
    paused: Boolean = false,
    remainingFraction: (() -> Float)? = null,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
) {
    val fontMap = timerFontRobotoMap()
    val scale by animateFloatAsState(
        targetValue = if (state?.isPressed == true) 0.96f else 1f,
        animationSpec = tween(durationMillis = 100),
        label = "timer scale",
    )

    val clickableModifier =
        onClick?.let {
            Modifier.combinedClickable(
                indication = null,
                interactionSource = null,
                onClick = onClick,
                onLongClick = onLongClick,
            )
        } ?: Modifier
    val text = millis().formatMilliseconds(timerStyle.minutesOnly)
    BoxWithConstraints(modifier = modifier) {
        val measurer = rememberTextMeasurer()
        val density = LocalDensity.current
        val preferredSize = timerStyle.inUseFontSize().takeIf { it > 0f } ?: 6f
        val style = TextStyle(
            fontFeatureSettings = if (showRing) "tnum" else null,
            fontSize = if (showRing) 100.sp else preferredSize.em,
            fontFamily = if (showRing) timerFontWith(Res.font.open_sans, 440) else fontMap[timerStyle.fontWeight],
            fontWeight = if (showRing) FontWeight(440) else null,
            letterSpacing = if (showRing) (-0.025).em else TextUnit.Unspecified,
            color = color,
            shadow = if (showRing) with(density) {
                Shadow(Color(0x870F1117), Offset(0f, 0.75.dp.toPx()), 4.dp.toPx())
            } else null,
        )
        val diameter = minOf(maxWidth, maxHeight * 0.56f, 284.dp)
        val fontSize = if (showRing) {
            // Use explicit units and the ring geometry, independent of persisted screen-size calibration.
            val sample = if (text.length > 5) text.map { if (it.isDigit()) '8' else it }.joinToString("") else "88:88"
            val sampleWidth = measurer.measure(sample, style, maxLines = 1).size.width.coerceAtLeast(1)
            val maxSize = timerStyle.maxSize
            val preferenceScale = if (maxSize > 0f && timerStyle.fontSize > 0f) {
                (preferredSize / maxSize).coerceIn(0.65f, 1f)
            } else 0.9f
            val targetWidth = with(density) { diameter.toPx() } * (0.79f * preferenceScale)
            (100f * targetWidth / sampleWidth).sp
        } else {
            val referenceWidth = measurer.measure("88:88", style, maxLines = 1).size.width
            val availableWidth = with(density) { maxWidth.toPx() }
            val widthScale = (availableWidth * 0.88f / referenceWidth.coerceAtLeast(1)).coerceAtMost(1f)
            preferredSize.em * widthScale * (5f / maxOf(text.length, 5))
        }
        Box(
            modifier = if (showRing) Modifier.size(diameter) else Modifier,
            contentAlignment = Alignment.Center,
        ) {
            if (showRing && diameter > 8.dp) {
                val fraction = remainingFraction?.invoke()
                val phase = rememberClockPhase((isRunning || dialStatus) && !paused, isBreak)
                StudyClockRing(Modifier.matchParentSize(), ringColor, isBreak, phase, fraction, remainingFraction)
                if (dialStatus && diameter >= 164.dp) {
                    DialCaption(
                        isBreak, paused, isRunning, diameter < 210.dp, phase,
                        Modifier.align(Alignment.BottomCenter).padding(bottom = diameter * .221f),
                    )
                }
            }
            Text(
                modifier = Modifier
                    .graphicsLayer {
                        if (showRing && dialStatus && diameter >= 164.dp) translationY = -diameter.toPx() * .048f
                        scaleX = scale
                        scaleY = scale
                    }
                    .then(clickableModifier),
                text = text,
                style = style.copy(fontSize = fontSize),
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

/** Status and break budget indicators, the combination used in flow mode. */
@Composable
private fun StatusAndBreakBudget(breakBudget: Long = 30) {
    CurrentStatusSection(
        color = MaterialTheme.getLabelColor(13),
        isBreak = false,
        isActive = true,
        isPaused = false,
        isCountdown = false,
        streak = 2,
        sessionsBeforeLongBreak = 3,
        breakBudget = breakBudget,
        showStatus = true,
        showStreak = true,
        showBreakBudget = true,
    )
}

@Preview
@Composable
fun CurrentStatusSectionPreview() {
    ApplicationTheme {
        StatusAndBreakBudget()
    }
}

/**
 * Both indicators must stay the same height and the break budget text must stay unclipped at
 * every font scale - it used to be cut in half below 1.0.
 */
@Preview
@Composable
fun CurrentStatusSectionFontScalesPreview() {
    ApplicationTheme {
        Column(modifier = Modifier.background(MaterialTheme.colorScheme.background)) {
            listOf(0.7f, 0.85f, 1f, 1.3f).forEach { fontScale ->
                CompositionLocalProvider(
                    LocalDensity provides
                        Density(density = LocalDensity.current.density, fontScale = fontScale),
                ) {
                    StatusAndBreakBudget(breakBudget = 9)
                }
            }
        }
    }
}
