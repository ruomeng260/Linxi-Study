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

import android.content.Context
import android.graphics.SurfaceTexture
import android.graphics.LightingColorFilter
import android.graphics.Paint
import android.media.MediaPlayer
import android.util.Log
import android.view.Surface
import android.view.TextureView
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.viewinterop.AndroidView
import com.apps.adrcotfas.goodtime.R
import kotlin.math.roundToInt

@Composable
internal fun CoastScene(
    image: Int,
    period: CoastPeriod,
    moving: Boolean,
    reduced: Boolean,
    weather: WindowWeather? = null,
) {
    Box(Modifier.fillMaxSize().clipToBounds()) {
        Image(
            painterResource(image),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        if (weather != null) WeatherCoastArt(weather, period)
        if (moving) CoastLoop(period, reduced, weather)
    }
}

@Composable
private fun CoastLoop(period: CoastPeriod, reduced: Boolean, weather: WindowWeather?) {
    val resource = when (weather) {
        WindowWeather.Rain -> when (period) {
            CoastPeriod.Morning -> R.raw.study_coast_loop_rain_morning
            CoastPeriod.Day -> R.raw.study_coast_loop_rain_day
            CoastPeriod.Evening -> R.raw.study_coast_loop_rain_evening
            CoastPeriod.Night -> R.raw.study_coast_loop_rain_night
        }
        WindowWeather.Snow -> when (period) {
            CoastPeriod.Morning -> R.raw.study_coast_loop_snow_morning
            CoastPeriod.Day -> R.raw.study_coast_loop_snow_day
            CoastPeriod.Evening -> R.raw.study_coast_loop_snow_evening
            CoastPeriod.Night -> R.raw.study_coast_loop_snow_night
        }
        else -> when (period) {
            CoastPeriod.Morning -> R.raw.study_coast_loop_morning
            CoastPeriod.Day -> R.raw.study_coast_loop_day
            CoastPeriod.Evening -> R.raw.study_coast_loop_evening
            CoastPeriod.Night -> R.raw.study_coast_loop_night
        }
    }
    AndroidView(
        factory = { context -> CoastLoopView(context, resource) },
        update = { it.setReducedMotion(reduced) },
        onRelease = { it.dispose() },
        modifier = Modifier.fillMaxSize().layout { measurable, constraints ->
            val width = constraints.maxWidth
            val height = constraints.maxHeight
            val scale = maxOf(width / 1536f, height / 1024f)
            val scene = measurable.measure(
                Constraints.fixed(
                    (1536f * scale).roundToInt().coerceAtLeast(1),
                    (1024f * scale).roundToInt().coerceAtLeast(1),
                ),
            )
            layout(width, height) {
                scene.place((width - scene.width) / 2, (height - scene.height) / 2)
            }
        },
    )
}

@Composable
private fun WeatherCoastArt(weather: WindowWeather, period: CoastPeriod) {
    val resource = if (weather == WindowWeather.Snow) R.drawable.study_coast_snow else R.drawable.study_coast_rain
    val image = ImageBitmap.imageResource(resource).asAndroidBitmap()
    val paint = remember(period) {
        Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            val tint = when (period) {
                CoastPeriod.Morning -> 0xFFE6EBF5
                CoastPeriod.Day -> 0xFFFFFFFF
                CoastPeriod.Evening -> 0xFFA6A6B5
                CoastPeriod.Night -> 0xFF30405C
            }
            colorFilter = LightingColorFilter(tint.toInt(), 0)
        }
    }
    WindowSceneLayer { it.drawBitmap(image, 0f, 0f, paint) }
}

private class CoastLoopView(context: Context, private val resource: Int) :
    TextureView(context), TextureView.SurfaceTextureListener {

    private var player: MediaPlayer? = null
    private var prepared = false
    private var reducedMotion = false

    init {
        isOpaque = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        surfaceTextureListener = this
    }

    override fun onSurfaceTextureAvailable(texture: SurfaceTexture, width: Int, height: Int) {
        releasePlayer()
        val video = MediaPlayer()
        player = video
        val surface = Surface(texture)
        try {
            resources.openRawResourceFd(resource).use { asset ->
                video.setDataSource(asset.fileDescriptor, asset.startOffset, asset.length)
            }
            video.setSurface(surface)
            video.isLooping = true
            video.setVolume(0f, 0f)
            video.setOnPreparedListener { ready ->
                if (player === ready) {
                    prepared = true
                    ready.start()
                    applySpeed(ready)
                }
            }
            video.setOnErrorListener { failed, _, _ ->
                if (player === failed) releasePlayer()
                alpha = 0f
                true
            }
            alpha = 1f
            video.prepareAsync()
        } catch (failure: Exception) {
            Log.w("CoastLoop", "Could not play the local coast scene", failure)
            releasePlayer()
            alpha = 0f
        } finally {
            surface.release()
        }
    }

    override fun onSurfaceTextureSizeChanged(texture: SurfaceTexture, width: Int, height: Int) = Unit
    override fun onSurfaceTextureUpdated(texture: SurfaceTexture) = Unit

    override fun onSurfaceTextureDestroyed(texture: SurfaceTexture): Boolean {
        releasePlayer()
        return true
    }

    fun setReducedMotion(reduced: Boolean) {
        if (reducedMotion == reduced) return
        reducedMotion = reduced
        if (prepared) player?.let(::applySpeed)
    }

    private fun applySpeed(video: MediaPlayer) {
        try {
            video.playbackParams = video.playbackParams.setSpeed(if (reducedMotion) 0.8f else 1f)
        } catch (failure: RuntimeException) {
            Log.w("CoastLoop", "Could not set playback speed", failure)
        }
    }

    fun dispose() {
        surfaceTextureListener = null
        releasePlayer()
    }

    private fun releasePlayer() {
        val video = player
        player = null
        prepared = false
        video?.release()
    }
}
