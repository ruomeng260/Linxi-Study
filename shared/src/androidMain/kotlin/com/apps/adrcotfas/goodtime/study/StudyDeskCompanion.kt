package com.apps.adrcotfas.goodtime.study

import android.animation.ValueAnimator
import android.content.Context
import android.content.SharedPreferences
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay

internal enum class DeskCompanionPosition(val title: String) {
    LEFT("左侧"), RIGHT("右侧"), HIDDEN("隐藏"),
}

internal data class DeskCompanionSettings(
    val position: DeskCompanionPosition,
    val motion: Boolean,
    val voiceEnabled: Boolean,
)

@Composable
internal fun rememberDeskCompanionSettings(): DeskCompanionSettings {
    val context = LocalContext.current
    if (CompanionPack.get(context) == null) return DeskCompanionSettings(DeskCompanionPosition.HIDDEN, false, false)
    val preferences = remember(context) { scenePreferences(context) }
    var state by remember(preferences) { mutableStateOf(preferences.companionSettings()) }
    DisposableEffect(preferences) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { prefs, _ ->
            state = prefs.companionSettings()
        }
        preferences.registerOnSharedPreferenceChangeListener(listener)
        onDispose { preferences.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return state
}

private fun SharedPreferences.companionSettings() = DeskCompanionSettings(
    position = DeskCompanionPosition.entries.firstOrNull { it.name == getString("companion_position", null) }
        ?: DeskCompanionPosition.LEFT,
    motion = getBoolean(SCENE_MOTION, true),
    voiceEnabled = getBoolean(COMPANION_VOICE_ENABLED, true),
)

private const val COMPANION_VOICE_ENABLED = "companion_voice_enabled"

@Composable
internal fun DeskCompanionSettingsControls() {
    val context = LocalContext.current
    val prefs = remember(context) { scenePreferences(context) }
    val settings = rememberDeskCompanionSettings()
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        DeskCompanionPosition.entries.forEach { position ->
            FilterChip(
                selected = position == settings.position,
                onClick = { prefs.edit().putString("companion_position", position.name).apply() },
                label = { Text(position.title) },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DeskCompanionVoiceControls(voice: CompanionVoicePlayer) {
    val context = LocalContext.current
    val prefs = remember(context) { scenePreferences(context) }
    val settings = rememberDeskCompanionSettings()
    var resumed by remember { mutableStateOf(false) }
    LifecycleResumeEffect(Unit) {
        resumed = true
        onPauseOrDispose { resumed = false }
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text("学习时听若霖说话", modifier = Modifier.weight(1f))
        Switch(
            checked = settings.voiceEnabled,
            onCheckedChange = { prefs.edit().putBoolean(COMPANION_VOICE_ENABLED, it).apply() },
            modifier = Modifier.semantics { contentDescription = "语音陪伴" },
        )
    }
    Text("若霖 · 轻酥陪读  ·  ${CompanionVoice.entries.sumOf { it.lines.size }} 句", style = MaterialTheme.typography.titleSmall)
    Text("轻触若霖，她会抬头回应。专注时安静陪读，休息时一起放松，听歌时偶尔跟着节奏动一动。", style = MaterialTheme.typography.bodySmall)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        CompanionVoice.entries.filter { it.ordinal < CompanionVoice.TEA.ordinal }.forEach { line ->
            FilterChip(
                selected = voice.previewVoice == line,
                enabled = resumed,
                onClick = { voice.play(line, preview = true) },
                label = { Text(line.title) },
            )
        }
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(64.dp), contentAlignment = Alignment.Center) {
            RuolinSticker(voice.currentLine?.face ?: RuolinFace.Attentive, Modifier.size(56.dp))
        }
        Text(
            when {
                voice.previewFailed -> voice.failureReason
                voice.playing != null && voice.currentLine == null -> "准备播放…"
                voice.playing == null && voice.previewVoice != null -> "点选场景换一句，或重听上一句。"
                else -> voice.previewVoice?.let {
                    "${voice.previewIndex + 1}/${it.lines.size}  ${it.lines[voice.previewIndex].text}"
                } ?: "点选场景试听，再点一次换一句。"
            },
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodySmall,
        )
        if (voice.playing != null) {
            TextButton(onClick = voice::stop) { Text("停止") }
        } else voice.previewVoice?.let { selected ->
            TextButton(enabled = resumed, onClick = { voice.play(selected, preview = true, replay = true) }) {
                Text("重听")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DeskCompanionPreview(settings: DeskCompanionSettings, speaker: CompanionVoicePlayer) {
    var action by remember { mutableStateOf<CompanionCue?>(null) }
    var lastSelected by remember { mutableStateOf<CompanionAction?>(null) }
    var resumed by remember { mutableStateOf(false) }
    LifecycleResumeEffect(Unit) {
        resumed = true
        onPauseOrDispose { resumed = false }
    }
    LaunchedEffect(settings.voiceEnabled) { if (!settings.voiceEnabled) speaker.stop() }
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        CompanionPlayer(
            settings = settings,
            active = resumed,
            cue = action,
            cycle = when (lastSelected) {
                in restOnlyActions -> DeskCycle.REST
                CompanionAction.READING, null -> DeskCycle.IDLE
                else -> DeskCycle.FOCUS
            },
            modifier = Modifier.width(168.dp).aspectRatio(COMPANION_ASPECT_RATIO),
            description = "旅行装看书待机",
            onDispatched = { if (action === it) action = null },
            onStarted = { cue ->
                if (!cue.automatic && resumed && settings.voiceEnabled) speaker.play(cue.voice ?: cue.action.line, preview = true)
            },
        )
    }
    Text(
        when {
            !settings.voiceEnabled -> "语音陪伴已关闭"
            speaker.previewFailed -> speaker.failureReason
            speaker.currentLine != null -> speaker.currentLine?.text.orEmpty()
            else -> lastSelected?.trigger ?: "选一个动作，听听若霖怎么说"
        },
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.fillMaxWidth(),
        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        CompanionAction.entries.forEach { entry ->
            FilterChip(
                selected = entry == lastSelected,
                enabled = settings.motion && ValueAnimator.areAnimatorsEnabled(),
                onClick = {
                    speaker.stop()
                    lastSelected = entry
                    action = CompanionCue(entry)
                },
                label = { Text(entry.title) },
            )
        }
    }

}

@Composable
internal fun DeskCompanion(
    repository: StudyRepository,
    settings: DeskCompanionSettings,
    available: Boolean,
    idle: Boolean,
    focusing: Boolean,
    resting: Boolean,
    restRunning: Boolean,
    musicPlaying: Boolean,
    modifier: Modifier,
    onFeedback: (CompanionCue) -> Unit,
) {
    val queue by repository.companionCues.collectAsStateWithLifecycle()
    val cue = queue.firstOrNull()
    var ambient by remember { mutableStateOf<CompanionCue?>(null) }
    var greeted by rememberSaveable { mutableStateOf(false) }
    var resumed by remember { mutableStateOf(false) }
    var systemMotion by remember { mutableStateOf(ValueAnimator.areAnimatorsEnabled()) }
    LifecycleResumeEffect(Unit) {
        resumed = true
        systemMotion = ValueAnimator.areAnimatorsEnabled()
        onPauseOrDispose { resumed = false }
    }
    val visible = settings.position != DeskCompanionPosition.HIDDEN
    val motion = visible && settings.motion && systemMotion
    val active = available && resumed
    val voiceActive = active && visible && settings.voiceEnabled
    val voice = rememberCompanionVoicePlayer(voiceActive)
    val sceneStart = remember(active, idle, focusing, restRunning, musicPlaying, voiceActive) {
        android.os.SystemClock.elapsedRealtime()
    }
    var lastSpoken by remember { mutableStateOf(0L) }
    var lastAmbient by remember { mutableStateOf<CompanionVoice?>(null) }
    fun isCurrent(line: CompanionVoice): Boolean = when (line) {
        CompanionVoice.GREETING, CompanionVoice.STOP -> idle
        CompanionVoice.PAUSE -> !idle && !focusing && !resting
        CompanionVoice.EXTEND -> !idle && !resting
        CompanionVoice.FOCUS, CompanionVoice.RESUME -> focusing
        CompanionVoice.STRETCH, CompanionVoice.TEA -> resting || idle
        CompanionVoice.SWING, CompanionVoice.EYES,
        CompanionVoice.REST -> resting
        CompanionVoice.LISTEN, CompanionVoice.PIANO -> (idle || focusing) && musicPlaying
        CompanionVoice.PEEK, CompanionVoice.WINDOW -> idle
        CompanionVoice.ANSWER -> idle || focusing
        CompanionVoice.CALCULATE, CompanionVoice.TRACE, CompanionVoice.CLOSE -> focusing
        CompanionVoice.BOAT -> idle && !musicPlaying
        CompanionVoice.PAGE -> idle || focusing
        CompanionVoice.READ -> !resting
        else -> true
    }
    fun deliver(cue: CompanionCue) {
        if (cue.expired) return
        if (cue.voice == CompanionVoice.STOP) greeted = true
        val line = cue.voice
        if (line != null && !isCurrent(line)) return
        if (cue.interaction) greeted = true
        if (cue.automatic) {
            // Visual responses are frequent. Spoken asides leave time for the reader.
            if ((!idle && !focusing && !restRunning) || !voiceActive || voice.playing != null || line == lastAmbient || queue.isNotEmpty()) return
            if (focusing && (line == CompanionVoice.LISTEN || line == CompanionVoice.PIANO)) return
            val quietFor = when {
                focusing -> 240_000L
                resting -> 48_000L
                musicPlaying -> 85_000L
                else -> 40_000L
            }
            val now = android.os.SystemClock.elapsedRealtime()
            val settleFor = when {
                focusing -> 75_000L
                resting -> 18_000L
                musicPlaying -> 3_000L
                else -> 12_000L
            }
            if (now - sceneStart < settleFor || (lastSpoken != 0L && now - lastSpoken < quietFor)) return
        }
        val spoken = if (voiceActive && line != null) voice.play(line, contextual = idle && (line == CompanionVoice.GREETING || line == CompanionVoice.ACKNOWLEDGE)) else null
        if (spoken != null) {
            lastSpoken = android.os.SystemClock.elapsedRealtime()
            if (cue.automatic) lastAmbient = line
            val caption = cue.subject?.takeIf { it.isNotBlank() }?.let { "「$it」\n$spoken" } ?: spoken
            onFeedback(CompanionCue(cue.action, caption, cue.completedSession, line, speaker = voice))
        } else if (cue.message != null) onFeedback(cue)
    }
    LaunchedEffect(idle, focusing, resting, restRunning, musicPlaying) {
        if (voice.playing?.let { !isCurrent(it) } == true) voice.stop()
    }
    val queued by rememberUpdatedState(cue)
    LaunchedEffect(active, cue, motion, idle, focusing, resting, musicPlaying) {
        if (!active || cue == null) return@LaunchedEffect
        if (cue.interaction) greeted = true
        if (cue.voice?.let { !isCurrent(it) } == true && !cue.expired) {
            // The repository event may arrive just before Compose receives the new timer state.
            delay(450L)
            repository.consumeCompanionCue(cue)
        } else if (cue.expired || !motion) {
            repository.consumeCompanionCue(cue)
            if (!motion) deliver(cue)
        }
    }
    LaunchedEffect(active, idle, focusing, restRunning, motion, voiceActive, musicPlaying) {
        ambient = null
        if (!active) return@LaunchedEffect
        if (idle && !musicPlaying && !greeted && (motion || voiceActive)) {
            delay(5_000L)
            if (queued == null && !greeted) {
                greeted = true
                val greeting = CompanionCue(
                    CompanionAction.WAVE,
                    CompanionVoice.GREETING.lines.first().text,
                    voice = CompanionVoice.GREETING,
                )
                if (motion) ambient = greeting else deliver(greeting)
            }
        }
    }
    if (visible) CompanionPlayer(
        settings, active, (cue?.takeIf { it.voice?.let(::isCurrent) != false } ?: ambient)?.takeIf { motion },
        modifier,
        onDispatched = { dispatched ->
            if (dispatched === ambient) ambient = null else repository.consumeCompanionCue(dispatched)
        },
        onStarted = ::deliver,
        deskLight = rememberCharacterLight(settings.position, motion && active),
        resting = resting,
        musicPlaying = musicPlaying,
        cycle = when {
            resting -> DeskCycle.REST
            focusing -> DeskCycle.FOCUS
            idle && musicPlaying -> DeskCycle.MUSIC
            idle -> DeskCycle.IDLE
            else -> DeskCycle.FOCUS
        },
    )
}

@Composable
private fun CompanionPlayer(
    settings: DeskCompanionSettings,
    active: Boolean,
    cue: CompanionCue?,
    modifier: Modifier,
    onDispatched: (CompanionCue) -> Unit,
    onStarted: (CompanionCue) -> Unit = {},
    description: String = "书桌陪伴角色",
    resting: Boolean? = null,
    initialResting: Boolean = false,
    deskLight: Int? = null,
    cycle: DeskCycle? = null,
    musicPlaying: Boolean = false,
) {
    var systemMotion by remember { mutableStateOf(ValueAnimator.areAnimatorsEnabled()) }
    LifecycleResumeEffect(Unit) {
        systemMotion = ValueAnimator.areAnimatorsEnabled()
        onPauseOrDispose {}
    }
    val motion = settings.motion && systemMotion
    AndroidView(
        factory = { CompanionAnimationView(it, initialResting) },
        modifier = modifier.semantics { contentDescription = description },
        update = { view ->
            view.setDeskLight(deskLight)
            view.configure(active, motion, resting, cue, onDispatched, onStarted, cycle, musicPlaying)
        },
        onRelease = CompanionAnimationView::dispose,
    )
}

internal const val COMPANION_ASPECT_RATIO = 384f / 448f
// The extra 128 transparent pixels are above the old stage. Keep the approved
// reading artwork at exactly the same screen size and desk position.
internal const val COMPANION_FOOT_OFFSET = .80f + 128f / 384f

@Composable
internal fun CompletionCompanion(
    settings: DeskCompanionSettings,
    sessionStartTime: Long,
    isBreak: Boolean,
) {
    if (settings.position == DeskCompanionPosition.HIDDEN) return
    var dispatched by rememberSaveable(sessionStartTime, isBreak) { mutableStateOf(false) }
    var resumed by remember { mutableStateOf(false) }
    var systemMotion by remember { mutableStateOf(ValueAnimator.areAnimatorsEnabled()) }
    LifecycleResumeEffect(Unit) {
        resumed = true
        systemMotion = ValueAnimator.areAnimatorsEnabled()
        onPauseOrDispose { resumed = false }
    }
    val animationCue = remember(sessionStartTime, isBreak) {
        CompanionCue(if (isBreak) CompanionAction.READ else CompanionAction.CELEBRATE)
    }
    val motion = settings.motion && systemMotion
    CompanionPlayer(
        settings = settings,
        active = resumed,
        cue = animationCue.takeUnless { dispatched },
        modifier = Modifier.width(102.dp).aspectRatio(COMPANION_ASPECT_RATIO),
        onDispatched = { dispatched = true },
        initialResting = isBreak,
    )
}

