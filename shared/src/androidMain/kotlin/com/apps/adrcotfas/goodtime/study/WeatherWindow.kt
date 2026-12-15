package com.apps.adrcotfas.goodtime.study

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.res.imageResource
import com.apps.adrcotfas.goodtime.R
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.sin
import kotlin.random.Random

private data class WeatherParticle(val x: Float, val y: Float, val depth: Float, val phase: Float)

@Composable
internal fun WeatherWindow(look: WeatherLook, period: CoastPeriod, moving: Boolean, reduced: Boolean, coast: Boolean) {
    val snow = look.kind == WindowWeather.Snow
    val rain = look.kind == WindowWeather.Rain
    val fog = look.kind == WindowWeather.Fog
    val precipitation = snow || rain
    val cloud = if (precipitation) look.cloud.coerceAtLeast(0.72f) else look.cloud
    val intensity = look.intensity.coerceIn(0f, 1f)
    val night = period == CoastPeriod.Night
    val tone = when (period) {
        CoastPeriod.Morning -> Color.rgb(155, 164, 172)
        CoastPeriod.Day -> Color.rgb(153, 169, 183)
        CoastPeriod.Evening -> Color.rgb(157, 150, 149)
        CoastPeriod.Night -> Color.rgb(43, 60, 80)
    }
    val paints = remember(tone, fog, night) { WeatherPaints(tone, fog, night) }
    val drops = remember {
        val random = Random(6273)
        List(maxOf(WindowBudget.flakes, WindowBudget.streaks)) { WeatherParticle(random.nextFloat() * 1500f, random.nextFloat(), random.nextFloat(), random.nextFloat() * 6.28f) }
    }
    val bounds = remember { RectF() }
    val rainSprite = remember { weatherSprite(false) }
    val snowSprite = remember { weatherSprite(true) }
    var seconds by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(moving, reduced, precipitation) {
        if (moving) {
            val started = withFrameNanos { it }
            val previous = seconds
            while (true) {
                withFrameNanos { seconds = previous + (it - started) / 1_000_000_000f * if (reduced) 0.85f else 1f }
                delay(if (rain || snow) 16L else 35L)
            }
        }
    }
    val sea = ImageBitmap.imageResource(R.drawable.study_sea_mask).asAndroidBitmap()
    val moonClouds = if (coast && night && !precipitation && !fog)
        ImageBitmap.imageResource(R.drawable.study_moon_clouds).asAndroidBitmap() else null
    val light = remember(period, coast) { if (coast) CoastLight(period) else null }
    val impacts = remember(sea, drops, rain, coast) {
        if (!rain || !coast) return@remember emptyList<WeatherParticle>()
        drops.mapNotNull { drop ->
            val x = 220f + drop.x / 1500f * 1160f
            val y = 477f + drop.depth * drop.depth * 165f
            if ((sea.getPixel(x.toInt(), y.toInt()) ushr 24) > 250) drop.copy(x = x, y = y) else null
        }
    }
    WindowSceneLayer { canvas ->
        val time = seconds
        // Shared air flow gives the depth layers one coherent direction.
        val wind = (-sin(look.windDirection * PI / 180) * look.windSpeed.coerceAtMost(45f) * 0.006).toFloat()
        val gust = sin(time * .36f) * .055f + sin(time * .83f) * .022f
        val breeze = wind + gust
        val clarity = when {
            precipitation -> .12f
            fog -> .18f
            else -> 1f - cloud * .8f
        }
        if (moonClouds != null) {
            val layer = canvas.saveLayer(203f, 0f, 1421f, 378f, null)
            val x = 82f * sin(time * .044f)
            bounds.set(66f + x, -62f, 1554f + x, 434f)
            paints.clouds.alpha = (180f - 55f * cloud).toInt()
            canvas.drawBitmap(moonClouds, null, bounds, paints.clouds)
            canvas.drawRect(203f, 0f, 1421f, 378f, paints.skyFade)
            canvas.restoreToCount(layer)
        }
        light?.draw(canvas, time, clarity, reduced)
        if (cloud <= 0f && !fog) return@WindowSceneLayer
        paints.veil.alpha = ((if (fog) 0.12f else 0.15f) * cloud * 255).toInt()
        canvas.drawRect(203f, 0f, 1421f, 652f, paints.veil)
        val cloudStrength = cloud * if (fog) .29f else if (night) .26f else .43f
        for (i in 0..3) {
            val drift = -700f + positiveWrap(950f + i * 750f + time * (wind * 40f + if (wind >= 0f) 4.5f else -4.5f), 3000f)
            paints.air.alpha = (cloudStrength * (0.8f + 0.2f * sin(time * 0.035f + i)) * 255).toInt()
            canvas.save()
            canvas.translate(drift, 95f + sin(i * 2.1f) * 65f)
            canvas.scale(520f, 185f)
            canvas.drawCircle(0f, 0f, 1f, paints.air)
            canvas.restore()
        }
        // Distance haze is strongest at the horizon, fading over the nearby water.
        val haze = when {
            fog -> 0.58f + intensity * 0.32f
            precipitation -> 0.12f + look.intensity * 0.16f
            else -> cloud * 0.07f
        }
        paints.horizon.alpha = (haze * 255).toInt()
        canvas.drawRect(203f, 0f, 1421f, 652f, paints.horizon)
        if (fog) for (i in 0..4) {
            paints.air.alpha = (38f + 12f * sin(time * .19f + i)).toInt()
            canvas.save()
            canvas.translate(240f + 295f * i + sin(time * .12f + i) * 150f, 390f + i * 45f)
            canvas.scale(620f, 80f)
            canvas.drawCircle(0f, 0f, 1f, paints.air)
            canvas.restore()
        }
        if (precipitation) {
            // Keep droplets legible at tablet size. Larger flakes drift more and fall faster.
            val count = ((if (snow) WindowBudget.flakes else WindowBudget.streaks) * (.54f + .46f * intensity) * if (reduced) .84f else 1f).toInt()
            val slant = (-atan(breeze) * 180f / PI).toFloat()
            val driftSeconds = -(.153f * kotlin.math.cos(time * .36f) + .0265f * kotlin.math.cos(time * .83f))
            for (i in 0 until count) {
                val drop = drops[i]
                val depth = drop.depth
                val near = depth * depth
                val speed = if (snow) 23f + 84f * near else 400f + depth * 680f
                val fall = time * speed
                val wave = time * (.64f + depth * .58f) + drop.phase
                val y = -48f + (drop.y * 752f + fall) % 752f + if (snow) 6f * sin(wave) else 0f
                if (y < -12f || y > 696f) continue
                // Integrate changing wind instead of multiplying a new direction by the scene's entire age.
                val drift = speed * driftSeconds
                val sway = if (snow) sin(wave) * (WindowBudget.snowDrift * (.27f + depth * .73f)) + 38f * gust else 0f
                val x = 110f + positiveWrap(drop.x + (fall * wind + drift) * (if (snow) 2.2f else 1f) + sway, 1500f)
                if (x < 190f || x > 1445f) continue
                val distance = maxOf(kotlin.math.abs(x - 768f), kotlin.math.abs(y - 414f))
                val readable = if (coast) .46f + .54f * ((distance - 92f) / 112f).coerceIn(0f, 1f) else 1f
                if (snow) {
                    val flutter = .88f + .12f * sin(wave * 2.1f)
                    val radius = (1.5f + near * 5.4f + (if (depth > .95f) 3.8f else 0f)) * flutter
                    paints.particle.alpha = ((136f + 114f * depth) * flutter * readable * if (depth > .95f) .68f else 1f).toInt()
                    bounds.set(x - radius, y - radius * flutter, x + radius, y + radius * flutter)
                    canvas.drawBitmap(snowSprite, null, bounds, paints.particle)
                } else {
                    val length = 11f + near * 42f
                    val width = 1.02f + depth * 1.65f
                    paints.particle.alpha = ((86f + depth * 101f) * readable).toInt()
                    bounds.set(x - width, y - length, x + width, y)
                    canvas.save()
                    canvas.rotate(slant, x, y)
                    canvas.drawBitmap(rainSprite, null, bounds, paints.particle)
                    canvas.restore()
                }
            }
            // Small beads gather, run briefly down the glass and leave a fading trail.
            if (rain) for (i in 0 until (WindowBudget.beads * (.42f + intensity * .58f)).toInt()) {
                val p = drops[i]
                val age = (time * (.085f + .08f * p.depth) + p.phase) % 1f
                val x = 210f + p.x * .79f + sin(age * 9f) * 1.6f
                if (x in 600f..930f) continue
                val run = ((age - .44f) / .56f).coerceAtLeast(0f)
                val y = 50f + 455f * p.y + 178f * run * run
                val r = (1.6f + 3f * p.depth) * (.6f + .4f * age)
                val alpha = (age * (1f - age) * 4f)
                paints.bead.alpha = (alpha * 54f).toInt()
                canvas.drawLine(x, y - run * 82f, x, y, paints.bead)
                paints.bead.alpha = (alpha * 122f).toInt()
                bounds.set(x - r, y - 1.28f * r, x + r, y + 1.28f * r)
                canvas.drawArc(bounds, 45f, 128f, false, paints.bead)
                canvas.drawPoint(x - r * .3f, y - .55f * r, paints.bead)
            }
            if (rain && coast) for (i in 0 until minOf(impacts.size, (WindowBudget.rings * (.35f + intensity * .65f)).toInt())) {
                val drop = impacts[i]
                // Use the same sea matte as the wave renderer; never splash on rocks or the room.
                val age = (time * (0.7f + drop.depth * 0.35f) + drop.phase) % 1f
                val depth = 0.15f + drop.depth * 0.85f
                val x = drop.x
                val y = drop.y
                val radius = (1.8f + age * 12f) * depth
                paints.ripple.alpha = ((1f - age) * age * 4f * 106f).toInt()
                paints.ripple.strokeWidth = 0.65f + depth * .68f
                bounds.set(x - radius, y - radius * 0.18f, x + radius, y + radius * 0.18f)
                canvas.drawOval(bounds, paints.ripple)
            }
        }
    }
    StudyRoomLight(period, look, reduced) { seconds }
}

