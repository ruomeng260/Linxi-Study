package com.apps.adrcotfas.goodtime.study

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.CancellationSignal
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.launch
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

internal const val SYSTEM_LOCATION = "solar_system_location"
private const val LOCATION_REFRESH = "solar_location_refresh"

@Composable
internal fun RememberDeviceSceneLocation(preferences: SharedPreferences, refresh: Boolean) {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    var automatic by remember { mutableStateOf(preferences.getBoolean(SYSTEM_LOCATION, preferences.sceneLocation() == null)) }
    DisposableEffect(preferences) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == SYSTEM_LOCATION) automatic = preferences.getBoolean(SYSTEM_LOCATION, preferences.sceneLocation() == null)
        }
        preferences.registerOnSharedPreferenceChangeListener(listener)
        onDispose { preferences.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    LifecycleResumeEffect(preferences, refresh, automatic) {
        val age = System.currentTimeMillis() - preferences.getLong(LOCATION_REFRESH, 0L)
        val job = if (refresh && automatic && hasLocationPermission(context) && age !in 0 until 30 * 60_000L) {
            scope.launch { updateDeviceSceneLocation(context, preferences) }
        } else null
        onPauseOrDispose { job?.cancel() }
    }
}

@Composable
internal fun DeviceSceneLocationButton(preferences: SharedPreferences) {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    fun locate() {
        if (busy) return
        busy = true
        scope.launch {
            try { status = updateDeviceSceneLocation(context, preferences) }
            finally { busy = false }
        }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
        if (grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true || hasLocationPermission(context)) locate()
        else status = "未获得位置权限，仍可手动设置坐标。"
    }
    TextButton(enabled = !busy, onClick = {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) locate()
        else permission.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION))
    }) { Text(if (busy) "正在获取系统位置…" else "使用系统位置") }
    status?.let { Text(it) }
}

private fun hasLocationPermission(context: Context) = ContextCompat.checkSelfPermission(
    context, Manifest.permission.ACCESS_COARSE_LOCATION,
) == PackageManager.PERMISSION_GRANTED

@SuppressLint("MissingPermission")
private suspend fun updateDeviceSceneLocation(context: Context, preferences: SharedPreferences): String {
    if (!hasLocationPermission(context)) return "请允许使用设备位置。"
    val manager = context.getSystemService(LocationManager::class.java) ?: return "设备定位暂不可用。"
    if (!LocationManagerCompat.isLocationEnabled(manager)) return "请先开启系统定位。"
    val precise = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    val providers = (listOf(LocationManager.NETWORK_PROVIDER, "fused") +
        if (precise) listOf(LocationManager.GPS_PROVIDER) else emptyList()).filter {
        runCatching { manager.isProviderEnabled(it) }.getOrDefault(false)
    }
    val cached = providers.mapNotNull { runCatching { manager.getLastKnownLocation(it) }.getOrNull() }
        .filter { (SystemClock.elapsedRealtimeNanos() - it.elapsedRealtimeNanos) / 1_000_000 in 0..10 * 60_000L &&
            it.hasAccuracy() && it.accuracy in 0f..3_000f }
        .minByOrNull { it.accuracy }
    var location = cached
    if (location == null) location = coroutineScope {
        val results = Channel<Location?>(Channel.UNLIMITED)
        val jobs = providers.map { provider -> launch {
        val result = withTimeoutOrNull(if (provider == LocationManager.GPS_PROVIDER) 25_000L else 10_000L) {
            suspendCancellableCoroutine<Location?> { continuation ->
                val cancellation = CancellationSignal()
                continuation.invokeOnCancellation { cancellation.cancel() }
                try {
                    LocationManagerCompat.getCurrentLocation(manager, provider, cancellation, ContextCompat.getMainExecutor(context)) {
                        if (continuation.isActive) continuation.resume(it)
                    }
                } catch (_: SecurityException) {
                    if (continuation.isActive) continuation.resume(null)
                } catch (_: IllegalArgumentException) {
                    if (continuation.isActive) continuation.resume(null)
                }
            }
        }
        results.send(result)
        } }
        try {
            var best: Location? = null
            for (i in providers.indices) {
                val candidate = results.receive()
                if (candidate != null && candidate.hasAccuracy() && candidate.accuracy in 0f..3_000f) {
                    best = candidate
                    break
                }
            }
            best
        } finally {
            jobs.forEach { it.cancel() }
            results.cancel()
        }
    }
    val fix = location ?: return "暂未获得可靠位置，请开启精确定位后靠近窗边重试。当前仍沿用已有坐标，并非新的定位结果。"
    val point = SceneLocation(fix.latitude, fix.longitude)
    if (point.latitude !in -90.0..90.0 || point.longitude !in -180.0..180.0) return "系统位置暂不可用。"
    preferences.saveSceneLocation(point, system = true)
    preferences.edit().putLong(LOCATION_REFRESH, System.currentTimeMillis())
        .putInt("solar_location_accuracy", maxOf(150, fix.accuracy.toInt())).apply()
    return "已使用系统位置；日落与天气将按当前位置更新。"
}
