/**
 *     Goodtime Productivity
 *     Copyright (C) 2025 Adrian Cotfas
 *
 *     This program is free software: you can redistribute it and/or modify
 *     it under the terms of the GNU General Public License as published by
 *     the Free Software Foundation, either version 3 of the License, or
 *     (at your option) any later version.
 *
 *     This program is distributed in the hope that it will be useful,
 *     but WITHOUT ANY WARRANTY; without even the implied warranty of
 *     MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *     GNU General Public License for more details.
 *
 *     You should have received a copy of the GNU General Public License
 *     along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package com.apps.adrcotfas.goodtime.study

import android.animation.ValueAnimator
import android.app.TimePickerDialog
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.LocalActivity
import androidx.activity.result.contract.ActivityResultContracts
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.togetherWith
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.view.View
import android.view.Window
import android.provider.Settings
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.flow.MutableSharedFlow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Landscape
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.OndemandVideo
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import com.apps.adrcotfas.goodtime.bl.TimerType
import androidx.compose.material3.TextButton
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.app.NotificationManagerCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.apps.adrcotfas.goodtime.R
import goodtime_productivity.shared.generated.resources.Res
import goodtime_productivity.shared.generated.resources.nunito
import org.jetbrains.compose.resources.Font
import com.apps.adrcotfas.goodtime.common.askForDisableBatteryOptimization
import com.apps.adrcotfas.goodtime.common.getVersionName
import com.apps.adrcotfas.goodtime.common.isIgnoringBatteryOptimizations
import com.apps.adrcotfas.goodtime.settings.SettingsPreferenceSection
import com.apps.adrcotfas.goodtime.settings.SettingsPreferences
import com.apps.adrcotfas.goodtime.settings.StudyIcon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.compose.koinInject
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val deskSwipes = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

@Composable
internal actual fun studyClockMotionEnabled(): Boolean {
    val context = LocalContext.current
    val preferences = remember(context) { scenePreferences(context) }
    var motion by remember(preferences) { mutableStateOf(preferences.getBoolean(SCENE_MOTION, true)) }
    var resumed by remember { mutableStateOf(false) }
    LifecycleResumeEffect(preferences) {
        resumed = true
        onPauseOrDispose { resumed = false }
    }
    DisposableEffect(preferences) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { prefs, key ->
            if (key == SCENE_MOTION) motion = prefs.getBoolean(SCENE_MOTION, true)
        }
        preferences.registerOnSharedPreferenceChangeListener(listener)
        onDispose { preferences.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return resumed && motion && ValueAnimator.areAnimatorsEnabled()
}

@Composable
actual fun StudySceneBackground(modifier: Modifier, isTimerActive: Boolean) {
    val context = LocalContext.current.applicationContext
    val now = rememberStudyTime()
    val preferences = remember(context) { scenePreferences(context) }
    var choice by remember(preferences) { mutableStateOf(preferences.getInt(SCENE_CHOICE, -1)) }
    var motion by remember(preferences) { mutableStateOf(preferences.getBoolean(SCENE_MOTION, true)) }
    var worldSelection by remember(preferences) { mutableStateOf(preferences.worldSelection()) }
    var worldRefresh by remember(preferences) { mutableStateOf(preferences.getInt(WORLD_REFRESH, 0)) }
    val weather = rememberSceneWeather(preferences, refresh = true)
    var resumed by remember { mutableStateOf(false) }
    var systemMotion by remember { mutableStateOf(ValueAnimator.areAnimatorsEnabled()) }
    LifecycleResumeEffect(context) {
        resumed = true
        systemMotion = ValueAnimator.areAnimatorsEnabled()
        onPauseOrDispose { resumed = false }
    }
    DisposableEffect(preferences) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { prefs, _ ->
            choice = prefs.getInt(SCENE_CHOICE, -1)
            motion = prefs.getBoolean(SCENE_MOTION, true)
            worldSelection = prefs.worldSelection()
            worldRefresh = prefs.getInt(WORLD_REFRESH, 0)
        }
        preferences.registerOnSharedPreferenceChangeListener(listener)
        onDispose { preferences.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    var displayedWorld by remember { mutableStateOf<Pair<Int, Bitmap>?>(null) }
    var completedRefresh by remember(preferences) { mutableStateOf(preferences.getInt(WORLD_REFRESH, 0)) }
    val worldIndex = worldSelection.index(now.toLocalDate())
    LaunchedEffect(worldSelection.enabled, worldIndex, worldRefresh, resumed, isTimerActive) {
        if (!worldSelection.enabled) {
            displayedWorld = null
        } else if (resumed) {
            val index = if (isTimerActive) {
                displayedWorld?.first ?: preferences.getInt(WORLD_LAST_SCENE, -1)
            } else worldIndex
            val scene = worldSceneSources.getOrNull(index)
            if (scene != null && displayedWorld?.first != index) {
                loadWorldPreview(context, scene)?.let { displayedWorld = index to it }
            }
            if (!isTimerActive) {
                preferences.edit().putInt(WORLD_LAST_SCENE, index).apply()
            }
            // Prepare the next picture while focusing, but keep the visible window stable.
            val upcoming = worldSceneSources[worldIndex]
            while (true) {
                val photo = refreshWorldPhoto(context, upcoming, force = completedRefresh != worldRefresh)
                if (photo != null) {
                    if (!isTimerActive && displayedWorld?.second?.sameAs(photo) != true) {
                        displayedWorld = worldIndex to photo
                    }
                    completedRefresh = worldRefresh
                    break
                }
                delay(15 * 60_000L)
            }
        }
    }
    val worldPhoto = displayedWorld?.second.takeIf { worldSelection.enabled }
    val automatic = coastPeriod(now, weather.location, weather.sample)
    val period = CoastPeriod.entries.getOrNull(choice) ?: automatic
    val animate = motion && systemMotion
    val moving = animate && resumed && worldPhoto == null
    val windowWeather = weather.lookAt(now.toInstant())
    val coastalWeather = windowWeather?.kind?.takeIf {
        worldPhoto == null && (it == WindowWeather.Rain || it == WindowWeather.Snow)
    }
    Box(modifier.pointerInput(Unit) {
        var startOnDesk = false
        var horizontal = 0f
        var vertical = 0f
        detectDragGestures(
            onDragStart = { point ->
                startOnDesk = point.y >= size.height * 0.68f && point.y < size.height - 24.dp.toPx()
                horizontal = 0f
                vertical = 0f
            },
            onDragEnd = {
                if (startOnDesk && vertical <= -56.dp.toPx() && -vertical > kotlin.math.abs(horizontal) * 1.5f) {
                    deskSwipes.tryEmit(Unit)
                }
            },
        ) { change, amount ->
            if (startOnDesk) {
                horizontal += amount.x
                vertical += amount.y
                change.consume()
            }
        }
    }) {
        AnimatedContent(
            targetState = period,
            modifier = Modifier.fillMaxSize(),
            transitionSpec = {
                val enter = if (animate) fadeIn(tween(3200, easing = FastOutSlowInEasing)) else EnterTransition.None
                val exit = if (animate) ExitTransition.KeepUntilTransitionsFinished else ExitTransition.None
                (enter togetherWith exit).apply { targetContentZIndex = 1f }
            },
            label = "study scene",
        ) { stage ->
            val image = SCENES[stage.ordinal]
            Crossfade(
                targetState = coastalWeather,
                animationSpec = if (animate && resumed) tween(4000) else snap(),
                label = "coastal weather",
            ) { climate ->
                CoastScene(image, stage, moving && stage == period && climate == coastalWeather, isTimerActive, climate)
            }
            Crossfade(
                targetState = worldPhoto,
                animationSpec = if (animate) tween(2400) else snap(),
                label = "world window",
            ) { photo ->
                if (photo != null) WorldWindow(photo, stage)
            }
            Crossfade(
                targetState = windowWeather,
                animationSpec = if (animate && resumed) tween(4000) else snap(),
                label = "outdoor weather",
            ) { look ->
                if (look != null && worldPhoto == null) WeatherLighting(look, stage, image)
                WeatherWindow(look ?: WeatherLook(WindowWeather.Clear, 0f, 0f),
                    stage, animate && resumed, isTimerActive, worldPhoto == null)
            }
        }
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Color(0x40141B2A),
                    0.26f to Color(0x25142030),
                    0.59f to Color(0x47131B28),
                    0.76f to Color.Transparent,
                    1f to Color(0x56181010),
                ),
            ),
        )
    }
}

@Composable
internal actual fun StudyCompanionOverlay(
    modifier: Modifier,
    bottomPadding: Dp,
    isTimerActive: Boolean,
    isFocusing: Boolean,
    isResting: Boolean,
    isRestRunning: Boolean,
    onSwitchPeriod: (() -> Unit)?,
    sessionsToday: Int,
    showCompletion: Boolean,
    showSettings: Boolean,
    onShowSettingsChange: (Boolean) -> Unit,
    onTimerSettings: () -> Unit,
    onSoundSettings: () -> Unit,
    onTools: (StudyTool) -> Unit,
) {
    val context = LocalContext.current
    val courseLauncher = LocalActivity.current as? StudyCourseLauncher
    val appContext = context.applicationContext
    val scope = rememberCoroutineScope()
    val repository = remember { StudyRepository.get(appContext) }
    val companionSettings = rememberDeskCompanionSettings()
    val quotes = remember { DailyQuoteRepository(appContext) }
    val bridge = remember { StudyMediaBridge(appContext) }
    val currentTask by repository.currentTask.collectAsStateWithLifecycle()
    val roundTask by repository.roundTask.collectAsStateWithLifecycle()
    val canShowRound = isTimerActive && !isResting
    val playback by bridge.state.collectAsStateWithLifecycle()
    var settingsPage by rememberSaveable { mutableStateOf<StudySettingsPage?>(null) }
    var quickAdd by rememberSaveable { mutableStateOf(false) }
    var showDesk by rememberSaveable { mutableStateOf(false) }
    var reviewDate by rememberSaveable { mutableStateOf<String?>(null) }
    var feedback by remember { mutableStateOf<CompanionCue?>(null) }
    val now = rememberStudyTime()
    val deskAvailable = !showDesk && !showSettings && !showCompletion && reviewDate == null
    val companionVisible = companionSettings.position != DeskCompanionPosition.HIDDEN
    LaunchedEffect(deskAvailable, companionVisible) {
        feedback = null
    }
    val currentFeedback = feedback
    val spokenLine = currentFeedback?.speaker?.currentLine
    val playing = currentFeedback?.speaker?.playing
    val visibleFeedback = currentFeedback?.takeIf { cue ->
        cue.speaker == null || (spokenLine != null && cue.message?.endsWith(spokenLine.text) == true)
    }
    LaunchedEffect(currentFeedback, playing) {
        val cue = currentFeedback ?: return@LaunchedEffect
        if (cue.speaker != null) {
            if (playing != null) return@LaunchedEffect
        } else {
            delay((cue.message.orEmpty().length * 160L).coerceIn(2200L, 5500L))
        }
        if (feedback === cue) feedback = null
    }
    LaunchedEffect(Unit) { deskSwipes.collect { showDesk = true } }
    val checklist by repository.checklist.collectAsStateWithLifecycle()
    val schedule by repository.tasks.collectAsStateWithLifecycle()
    var message by remember { mutableStateOf("") }
    var importing by remember { mutableStateOf(false) }
    val openImport = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            importing = true
            scope.launch {
                try {
                    val counts = withContext(Dispatchers.IO) {
                        val text = requireNotNull(appContext.contentResolver.openInputStream(uri)).bufferedReader().use { reader ->
                            val text = StringBuilder()
                            val chunk = CharArray(4096)
                            while (true) {
                                val count = reader.read(chunk)
                                if (count < 0) break
                                require(text.length + count <= 256_000)
                                text.append(chunk, 0, count)
                            }
                            text.toString()
                        }
                        repository.importDesk(text)
                    }
                    message = "已导入 ${counts.first} 项待办、${counts.second} 项日程。重复项已跳过。"
                    if (counts.second > 0) {
                        try {
                            withContext(Dispatchers.IO) { StudyAlarmScheduler(appContext).rescheduleAll() }
                        } catch (failure: IllegalStateException) {
                            message += " 日程已保存，提醒暂未更新。"
                        } catch (failure: SecurityException) {
                            message += " 日程已保存，请检查提醒权限。"
                        }
                    }
                } catch (failure: java.io.IOException) {
                    message = "无法读取导入文件"
                } catch (failure: IllegalArgumentException) {
                    message = "导入失败，请使用模板格式的 JSON 文件，且文件内容不能超过 256,000 字符。"
                } catch (failure: IllegalStateException) {
                    message = "导入内容保存失败"
                } finally {
                    importing = false
                }
            }
        }
    }


    val exportDesk = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            scope.launch {
                message = try {
                    withContext(Dispatchers.IO) {
                        val output = requireNotNull(appContext.contentResolver.openOutputStream(uri))
                        output.bufferedWriter(Charsets.UTF_8).use { it.write(repository.exportDesk()) }
                    }
                    "任务清单和日程已导出"
                } catch (failure: java.io.IOException) {
                    "无法保存导出文件"
                } catch (failure: IllegalArgumentException) {
                    "无法打开导出文件"
                } catch (failure: SecurityException) {
                    "没有权限保存导出文件"
                }
            }
        }
    }

    LifecycleResumeEffect(bridge) {
        bridge.setForeground(true)
        bridge.refresh()
        scope.launch {
            withContext(Dispatchers.IO) { StudyAlarmScheduler(appContext).rescheduleAll() }
        }
        onPauseOrDispose {
            feedback = null
            bridge.setForeground(false)
        }
    }
    DisposableEffect(bridge) { onDispose { bridge.close() } }

    BoxWithConstraints(modifier) {
        val landscape = maxWidth > maxHeight
        run {
            val left = companionSettings.position == DeskCompanionPosition.LEFT
            val characterWidth = if (landscape) {
                (maxHeight * .355f).coerceIn(104.dp, 224.dp)
            } else {
                (maxWidth * .31f).coerceAtMost(132.dp)
            }
            val center = maxWidth * if (left) .235f else .72f
            val foot = maxHeight * when {
                !landscape -> .70f
                left -> .765f
                else -> .735f
            }
            val animationTop = foot - characterWidth * COMPANION_FOOT_OFFSET
            DeskCompanion(
                repository = repository,
                settings = companionSettings,
                available = deskAvailable,
                idle = !isTimerActive,
                focusing = isFocusing,
                resting = isResting,
                restRunning = isRestRunning,
                musicPlaying = playback.playing,
                modifier = Modifier.align(Alignment.TopStart)
                    .offset(x = center - characterWidth / 2, y = animationTop)
                    .width(characterWidth)
                    .aspectRatio(COMPANION_ASPECT_RATIO)
                    .clickable(
                        enabled = deskAvailable && companionVisible,
                        onClickLabel = if (isResting) "一起活动一下" else "打个招呼",
                        role = Role.Button,
                    ) {
                        val scene = when {
                            isResting -> DeskCycle.REST
                            isFocusing -> DeskCycle.FOCUS
                            isTimerActive -> null
                            playback.playing -> DeskCycle.MUSIC
                            else -> DeskCycle.IDLE
                        }
                        repository.respondAtDesk(scene, if (canShowRound) roundTask else currentTask)
                    },
                onFeedback = { feedback = it },
            )
            if (deskAvailable && companionVisible) visibleFeedback?.let { cue ->
                val width = (maxWidth - 32.dp).coerceAtMost(232.dp)
                val mouthX = center + characterWidth * .08f
                val x = (mouthX - width / 2).coerceIn(16.dp, maxWidth - width - 16.dp)
                CompanionFeedback(
                    cue, Modifier.align(Alignment.TopStart).offset(x = x, y = animationTop - 8.dp)
                        .width(width).graphicsLayer { translationY = -size.height },
                    tail = (mouthX - x) / width,
                )
            }
        }
        Row(
            modifier = Modifier.align(Alignment.TopStart).fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Column(Modifier.weight(1f).padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    DailyFocusGoal(sessionsToday)
                    DeskShortcut(Icons.Outlined.BarChart, "记录与回顾") { reviewDate = now.toLocalDate().toString() }
                }
                if (currentTask.isNotBlank() || canShowRound && roundTask.isNotBlank()) {
                    val textStyle = MaterialTheme.typography.bodySmall.copy(
                        color = Color(0xFFF9EFE2),
                        fontWeight = FontWeight.Medium,
                        shadow = companionTextShadow(),
                    )
                    Column(Modifier.widthIn(max = 520.dp).padding(horizontal = 10.dp, vertical = 4.dp)) {
                        if (canShowRound && roundTask.isNotBlank()) {
                            Text("本轮任务 · $roundTask", style = textStyle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (currentTask.isNotBlank() && (!canShowRound || currentTask != roundTask)) {
                            val label = if (canShowRound) "下一轮" else "当前任务"
                            Text("$label · $currentTask", style = textStyle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                if (deskAvailable && !companionVisible) visibleFeedback?.let {
                    CompanionFeedback(it, Modifier.widthIn(max = 318.dp))
                }
            }
            if (courseLauncher != null) {
                DeskShortcut(Icons.Outlined.OndemandVideo, "网课专注") {
                    courseLauncher.launchCourseFocus(openBilibili = true)
                }
            }
            DeskShortcut(Icons.Outlined.Settings, "工具与设置") {
                settingsPage = null
                onShowSettingsChange(true)
            }
        }
        val wideDesk = landscape && maxWidth >= 650.dp
        val planWidth = if (wideDesk) ((maxWidth - 60.dp) * .55f).coerceAtMost(412.dp) else 400.dp
        val playerWidth = (maxWidth - planWidth - 60.dp).coerceAtMost(340.dp).coerceAtLeast(260.dp)
        val deskPreview: @Composable () -> Unit = {
            val plannedToday = checklist.filter { it.planDate == now.toLocalDate().toString() }
            val today = schedule.filter { now.dayOfWeek.value in it.weekdays && it.enabled }
                .sortedWith(compareBy({ it.hour }, { it.minute }))
            val nextTask = plannedToday.firstOrNull { !it.done }
            val minuteOfDay = now.hour * 60 + now.minute
            val nextSchedule = today.firstOrNull { it.hour * 60 + it.minute >= minuteOfDay }
            Surface(
                modifier = Modifier.widthIn(max = planWidth).fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = DeskPaper,
                contentColor = DeskTitle,
                shadowElevation = 5.dp,
                border = PaperEdge,
            ) {
                Row(
                    Modifier.fillMaxWidth().background(DeskSheen),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DeskSection(
                        modifier = Modifier.weight(1f),
                        visible = deskAvailable,
                        action = when {
                            plannedToday.isNotEmpty() && nextTask == null -> StickerAction.Trophy
                            isFocusing -> StickerAction.Writing
                            isResting -> StickerAction.Sleep
                            else -> StickerAction.Pencil
                        },
                        title = "今日任务",
                        count = if (plannedToday.isEmpty()) "" else "${plannedToday.count { it.done }}/${plannedToday.size}",
                        subtitle = nextTask?.title ?: if (plannedToday.isEmpty()) "添加学习计划" else "今天的任务已完成",
                    ) {
                        quickAdd = plannedToday.isEmpty()
                        showDesk = true
                    }
                    Box(Modifier.width(1.dp).height(38.dp).background(DeskTitle.copy(alpha = .21f)))
                    DeskSection(
                        modifier = Modifier.weight(1f),
                        visible = deskAvailable,
                        action = when {
                            today.isEmpty() -> StickerAction.Calendar
                            nextSchedule == null -> StickerAction.Sleep
                            nextSchedule.hour * 60 + nextSchedule.minute - minuteOfDay <= 15 -> StickerAction.Alarm
                            else -> StickerAction.Calendar
                        },
                        title = "固定安排",
                        count = if (today.isEmpty()) "" else "${today.size} 项",
                        subtitle = nextSchedule?.let { "%02d:%02d  %s".format(it.hour, it.minute, it.title) }
                            ?: if (today.isEmpty()) "管理每周安排" else "今天的提醒时段已过",
                    ) {
                        settingsPage = StudySettingsPage.SCHEDULE
                        onShowSettingsChange(true)
                    }
                }
            }
        }
        val player: @Composable (Modifier) -> Unit = { playerModifier ->
            StudyMusicPlayer(
                modifier = playerModifier,
                playback = playback,
                visible = deskAvailable,
                bridge = bridge,
                chooseMusic = {
                    settingsPage = StudySettingsPage.MUSIC
                    onShowSettingsChange(true)
                },
                openMusic = {
                    if (!bridge.openSelected()) message = "无法打开所选应用。可在音乐设置中更换来源。"
                },
            )
        }
        if (deskAvailable && onSwitchPeriod != null && (wideDesk || maxHeight >= 700.dp)) {
            var locked by remember { mutableStateOf(false) }
            LaunchedEffect(locked) {
                if (locked) {
                    delay(750)
                    locked = false
                }
            }
            val side = scenePreferences(context).getString("study_switch_side", "both")
            val swipeHeight = (maxHeight * 0.48f).coerceAtMost(360.dp)
            for (left in listOf(true, false)) {
                if (left && side == "right" || !left && side == "left") continue
                val edge = if (left) Alignment.BottomStart else Alignment.BottomEnd
                PeriodSwipe(
                    left = left,
                    resting = isResting,

                    modifier = Modifier.align(edge).padding(
                        horizontal = 18.dp,
                    ).padding(bottom = bottomPadding + if (wideDesk) 86.dp else 168.dp)
                        .width((maxWidth * 0.105f).coerceIn(62.dp, 126.dp)).height(swipeHeight),
                    onSwitch = {
                        if (!locked) {
                            locked = true
                            onSwitchPeriod()
                        }
                    },
                )
            }
        }
        if (wideDesk) {
            Box(Modifier.align(Alignment.BottomStart).padding(start = 20.dp, bottom = bottomPadding)) { deskPreview() }
            player(Modifier.align(Alignment.BottomEnd)
                .padding(end = 24.dp, bottom = bottomPadding)
                .widthIn(max = playerWidth).fillMaxWidth())
        } else {
            Column(
                Modifier.align(Alignment.BottomCenter).padding(start = 16.dp, end = 16.dp, bottom = bottomPadding),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                deskPreview()
                player(Modifier.widthIn(max = 380.dp).fillMaxWidth())
            }
        }
    }
    StudyDeskDrawer(
        repository = repository,
        open = showDesk,
        quickAdd = quickAdd,
        onQuickAddOpened = { quickAdd = false },
        checklist = checklist,
        schedule = schedule,
        onReview = { date -> reviewDate = date.toString() },
        onManageSchedule = {
            showDesk = false
            settingsPage = StudySettingsPage.SCHEDULE
            onShowSettingsChange(true)
        },
        onDismiss = { showDesk = false },
    )

    reviewDate?.let {
        StudyDailyReview(LocalDate.parse(it), now, repository, checklist,
            onHistory = {
                reviewDate = null
                showDesk = false
                onTools(StudyTool.STATS)
            },
            onDismiss = { reviewDate = null },
        )
    }

    if (showSettings) StudySettingsDialog(
        repository, quotes, bridge,
        page = settingsPage,
        onPage = { settingsPage = it },
        importing = importing,
        onImport = { openImport.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) },
        onExport = { exportDesk.launch("linxi-desk-backup.json") },
        onTimerSettings = onTimerSettings,
        onSoundSettings = onSoundSettings,
        onTools = { tool ->
            if (tool == StudyTool.LABELS) onShowSettingsChange(false)
            onTools(tool)
        },
        onCourseFocus = courseLauncher?.let { launcher ->
            { openBilibili ->
                onShowSettingsChange(false)
                launcher.launchCourseFocus(openBilibili)
            }
        },
        onDismiss = {
            settingsPage = null
            onShowSettingsChange(false)
        },
    )
    if (message.isNotBlank()) {
        AlertDialog(
            onDismissRequest = { message = "" },
            text = { Text(message) },
            confirmButton = { TextButton(onClick = { message = "" }) { Text("知道了") } },
        )
    }
}

@Composable
private fun CompanionFeedback(
    cue: CompanionCue,
    modifier: Modifier,
    tail: Float? = null,
) {
    val quotes = koinInject<StudyCompletionRepository>()
    val quote by produceState<StudyQuote?>(null, cue) {
        value = null
        value = cue.completedSession?.let { quotes.quoteFor(cue.action == CompanionAction.READ, it) }
    }
    val outline = Color(0x42D8B38B)
    val textShadow = companionTextShadow()
    Column(modifier) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color(0xF04D435E),
            contentColor = Color(0xFFF9EFE2),
            border = BorderStroke(0.5.dp, outline),
        ) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                cue.speaker?.currentLine?.let {
                    RuolinSticker(it, Modifier.padding(end = 8.dp).size(52.dp))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        cue.message.orEmpty(),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium, shadow = textShadow),
                        maxLines = 5,
                        overflow = TextOverflow.Ellipsis,
                    )
                    quote?.let { line ->
                        Text(
                            line.text + if (line.author.isBlank()) "" else "（${line.author}）",
                            style = MaterialTheme.typography.labelSmall.copy(shadow = textShadow),
                            color = Color(0xFFDFD1C2),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
        if (tail != null) Canvas(Modifier.fillMaxWidth().height(11.dp)) {
            val tip = size.width * tail.coerceIn(.1f, .9f)
            val halfBase = 8.dp.toPx()
            drawPath(Path().apply {
                moveTo(tip - halfBase, 0f)
                lineTo(tip, size.height)
                lineTo(tip + halfBase, 0f)
            }, color = outline, style = Stroke(width = 0.5.dp.toPx()))
        }
    }
}

@Composable
private fun companionTextShadow(): Shadow = with(LocalDensity.current) {
    Shadow(Color.Black.copy(alpha = 0.94f), Offset(0f, 1.dp.toPx()), blurRadius = 3.dp.toPx())
}

@Composable
actual fun StudyDailyQuote() {
    val context = LocalContext.current.applicationContext
    val quotes = remember(context) { DailyQuoteRepository(context) }
    val scope = rememberCoroutineScope()
    var quote by remember { mutableStateOf<StudyQuote?>(null) }
    LifecycleResumeEffect(quotes) {
        val refresh = scope.launch {
            quote = quotes.today()
            quotes.refreshCandidate()
        }
        onPauseOrDispose { refresh.cancel() }
    }
    val selected = quote ?: return
    Column(
        Modifier.padding(horizontal = 16.dp).widthIn(max = 420.dp)
            .background(Brush.horizontalGradient(listOf(Color.Transparent, Color(0xA8171C24), Color(0xA8171C24), Color.Transparent)))
            .padding(horizontal = 26.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            selected.text,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = FontFamily.Serif, fontSize = 16.sp, letterSpacing = 1.2.sp,
                lineHeight = 23.sp, shadow = companionTextShadow(),
            ),
            color = Color(0xFFFFF2D9),
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            "${selected.author}  ·  《${selected.source.removeSurrounding("《", "》")}》",
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = FontFamily.Serif, fontWeight = FontWeight.Normal, letterSpacing = .8.sp,
                shadow = companionTextShadow(),
            ),
            color = Color(0xFFEAC698),
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun StudyGlass(
    modifier: Modifier,
    radius: Dp,
    dense: Boolean = false,
    softEdge: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val dark = colors.surface.luminance() < 0.5f
    val tint = if (softEdge) PlannerSurface else if (dark) Color(0xFF282624) else Color(0xFFFFFAF2)
    val accent = if (dark) StudyAccent else Color(0xFF76512E)
    val glassColors = if (softEdge) studyPlannerColorScheme(colors) else colors.copy(
        primary = accent,
        onPrimary = if (dark) StudyInk else Color.White,
    )
    val opacity = when {
        dense -> 1f
        softEdge -> 1f
        else -> 0.88f
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(radius),
        color = tint.copy(alpha = opacity),
        contentColor = glassColors.onSurface,
        border = if (softEdge) BorderStroke(0.5.dp, PlannerAccent.copy(alpha = 0.32f)) else BorderStroke(
            1.dp,
            Brush.verticalGradient(listOf(StudyAccent.copy(alpha = 0.32f), colors.onSurface.copy(alpha = 0.10f))),
        ),
    ) {
        Box(
            Modifier.background(
                Brush.verticalGradient(listOf(Color.White.copy(alpha = if (dark) 0.10f else 0.32f), Color.Transparent)),
            ),
        ) {
            MaterialTheme(
                colorScheme = glassColors,
                typography = if (softEdge) studyPlannerTypography(MaterialTheme.typography) else MaterialTheme.typography,
                content = content,
            )
        }
    }
}

internal val PlannerAccent = Color(0xFFF3D6AD)
internal val PlannerGold = Color(0xFFEEC481)
private val PlannerSurface = Color(0xFF474052)
private val PlannerRaisedSurface = Color(0xFF595268)

private fun studyPlannerColorScheme(base: ColorScheme): ColorScheme = base.copy(
    primary = PlannerAccent,
    onPrimary = Color(0xFF362619),
    secondaryContainer = Color(0xFF695C73),
    onSecondaryContainer = Color(0xFFF8EDD9),
    surface = PlannerSurface,
    surfaceVariant = PlannerRaisedSurface,
    surfaceContainerLow = PlannerSurface,
    surfaceContainer = PlannerRaisedSurface,
    surfaceContainerHigh = PlannerRaisedSurface,
    surfaceContainerHighest = Color(0xFF6D6279),
    onSurface = Color(0xFFF3F6F3),
    onSurfaceVariant = Color(0xFFE9DFEB),
    outline = Color(0xFF829A94),
    outlineVariant = Color(0xFF81778D),
    error = Color(0xFFFFB4A9),
)

@Composable
private fun studyPlannerTypography(base: Typography): Typography {
    val family = FontFamily(Font(Res.font.nunito))
    return base.copy(
        headlineSmall = base.headlineSmall.copy(fontFamily = FontFamily.SansSerif, letterSpacing = 0.sp),
        titleLarge = base.titleLarge.copy(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp),
        titleMedium = base.titleMedium.copy(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp),
        titleSmall = base.titleSmall.copy(fontFamily = family, letterSpacing = 0.sp),
        bodyLarge = base.bodyLarge.copy(fontFamily = family, letterSpacing = 0.sp),
        bodyMedium = base.bodyMedium.copy(fontFamily = family, letterSpacing = 0.sp),
        bodySmall = base.bodySmall.copy(fontFamily = family, letterSpacing = 0.sp),
        labelLarge = base.labelLarge.copy(fontFamily = family, letterSpacing = 0.sp),
        labelMedium = base.labelMedium.copy(fontFamily = family, letterSpacing = 0.sp),
        labelSmall = base.labelSmall.copy(fontFamily = family, letterSpacing = 0.sp),
    )
}

@Composable
internal fun StudyPlannerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = studyPlannerColorScheme(MaterialTheme.colorScheme),
        typography = studyPlannerTypography(MaterialTheme.typography),
        content = content,
    )
}

internal val DeskAccent = Color(0xFF705885)
internal val DeskPaper = Color(0xFAF9F0EB)
internal val DeskTitle = Color(0xFF44384F)
internal val DeskHint = Color(0xFF675C70)
internal val PaperEdge = BorderStroke(1.dp, Color(0xC8FFF6E7))
internal val DeskSheen = Brush.linearGradient(listOf(Color(0x88FFF2D9), Color(0x50FFF9F3), Color(0x90DDD5F7)))
internal val DeskSlate = Color(0xFF435365)

@Composable
internal fun DeskSticker(face: RuolinFace, modifier: Modifier) {
    Crossfade(face, modifier, animationSpec = tween(220), label = "Desk sticker") {
        RuolinSticker(it, Modifier.fillMaxSize())
    }
}

@Composable
private fun DeskSection(
    modifier: Modifier,
    action: StickerAction,
    visible: Boolean,
    title: String,
    count: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    BoxWithConstraints(modifier.clickable(role = Role.Button, onClick = onClick)) {
        val compact = maxWidth < 184.dp
        Row(
            Modifier.fillMaxWidth().height(79.dp).padding(horizontal = if (compact) 8.dp else 12.dp),
            horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GifSticker(action, Modifier.size(if (compact) 42.dp else 54.dp), visible)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    if (count.isNotEmpty() && !compact) Text(count, style = MaterialTheme.typography.labelSmall, color = DeskHint, maxLines = 1)
                }
                Text(
                    if (compact && count.isNotEmpty()) "$count · $subtitle" else subtitle,
                    color = DeskHint, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun DeskShortcut(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick, modifier = Modifier.padding(horizontal = 3.dp), shape = RoundedCornerShape(24.dp),
        color = DeskPaper, contentColor = DeskTitle, border = PaperEdge, shadowElevation = 3.dp,
    ) {
        Row(Modifier.background(DeskSheen).height(42.dp).padding(horizontal = 15.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            Icon(icon, null, Modifier.size(17.dp), tint = DeskAccent)
            Text(title, style = MaterialTheme.typography.labelLarge, maxLines = 1)
        }
    }
}

@Composable
private fun DailyFocusGoal(sessionsToday: Int) {
    val context = LocalContext.current
    val preferences = remember(context) { scenePreferences(context) }
    var goal by remember { mutableStateOf(preferences.getInt("daily_focus_goal", 4).coerceIn(1, 30)) }
    var editing by rememberSaveable { mutableStateOf(false) }
    var draft by rememberSaveable { mutableStateOf(goal) }
    Surface(
        onClick = {
            draft = goal
            editing = true
        },
        shape = RoundedCornerShape(24.dp),
        border = PaperEdge,
        color = DeskPaper,
        contentColor = DeskTitle,
        shadowElevation = 3.dp,
    ) {
        Column(Modifier.background(DeskSheen).height(42.dp).padding(horizontal = 18.dp, vertical = 6.dp).widthIn(max = 116.dp)) {
            Text("今日专注 $sessionsToday/$goal", style = MaterialTheme.typography.labelMedium, maxLines = 1)
            LinearProgressIndicator(
                progress = { (sessionsToday.toFloat() / goal).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().padding(top = 5.dp),
                color = DeskAccent,
                trackColor = DeskAccent.copy(alpha = 0.18f),
            )
        }
    }
    if (editing) Dialog(onDismissRequest = { editing = false }) {
        StudyGlass(Modifier.widthIn(max = 364.dp).fillMaxWidth(), radius = 28.dp, dense = true, softEdge = true) {
            Column(
                Modifier.fillMaxWidth().padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("每日专注目标", style = MaterialTheme.typography.titleLarge)
                Text("今天已完成 $sessionsToday 轮", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly) {
                    FilledTonalButton(enabled = draft > 1, onClick = { draft-- }) { Text("−", fontSize = 22.sp) }
                    Text("$draft 轮", color = StudyAccent, style = MaterialTheme.typography.headlineMedium)
                    FilledTonalButton(enabled = draft < 30, onClick = { draft++ }) { Text("+", fontSize = 22.sp) }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(2, 4, 6, 8).forEach { value ->
                        Surface(
                            onClick = { draft = value }, modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            color = if (draft == value) StudyAccent else Color.White.copy(alpha = .08f),
                            contentColor = if (draft == value) StudyInk else StudyAccent,
                        ) {
                            Text("$value 轮", Modifier.padding(vertical = 12.dp), textAlign = TextAlign.Center)
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TextButton(modifier = Modifier.weight(1f), onClick = { editing = false }) { Text("取消") }
                    Button(modifier = Modifier.weight(1f), onClick = {
                        goal = draft
                        preferences.edit().putInt("daily_focus_goal", goal).apply()
                        editing = false
                    }) { Text("保存目标") }
                }
            }
        }
    }
}

@Composable
internal fun rememberDeskSky(): Pair<CoastPeriod, WeatherLook?> {
    val context = LocalContext.current
    val prefs = remember(context) { scenePreferences(context) }
    val now = rememberStudyTime()
    val weather = rememberSceneWeather(prefs)
    var choice by remember(prefs) { mutableStateOf(prefs.getInt(SCENE_CHOICE, -1)) }
    DisposableEffect(prefs) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == SCENE_CHOICE) choice = prefs.getInt(SCENE_CHOICE, -1)
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    val period = CoastPeriod.entries.getOrNull(choice) ?: coastPeriod(now, weather.location, weather.sample)
    return period to weather.lookAt(now.toInstant())
}

@Composable
internal actual fun StudySettingsEditor(content: @Composable () -> Unit) {
    val period = rememberDeskSky().first
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val sceneWidth = maxWidth
        val sceneHeight = maxHeight
        Image(
            painter = painterResource(SCENES[period.ordinal]),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.22f)))
        SettingsLiquidGlass(
            modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing).padding(12.dp)
                .widthIn(max = 820.dp).fillMaxSize(),
            sceneWidth = sceneWidth,
            sceneHeight = sceneHeight,
            period = period,
            content = content,
        )
    }
}

@Composable
private fun SettingsLiquidGlass(
    modifier: Modifier,
    sceneWidth: Dp,
    sceneHeight: Dp,
    period: CoastPeriod = rememberDeskSky().first,
    plannerStyle: Boolean = false,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(32.dp)
    val lamp = when (period) {
        CoastPeriod.Morning -> Color(0xFFFFD5B4)
        CoastPeriod.Day -> Color(0xFFE9DFC4)
        CoastPeriod.Evening -> Color(0xFFFFCB97)
        CoastPeriod.Night -> Color(0xFFFFDFB4)
    }
    val baseColors = darkColorScheme(
        primary = lamp,
        onPrimary = Color(0xFF38261E),
        secondaryContainer = Color(0xFF72617F),
        onSecondaryContainer = Color(0xFFFFEDDB),
        background = Color.Transparent,
        onBackground = Color(0xFFFFF7EE),
        surface = Color(0xFF494153),
        surfaceContainer = Color(0xFF595268),
        surfaceContainerHigh = Color(0xFF685E76),
        onSurface = Color(0xFFFCF7F1),
        onSurfaceVariant = Color(0xFFE7E0EB),
        outlineVariant = Color(0xFF887B92),
    )
    val colors = if (plannerStyle) studyPlannerColorScheme(baseColors) else baseColors
    Surface(
        modifier = modifier.shadow(22.dp, shape),
        shape = shape,
        color = Color.Transparent,
        contentColor = colors.onSurface,
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(
                0f to Color.White.copy(alpha = 0.78f),
                0.28f to Color.White.copy(alpha = 0.32f),
                0.64f to Color.White.copy(alpha = 0.12f),
                1f to Color(0xFFA4CAD6).copy(alpha = 0.55f),
            ),
        ),
    ) {
        Box(Modifier.clip(shape)) {
            Image(
                painter = painterResource(SCENES[period.ordinal]),
                contentDescription = null,
                modifier = Modifier.matchParentSize()
                    .wrapContentSize(unbounded = true)
                    .requiredSize(sceneWidth, sceneHeight)
                    .blur(28.dp, BlurredEdgeTreatment.Unbounded),
                contentScale = ContentScale.Crop,
            )
            Box(
                Modifier.matchParentSize().background(
                    Brush.verticalGradient(
                        0f to if (plannerStyle) PlannerRaisedSurface.copy(alpha = 0.95f) else Color(0xFA5A5267),
                        0.48f to if (plannerStyle) PlannerSurface.copy(alpha = 0.96f) else Color(0xFA4A4256),
                        1f to if (plannerStyle) Color(0xFA423A4C) else Color(0xFA423A4C),
                    ),
                ),
            )
            Box(
                Modifier.matchParentSize().background(
                    Brush.linearGradient(
                        0f to Color(0x18FFF0D8),
                        0.42f to Color.Transparent,
                        0.83f to Color.Transparent,
                        1f to Color(0x207F6696),
                    ),
                ),
            )
            MaterialTheme(
                colorScheme = colors,
                typography = if (plannerStyle) studyPlannerTypography(MaterialTheme.typography) else MaterialTheme.typography,
                content = content,
            )
        }
    }
}

private enum class StudySettingsPage(val title: String, val detail: String, val icon: ImageVector) {
    COMPANION("书桌陪伴", "若霖的位置、语音与动作", Icons.AutoMirrored.Outlined.MenuBook),
    SCENE("书桌与外观", "窗景、动效、显示与语录", Icons.Outlined.Landscape),
    FOCUS("专注计时", "时长、自动续轮、标签", Icons.Outlined.Timer),
    SCHEDULE("周安排与提醒", "重复日程与准点提醒", Icons.Outlined.CalendarToday),
    ALERTS("通知与声音", "铃声、振动与专注勿扰", Icons.Outlined.Notifications),
    COURSE("网课与悬浮窗", "上课时保留计时", Icons.Outlined.OndemandVideo),
    MUSIC("音乐播放器", "音乐来源与媒体授权", Icons.Outlined.MusicNote),
    DATA("统计与备份", "专注记录、导入与导出", Icons.Outlined.BarChart),
    ABOUT("关于霖汐", "版本与开源信息", Icons.Outlined.Info),
}

@Composable
private fun SettingsCategory(
    page: StudySettingsPage,
    selected: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        selected = selected,
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) Color(0xFF72617F) else Color.Transparent,
    ) {
        Row(
            Modifier.heightIn(min = if (compact) 46.dp else 56.dp).padding(horizontal = 10.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(page.icon, null, Modifier.size(19.dp), tint = if (selected) colors.primary else Color(0xFFE0CDE8))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(page.title, style = MaterialTheme.typography.titleSmall)
                if (!compact) Text(page.detail, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
            if (!compact) Text("›", color = colors.primary, style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable
private fun SettingsEntry(
    title: String,
    detail: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = Color.White.copy(alpha = 0.075f),
        border = BorderStroke(
            0.5.dp,
            Brush.verticalGradient(listOf(Color(0x55FFF1DE), Color(0x167CACC3))),
        ),
    ) {
        Row(
            Modifier.heightIn(min = 68.dp).padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(detail, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
            Text("›", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable
private fun SettingsGroup(title: String, content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(Color(0x3611161B), RoundedCornerShape(18.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(title, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleMedium)
        content()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StudySettingsDialog(
    repository: StudyRepository,
    quotes: DailyQuoteRepository,
    bridge: StudyMediaBridge,
    page: StudySettingsPage?,
    onPage: (StudySettingsPage?) -> Unit,
    importing: Boolean,
    onImport: () -> Unit,
    onExport: () -> Unit,
    onTimerSettings: () -> Unit,
    onSoundSettings: () -> Unit,
    onTools: (StudyTool) -> Unit,
    onCourseFocus: ((Boolean) -> Unit)?,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val hostView = LocalView.current
    val scope = rememberCoroutineScope()
    var activeIcon by remember(context) { mutableStateOf(StudyIcon.current(context)) }
    val tasks by repository.tasks.collectAsStateWithLifecycle()
    val playback by bridge.state.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<StudyTask?>(null) }
    var adding by rememberSaveable { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<StudyTask?>(null) }
    var error by remember { mutableStateOf("") }
    var exact by remember { mutableStateOf(StudyAlarmScheduler(context).canScheduleExact()) }
    var notifications by remember { mutableStateOf(NotificationManagerCompat.from(context).areNotificationsEnabled()) }
    var backgroundAllowed by remember { mutableStateOf(context.isIgnoringBatteryOptimizations()) }
    var online by remember { mutableStateOf(quotes.onlineEnabled()) }
    val completionQuotes = koinInject<StudyCompletionRepository>()
    var completionOnline by remember { mutableStateOf(completionQuotes.onlineEnabled()) }
    val categories = StudySettingsPage.entries.filter { it != StudySettingsPage.COURSE || onCourseFocus != null }
    LifecycleResumeEffect(Unit) {
        exact = StudyAlarmScheduler(context).canScheduleExact()
        notifications = NotificationManagerCompat.from(context).areNotificationsEnabled()
        backgroundAllowed = context.isIgnoringBatteryOptimizations()
        bridge.refresh()
        onPauseOrDispose { }
    }
    fun save(task: StudyTask) {
        scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    repository.save(task)
                    StudyAlarmScheduler(context).rescheduleAll()
                }
                adding = false
                editing = null
            } catch (e: Exception) {
                error = e.message ?: "保存失败"
            }
        }
    }
    Dialog(
        onDismissRequest = { if (page == null) onDismiss() else onPage(null) },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        MatchStudyDialogWindow(hostView)
        BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            val twoColumns = maxWidth >= 700.dp
            val currentPage = page ?: StudySettingsPage.COMPANION.takeIf { twoColumns }
            val previewSpeaker = rememberCompanionVoicePlayer(currentPage == StudySettingsPage.COMPANION)
            SettingsLiquidGlass(
                modifier = Modifier.padding(if (twoColumns) 24.dp else 12.dp)
                    .widthIn(max = 1050.dp).fillMaxWidth().fillMaxHeight(0.94f),
                sceneWidth = maxWidth,
                sceneHeight = maxHeight,
                plannerStyle = currentPage == StudySettingsPage.SCHEDULE,
            ) {
                Column(Modifier.fillMaxSize().padding(if (twoColumns) 22.dp else 16.dp)) {
                    Row(
                        Modifier.fillMaxWidth().padding(bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (!twoColumns && page != null) {
                            IconButton(onClick = { onPage(null) }) {
                                Icon(Icons.AutoMirrored.Outlined.ArrowBack, "全部设置")
                            }
                        } else {
                            Image(
                                painterResource(activeIcon.image),
                                contentDescription = null,
                                modifier = Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)),
                            )
                        }
                        Text(
                            if (twoColumns) "霖汐设置" else page?.title ?: "霖汐设置",
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.headlineSmall,
                        )
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Outlined.Close, "返回计时")
                        }
                    }
                    HorizontalDivider(color = Color.White.copy(alpha = .16f))
                    Row(Modifier.weight(1f).padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                        if (twoColumns) {
                            LazyColumn(
                                Modifier.width(184.dp).fillMaxHeight()
                                    .background(Color(0x45203146), RoundedCornerShape(18.dp)),
                                contentPadding = PaddingValues(6.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                items(categories, key = { it.name }) { entry ->
                                    SettingsCategory(entry, entry == currentPage, compact = true) {
                                        error = ""
                                        onPage(entry)
                                    }
                                }
                            }
                        }
                        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (twoColumns && currentPage != null) {
                            Text(currentPage.title, style = MaterialTheme.typography.titleLarge)
                            Text(currentPage.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        key(currentPage) {
                        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            when (currentPage) {
                            null -> {
                                items(categories, key = { it.name }) { entry ->
                                    SettingsCategory(entry, selected = false, compact = false) {
                                        error = ""
                                        onPage(entry)
                                    }
                                }
                            }
                            StudySettingsPage.SCHEDULE -> {
                                item {
                                    SettingsGroup("提醒权限") {
                                        val reminderStatus = when {
                                            !exact -> "准点提醒未授权，已保存的安排暂时无法准点触发。"
                                            !notifications -> "通知已关闭，到点提示和提示音需要通知权限。"
                                            else -> "准点提醒和通知均已开启。"
                                        }
                                        Text(
                                            reminderStatus,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (exact && notifications) MaterialTheme.colorScheme.onSurfaceVariant else PlannerGold,
                                        )
                                        if (!exact) TextButton(onClick = {
                                            context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}")))
                                        }) { Text("开启准点提醒") }
                                        TextButton(onClick = {
                                            context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
                                        }) { Text(if (notifications) "管理通知与提示音" else "开启通知") }
                                    }
                                }
                                if (tasks.isEmpty()) item {
                                    Surface(color = Color(0xFF595268), shape = RoundedCornerShape(18.dp)) {
                                        PlannerEmpty(RuolinFace.Calendar, "还没有周安排", "添加固定安排", true) {
                                            adding = true
                                        }
                                    }
                                }
                                items(tasks, key = { it.id }) { task ->
                                    Column(
                                        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(18.dp)).padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Column(Modifier.weight(1f)) {
                                                Text("%02d:%02d".format(task.hour, task.minute) + task.endTimeSuffix() + "  " + task.title, style = MaterialTheme.typography.titleMedium)
                                                Text(task.weekdays.sorted().joinToString("、") { WEEKDAYS[it - 1] } + if (task.sound) " · 有声提醒" else " · 静音提醒", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                task.nextOccurrence(Instant.now(), ZoneId.systemDefault())?.let { next ->
                                                    Text("下次：${next.atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("MM-dd HH:mm"))}", style = MaterialTheme.typography.labelSmall, color = PlannerGold)
                                                }
                                            }
                                            Switch(checked = task.enabled, onCheckedChange = { save(task.copy(enabled = it)) })
                                        }
                                        FlowRow {
                                            TextButton(onClick = {
                                                scope.launch {
                                                    try {
                                                        val linked = withContext(Dispatchers.IO) {
                                                            repository.addToChecklist(task, LocalDate.now())
                                                        }
                                                        if (linked.done) {
                                                            error = "今天的这项任务已完成，可在清单中重新打开"
                                                        } else {
                                                            repository.selectTask(linked)
                                                            onDismiss()
                                                        }
                                                    } catch (_: IllegalStateException) {
                                                        error = "加入清单失败，请检查存储空间"
                                                    }
                                                }
                                            }) { Text("设为当前任务") }
                                            TextButton(onClick = { editing = task }) { Text("编辑") }
                                            TextButton(onClick = { deleting = task }) { Text("删除") }
                                        }
                                    }
                                }
                                if (notifications) item {
                                    SettingsGroup("学习提醒") { SettingsPreferences(SettingsPreferenceSection.REMINDERS) }
                                }
                                item {
                                    SettingsGroup("日期与统计周期") { SettingsPreferences(SettingsPreferenceSection.CALENDAR) }
                                }
                            }
                            StudySettingsPage.FOCUS -> {
                                item {
                                    SettingsGroup("平板切换手势") {
                                        val store = remember(context) { scenePreferences(context) }
                                        var side by remember { mutableStateOf(store.getString("study_switch_side", "both")) }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            listOf("both" to "双手", "left" to "仅左侧", "right" to "仅右侧").forEach { (value, title) ->
                                                FilterChip(selected = side == value, onClick = {
                                                    side = value
                                                    store.edit().putString("study_switch_side", value).apply()
                                                }, label = { Text(title) })
                                            }
                                        }
                                        Text("从屏幕两侧中下部往里短滑，松手切换学习和休息，滑回原位取消。", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                item { SettingsEntry("专注与休息时长", "调整专注、短休息、长休息和循环", onTimerSettings, Modifier.fillMaxWidth()) }
                                item { SettingsEntry("切换专注标签", "为接下来的计时选择分类", { onTools(StudyTool.LABELS) }, Modifier.fillMaxWidth()) }
                                item { SettingsEntry("管理专注标签", "创建、编辑和归档标签", { onTools(StudyTool.LABEL_MANAGER) }, Modifier.fillMaxWidth()) }
                                item { SettingsGroup("自动开始") { SettingsPreferences(SettingsPreferenceSection.TIMER) } }
                            }
                            StudySettingsPage.COURSE -> {
                                if (onCourseFocus != null) {
                                    item { SettingsEntry("打开 B 站并计时", "开始或沿用当前专注计时，随后打开 B 站", { onCourseFocus(true) }, Modifier.fillMaxWidth()) }
                                    item { SettingsEntry("打开悬浮计时", "显示当前计时，也可以在悬浮窗里开始", { onCourseFocus(false) }, Modifier.fillMaxWidth()) }
                                }
                                item {
                                    SettingsGroup("悬浮窗操作") {
                                        Text("首次使用时，请在系统设置里允许霖汐显示在其他应用上层。", style = MaterialTheme.typography.bodySmall)
                                        Text("轻点悬浮窗可开始、暂停、继续、切换阶段或结束计时。拖动可吸附侧边，隐藏后计时继续。", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                            StudySettingsPage.ALERTS -> {
                                if (CompanionPack.get(context) != null) item {
                                    SettingsGroup("若霖到点提醒") {
                                        val player = koinInject<com.apps.adrcotfas.goodtime.bl.notifications.SoundPlayer>()
                                        val store = remember(context) { scenePreferences(context) }
                                        var enabled by remember { mutableStateOf(store.getBoolean(RUOLIN_TIMER_ALERT, true)) }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text("用若霖的声音提醒我", Modifier.weight(1f))
                                            Switch(checked = enabled, onCheckedChange = {
                                                enabled = it
                                                store.edit().putBoolean(RUOLIN_TIMER_ALERT, it).apply()
                                            })
                                        }
                                        Text("关闭后使用原铃声。已设为静音的计时仍保持静音。", style = MaterialTheme.typography.bodySmall)
                                        Row {
                                            listOf(TimerType.FOCUS to "专注", TimerType.BREAK to "短休息", TimerType.LONG_BREAK to "长休息").forEach { (type, label) ->
                                                TextButton(onClick = { player.play(context.timerVoice(type, advance = false), loop = false) }) {
                                                    Text("试听$label")
                                                }
                                            }
                                        }
                                    }
                                }
                                item { SettingsEntry("计时提醒设置", "管理完成铃声、音量、振动和提醒方式", onSoundSettings, Modifier.fillMaxWidth()) }
                                item { SettingsGroup("专注勿扰") { SettingsPreferences(SettingsPreferenceSection.ALERTS) } }
                                item {
                                    SettingsEntry("系统通知", if (notifications) "已开启 · 管理通知类别和权限" else "已关闭 · 打开系统设置授权", {
                                        context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
                                    }, Modifier.fillMaxWidth())
                                }
                                if (!backgroundAllowed) item {
                                    SettingsEntry("后台计时", "允许霖汐在锁屏和切换应用后继续提醒", context::askForDisableBatteryOptimization, Modifier.fillMaxWidth())
                                }
                            }
                            StudySettingsPage.MUSIC -> {
                                item {
                                    SettingsGroup("音乐来源") {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                            var preview by remember { mutableStateOf(StickerAction.Vinyl) }
                                            GifSticker(preview, Modifier.size(64.dp))
                                            Column(Modifier.weight(1f)) {
                                                Text("选择音乐应用后，可在书桌播放器点击播放。", style = MaterialTheme.typography.bodySmall)
                                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    listOf("待机" to StickerAction.Vinyl, "切歌" to StickerAction.Listening,
                                                        "播放" to StickerAction.Singing, "暂停" to StickerAction.Paused).forEach { (label, action) ->
                                                        FilterChip(preview == action, { preview = action }, { Text(label) })
                                                    }
                                                }
                                                Text("动图预览 · 不影响音乐播放", style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                        if (playback.sources.isEmpty()) Text("暂未发现可选应用，请先安装音乐应用。", style = MaterialTheme.typography.bodySmall)
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            playback.sources.forEach { source ->
                                                FilterChip(
                                                    selected = playback.source?.packageName == source.packageName,
                                                    onClick = { bridge.select(source.packageName) },
                                                    label = { Text(source.label) },
                                                )
                                            }
                                        }
                                    }
                                }
                                item {
                                    SettingsGroup("播放状态") {
                                        val sourceName = playback.source?.label
                                        val startMessage = playback.startMessage
                                        val status = when {
                                            sourceName == null -> "请先选择音乐来源"
                                            !playback.authorized -> "等待读取播放状态的授权"
                                            playback.starting -> "正在启动 $sourceName"
                                            startMessage != null -> startMessage
                                            !playback.connected -> "可在书桌播放器开始播放"
                                            playback.playing -> "正在播放 · ${playback.title.ifBlank { sourceName }}"
                                            else -> "已暂停 · ${playback.title.ifBlank { sourceName }}"
                                        }
                                        Text(status, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                item { SettingsEntry(if (playback.authorized) "系统媒体控制 · 已授权" else "启用系统媒体控制", "在通知使用权中允许霖汐访问媒体会话。首次使用请先在播放器内选歌。", bridge::openAuthorization, Modifier.fillMaxWidth()) }
                                if (playback.source != null) item {
                                    SettingsEntry("打开 ${playback.source?.label.orEmpty()}", "在音乐应用内选歌或换歌单", {
                                        if (!bridge.openSelected()) error = "无法打开所选音乐应用"
                                    }, Modifier.fillMaxWidth())
                                }
                            }
                            StudySettingsPage.COMPANION -> if (CompanionPack.get(context) == null) {
                                item { SettingsGroup("社区版") { Text("当前安装包不含人物动作与语音。计时、计划与学习记录仍可正常使用。") } }
                            } else {
                                item { SettingsGroup("角色位置") { DeskCompanionSettingsControls() } }
                                item { SettingsGroup("语音陪伴") { DeskCompanionVoiceControls(previewSpeaker) } }
                                item {
                                    SettingsGroup("旅行装 · 动作预览") {
                                        DeskCompanionPreview(rememberDeskCompanionSettings(), previewSpeaker)
                                    }
                                }
                            }
                            StudySettingsPage.SCENE -> {
                                item {
                                    SettingsGroup("应用图标") {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                            StudyIcon.entries.forEach { icon ->
                                                val picked = activeIcon == icon
                                                Surface(
                                                    selected = picked,
                                                    onClick = {
                                                        if (!picked) {
                                                            icon.applyTo(context)
                                                            activeIcon = icon
                                                        }
                                                    },
                                                    modifier = Modifier.weight(1f),
                                                    shape = RoundedCornerShape(18.dp),
                                                    color = Color.White.copy(alpha = if (picked) .12f else .045f),
                                                    border = BorderStroke(1.dp, if (picked) StudyAccent else Color.Transparent),
                                                ) {
                                                    Column(
                                                        Modifier.padding(12.dp),
                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                                    ) {
                                                        Image(painterResource(icon.image), null, Modifier.size(72.dp).clip(RoundedCornerShape(17.dp)))
                                                        Text(if (picked) "✓  ${icon.title}" else icon.title,
                                                            color = if (picked) StudyAccent else MaterialTheme.colorScheme.onSurfaceVariant)
                                                    }
                                                }
                                            }
                                        }
                                        Text("点选即可更换桌面图标和设置头像，桌面可能稍后刷新。", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                item { SettingsGroup("窗景与动效") { SceneAppearanceSettings() } }
                                item { SettingsEntry("主题与时钟样式", "主题、动态配色、字号和计时显示", { onTools(StudyTool.APPEARANCE) }, Modifier.fillMaxWidth()) }
                                item { SettingsGroup("屏幕显示") { SettingsPreferences(SettingsPreferenceSection.DISPLAY) } }
                                item {
                                    SettingsGroup("每日语录") {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text("联网扩充语录", modifier = Modifier.weight(1f))
                                            Switch(checked = online, onCheckedChange = {
                                                online = it
                                                quotes.setOnlineEnabled(it)
                                            })
                                        }
                                        Text("每天轮换一句，离线使用本地句库。在线候选来自一言，显示作者和出处。", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                item {
                                    SettingsGroup("结束激励语") {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text("联网扩充结束语库", modifier = Modifier.weight(1f))
                                            Switch(checked = completionOnline, onCheckedChange = { enabled ->
                                                completionOnline = enabled
                                                completionQuotes.setOnlineEnabled(enabled)
                                                if (enabled) scope.launch { completionQuotes.refreshOnline() }
                                            })
                                        }
                                        Text("专注和休息各有 100 句离线语录。联网时从一言筛选补充，已缓存的句子可离线轮换。", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                            StudySettingsPage.DATA -> {
                                item { SettingsEntry("专注统计", "查看专注时长与历史记录", { onTools(StudyTool.STATS) }, Modifier.fillMaxWidth()) }
                                item { SettingsEntry("计时数据备份与恢复", "管理专注记录与标签的备份", { onTools(StudyTool.BACKUP) }, Modifier.fillMaxWidth()) }
                                item { SettingsEntry("导入备份", if (importing) "正在读取文件…" else "从 JSON 恢复待办和周安排，重复项会跳过", onImport, Modifier.fillMaxWidth(), enabled = !importing) }
                                item { SettingsEntry("导出备份", "将待办和周安排保存为 JSON 文件", onExport, Modifier.fillMaxWidth()) }
                            }
                            StudySettingsPage.ABOUT -> {
                                val leaks = Intent().setClassName(context, "leakcanary.internal.activity.LeakActivity")
                                if (leaks.resolveActivityInfo(context.packageManager, 0) != null) {
                                    item {
                                        SettingsEntry("Leaks · 内存诊断", "查看霖汐的内存泄漏记录", {
                                            context.startActivity(leaks)
                                        }, Modifier.fillMaxWidth())
                                    }
                                }
                                item {
                                    SettingsGroup("霖汐") {
                                        Text("版本 ${getVersionName()}", style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                                item {
                                    val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
                                    SettingsGroup("开源信息") {
                                        Text("霖汐基于 Goodtime Productivity 二次开发，采用 GPL-3.0-or-later 许可证。", style = MaterialTheme.typography.bodySmall)
                                        TextButton(onClick = { uriHandler.openUri("https://github.com/adrcotfas/goodtime") }) { Text("查看上游源代码") }
                                        TextButton(onClick = { onTools(StudyTool.LICENSES) }) { Text("第三方开源许可证") }
                                    }
                                }
                            }
                            }
                        }
                    }
                        if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
                        if (currentPage == StudySettingsPage.SCHEDULE && tasks.isNotEmpty()) {
                            Button(onClick = { adding = true }, modifier = Modifier.align(Alignment.End)) { Text("添加安排") }
                        }
                        }
                    }
                }
            }
        }
    }
    if (adding || editing != null) {
        TaskEditor(task = editing, onSave = ::save, onDismiss = {
            adding = false
            editing = null
        })
    }
    deleting?.let { task ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            properties = DialogProperties(decorFitsSystemWindows = false),
            title = { Text("删除这项每周安排？") },
            text = {
                MatchStudyDialogWindow(hostView)
                Text(task.title)
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        try {
                            withContext(Dispatchers.IO) {
                                repository.delete(task.id)
                                StudyAlarmScheduler(context).rescheduleAll()
                            }
                            deleting = null
                        } catch (e: Exception) {
                            error = e.message ?: "删除失败"
                        }
                    }
                }) { Text("删除") }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("取消") } },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TaskEditor(
    task: StudyTask?,
    onSave: (StudyTask) -> Unit,
    onDismiss: () -> Unit,
    saving: Boolean = false,
    error: String = "",
    defaultWeekdays: Set<Int> = setOf(1, 2, 3, 4, 5),
    initialTitle: String = "",
) = StudyPlannerTheme {
    val taskId = rememberSaveable(task?.id) { task?.id ?: java.util.UUID.randomUUID().toString() }
    var title by rememberSaveable(task?.id, initialTitle) { mutableStateOf(task?.title ?: initialTitle) }
    val context = LocalContext.current
    val hostView = LocalView.current
    var hour by remember(task?.id) { mutableStateOf(task?.hour ?: 8) }
    var minute by remember(task?.id) { mutableStateOf(task?.minute ?: 0) }
    var endMinute by rememberSaveable(task?.id) { mutableStateOf(task?.endMinuteOfDay) }
    val validEnd = endMinute?.let { it > hour * 60 + minute } ?: true
    var days by remember(task?.id) { mutableStateOf(task?.weekdays ?: defaultWeekdays) }
    var sound by remember(task?.id) { mutableStateOf(task?.sound ?: true) }
    val valid = title.trim().isNotEmpty() && title.length <= 100 && days.isNotEmpty() && validEnd
    PlannerEditor(
        title = if (task != null) "修改每周安排" else if (initialTitle.isNotBlank()) "设为固定任务" else "添加固定安排",
        summary = "%02d:%02d".format(hour, minute) + "  ·  每周 ${days.size} 天  ·  " + if (sound) "有声提醒" else "静音提醒",
        action = if (recentlyChanged(title)) StickerAction.Writing else if (sound) StickerAction.Alarm else StickerAction.Calendar,
        enabled = valid, saving = saving, error = error, onDismiss = onDismiss,
        onConfirm = {
            onSave(StudyTask(id = taskId, title = title.trim(), hour = hour, minute = minute, weekdays = days, enabled = task?.enabled ?: true, sound = sound, endMinuteOfDay = endMinute))
        },
        first = {
                OutlinedTextField(value = title, onValueChange = { title = it.take(100) }, modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp), label = { Text("安排名称") }, placeholder = { Text("例如，晚间复习") }, singleLine = true)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("提醒时间", modifier = Modifier.weight(1f))
                    FilledTonalButton(onClick = {
                        TimePickerDialog(context, { _, h, m ->
                            hour = h
                            minute = m
                        }, hour, minute, true).apply {
                            show()
                            window?.matchStudyDialogWindow(hostView, transparent = false)
                        }
                    }) { Text("%02d:%02d".format(hour, minute)) }
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("结束时间", modifier = Modifier.weight(1f))
                    endMinute?.let { TextButton(onClick = { endMinute = null }) { Text("清除") } }
                    FilledTonalButton(onClick = {
                        val initial = endMinute ?: (hour * 60 + minute + 60).coerceAtMost(1439)
                        TimePickerDialog(context, { _, h, m ->
                            endMinute = h * 60 + m
                        }, initial / 60, initial % 60, true).apply {
                            show()
                            window?.matchStudyDialogWindow(hostView, transparent = false)
                        }
                    }) { Text(endMinute?.let { "%02d:%02d".format(it / 60, it % 60) } ?: "添加") }
                }
                if (!validEnd) Text("结束时间须晚于开始时间", color = MaterialTheme.colorScheme.error)
        },
        second = {
                Text("每周重复", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("工作日" to (1..5), "周末" to (6..7), "每天" to (1..7)).forEach { (label, range) ->
                        FilterChip(days == range.toSet(), { days = range.toSet() }, { Text(label) })
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    WEEKDAYS.forEachIndexed { index, day ->
                        val value = index + 1
                        FilterChip(selected = value in days, onClick = { days = if (value in days) days - value else days + value }, label = { Text(day) })
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("提示音", modifier = Modifier.weight(1f))
                    Switch(checked = sound, onCheckedChange = { sound = it })
                }
                if (days.isEmpty()) Text("至少选择一个星期", color = MaterialTheme.colorScheme.error)
        },
    )
}

internal fun StudyTask.endTimeSuffix(): String =
    endMinuteOfDay?.let { "–%02d:%02d".format(it / 60, it % 60) }.orEmpty()

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SceneAppearanceSettings() {
    val context = LocalContext.current
    val preferences = remember(context) { scenePreferences(context) }
    val weather = rememberSceneWeather(preferences)
    var choice by remember { mutableStateOf(preferences.getInt(SCENE_CHOICE, -1)) }
    var motion by remember { mutableStateOf(preferences.getBoolean(SCENE_MOTION, true)) }
    var world by remember { mutableStateOf(preferences.worldSelection()) }
    val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("全球风景轮换", style = MaterialTheme.typography.titleMedium)
            Text("仅替换窗外景色。计时结束后切换，离线时可用内置景色。", style = MaterialTheme.typography.bodySmall)
        }
        Switch(checked = world.enabled, onCheckedChange = {
            preferences.edit().putBoolean(WORLD_SCENES_KEY, it).apply()
            world = preferences.worldSelection()
        })
    }
    if (world.enabled) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            WorldRotation.entries.forEach { rotation ->
                FilterChip(selected = world.rotation == rotation, onClick = {
                    preferences.edit().putString(WORLD_MODE, rotation.name).apply()
                    world = preferences.worldSelection()
                }, label = { Text(rotation.title) })
            }
        }
        if (world.rotation != WorldRotation.Fixed) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(1, 3, 7).forEach { days ->
                    FilterChip(selected = world.interval == days, onClick = {
                        preferences.edit().putInt(WORLD_INTERVAL, days).apply()
                        world = preferences.worldSelection()
                    }, label = { Text("每 $days 天") })
                }
            }
        }
        TextButton(onClick = {
            preferences.edit().putInt(WORLD_REFRESH, preferences.getInt(WORLD_REFRESH, 0) + 1).apply()
        }) { Text("重新下载当前风景") }
        Text("在线图片来自 Unsplash。联网失败时自动重试，期间使用缓存或内置图片。", style = MaterialTheme.typography.bodySmall)
        worldSceneSources.forEachIndexed { index, scene ->
            if (world.rotation == WorldRotation.Fixed) {
                FilterChip(selected = world.fixed == index, onClick = {
                    preferences.edit().putInt(WORLD_FIXED, index).apply()
                    world = preferences.worldSelection()
                }, label = { Text(scene.title) })
            }
            TextButton(onClick = { uriHandler.openUri("https://unsplash.com/photos/${scene.page}") }) {
                Text("${scene.title} · ${scene.photographer} · Unsplash")
            }
            TextButton(onClick = { uriHandler.openUri("https://commons.wikimedia.org/wiki/File:${scene.offlineFile}") }) {
                Text("内置图 · ${scene.offlineCredit}")
            }
        }
    }
    SceneLocationSettings(preferences, weather)
    SceneWeatherSettings(preferences, weather)
    Text("海岸书桌", style = MaterialTheme.typography.titleMedium)
    Text("自动模式按设备时间与场景所在地轮换。也可固定时段预览。", style = MaterialTheme.typography.bodySmall)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf("自动", "清晨", "白昼", "黄昏", "夜晚").forEachIndexed { index, name ->
            val selected = index - 1
            FilterChip(selected = choice == selected, onClick = {
                choice = selected
                preferences.edit().putInt(SCENE_CHOICE, choice).apply()
            }, label = { Text(name) })
        }
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text("减少动态效果", modifier = Modifier.weight(1f))
        Switch(checked = !motion, onCheckedChange = {
            motion = !it
            preferences.edit().putBoolean(SCENE_MOTION, motion).apply()
        })
    }
}

internal fun scenePreferences(context: Context) = context.getSharedPreferences("study_scene", Context.MODE_PRIVATE)
private const val SCENE_CHOICE = "scene_choice"
internal const val SCENE_MOTION = "scene_motion"
private val SCENES = listOf(
    R.drawable.study_coast_morning,
    R.drawable.study_coast_day,
    R.drawable.study_coast_evening,
    R.drawable.study_coast_night,
)

@Composable
internal fun MatchStudyDialogWindow(hostView: View) {
    val window = (LocalView.current.parent as? DialogWindowProvider)?.window ?: return
    SideEffect { window.matchStudyDialogWindow(hostView) }
}

private fun Window.matchStudyDialogWindow(hostView: View, transparent: Boolean = true) {
    if (transparent) setBackgroundDrawable(ColorDrawable(android.graphics.Color.TRANSPARENT))
    setDimAmount(0.28f)
    WindowCompat.setDecorFitsSystemWindows(this, false)
    val hostInsets = ViewCompat.getRootWindowInsets(hostView) ?: return
    val systemBars = WindowInsetsCompat.Type.systemBars()
    if (!hostInsets.isVisible(WindowInsetsCompat.Type.statusBars()) &&
        !hostInsets.isVisible(WindowInsetsCompat.Type.navigationBars())
    ) {
        WindowCompat.getInsetsController(this, decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(systemBars)
        }
    }
}

private val WEEKDAYS = listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")

@Composable
private fun PeriodSwipe(
    left: Boolean,
    resting: Boolean,
    modifier: Modifier,
    onSwitch: () -> Unit,
) {
    val perform by rememberUpdatedState(onSwitch)
    val haptic = LocalHapticFeedback.current
    val direction = if (left) 1f else -1f
    val threshold = with(LocalDensity.current) { 38.dp.toPx() }
    var travel by remember(resting) { mutableStateOf(0f) }
    val armed = travel >= threshold
    val title = if (resting) "回到学习" else "去休息"
    Box(modifier.pointerInput(resting, left, threshold) {
        detectHorizontalDragGestures(
            onDragCancel = { travel = 0f },
            onDragEnd = {
                val commit = travel >= threshold
                travel = 0f
                if (commit) perform()
            },
            onHorizontalDrag = { change, delta ->
                change.consume()
                val next = (travel + direction * delta).coerceAtLeast(0f)
                if (travel < threshold && next >= threshold) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                travel = next
            },
        )
    }) {
        if (travel > 0f) {
            Surface(
                modifier = Modifier.align(Alignment.Center).graphicsLayer {
                    translationX = direction * travel.coerceAtMost(threshold * 1.4f)
                    alpha = (0.5f + 0.5f * travel / threshold).coerceAtMost(1f)
                },
                shape = RoundedCornerShape(20.dp),
                color = if (armed) Color(0xFFF5EBDA) else Color(0xDE212D3A),
                contentColor = if (armed) DeskSlate else Color(0xFFF6F1E6),
            ) {
                Text(
                    if (armed) "松开$title" else title,
                    Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}