private fun positiveWrap(value: Float, period: Float) = ((value % period) + period) % period

private class WeatherPaints(tone: Int, fog: Boolean, night: Boolean) {
    val clouds = Paint(Paint.FILTER_BITMAP_FLAG)
    val skyFade = Paint().apply {
        shader = LinearGradient(0f, 124f, 0f, 374f, Color.WHITE, Color.TRANSPARENT, Shader.TileMode.CLAMP)
        xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.DST_IN)
    }
    val particle = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    val bead = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        strokeWidth = 1.4f
        strokeCap = Paint.Cap.ROUND
        style = Paint.Style.STROKE
    }
    val ripple = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (night) Color.rgb(143, 165, 191) else Color.rgb(208, 222, 230)
        style = Paint.Style.STROKE
    }
    val veil = Paint().apply { color = if (night) Color.rgb(17, 29, 46) else Color.rgb(39, 53, 70) }
    val air = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(0f, 0f, 1f, intArrayOf(tone, tone and 0x00ffffff), floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
    }
    val horizon = Paint().apply {
        shader = LinearGradient(0f, 0f, 0f, 652f,
            intArrayOf(tone and 0x00ffffff, tone, tone, tone and 0x00ffffff),
            if (fog) floatArrayOf(0f, 0.55f, 0.75f, 1f) else floatArrayOf(0f, 0.64f, 0.77f, 1f),
            Shader.TileMode.CLAMP)
    }
}

private fun weatherSprite(snow: Boolean): Bitmap {
    val width = if (snow) 24 else 12
    val height = if (snow) 24 else 96
    val image = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    val canvas = Canvas(image)
    if (snow) {
        paint.shader = RadialGradient(12f, 12f, 12f,
            intArrayOf(0xFFF0F4F7.toInt(), 0xC0EDF2F5.toInt(), 0x00EDF2F5),
            floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP)
        canvas.drawCircle(12f, 12f, 12f, paint)
    } else {
        paint.strokeWidth = 6f
        paint.strokeCap = Paint.Cap.ROUND
        paint.shader = LinearGradient(0f, 0f, 0f, 96f,
            intArrayOf(0x00DDE8EF, 0xE0DDE8EF.toInt(), 0x00DDE8EF),
            floatArrayOf(0f, 0.78f, 1f), Shader.TileMode.CLAMP)
        canvas.drawLine(6f, 0f, 6f, 96f, paint)
    }
    return image
}
