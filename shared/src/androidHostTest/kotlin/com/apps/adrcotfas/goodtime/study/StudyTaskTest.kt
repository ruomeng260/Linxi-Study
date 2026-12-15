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

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class StudyTaskTest {
    private val shanghai = ZoneId.of("Asia/Shanghai")
    private fun monday(hour: Int = 9, minute: Int = 0) = StudyTask(title = "数学", hour = hour, minute = minute, weekdays = setOf(1))

    @Test
    fun `upcoming task stays on the same local day`() {
        assertEquals(Instant.parse("2026-11-02T01:00:00Z"), monday().nextOccurrence(Instant.parse("2026-11-02T00:59:00Z"), shanghai))
    }

    @Test
    fun `an elapsed weekly occurrence advances to next week`() {
        assertEquals(Instant.parse("2026-11-09T01:00:00Z"), monday().nextOccurrence(Instant.parse("2026-11-02T01:00:01Z"), shanghai))
    }

    @Test
    fun `delivery at exact scheduled time does not schedule itself again`() {
        assertEquals(Instant.parse("2026-11-09T01:00:00Z"), monday().nextOccurrence(Instant.parse("2026-11-02T01:00:00Z"), shanghai))
    }

    @Test
    fun `multiple weekdays choose the next selected day across a year boundary`() {
        val task = monday().copy(weekdays = setOf(1, 5))
        assertEquals(Instant.parse("2027-01-01T01:00:00Z"), task.nextOccurrence(Instant.parse("2026-12-31T12:00:00Z"), shanghai))
    }

    @Test
    fun `disabled tasks have no alarm`() {
        assertNull(monday().copy(enabled = false).nextOccurrence(Instant.now(), shanghai))
    }

    @Test
    fun `offline daily quote is stable and rotates`() {
        val today = LocalDate.of(2026, 11, 2)
        assertEquals(DailyQuoteRepository.chooseLocal(today), DailyQuoteRepository.chooseLocal(today))
        assertNotEquals(DailyQuoteRepository.chooseLocal(today), DailyQuoteRepository.chooseLocal(today.plusDays(1)))
        assertEquals(DailyQuoteRepository.LOCAL_QUOTES.size, (0 until DailyQuoteRepository.LOCAL_QUOTES.size).map { DailyQuoteRepository.chooseLocal(today.plusDays(it.toLong())).text }.toSet().size)
    }

    @Test
    fun `unattributed or slogan style online quotes are rejected`() {
        assertFalse(DailyQuoteRepository.isSuitableOnlineQuote(StudyQuote("你若盛开，清风自来。", "某人", "某书")))
        assertFalse(DailyQuoteRepository.isSuitableOnlineQuote(StudyQuote("草木有本心，何求美人折。", "", "感遇")))
        assertTrue(DailyQuoteRepository.isSuitableOnlineQuote(StudyQuote("草木有本心，何求美人折。", "张九龄", "感遇")))
    }

    @Test
    fun `known music apps use exact package names`() {
        assertTrue(StudyMediaBridge.isKnownMusicPackage("com.netease.cloudmusic"))
        assertTrue(StudyMediaBridge.isKnownMusicPackage("com.spotify.music"))
        assertFalse(StudyMediaBridge.isKnownMusicPackage("com.netease.cloudmusic.fake"))
    }
}
