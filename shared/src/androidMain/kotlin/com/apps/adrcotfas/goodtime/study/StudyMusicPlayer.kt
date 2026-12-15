package com.apps.adrcotfas.goodtime.study

import android.graphics.Bitmap
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

private val PlayerSecondary = DeskHint
private val PlayerEdge = Color(0xFF8D8881)

@Composable
internal fun StudyMusicPlayer(
    modifier: Modifier,
    playback: StudyPlayback,
    visible: Boolean,
    bridge: StudyMediaBridge,
    chooseMusic: () -> Unit,
    openMusic: () -> Unit,
) {
    val ready = playback.authorized && playback.source != null
    val title = when {
        playback.starting -> "正在唤醒播放器…"
        playback.title.isNotBlank() -> playback.title
        playback.source == null -> "选择音乐来源"
        !playback.authorized -> "开启音乐控制"
        else -> "播放音乐"
    }
    val subtitle = playback.artist.ifBlank { playback.source?.label.orEmpty() }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        color = DeskPaper,
        contentColor = DeskTitle,
        shadowElevation = 5.dp,
        border = PaperEdge,
    ) {
        Column(
            Modifier
                .background(DeskSheen)
                .padding(start = 12.dp, top = 9.dp, end = 10.dp, bottom = 9.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val hasRecord = playback.artwork != null || playback.playing
                val changedTrack = recentlyChanged(playback.title to playback.artist, 560L)
                val action = when {
                    playback.starting || (playback.playing && changedTrack) -> StickerAction.Listening
                    playback.playing -> StickerAction.Singing
                    playback.connected && (playback.title.isNotBlank() || playback.canToggle) -> StickerAction.Paused
                    else -> StickerAction.Vinyl
                }
                Box(
                    Modifier.width(if (hasRecord) 86.dp else 61.dp).height(61.dp)
                        .clickable(onClickLabel = "选择音乐来源", onClick = chooseMusic),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (hasRecord) Box(Modifier.align(Alignment.CenterEnd)) {
                        VinylRecord(playback.artwork, playback.playing)
                    }
                    GifSticker(action, Modifier.size(if (hasRecord) 46.dp else 56.dp), visible)
                }
                Column(Modifier.weight(1f).clickable(onClickLabel = "选择播放器", onClick = chooseMusic).padding(start = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            color = PlayerSecondary,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                MusicPlayButton(playback, onClick = {
                    if (playback.source != null) bridge.toggle() else chooseMusic()
                })
                IconButton(onClick = if (ready) openMusic else chooseMusic, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = if (ready) Icons.AutoMirrored.Outlined.OpenInNew else Icons.Outlined.Tune,
                        contentDescription = if (ready) "打开音乐应用" else "音乐设置",
                        modifier = Modifier.size(17.dp),
                        tint = PlayerSecondary,
                    )
                }
            }

            if (playback.duration > 0) {
                TrackProgress(playback, bridge)
            }
            if (playback.connected && (playback.canPrevious || playback.canSkip)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = bridge::previous, enabled = playback.canPrevious, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Filled.SkipPrevious, "上一首", Modifier.size(21.dp), tint = DeskAccent.copy(alpha = if (playback.canPrevious) 1f else 0.32f))
                    }
                    IconButton(onClick = bridge::next, enabled = playback.canSkip, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Filled.SkipNext, "下一首", Modifier.size(21.dp), tint = DeskAccent.copy(alpha = if (playback.canSkip) 1f else 0.32f))
                    }
                }
            }
            playback.startMessage?.let {
                Text(
                    text = it,
                    modifier = Modifier.padding(horizontal = 2.dp, vertical = 3.dp),
                    color = PlayerSecondary,
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }
    }
}

