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

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

@Composable
internal fun DialControlButton(
    direction: String,
    label: String,
    selected: Boolean,
    modifier: Modifier,
    destructive: Boolean = false,
) {
    val highlight = if (destructive) Color(0xFFF7B6A4) else Color(0xFFF9DEB2)
    val surface by animateColorAsState(if (selected) highlight else Color(0x14FFFFFF), tween(130))
    val ink by animateColorAsState(if (selected) Color(0xFF29221F) else highlight, tween(130))
    val scale by animateFloatAsState(if (selected) 1f else .94f, tween(140))
    Column(
        modifier.graphicsLayer { scaleX = scale; scaleY = scale }
            .background(surface, RoundedCornerShape(18.dp)).padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(direction, color = ink, style = MaterialTheme.typography.titleLarge)
        Text(label, color = ink, style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }
}
