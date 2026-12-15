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
package com.apps.adrcotfas.goodtime.bl

import co.touchlab.kermit.Logger
import com.apps.adrcotfas.goodtime.data.settings.SettingsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/**
 * Handles restoration of timer state after app termination.
 * Handles device reboot and restores state.
 * An expired timer is restored as-is: whoever comes next (the alarm via
 * [TimerManager.finish] or the foreground monitor's force finish) finishes it
 * and saves the session; discarding it here would lose the session.
 */
class TimerStateRestoration(
    private val settingsRepo: SettingsRepository,
    private val timeProvider: TimeProvider,
    private val log: Logger,
) {
    suspend fun restoreTimerState(updateTimerData: (TimerRuntimeState) -> Unit) {
        val persistedState =
            settingsRepo.settings
                .map { it.persistedTimerState }
                .first() ?: return

        val now = timeProvider.now()
        val elapsedRealtime = timeProvider.elapsedRealtime()

        log.i { "Attempting to restore timer state: $persistedState" }

        val runtime = persistedState.toRuntimeState()
        val savedUptime = persistedState.savedAtWallClock + runtime.endTime - persistedState.endTimeWallClock
        val currentBoot = timeProvider.bootCount
        val rebooted = if (currentBoot != null && persistedState.bootCount != null) {
            currentBoot != persistedState.bootCount
        } else {
            // Older backups have no boot counter. Their save time can also predate this boot.
            elapsedRealtime < savedUptime || persistedState.savedAtWallClock < now - elapsedRealtime
        }
        if (!rebooted) {
            updateTimerData(runtime)
            return
        }

        // Translate all markers together so both active time and completed pauses
        // are conserved. A paused round also accrues the time since its pause.
        val sinceSave = (now - persistedState.savedAtWallClock).coerceAtLeast(0)
        val shift = elapsedRealtime - savedUptime - sinceSave
        updateTimerData(
            runtime.copy(
                originalStartTime = runtime.roundId,
                startTime = runtime.startTime + shift,
                endTime = runtime.endTime + shift,
                lastStartTime = runtime.lastStartTime + shift,
                lastPauseTime = if (runtime.state.isPaused) runtime.lastPauseTime + shift else 0,
            ),
        )
        log.i { "Timer restored across device reboot (${runtime.state})" }
    }
}
