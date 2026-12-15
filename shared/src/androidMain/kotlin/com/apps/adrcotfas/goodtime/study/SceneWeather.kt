package com.apps.adrcotfas.goodtime.study

import android.content.SharedPreferences
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

private const val ENABLED = "weather_enabled"
private const val PREVIEW = "weather_preview"
private const val CACHE = "weather_cache"
private const val CACHE_LOCATION = "weather_cache_location"
private const val REFRESH_TIME = "weather_refresh_time"
private const val REFRESH_LOCATION = "weather_refresh_location"
private const val REFRESH_INTERVAL = 30 * 60_000L

internal enum class WindowWeather(val title: String) {
    Clear("晴朗"), Cloudy("阴云"), Rain("雨"), Snow("雪"), Fog("雾"),
}

internal data class WeatherLook(
    val kind: WindowWeather,
    val cloud: Float,
    val intensity: Float,
    val windSpeed: Float = 8f,
    val windDirection: Float = 230f,
)

internal data class SceneWeather(
    val observedAt: Instant,
    val look: WeatherLook,
    val sunrises: List<Instant>,
    val sunsets: List<Instant>,
    val station: String = "",
) {
    fun isFresh(now: Instant) = now >= observedAt.minusSeconds(20 * 60) && now < observedAt.plusSeconds(2 * 3600)

    fun sunriseNear(estimate: Instant?) = sunrises.near(estimate)
    fun sunsetNear(estimate: Instant?) = sunsets.near(estimate)

    private fun List<Instant>.near(estimate: Instant?): Instant? =
        estimate?.let { point ->
            minByOrNull { abs(it.epochSecond - point.epochSecond) }
                ?.takeIf { abs(it.epochSecond - point.epochSecond) <= 90 * 60 }
        }
}

internal data class SceneWeatherState(
    val enabled: Boolean,
    val preview: WindowWeather?,
    val location: SceneLocation?,
    val sample: SceneWeather?,
) {
    fun lookAt(now: Instant): WeatherLook? = preview?.let {
        WeatherLook(it, if (it == WindowWeather.Clear) 0f else 0.85f, 0.65f)
    } ?: sample?.takeIf { it.isFresh(now) }?.look
}

@Composable
internal fun rememberSceneWeather(preferences: SharedPreferences, refresh: Boolean = false): SceneWeatherState {
    val context = LocalContext.current.applicationContext
    RememberDeviceSceneLocation(preferences, refresh)
    var state by remember(preferences) { mutableStateOf(preferences.weatherState()) }
    DisposableEffect(preferences) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
            state = preferences.weatherState()
        }
        preferences.registerOnSharedPreferenceChangeListener(listener)
        onDispose { preferences.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    val location = state.location
    val scope = rememberCoroutineScope()
    LifecycleResumeEffect(preferences, refresh, state.enabled, location) {
        val job = if (refresh && state.enabled && location != null) scope.launch {
            while (true) {
                val key = location.weatherCoordinates()
                val last = preferences.getLong(REFRESH_TIME, 0L)
                val age = System.currentTimeMillis() - last
                if (preferences.getString(REFRESH_LOCATION, null) == key && age in 0 until REFRESH_INTERVAL) {
                    delay(REFRESH_INTERVAL - age)
                } else {
                    val result = withContext(Dispatchers.IO) { fetchCmaWeather(context, location) }
                    if (preferences.getBoolean(ENABLED, false) &&
                        preferences.sceneLocation()?.weatherCoordinates() == key
                    ) {
                        val edit = preferences.edit().putString(REFRESH_LOCATION, key)
                            .putLong(REFRESH_TIME, System.currentTimeMillis())
                        if (result != null) edit.putString(CACHE_LOCATION, key).putString(CACHE, result)
                        edit.apply()
                    }
                    delay(REFRESH_INTERVAL)
                }
            }
        } else null
        onPauseOrDispose { job?.cancel() }
    }
    return state
}

internal fun SharedPreferences.Editor.clearWeatherCache(): SharedPreferences.Editor =
    remove(CACHE).remove(CACHE_LOCATION).remove(REFRESH_TIME).remove(REFRESH_LOCATION)

internal fun SharedPreferences.weatherState(): SceneWeatherState {
    val enabled = getBoolean(ENABLED, false)
    val location = sceneLocation()
    val preview = WindowWeather.entries.firstOrNull { it.name == getString(PREVIEW, null) }
    val sample = if (enabled && location != null && getString(CACHE_LOCATION, null) == location.weatherCoordinates()) {
        getString(CACHE, null)?.let(::decodeWeather)
    } else null
    return SceneWeatherState(enabled, preview, location, sample)
}

