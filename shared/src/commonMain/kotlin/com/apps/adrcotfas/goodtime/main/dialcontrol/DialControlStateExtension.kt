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
package com.apps.adrcotfas.goodtime.main.dialcontrol

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.apps.adrcotfas.goodtime.bl.isFocus
import com.apps.adrcotfas.goodtime.main.TimerUiState
import kotlin.math.abs

@Composable
fun rememberCustomDialControlState(
    onSkip: () -> Unit,
    onTop: () -> Unit,
    onBottom: () -> Unit,
): DialControlState<DialRegion> {
    val threshold = with(LocalDensity.current) { 40.dp.toPx() }
    return remember(threshold, onSkip, onTop, onBottom) {
        DialControlState(
            threshold = threshold,
            direction = {
                if (abs(it.x) > abs(it.y)) {
                    if (it.x > 0) DialRegion.RIGHT else DialRegion.LEFT
                } else if (it.y > 0) DialRegion.BOTTOM else DialRegion.TOP
            },
            onSelected = {
                when (it) {
                    DialRegion.LEFT, DialRegion.RIGHT -> onSkip()
                    DialRegion.TOP -> onTop()
                    DialRegion.BOTTOM -> onBottom()
                }
            },
        )
    }
}

fun DialControlState<DialRegion>.updateEnabledOptions(timerUiState: TimerUiState) {
    val label = timerUiState.label
    val thereIsNoBreakBudget =
        timerUiState.breakBudgetMinutes == 0L
    val isCountUp = !label.profile.isCountdown
    val isCountUpWithoutBreaks = isCountUp && !label.profile.isBreakEnabled

    val showSkip =
        (isCountUp && thereIsNoBreakBudget && timerUiState.timerType.isFocus) ||
            isCountUpWithoutBreaks

    val disabledOptions =
        buildList {
            if (isCountUp) {
                add(DialRegion.TOP)
            }
            if (showSkip) {
                add(DialRegion.RIGHT)
                add(DialRegion.LEFT)
            }
        }
    updateEnabledOptions(disabledOptions)
}
