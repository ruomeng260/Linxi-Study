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
package com.apps.adrcotfas.goodtime.settings.timerstyle

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.apps.adrcotfas.goodtime.common.screenHeight
import com.apps.adrcotfas.goodtime.common.screenWidth
import com.apps.adrcotfas.goodtime.main.TimerViewModel
import com.apps.adrcotfas.goodtime.ui.timerTextRobotoStyle
import kotlin.math.abs
import kotlin.math.floor

@Composable
fun InitTimerStyle(viewModel: TimerViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    if (uiState.isLoading) return

    val timerStyle = uiState.timerStyle

    // Use the short side so rotating or reopening in another orientation keeps the same scale.
    val sizingWidth = minOf(screenWidth(), screenHeight())
    if (sizingWidth.value > 0f &&
        (timerStyle.fontSize == 0f || abs(sizingWidth.value - timerStyle.currentScreenWidth) > 64)
    ) {
        val timerTextSize = findMaxFontSize(timerTextRobotoStyle(), sizingWidth * 0.75f)
        LaunchedEffect(timerTextSize, sizingWidth) {
            viewModel.initTimerStyle(
                maxSize = timerTextSize,
                screenWidth = sizingWidth.value,
            )
        }
    }
}

@Composable
private fun findMaxFontSize(
    style: TextStyle,
    containerWidth: Dp,
): Float {
    var currentFontSize = style.fontSize
    var textWidth = measureTextWidth(style.copy(fontSize = currentFontSize))
    while (textWidth > containerWidth) {
        currentFontSize *= 0.95f
        textWidth = measureTextWidth(style.copy(fontSize = currentFontSize))
    }
    return floor(currentFontSize.value)
}

@Composable
private fun measureTextWidth(style: TextStyle): Dp {
    val text = "90:00"
    val textMeasurer = rememberTextMeasurer()
    val widthInPixels = textMeasurer.measure(text, style).size.width
    return with(LocalDensity.current) { widthInPixels.toDp() }
}
