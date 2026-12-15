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

import android.app.AlarmManager
import android.app.Application
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Instant
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [29], application = Application::class)
class StudyAndroidPersistenceTest {
    @Test
    fun `same request code does not merge different tasks and edits cancel old alarms`() {
        val context = RuntimeEnvironment.getApplication()
        val repository = StudyRepository.get(context)
        val scheduler = StudyAlarmScheduler(context)
        repository.tasks.value.forEach { repository.delete(it.id) }
        val first = StudyTask(title = "英语", hour = 8, minute = 0, weekdays = (1..7).toSet())
        val second = first.copy(id = "independent-task", title = "数学", hour = 9)
        repository.save(first)
        repository.save(second)
        assertTrue(scheduler.rescheduleAll(Instant.parse("2026-11-02T00:00:00Z")))
        val alarms = shadowOf(context.getSystemService(AlarmManager::class.java))
        assertEquals(2, alarms.scheduledAlarms.size)
        repository.save(first.copy(enabled = false))
        scheduler.rescheduleAll()
        assertEquals(1, alarms.scheduledAlarms.size)
        repository.delete(second.id)
        scheduler.rescheduleAll()
        assertEquals(0, alarms.scheduledAlarms.size)
        repository.delete(first.id)
    }

    @Test
    fun `shown quote survives repository recreation and online candidate waits until next day`() = runTest {
        val context = RuntimeEnvironment.getApplication()
        val prefs = context.getSharedPreferences("study_daily_quote_v1", 0)
        prefs.edit().clear().commit()
        val day = LocalDate.of(2026, 11, 2)
        val first = DailyQuoteRepository(context).today(day)
        val candidate = StudyQuote("草木有本心，何求美人折。", "张九龄", "感遇十二首·其一")
        prefs.edit().putString("candidate", Json.encodeToString(candidate)).commit()
        val recreated = DailyQuoteRepository(context)
        assertEquals(first, recreated.today(day))
        assertEquals(candidate, recreated.today(day.plusDays(1)))
        assertEquals(candidate, DailyQuoteRepository(context).today(day.plusDays(1)))
    }
}
