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

import android.content.BroadcastReceiver
import android.content.Intent
import android.content.IntentFilter
import android.content.Context
import android.content.SharedPreferences
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.tan

private const val LATITUDE = "solar_latitude"
private const val LONGITUDE = "solar_longitude"

internal data class SceneLocation(val latitude: Double, val longitude: Double)

internal fun SharedPreferences.saveSceneLocation(point: SceneLocation, system: Boolean) {
    val latitude = String.format(Locale.ROOT, "%.3f", point.latitude)
    val longitude = String.format(Locale.ROOT, "%.3f", point.longitude)
    val updated = SceneLocation(latitude.toDouble(), longitude.toDouble())
    val edit = edit().putString(LATITUDE, latitude).putString(LONGITUDE, longitude).putBoolean(SYSTEM_LOCATION, system)
    if (sceneLocation() != updated) edit.clearWeatherCache()
    edit.apply()
}

internal fun SharedPreferences.sceneLocation(): SceneLocation? = sceneLocation(
    getString(LATITUDE, null).orEmpty(),
    getString(LONGITUDE, null).orEmpty(),
)

private fun sceneLocation(latitude: String, longitude: String): SceneLocation? {
    val lat = latitude.trim().toDoubleOrNull() ?: return null
    val lon = longitude.trim().toDoubleOrNull() ?: return null
    return if (lat in -90.0..90.0 && lon in -180.0..180.0) SceneLocation(lat, lon) else null
}

@Composable
internal fun rememberStudyTime(): ZonedDateTime {
    val context = LocalContext.current.applicationContext
    var now by remember { mutableStateOf(ZonedDateTime.now()) }
    LifecycleResumeEffect(context) {
        val timeChanges = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                now = ZonedDateTime.now()
            }
        }
        ContextCompat.registerReceiver(
            context,
            timeChanges,
            IntentFilter().apply {
                addAction(Intent.ACTION_TIME_TICK)
                addAction(Intent.ACTION_TIME_CHANGED)
                addAction(Intent.ACTION_TIMEZONE_CHANGED)
                addAction(Intent.ACTION_DATE_CHANGED)
            },
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        now = ZonedDateTime.now()
        onPauseOrDispose { context.unregisterReceiver(timeChanges) }
    }
    return now
}

internal enum class CoastPeriod {
    Morning, Day, Evening, Night,
}

internal fun coastPeriod(now: ZonedDateTime, location: SceneLocation?, weather: SceneWeather? = null): CoastPeriod {
    if (location == null) {
        val minute = now.hour * 60 + now.minute
        return when (minute) {
            in 360..<450 -> CoastPeriod.Morning
            in 450..<1050 -> CoastPeriod.Day
            in 1050..<1110 -> CoastPeriod.Evening
            else -> CoastPeriod.Night
        }
    }
    val sun = solarDay(now, location, weather)
    val instant = now.toInstant()
    val sunrise = sun.sunrise
    val sunset = sun.sunset
    val dawn = sun.civilDawn
    val dusk = sun.civilDusk
    if (sunrise == null || sunset == null) {
        return when {
            sun.continuousDay -> CoastPeriod.Day
            dawn != null && dusk != null && instant >= dawn && instant < dusk -> CoastPeriod.Evening
            sun.continuousTwilight -> CoastPeriod.Evening
            else -> CoastPeriod.Night
        }
    }
    val evening = sunset.minusSeconds(30 * 60)
    val daylight = minOf(sunrise.plusSeconds(90 * 60), sun.noon)
    return when {
        dawn != null && instant < dawn -> CoastPeriod.Night
        dusk != null && instant >= dusk -> CoastPeriod.Night
        instant < daylight -> CoastPeriod.Morning
        instant >= maxOf(evening, daylight) -> CoastPeriod.Evening
        else -> CoastPeriod.Day
    }
}

private data class SolarDay(
    val noon: Instant,
    val sunrise: Instant?,
    val sunset: Instant?,
    val civilDawn: Instant?,
    val civilDusk: Instant?,
    val continuousDay: Boolean,
    val continuousTwilight: Boolean,
    val fromWeather: Boolean = false,
)

