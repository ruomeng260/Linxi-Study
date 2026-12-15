package com.apps.adrcotfas.goodtime.study

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.LightingColorFilter
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.res.imageResource
import com.apps.adrcotfas.goodtime.R

@Composable
internal fun WorldWindow(photo: Bitmap, period: CoastPeriod) {
    val window = remember { RectF(WINDOW_BOUNDS) }
    val photoBounds = remember(photo) {
        val scale = maxOf(window.width() / photo.width, window.height() / photo.height)
        val width = photo.width * scale
        val height = photo.height * scale
        RectF(
            window.centerX() - width / 2,
            window.centerY() - height / 2,
            window.centerX() + width / 2,
            window.centerY() + height / 2,
        )
    }
    val photoPaint = remember(period) {
        Paint(Paint.FILTER_BITMAP_FLAG).apply {
            val tint = when (period) {
                CoastPeriod.Morning -> 0xFFEDE1D2
                CoastPeriod.Day -> 0xFFFFFFFF
                CoastPeriod.Evening -> 0xFFCDB6A0
                CoastPeriod.Night -> 0xFF5D739C
            }
            colorFilter = LightingColorFilter(tint.toInt(), 0)
        }
    }
    WindowSceneLayer { native -> native.drawBitmap(photo, null, photoBounds, photoPaint) }
}

private val WINDOW_BOUNDS = RectF(203f, 0f, 1421f, 652f)

@Composable
internal fun WindowSceneLayer(drawWindow: (AndroidCanvas) -> Unit) {
    val mask = ImageBitmap.imageResource(R.drawable.study_window_mask).asAndroidBitmap()
    val maskPaint = remember {
        Paint(Paint.FILTER_BITMAP_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
        }
    }
    Canvas(Modifier.fillMaxSize()) {
        val scale = maxOf(size.width / mask.width, size.height / mask.height)
        drawIntoCanvas { canvas ->
            val native = canvas.nativeCanvas
            val scene = native.save()
            native.translate(
                (size.width - mask.width * scale) / 2,
                (size.height - mask.height * scale) / 2,
            )
            native.scale(scale, scale)
            native.clipRect(WINDOW_BOUNDS)
            val layer = native.saveLayer(WINDOW_BOUNDS, null)
            drawWindow(native)
            native.drawBitmap(mask, 0f, 0f, maskPaint)
            native.restoreToCount(layer)
            native.restoreToCount(scene)
        }
    }
}
