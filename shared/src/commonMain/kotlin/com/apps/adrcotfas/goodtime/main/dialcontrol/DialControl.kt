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

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp

enum class DialRegion { TOP, RIGHT, BOTTOM, LEFT }

@Composable
fun DialControl(state: DialControlState<DialRegion>, modifier: Modifier = Modifier, switchLabel: String = "切换") {
    val haptic = LocalHapticFeedback.current
    val selected = state.selectedOption
    LaunchedEffect(selected) {
        if (selected != null) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }
    AnimatedVisibility(
        visible = state.isDragging,
        enter = fadeIn() + slideInVertically { it / 5 },
        exit = fadeOut() + slideOutVertically { it / 6 },
        modifier = modifier,
    ) {
        Surface(
            modifier = Modifier.padding(12.dp).widthIn(max = 336.dp).fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            border = BorderStroke(1.dp, Color(0x42F7DDB9)),
            color = Color(0xF51A2533),
            shadowElevation = 12.dp,
        ) {
            Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (!state.isDisabled(DialRegion.TOP)) {
                        DialControlButton("↑", "加 1 分钟", selected == DialRegion.TOP, Modifier.weight(1f))
                    }
                    if (!state.isDisabled(DialRegion.RIGHT)) {
                        DialControlButton("←  →", switchLabel, selected == DialRegion.LEFT || selected == DialRegion.RIGHT, Modifier.weight(1f))
                    }
                    DialControlButton("↓", "结束", selected == DialRegion.BOTTOM, Modifier.weight(1f), destructive = true)
                }
                Text(
                    when (selected) {
                        null -> "向箭头方向滑动 · 松开取消"
                        DialRegion.BOTTOM -> "松开结束计时 · 滑回原处取消"
                        else -> "松开确认 · 滑回原处取消"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFFE0DCD7),
                )
            }
        }
    }
}
