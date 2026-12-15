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
package com.apps.adrcotfas.goodtime.settings

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.apps.adrcotfas.goodtime.R

internal enum class StudyIcon(val title: String, val image: Int, private val alias: String) {
    ANIME("日光", R.drawable.study_launcher_art, "GoodtimeLauncherAlias"),
    READING("暮色", R.drawable.study_launcher_reading, "ReadingLauncherAlias");

    fun component(context: Context) = ComponentName(context, "com.apps.adrcotfas.goodtime.settings.$alias")

    fun applyTo(context: Context) {
        val pm = context.packageManager
        val other = entries.first { it != this }
        val flags = PackageManager.DONT_KILL_APP
        val enable = PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        val disable = PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        if (Build.VERSION.SDK_INT >= 33) {
            pm.setComponentEnabledSettings(
                listOf(
                    PackageManager.ComponentEnabledSetting(component(context), enable, flags),
                    PackageManager.ComponentEnabledSetting(other.component(context), disable, flags),
                ),
            )
        } else {
            // Always leave a usable entry if an older launcher refreshes between changes.
            pm.setComponentEnabledSetting(component(context), enable, flags)
            pm.setComponentEnabledSetting(other.component(context), disable, flags)
        }
    }

    companion object {
        fun current(context: Context): StudyIcon =
            if (context.packageManager.getComponentEnabledSetting(READING.component(context)) ==
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            ) READING else ANIME
    }
}

// Keep the previous migration for old installs without overriding a deliberate icon choice.
fun restoreGoodtimeLauncherIfNeeded(context: Context) {
    val selected = StudyIcon.current(context)
    val main = context.packageManager.getComponentEnabledSetting(StudyIcon.ANIME.component(context))
    if ((main == PackageManager.COMPONENT_ENABLED_STATE_DISABLED) != (selected == StudyIcon.READING)) {
        selected.applyTo(context)
    }
}
