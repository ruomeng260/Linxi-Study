package com.apps.adrcotfas.goodtime.study

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import kotlin.math.sin

@Composable
internal fun StudyRoomLight(period: CoastPeriod, look: WeatherLook, reduced: Boolean, time: () -> Float) {
    val lights = remember(period, look) { DeskLight(period, look) }
    Canvas(Modifier.fillMaxSize()) {
        val scale = maxOf(size.width / 1536f, size.height / 1024f)
        drawIntoCanvas {
            val room = it.nativeCanvas
            room.save()
            room.translate((size.width - 1536 * scale) / 2, (size.height - 1024 * scale) / 2)
            room.scale(scale, scale)
            lights.draw(room, time(), reduced)
            room.restore()
        }
    }
}

private fun falloff(rgb: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    shader = RadialGradient(0f, 0f, 1f, intArrayOf(rgb, (rgb and 0xffffff) or 0x66000000, rgb and 0xffffff),
        floatArrayOf(0f, .48f, 1f), Shader.TileMode.CLAMP)
}

private fun Canvas.pool(paint: Paint, x: Float, y: Float, w: Float, h: Float, angle: Float, alpha: Float) {
    save()
    translate(x, y)
    rotate(angle)
    scale(w, h)
    paint.alpha = alpha.toInt().coerceIn(0, 255)
    drawCircle(0f, 0f, 1f, paint)
    restore()
}

// Calibrated against the lamp rim, sill and writing surface of the four room plates.
private class DeskLight(val period: CoastPeriod, val look: WeatherLook) {
    private val overcast = when (look.kind) {
        WindowWeather.Clear -> .08f * look.cloud
        WindowWeather.Cloudy -> look.cloud * .72f
        WindowWeather.Fog -> .71f
        WindowWeather.Rain, WindowWeather.Snow -> .67f + .3f * look.intensity
    }
    private val night = period == CoastPeriod.Night
    private val lamp = when (period) {
        CoastPeriod.Night -> 1f
        CoastPeriod.Evening -> .86f
        else -> ((overcast - .35f) * 1.45f).coerceIn(0f, .74f)
    }
    private val warm = falloff(0xFFFFB457.toInt())
    private val beam = falloff(0xFFFFDA8F.toInt())
    private val light = falloff(if (period == CoastPeriod.Day) 0xFFFFF5DB.toInt() else 0xFFFFBE82.toInt())
    private val shade = falloff(0xFF302434.toInt())
    private val cool = falloff(if (look.kind == WindowWeather.Snow) 0xFFB2CCEA.toInt() else 0xFF485E82.toInt())
    private val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(-90f, 0f, 90f, 0f,
            intArrayOf(0xFFFFA443.toInt(), Color.WHITE, 0xFFFFB855.toInt()),
            floatArrayOf(0f, .47f, 1f), Shader.TileMode.CLAMP)
    }
    private val bulb = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFF8DB.toInt() }

    fun draw(c: Canvas, time: Float, reduced: Boolean) {
        val drift = sin(time * .53f) * if (reduced) .55f else 1f
        val sun = (1f - overcast) * if (night) .12f else 1f
        c.save()
        c.clipRect(0f, 687f, 1536f, 1024f)
        c.pool(cool, 784f, 705f, 950f, 360f, 0f, 64f * overcast)
        c.pool(light, 505f + drift * 68f, 797f, 446f, 136f, 14f, sun * (64f + 23f * drift))
        c.pool(shade, 1045f + 135f * drift, 805f, 495f, 170f, -18f, sun * (43f - 16f * drift))
        // A soft frame shadow and a small group of separate leaves on the far edge of the desk.
        c.pool(shade, 1178f + 12f * drift, 814f, 62f, 345f, 39f, 47f * sun)
        for (i in 0..13) {
            val swing = sin(time * (.75f + i * .023f) + i * 1.67f)
            c.pool(shade, 1300f - i * 15f + swing * 7f, 757f + i * 6f + sin(i * 1.8f) * 32f,
                58f, 15f, -24f + swing * 8f + 18f * sin(i * 3.7f), sun * 49f)
        }
        c.restore()
        if (lamp <= 0f) return
        val bounce = lamp * (1f - drift * .065f)
        // The fixture stays steady. Only reflected light changes with the window.
        c.pool(warm, 249f, 823f, 436f, 164f, -4f, 84f * bounce)
        c.pool(beam, 181f, 840f, 246f, 83f, -5f, 57f * bounce)
        c.pool(warm, 85f, 500f, 130f, 270f, 0f, 69f * lamp)
        c.pool(beam, 191f, 466f, 117f, 263f, -15f, 28f * lamp)
        c.pool(warm, 138f, 264f, 175f, 105f, -16f, 93f * bounce)
        c.pool(beam, 138f, 264f, 119f, 48f, -16f, 102f * lamp)
        c.save()
        c.translate(136f, 261f)
        c.rotate(-15.3f)
        rim.alpha = (lamp * 243f).toInt()
        c.drawOval(-91f, -12f, 91f, 12.5f, rim)
        bulb.alpha = (lamp * 250f).toInt()
        c.drawOval(-17f, -11f, 17f, 3.6f, bulb)
        c.restore()
    }
}

