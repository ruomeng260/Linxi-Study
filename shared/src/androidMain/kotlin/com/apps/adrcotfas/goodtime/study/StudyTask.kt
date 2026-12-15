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

import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.util.UUID

@Serializable
data class StudyTask(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val hour: Int,
    val minute: Int,
    val weekdays: Set<Int>,
    val enabled: Boolean = true,
    val sound: Boolean = true,
    val revision: Long = 1,
    val endMinuteOfDay: Int? = null,
) {
    init {
        require(id.isNotBlank())
        require(title.isNotBlank() && title.length <= 100)
        require(hour in 0..23 && minute in 0..59)
        require(endMinuteOfDay == null || endMinuteOfDay in (hour * 60 + minute + 1)..1439)
        require(weekdays.isNotEmpty() && weekdays.all { it in 1..7 })
    }

    /** A single future occurrence, recalculated in the device timezone after every delivery. */
    fun nextOccurrence(after: Instant, zone: ZoneId): Instant? {
        if (!enabled) return null
        val today = after.atZone(zone).toLocalDate()
        for (offset in 0L..7L) {
            val date = today.plusDays(offset)
            if (date.dayOfWeek.value !in weekdays) continue
            // java.time resolves a nonexistent local time forward across a daylight-saving gap.
            val candidate = date.atTime(LocalTime.of(hour, minute)).atZone(zone).toInstant()
            if (candidate > after) return candidate
        }
        return null
    }

    fun matchesOccurrence(instant: Instant, zone: ZoneId): Boolean {
        val local = instant.atZone(zone)
        if (local.dayOfWeek.value !in weekdays) return false
        val resolved = local.toLocalDate().atTime(hour, minute).atZone(zone).toInstant()
        return instant == resolved
    }
}
