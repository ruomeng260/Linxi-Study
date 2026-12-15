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
import com.apps.adrcotfas.goodtime.data.local.LocalDataRepository
import com.apps.adrcotfas.goodtime.data.model.Session
import com.apps.adrcotfas.goodtime.data.settings.SettingsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class FinishedSessionsHandler(
    private val coroutineScope: CoroutineScope,
    private val repo: LocalDataRepository,
    private val settingsRepo: SettingsRepository,
    private val log: Logger,
) {
    private val writes = Mutex()
    private var finishedId: Long? = null

    // Enqueue before returning to the UI. A "next" tap can start another round
    // immediately after submitting edits, even while the insert is still pending.
    private fun enqueue(block: suspend () -> Unit) {
        coroutineScope.launch(start = CoroutineStart.UNDISPATCHED) {
            writes.withLock {
                try {
                    block()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    log.e(e) { "Failed to store finished session" }
                }
            }
        }
    }

    private suspend fun currentId(): Long? {
        val id = finishedId ?: settingsRepo.settings.first().lastInsertedSessionId.also { finishedId = it }
        return id.takeUnless { it == Long.MAX_VALUE }
    }

    fun updateLastFinishedSessionNotes(notes: String) = enqueue {
        val id = currentId() ?: return@enqueue
        val session = repo.selectSessionById(id).first()
        repo.updateSession(id, session.copy(notes = notes))
    }

    fun updateSession(newSession: Session) = enqueue {
        currentId()?.let { repo.updateSession(it, newSession) }
    }

    fun saveSession(session: Session) = enqueue {
        finishedId = Long.MAX_VALUE
        val id = repo.insertSession(session)
        finishedId = id
        settingsRepo.setLastInsertedSessionId(id)
    }

    fun resetLastInsertedSessionId() = enqueue {
        finishedId = Long.MAX_VALUE
        settingsRepo.setLastInsertedSessionId(Long.MAX_VALUE)
    }
}
