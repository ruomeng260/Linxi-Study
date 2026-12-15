package com.apps.adrcotfas.goodtime.study

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import com.apps.adrcotfas.goodtime.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.exp

@Composable
internal fun WeatherLighting(look: WeatherLook, period: CoastPeriod, image: Int) {
    val context = LocalContext.current.applicationContext
    val precipitation = look.kind == WindowWeather.Rain || look.kind == WindowWeather.Snow
    val mask by produceState<Bitmap?>(null, image, precipitation) {
        value = null
        value = withContext(Dispatchers.Default) {
            val options = BitmapFactory.Options().apply { inSampleSize = 2 }
            val source = BitmapFactory.decodeResource(context.resources, image, options)
            val window = BitmapFactory.decodeResource(context.resources, R.drawable.study_window_mask, options)
            try {
                createWeatherLightMask(source, window, period, precipitation)
            } finally {
                source.recycle()
                window.recycle()
            }
        }
    }
    val severity = when (look.kind) {
        WindowWeather.Clear -> look.cloud * 0.12f
        WindowWeather.Cloudy -> look.cloud * 0.72f
        WindowWeather.Rain, WindowWeather.Snow -> 0.60f + look.intensity * 0.26f
        WindowWeather.Fog -> 0.68f + look.intensity * 0.24f
    }
    val paint = remember { Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG) }
    Canvas(Modifier.fillMaxSize()) {
        val bitmap = mask ?: return@Canvas
        val scale = maxOf(size.width / 1536f, size.height / 1024f)
        drawIntoCanvas {
            val native = it.nativeCanvas
            native.save()
            native.translate((size.width - 1536f * scale) / 2, (size.height - 1024f * scale) / 2)
            native.scale(scale * 2f, scale * 2f)
            paint.alpha = (severity * 255).toInt()
            native.drawBitmap(bitmap, 0f, 0f, paint)
            native.restore()
        }
    }
}

private fun createWeatherLightMask(source: Bitmap, window: Bitmap, period: CoastPeriod, precipitation: Boolean): Bitmap {
    val width = source.width
    val height = source.height
    val pixels = IntArray(width * height)
    val windowPixels = IntArray(width * height)
    source.getPixels(pixels, 0, width, 0, 0, width, height)
    window.getPixels(windowPixels, 0, width, 0, 0, width, height)
    val sunX = if (period == CoastPeriod.Night) 448f else if (period == CoastPeriod.Day) 275f else 346f
    val sunY = when (period) {
        CoastPeriod.Morning -> 405f
        CoastPeriod.Day -> 0f
        CoastPeriod.Evening -> 383f
        CoastPeriod.Night -> 270f
    }
    val seaTint = when (period) {
        CoastPeriod.Night -> 0x162135
        CoastPeriod.Evening -> 0x555968
        else -> 0x516577
    }
    val sunTint = when (period) {
        CoastPeriod.Night -> 0x2C3B50
        CoastPeriod.Evening -> 0x96969B
        else -> 0xA0AEBA
    }
    for (row in 0 until height) {
        val y = row * 2f
        val skyHeight = gaussian(y - sunY, 110f) * (1f - smoothStep(435f, 475f, y))
        val seaHeight = smoothStep(470f, 490f, y) * (1f - smoothStep(625f, 655f, y))
        val deskHeight = smoothStep(695f, 755f, y) * (1f - smoothStep(945f, 1010f, y))
        for (column in 0 until width) {
            val index = row * width + column
            val x = column * 2f
            val color = pixels[index]
            val red = (color ushr 16) and 255
            val green = (color ushr 8) and 255
            val blue = color and 255
            val brightness = (red * 0.2126f + green * 0.7152f + blue * 0.0722f) / 255f
            val windowAlpha = (windowPixels[index] ushr 24) / 255f
            val sky = if (precipitation) 0f else skyHeight * gaussian(x - sunX, 145f) * windowAlpha * 0.96f
            val sea = if (precipitation) 0f else seaHeight * gaussian(x - sunX, 120f + (y - 470f).coerceAtLeast(0f) * 0.8f) *
                smoothStep(0.28f, 0.82f, brightness) * windowAlpha * 0.64f
            // Shade the existing sunlit wood without painting across the warm lamp at night.
            val desk = if (period == CoastPeriod.Night) 0f else deskHeight *
                gaussian(x - (sunX + (y - 688f) * 0.28f), 340f) *
                smoothStep(0.37f, 0.86f, brightness) * smoothStep(12f, 70f, (red - blue).toFloat()) * 0.38f
            val alpha = maxOf(sky, sea, desk).coerceIn(0f, 1f)
            val tint = if (sky > maxOf(sea, desk)) sunTint else seaTint
            pixels[index] = ((alpha * 255).toInt() shl 24) or tint
        }
    }
    return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
}

private fun gaussian(value: Float, radius: Float) = exp(-(value * value) / (radius * radius))

private fun smoothStep(start: Float, end: Float, value: Float): Float {
    val x = ((value - start) / (end - start)).coerceIn(0f, 1f)
    return x * x * (3f - 2f * x)
}