private fun solarDay(now: ZonedDateTime, location: SceneLocation, weather: SceneWeather? = null): SolarDay {
    // NOAA's fractional-year approximation, with apparent horizon and civil twilight angles.
    // https://gml.noaa.gov/grad/solcalc/solareqns.PDF
    val date = now.toLocalDate()
    val yearAngle = 2 * PI / date.lengthOfYear() * (date.dayOfYear - 1)
    val equationOfTime = 229.18 * (
        0.000075 + 0.001868 * cos(yearAngle) - 0.032077 * sin(yearAngle) -
            0.014615 * cos(2 * yearAngle) - 0.040849 * sin(2 * yearAngle)
        )
    val declination = 0.006918 - 0.399912 * cos(yearAngle) + 0.070257 * sin(yearAngle) -
        0.006758 * cos(2 * yearAngle) + 0.000907 * sin(2 * yearAngle) -
        0.002697 * cos(3 * yearAngle) + 0.00148 * sin(3 * yearAngle)
    val latitude = Math.toRadians(location.latitude)
    fun hourAngleCosine(zenith: Double): Double =
        cos(Math.toRadians(zenith)) / (cos(latitude) * cos(declination)) - tan(latitude) * tan(declination)

    val utcNoon = date.atStartOfDay(ZoneOffset.UTC).toInstant()
        .plusSeconds(((720 - 4 * location.longitude - equationOfTime) * 60).roundToLong())
    val deviceNoon = date.atTime(12, 0).atZone(now.zone).toInstant()
    val noon = listOf(utcNoon.minusSeconds(86_400), utcNoon, utcNoon.plusSeconds(86_400))
        .minBy { abs(Duration.between(deviceNoon, it).seconds) }
    val horizonCosine = hourAngleCosine(90.833)
    val twilightCosine = hourAngleCosine(96.0)
    fun offsetSeconds(cosine: Double): Long? =
        cosine.takeIf { it in -1.0..1.0 }?.let { (Math.toDegrees(acos(it)) * 240).roundToLong() }

    val horizon = offsetSeconds(horizonCosine)
    val twilight = offsetSeconds(twilightCosine)
    val estimated = SolarDay(
        noon = noon,
        sunrise = horizon?.let(noon::minusSeconds),
        sunset = horizon?.let(noon::plusSeconds),
        civilDawn = twilight?.let(noon::minusSeconds),
        civilDusk = twilight?.let(noon::plusSeconds),
        continuousDay = horizonCosine < -1,
        continuousTwilight = twilightCosine < -1,
    )
    val live = weather?.takeIf {
        Duration.between(it.observedAt, now.toInstant()).seconds in -1200..86_400
    } ?: return estimated
    val estimatedRise = estimated.sunrise ?: return estimated
    val estimatedSet = estimated.sunset ?: return estimated
    val rise = live.sunriseNear(estimatedRise) ?: return estimated
    val set = live.sunsetNear(estimatedSet) ?: return estimated
    if (rise >= noon || set <= noon) return estimated
    return estimated.copy(
        sunrise = rise,
        sunset = set,
        civilDawn = estimated.civilDawn?.plus(Duration.between(estimatedRise, rise)),
        civilDusk = estimated.civilDusk?.plus(Duration.between(estimatedSet, set)),
        fromWeather = true,
    )
}

@Composable
internal fun SceneLocationSettings(preferences: SharedPreferences, weather: SceneWeatherState) {
    var editing by rememberSaveable { mutableStateOf(false) }
    val now = rememberStudyTime()
    Text("日落与季节")
    val point = weather.location
    DeviceSceneLocationButton(preferences)
    Text("使用系统定位获取坐标，无需从指南针抄录。建议允许精确位置以提高气象站匹配准确度，只在应用使用期间定位。")
    if (point == null) {
        Text("未设置坐标，默认 17:30 进入黄昏、18:30 进入夜晚。")
    } else {
        val sun = solarDay(now, point, weather.sample)
        val format = DateTimeFormatter.ofPattern("HH:mm")
        val sunset = sun.sunset?.atZone(now.zone)?.format(format) ?: "无"
        val dusk = sun.civilDusk?.atZone(now.zone)?.format(format) ?: "无"
        val source = if (sun.fromWeather) "天气服务" else "离线估算"
        Text("今日日落 $sunset · 民用暮光结束 $dusk · $source")
        Text(if (preferences.getBoolean(SYSTEM_LOCATION, false)) "位置来源：系统定位" else "位置来源：手动设置")
        if (preferences.getBoolean(SYSTEM_LOCATION, false)) {
            val accuracy = preferences.getInt("solar_location_accuracy", 0)
            if (accuracy > 0) Text("定位精度约 ${accuracy} 米 · 天气使用附近气象站数据")
        }
    }
    TextButton(onClick = { editing = true }) { Text(if (point == null) "设置经纬度" else "修改经纬度") }
    if (point != null) TextButton(onClick = {
        preferences.edit().remove(LATITUDE).remove(LONGITUDE).putBoolean(SYSTEM_LOCATION, false).clearWeatherCache().apply()
    }) { Text("清除坐标") }
    if (editing) {
        var latitude by rememberSaveable { mutableStateOf(point?.latitude?.toString().orEmpty()) }
        var longitude by rememberSaveable { mutableStateOf(point?.longitude?.toString().orEmpty()) }
        val updated = sceneLocation(latitude, longitude)
        AlertDialog(
            onDismissRequest = { editing = false },
            title = { Text("场景所在地") },
            text = {
                Column {
                    Text("按设备时区显示日落。关闭实时天气时，坐标仅用于本机估算。")
                    OutlinedTextField(latitude, { latitude = it.take(16) }, label = { Text("纬度（南纬为负）") }, singleLine = true)
                    OutlinedTextField(longitude, { longitude = it.take(16) }, label = { Text("经度（西经为负）") }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(enabled = updated != null, onClick = {
                    val value = checkNotNull(updated)
                    preferences.saveSceneLocation(value, system = false)
                    editing = false
                }) { Text("保存") }
            },
            dismissButton = { TextButton(onClick = { editing = false }) { Text("取消") } },
        )
    }
}
