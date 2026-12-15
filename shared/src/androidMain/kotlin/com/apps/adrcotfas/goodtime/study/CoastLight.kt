package com.apps.adrcotfas.goodtime.study

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import kotlin.math.sin

// Positions follow the original 1536 × 1024 room art. Keep all light outside the window.
internal class CoastLight(period: CoastPeriod) {
    private val night = period == CoastPeriod.Night
    private val sunX = when (period) {
        CoastPeriod.Night -> 448f
        CoastPeriod.Day -> 277f
        else -> 346f
    }
    private val sunY = when (period) {
        CoastPeriod.Morning -> 405f
        CoastPeriod.Day -> 48f
        CoastPeriod.Evening -> 383f
        CoastPeriod.Night -> 270f
    }
    private val light = when (period) {
        CoastPeriod.Morning -> 0xFFFFDA96.toInt()
        CoastPeriod.Day -> 0xFFE2FAFF.toInt()
        CoastPeriod.Evening -> 0xFFFFB478.toInt()
        CoastPeriod.Night -> 0xFFFFE6C1.toInt()
    }
    private val zenith = when (period) {
        CoastPeriod.Morning -> 0xFF7268AE.toInt()
        CoastPeriod.Day -> 0xFF1064B4.toInt()
        CoastPeriod.Evening -> 0xFF9D678E.toInt()
        CoastPeriod.Night -> 0xFF1D1649.toInt()
    }
    private val sky = Paint().apply {
        shader = LinearGradient(0f, 40f, 0f, 543f,
            intArrayOf(zenith, zenith and 0xffffff, light, light and 0xffffff),
            floatArrayOf(0f, .53f, .79f, 1f), Shader.TileMode.CLAMP)
    }
    private val glow = Paint().apply {
        shader = RadialGradient(sunX, sunY, if (night) 134f else 280f,
            intArrayOf(light, (light and 0xffffff) or 0x52000000, light and 0xffffff),
            floatArrayOf(0f, .4f, 1f), Shader.TileMode.CLAMP)
    }
    private val water = Paint().apply {
        shader = LinearGradient(0f, 478f, 0f, 654f, Color.TRANSPARENT,
            if (night) 0xFF214683.toInt() else 0xFF097C92.toInt(), Shader.TileMode.CLAMP)
    }
    private val reflection = Paint().apply {
        shader = RadialGradient(0f, 0f, 1f, light, light and 0xffffff, Shader.TileMode.CLAMP)
    }

    fun draw(canvas: Canvas, t: Float, clarity: Float, reduced: Boolean) {
        val breath = .5f + .5f * sin(t * .53f)
        sky.alpha = (clarity * if (night) 37f else 51f).toInt()
        canvas.drawRect(203f, 0f, 1421f, 543f, sky)
        glow.alpha = ((65f + 49f * breath) * clarity).toInt()
        canvas.drawRect(203f, 0f, 1421f, 654f, glow)
        water.alpha = (clarity * 52f).toInt()
        canvas.drawRect(203f, 478f, 1421f, 654f, water)
        // The original animated sea supplies every wave. Only modulate the broad reflected light.
        canvas.save()
        canvas.translate(sunX, 551f)
        canvas.scale(72f + breath * 11f, 77f)
        reflection.alpha = ((9f + breath * (if (reduced) 6f else 12f)) * clarity).toInt()
        canvas.drawCircle(0f, 0f, 1f, reflection)
        canvas.restore()
    }
}
