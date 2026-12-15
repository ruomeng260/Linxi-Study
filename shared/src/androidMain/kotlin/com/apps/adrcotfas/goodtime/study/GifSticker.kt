package com.apps.adrcotfas.goodtime.study

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.delay

internal enum class StickerAction(val gif: String, val still: RuolinFace) {
    Vinyl("ruolin_vinyl", RuolinFace.Vinyl),
    Listening("ruolin_listening", RuolinFace.Vinyl),
    Singing("ruolin_singing", RuolinFace.Singing),
    Paused("ruolin_paused", RuolinFace.PausedMusic),
    Pencil("ruolin_pencil", RuolinFace.Pencil),
    Writing("ruolin_write", RuolinFace.Notes),
    Trophy("ruolin_trophy", RuolinFace.Cup),
    Calendar("ruolin_calendar", RuolinFace.Week),
    Alarm("ruolin_reminder", RuolinFace.Reminder),
    Sleep("ruolin_sleep", RuolinFace.Goodnight),
}

// A new edit cancels the pending return to idle without restarting the pen stroke.
@Composable
internal fun recentlyChanged(value: Any?, holdMillis: Long = 950L): Boolean {
    var previous by remember { mutableStateOf(value) }
    var active by remember { mutableStateOf(false) }
    LaunchedEffect(value) {
        if (previous == value) return@LaunchedEffect
        previous = value
        active = true
        delay(holdMillis)
        active = false
    }
    return active
}

@Composable
internal fun GifSticker(action: StickerAction, modifier: Modifier, visible: Boolean = true) {
    if (CompanionPack.get(androidx.compose.ui.platform.LocalContext.current) == null) return
    if (!visible || !studyClockMotionEnabled()) {
        RuolinSticker(action.still, modifier)
        return
    }
    Crossfade(action, modifier, animationSpec = tween(125), label = "Sticker action") { clip ->
        key(clip) {
            // Small stickers are frequently removed when a sheet opens. Keep
            // their frame scheduling on the view, away from HWUI native callbacks.
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { StickerMovieView(it, clip.gif) },
            )
        }
    }
}

@Suppress("DEPRECATION")
private class StickerMovieView(context: android.content.Context, gif: String) : android.view.View(context) {
    private val movie = requireNotNull(CompanionPack.get(context)).read("sticker/$gif.gif").let { android.graphics.Movie.decodeByteArray(it, 0, it.size) }
    private val start = android.os.SystemClock.uptimeMillis()

    init { setLayerType(LAYER_TYPE_SOFTWARE, null) }

    override fun onDraw(canvas: android.graphics.Canvas) {
        val frame = movie ?: return
        val duration = frame.duration().coerceAtLeast(1)
        frame.setTime(((android.os.SystemClock.uptimeMillis() - start) % duration).toInt())
        canvas.scale(width.toFloat() / frame.width(), height.toFloat() / frame.height())
        frame.draw(canvas, 0f, 0f)
        postInvalidateDelayed(50L)
    }
}