private fun SceneLocation.weatherCoordinates() =
    String.format(Locale.ROOT, "cma-v1:%.2f,%.2f", latitude, longitude)

private fun decodeWeather(payload: String): SceneWeather? = runCatching {
    val data = JSONObject(payload)
    if (data.optString("provider") != "cma-v1") return null
    val current = data.getJSONObject("current")
    val time = Instant.ofEpochSecond(current.getLong("time"))
    val code = current.getInt("weather_code")
    val cloud = (current.optDouble("cloud_cover", 0.0) / 100).coerceIn(0.0, 1.0).toFloat()
    val visibility = current.optDouble("visibility", 10_000.0)
    val precipitation = current.optDouble("precipitation", 0.0).coerceAtLeast(0.0)
    val kind = when {
        code in setOf(71, 73, 75, 77, 85, 86) -> WindowWeather.Snow
        code in setOf(51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82, 95, 96, 99) -> WindowWeather.Rain
        code == 45 || code == 48 || visibility < 1_000 -> WindowWeather.Fog
        code == 3 || cloud >= 0.65f -> WindowWeather.Cloudy
        else -> WindowWeather.Clear
    }
    val intensity = if (kind == WindowWeather.Fog) {
        (1.0 - visibility / 1800.0).coerceIn(0.4, 1.0)
    } else {
        (0.35 + precipitation * 0.45).coerceAtMost(1.0)
    }
    val daily = data.getJSONObject("daily")
    fun times(field: String): List<Instant> {
        val values = daily.optJSONArray(field) ?: return emptyList()
        return (0 until values.length()).mapNotNull {
            values.optLong(it, -1).takeIf { value -> value > 0 }?.let(Instant::ofEpochSecond)
        }
    }
    val windSpeed = current.optDouble("wind_speed_10m", 8.0).takeIf { it.isFinite() }?.coerceIn(0.0, 80.0)?.toFloat() ?: 8f
    val windDirection = current.optDouble("wind_direction_10m", 230.0).takeIf { it.isFinite() }?.toFloat() ?: 230f
    SceneWeather(time, WeatherLook(kind, cloud, intensity.toFloat(), windSpeed, windDirection), times("sunrise"), times("sunset"), data.optString("station"))
}.getOrNull()

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SceneWeatherSettings(preferences: SharedPreferences, state: SceneWeatherState) {
    val now = rememberStudyTime()
    val uri = LocalUriHandler.current
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text("实时天气", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
        Switch(
            checked = state.enabled,
            onCheckedChange = {
                preferences.edit().putBoolean(ENABLED, it).remove(REFRESH_TIME).apply()
            },
        )
    }
    Text("按系统位置匹配附近气象站，每 30 分钟更新。风雨使用实况，云雾参考当地预报；日落由本机按坐标估算。", style = MaterialTheme.typography.bodySmall)
    Text("华为系统天气暂不支持直接读取，当前使用国内联网天气。", style = MaterialTheme.typography.bodySmall)
    val sample = state.sample
    val status = when {
        !state.enabled -> "实时天气已关闭"
        state.location == null -> "请先在「日落与季节」使用系统位置"
        sample == null -> "等待天气数据 · 当前使用海岸场景"
        !sample.isFresh(now.toInstant()) -> "天气缓存已过期 · 当前使用海岸场景"
        else -> {
            val time = sample.observedAt.atZone(now.zone).format(DateTimeFormatter.ofPattern("MM-dd HH:mm"))
            "${sample.station} · ${sample.look.kind.title} · 数据时间 $time"
        }
    }
    Text(status, style = MaterialTheme.typography.bodySmall)
    TextButton(onClick = { uri.openUri("https://weather.cma.cn/") }) { Text("天气来源：中国气象局") }
    Text("窗外天气预览")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        FilterChip(selected = state.preview == null, onClick = { preferences.edit().remove(PREVIEW).apply() }, label = { Text("跟随设置") })
        WindowWeather.entries.forEach { kind ->
            FilterChip(
                selected = state.preview == kind,
                onClick = { preferences.edit().putString(PREVIEW, kind.name).apply() },
                label = { Text(kind.title) },
            )
        }
    }
}
