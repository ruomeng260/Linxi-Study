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
package com.apps.adrcotfas.goodtime.study

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp

@Composable
internal actual fun StudyCompanionOverlay(
    modifier: Modifier,
    bottomPadding: Dp,
    isTimerActive: Boolean,
    isFocusing: Boolean,
    isResting: Boolean,
    isRestRunning: Boolean,
    onSwitchPeriod: (() -> Unit)?,
    sessionsToday: Int,
    showCompletion: Boolean,
    showSettings: Boolean,
    onShowSettingsChange: (Boolean) -> Unit,
    onTimerSettings: () -> Unit,
    onSoundSettings: () -> Unit,
    onTools: (StudyTool) -> Unit,
) = Unit

@Composable
internal actual fun StudySettingsEditor(content: @Composable () -> Unit) = content()

@Composable
actual fun StudySceneBackground(modifier: Modifier, isTimerActive: Boolean) = Unit

@Composable
actual fun StudyDailyQuote() = Unit

@Composable
internal actual fun studyClockMotionEnabled() = true

@Composable
internal actual fun StudyAutoCompletionQuote() = Unit

@Composable
internal actual fun StudyFinishTheme(isBreak: Boolean, content: @Composable () -> Unit) = content()

@Composable
internal actual fun StudyCompletionHeader(title: String, sessionStartTime: Long, isBreak: Boolean, duration: String, label: String) {
    androidx.compose.material3.Text(title, style = androidx.compose.material3.MaterialTheme.typography.titleLarge)
}
