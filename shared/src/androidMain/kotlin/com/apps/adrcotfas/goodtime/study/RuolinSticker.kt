package com.apps.adrcotfas.goodtime.study

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.MutableStateFlow

// Row-major order in each transparent 3 x 3 atlas.
internal enum class RuolinFace {
    Wave, Listen, Shy, Star, Heart, Laugh, Think, Sleep, Bye,
    Read, Write, Idea, Alarm, Check, Trophy, Tea, Stretch, Quiet,
    Sun, Cloud, Rain, Snow, Fog, Dawn, Lunch, Moon, Lamp,
    Invite, Peek, Curious, Oops, LendPen, Drowsy, Touched, Window, Attentive,
    Phone, Ready, OpenBook, Trace, Flip, Pencil, Calendar, Watch, Bookmark,
    Clap, Thumb, Confetti, Medal, Victory, GoldStar, Cheer, Stamp, CloseBook,
    Water, Eyes, Shoulder, Plant, Cushion, Music, Snack, Walk, Breathe,
    Wake, Breakfast, Sunshine, Sunset, Cocoa, MoonHug, Umbrella, Snowflake, Scarf,
    Vinyl, Singing, PausedMusic, Clipboard, Notes, Cup, Week, Reminder, Goodnight,
}

internal val timerSpeech = MutableStateFlow<CompanionVoiceLine?>(null)

@Composable
internal fun RuolinSticker(line: CompanionVoiceLine, modifier: Modifier = Modifier.size(64.dp)) {
    RuolinSticker(line.face, modifier)
}

@Composable
internal fun RuolinSticker(face: RuolinFace, modifier: Modifier) {
    val index = face.ordinal
    val pack = CompanionPack.get(LocalContext.current) ?: return
    val atlas = when (index / 9) {
        0 -> "ruolin_social"
        1 -> "ruolin_study"
        2 -> "ruolin_weather"
        3 -> "ruolin_chat"
        4 -> "ruolin_focus"
        5 -> "ruolin_win"
        6 -> "ruolin_rest"
        7 -> "ruolin_day"
        8 -> "ruolin_desk"
        else -> error("Missing sticker sheet for $face")
    }
    val sheet = remember(atlas) { pack.bitmap("sticker/$atlas.webp").asImageBitmap() }
    Canvas(modifier) {
        val cell = sheet.width / 3
        // The next row's hat reaches into the bottom of the pencil cell.
        val bottomInset = if (face == RuolinFace.Pencil) 5 else 0
        drawImage(
            sheet,
            srcOffset = IntOffset(index % 3 * cell, index % 9 / 3 * cell),
            srcSize = IntSize(cell, cell - bottomInset),
            dstSize = IntSize(size.width.toInt(), (size.height * (cell - bottomInset) / cell).toInt()),
        )
    }
}
