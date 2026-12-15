package com.apps.adrcotfas.goodtime.study

import android.content.Context
import com.apps.adrcotfas.goodtime.R
import org.json.JSONArray
import org.json.JSONObject
import java.net.URL
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.net.ssl.HttpsURLConnection
import kotlin.math.cos

private data class CmaStation(val id: String, val name: String, val latitude: Double, val longitude: Double)

internal fun fetchCmaWeather(context: Context, location: SceneLocation): String? = runCatching {
    val rows = context.resources.openRawResource(R.raw.study_cma_stations).bufferedReader().use { JSONArray(it.readText()) }
    val stations = (0 until rows.length()).map { index ->
        val row = rows.getJSONArray(index)
        CmaStation(row.getString(0), row.getString(1), row.getDouble(2), row.getDouble(3))
    }
    fun distance(station: CmaStation): Double {
        val dy = station.latitude - location.latitude
        val dx = (station.longitude - location.longitude) * cos(Math.toRadians(location.latitude))
        return dx * dx + dy * dy
    }
    val station = stations.minByOrNull(::distance)?.takeIf { distance(it) < 1.0 } ?: return null
    val request = URL("https://weather.cma.cn/api/weather/view?stationid=${station.id}").openConnection() as HttpsURLConnection
    val payload = try {
        request.connectTimeout = 8_000
        request.readTimeout = 8_000
        if (request.responseCode != 200) return null
        request.inputStream.bufferedReader(Charsets.UTF_8).use {
            val buffer = CharArray(48_000)
            var size = 0
            while (size < buffer.size) {
                val read = it.read(buffer, size, buffer.size - size)
                if (read < 0) break
                size += read
            }
            if (size == buffer.size) return null
            JSONObject(String(buffer, 0, size))
        }
    } finally { request.disconnect() }
    if (payload.optInt("code", -1) != 0) return null
    val data = payload.getJSONObject("data")
    val observed = LocalDateTime.parse(data.getString("lastUpdate"), DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm"))
        .atZone(ZoneId.of("Asia/Shanghai"))
    val now = data.getJSONObject("now")
    val daily = data.getJSONArray("daily")
    val forecast = (0 until daily.length()).map { daily.getJSONObject(it) }.firstOrNull {
        it.getString("date") == observed.toLocalDate().format(DateTimeFormatter.ofPattern("yyyy/MM/dd"))
    } ?: return null
    val night = coastPeriod(observed, location) == CoastPeriod.Night
    val text = forecast.getString(if (night) "nightText" else "dayText")
    val precipitation = now.optDouble("precipitation", 0.0).takeIf { it.isFinite() && it in 0.0..300.0 } ?: 0.0
    val kind = when {
        precipitation > 0 && (text.contains("雪") || now.optDouble("temperature", 10.0) <= 1.0) -> WindowWeather.Snow
        precipitation > 0 -> WindowWeather.Rain
        text.contains("雾") -> WindowWeather.Fog
        text.contains("阴") || text.contains("雨") || text.contains("雪") -> WindowWeather.Cloudy
        else -> WindowWeather.Clear
    }
    val cloud = when {
        kind in listOf(WindowWeather.Rain, WindowWeather.Snow, WindowWeather.Fog) -> 95
        kind == WindowWeather.Cloudy -> 85
        text.contains("多云") -> 45
        else -> 10
    }
    val code = when (kind) {
        WindowWeather.Snow -> 73
        WindowWeather.Rain -> 63
        WindowWeather.Fog -> 45
        WindowWeather.Cloudy -> 3
        WindowWeather.Clear -> 0
    }
    val speed = now.optDouble("windSpeed", 0.0).takeIf { it.isFinite() && it in 0.0..80.0 } ?: 0.0
    JSONObject().put("provider", "cma-v1").put("station", station.name)
        .put("current", JSONObject().put("time", observed.toEpochSecond()).put("weather_code", code)
            .put("cloud_cover", cloud).put("precipitation", precipitation)
            .put("visibility", if (kind == WindowWeather.Fog) 900 else 10_000)
            .put("wind_speed_10m", speed * 3.6).put("wind_direction_10m", now.optDouble("windDirectionDegree", 230.0)))
        .put("daily", JSONObject().put("sunrise", JSONArray()).put("sunset", JSONArray())).toString()
}.getOrNull()
