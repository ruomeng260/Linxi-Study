package com.apps.adrcotfas.goodtime.study

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb

// Apply the same light to stills, outgoing frames and incoming frames.
@Composable
internal fun rememberCharacterLight(position: DeskCompanionPosition, moving: Boolean): Int {
    val left = position == DeskCompanionPosition.LEFT
    val (period, look) = rememberDeskSky()
    val sunlight = when (period) {
        CoastPeriod.Morning -> Color(0xFFFFEEE1)
        CoastPeriod.Day -> Color(0xFFFFFBF5)
        CoastPeriod.Evening -> if (left) Color(0xFFFFE1C4) else Color(0xFFF1D7D0)
        CoastPeriod.Night -> if (left) Color(0xFFFBD8B9) else Color(0xFFBAC9E6)
    }
    val cloud = when (look?.kind) {
        WindowWeather.Cloudy -> look.cloud * .68f
        WindowWeather.Fog -> .54f
        WindowWeather.Rain -> .78f
        WindowWeather.Snow -> .40f
        else -> 0f
    }
    val diffuse = when {
        period == CoastPeriod.Night -> if (left) Color(0xFFF4CBA8) else Color(0xFFAEBBD4)
        left -> Color(0xFFF5E8DD)
        else -> Color(0xFFD9E2F3)
    }
    return animateColorAsState(lerp(sunlight, diffuse, cloud),
        animationSpec = if (moving) tween(3200) else snap(), label = "Desk light").value.toArgb()
}

// Project only the lower silhouette onto the wood. Shoes lift away during
// a jump, while the separate book stack keeps its own contact shadow.
internal class DeskContactShadow {
    private val strip = IntArray(VIDEO_WIDTH * 64)
    private val shadow = Paint().apply {
        shader = RadialGradient(0f, 0f, 1f, 0x63281123, 0x00281123, Shader.TileMode.CLAMP)
    }

    fun draw(canvas: Canvas, picture: Bitmap, width: Int, height: Int) {
        val top = VIDEO_HEIGHT - 64
        picture.getPixels(strip, 0, VIDEO_WIDTH, 0, top, VIDEO_WIDTH, 64)
        canvas.save()
        canvas.scale(width.toFloat() / VIDEO_WIDTH, height.toFloat() / VIDEO_HEIGHT)
        for (x in 6 until VIDEO_WIDTH step 12) {
            var y = 63
            while (y >= 0 && strip[y * VIDEO_WIDTH + x] ushr 24 < 144) y--
            if (y < 0) continue
            shadow.alpha = 44 + minOf(y, 24) * 2
            canvas.save()
            canvas.translate(x.toFloat(), top + y + 1f)
            canvas.scale(21f, 8f)
            canvas.drawCircle(0f, 0f, 1f, shadow)
            canvas.restore()
        }
        canvas.restore()
    }
}