@Composable
private fun MusicPlayButton(
    playback: StudyPlayback,
    onClick: () -> Unit,
) {
    val enabled = !playback.starting && (!playback.playing || playback.canToggle)
    val playing = playback.playing
    val description = when {
        playback.starting -> "正在启动播放"
        playback.source == null -> "选择音乐来源"
        !playback.authorized -> "授权系统音乐控制"
        playing -> "暂停"
        else -> "播放"
    }
    IconButton(onClick = onClick, enabled = enabled, modifier = Modifier.size(48.dp).semantics {
        contentDescription = description
    }) {
        Box(
            Modifier
                .size(34.dp)
                .background(DeskAccent, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (playback.starting) {
                CircularProgressIndicator(Modifier.size(14.dp), color = DeskPaper, strokeWidth = 1.6.dp)
            } else {
                Icon(
                    imageVector = if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = DeskPaper.copy(alpha = if (enabled) 1f else 0.42f),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TrackProgress(playback: StudyPlayback, bridge: StudyMediaBridge) {
    var position by remember(playback) { mutableLongStateOf(bridge.position(playback)) }
    var drag by remember(playback.source, playback.title, playback.duration) { mutableStateOf<Float?>(null) }
    LaunchedEffect(playback) {
        while (playback.playing) {
            delay(350)
            position = bridge.position(playback)
        }
    }
    val progress = drag ?: (position.toFloat() / playback.duration)
    Column(Modifier.fillMaxWidth().padding(horizontal = 3.dp)) {
        if (playback.canSeek) {
            Slider(
                value = progress,
                onValueChange = { drag = it },
                onValueChangeFinished = {
                    drag?.let {
                        position = (it * playback.duration).toLong()
                        bridge.seek(it)
                    }
                    drag = null
                },
                modifier = Modifier.fillMaxWidth().height(32.dp).semantics { contentDescription = "播放进度" },
                thumb = { Box(Modifier.size(9.dp).background(DeskAccent, CircleShape)) },
                track = { state -> ProgressRail(state.value) },
            )
        } else {
            Box(Modifier.fillMaxWidth().height(17.dp), contentAlignment = Alignment.Center) { ProgressRail(progress) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatTrackTime((progress * playback.duration).toLong()), color = PlayerSecondary, style = MaterialTheme.typography.labelSmall)
            Text(formatTrackTime(playback.duration), color = PlayerSecondary, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun ProgressRail(progress: Float) {
    Canvas(Modifier.fillMaxWidth().height(3.dp)) {
        val inset = size.height / 2f
        val start = Offset(inset, center.y)
        val end = Offset(size.width - inset, center.y)
        drawLine(DeskAccent.copy(alpha = 0.23f), start, end, size.height, StrokeCap.Round)
        if (progress > 0f) {
            drawLine(DeskAccent, start, Offset(start.x + (end.x - start.x) * progress, center.y), size.height, StrokeCap.Round)
        }
    }
}

@Composable
private fun VinylRecord(artwork: Bitmap?, moving: Boolean) {
    val rotating = moving && studyClockMotionEnabled()
    val angle = remember { Animatable(0f) }
    LaunchedEffect(rotating) {
        if (!rotating) return@LaunchedEffect
        while (true) {
            val millis = (((360f - angle.value) / 360f) * 14_000).toInt().coerceAtLeast(1)
            angle.animateTo(360f, tween(millis, easing = LinearEasing))
            angle.snapTo(0f)
        }
    }
    Box(
        Modifier.size(61.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(55.dp)
                .graphicsLayer { rotationZ = angle.value }
                .drawWithCache {
                    val disc = size.minDimension / 2f
                    val vinyl = Brush.sweepGradient(
                        0f to Color(0xFF151316),
                        0.16f to Color(0xFF282429),
                        0.24f to Color(0xFF5A4943),
                        0.31f to Color(0xFF201C20),
                        0.63f to Color(0xFF18171B),
                        0.73f to Color(0xFF41363A),
                        0.84f to Color(0xFF252126),
                        1f to Color(0xFF151316),
                    )
                    onDrawBehind {
                        drawCircle(vinyl, radius = disc)
                        drawCircle(PlayerEdge.copy(alpha = 0.62f), radius = disc - 0.5.dp.toPx(), style = Stroke(0.65.dp.toPx()))
                        for (groove in 0..9) {
                            drawCircle(
                                Color(0xFFE0C3AF).copy(alpha = if (groove % 3 == 0) 0.18f else 0.07f),
                                radius = disc * (0.48f + groove * 0.05f),
                                style = Stroke(0.45.dp.toPx()),
                            )
                        }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            if (artwork != null) {
                val cover = remember(artwork) { artwork.asImageBitmap() }
                Image(cover, null, Modifier.size(25.dp).clip(CircleShape), contentScale = ContentScale.Crop)
            } else {
                Box(
                    Modifier.size(25.dp)
                        .background(Brush.linearGradient(listOf(Color(0xFFC0C5CE), Color(0xFF8B98A7))), CircleShape)
                        .border(0.5.dp, Color(0x77E6CCB2), CircleShape),
                )
            }
            Box(Modifier.size(4.dp).background(Color(0xFF211A18), CircleShape))
        }
        Canvas(Modifier.matchParentSize()) {
            val pivot = Offset(size.width * 0.89f, size.height * 0.19f)
            val elbow = Offset(size.width * 0.85f, size.height * 0.50f)
            val tip = Offset(size.width * 0.73f, size.height * 0.65f)
            drawLine(PlayerEdge, pivot, elbow, 1.65.dp.toPx(), StrokeCap.Round)
            drawLine(DeskAccent, elbow, tip, 1.65.dp.toPx(), StrokeCap.Round)
            drawCircle(PlayerEdge, 2.7.dp.toPx(), pivot)
            drawCircle(DeskAccent, 1.05.dp.toPx(), pivot)
            drawCircle(DeskAccent, 1.6.dp.toPx(), tip)
        }
    }
}

private fun formatTrackTime(milliseconds: Long): String {
    val seconds = milliseconds / 1000
    return "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"
}
