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

import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset

@Stable
class DialControlState<T>(
    private val threshold: Float,
    private val direction: (Offset) -> T,
    private val onSelected: (T) -> Unit,
) {
    private var disabledOptions by mutableStateOf(emptyList<T>())
    var isPressed by mutableStateOf(false)
        private set
    private var drag by mutableStateOf<Offset?>(null)
    val isDragging get() = drag != null
    val selectedOption: T? by derivedStateOf {
        drag?.takeIf { it.getDistance() >= threshold }?.let(direction)?.takeUnless(::isDisabled)
    }

    fun updateEnabledOptions(options: List<T>) { disabledOptions = options }
    fun isDisabled(option: T) = option in disabledOptions
    fun onDown() { isPressed = true }
    fun onDrag(offset: Offset) { drag = offset }

    fun onRelease(commit: Boolean) {
        val action = selectedOption
        drag = null
        isPressed = false
        if (commit && action != null) onSelected(action)
    }
}
