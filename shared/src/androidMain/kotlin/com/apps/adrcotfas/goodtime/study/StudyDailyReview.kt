package com.apps.adrcotfas.goodtime.study

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.FilterChip
import androidx.compose.material3.TextButton
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.apps.adrcotfas.goodtime.data.local.LocalDataRepository
import com.apps.adrcotfas.goodtime.data.model.Session
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.compose.koinInject
import com.apps.adrcotfas.goodtime.data.model.Label
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.LocalDate
import java.time.ZonedDateTime

@Composable
internal fun StudyDailyReview(
    date: LocalDate,
    now: ZonedDateTime,
    repository: StudyRepository,
    checklist: List<DeskTask>,
    onHistory: () -> Unit,
    onDismiss: () -> Unit,
) {
    val history = koinInject<LocalDataRepository>()
    val context = LocalContext.current
    val hostView = LocalView.current
    val isToday = date == now.toLocalDate()
    val zone = now.zone
    val roundGoal = if (isToday) scenePreferences(context).getInt("daily_focus_goal", 4).coerceIn(1, 30) else null
    val records by remember(history, date, zone) {
        val start = date.minusDays(7).atStartOfDay(zone).toInstant().toEpochMilli()
        history.selectSessionsAfter(start - 1)
    }.collectAsStateWithLifecycle<List<Session>?>(initialValue = null)
    val analysis = remember(records, checklist, date, zone, roundGoal) {
        records?.let { analyzeStudyDay(date, zone, it, checklist, roundGoal) }
    }
    val saved = remember(date) { repository.readReview(date) }
    var note by rememberSaveable(date.toString()) { mutableStateOf(saved) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var showRecords by rememberSaveable(date.toString()) { mutableStateOf(false) }
    val reviewScroll = rememberScrollState()
    val recordScroll = rememberScrollState()

    Dialog(
        onDismissRequest = { if (!saving) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        MatchStudyDialogWindow(hostView)
        BoxWithConstraints(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(16.dp),
            contentAlignment = Alignment.Center,
        ) {
            StudyGlass(
                Modifier.widthIn(max = 640.dp).fillMaxWidth().heightIn(max = maxHeight),
                radius = 22.dp,
                dense = true,
                softEdge = true,
            ) {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("记录与回顾", style = MaterialTheme.typography.titleLarge)
                            Text(
                                "${date.year} 年 ${date.monthValue} 月 ${date.dayOfMonth} 日",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                        IconButton(enabled = !saving, onClick = onDismiss) {
                            Icon(Icons.Outlined.Close, contentDescription = "关闭回顾")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(!showRecords, { showRecords = false }, { Text(if (isToday) "今日回顾" else "当日回顾") }, enabled = !saving)
                        FilterChip(showRecords, { showRecords = true }, { Text("逐轮记录") }, enabled = !saving)
                    }
                    HorizontalDivider(Modifier.padding(top = 6.dp, bottom = 12.dp))
                    if (showRecords) {
                        Column(
                            Modifier.weight(1f, fill = false).fillMaxWidth().verticalScroll(recordScroll),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (analysis == null) Text("正在读取专注记录…") else SessionList(analysis, zone)
                        }
                        val dirty = note.trim() != saved
                        TextButton(
                            onClick = onHistory,
                            enabled = !dirty,
                            modifier = Modifier.align(Alignment.End),
                        ) { Text(if (dirty) "请先保存回顾再查看全部记录" else "全部记录与统计") }
                        return@Column
                    }
                    Column(
                        Modifier.weight(1f, fill = false).verticalScroll(reviewScroll),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (analysis == null) Text("正在读取专注记录…") else ReviewResults(analysis)
                        val writing = recentlyChanged(note)
                        OutlinedTextField(
                            value = note,
                            leadingIcon = {
                                val action = when {
                                    writing -> StickerAction.Writing
                                    note.isBlank() -> StickerAction.Pencil
                                    else -> StickerAction.Sleep
                                }
                                GifSticker(action, Modifier.padding(horizontal = 8.dp).size(46.dp))
                            },
                            onValueChange = { note = it.take(160) },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !saving,
                            label = { Text(if (isToday) "今天一条" else "当日一条") },
                            placeholder = { Text("写一句收获、卡点，或下一步") },
                            maxLines = 3,
                        )
                        if (error) Text("回顾保存失败，请重试", color = MaterialTheme.colorScheme.error)
                    }
                    Button(
                        modifier = Modifier.align(Alignment.End).padding(top = 8.dp),
                        enabled = !saving && note.trim() != saved,
                        onClick = {
                            saving = true
                            error = false
                            scope.launch {
                                try {
                                    withContext(Dispatchers.IO) { repository.saveReview(date, note) }
                                    onDismiss()
                                } catch (_: IllegalStateException) {
                                    error = true
                                } finally {
                                    saving = false
                                }
                            }
                        },
                    ) {
                        Text("保存一条")
                    }
                }
            }
        }
    }
}

@Composable
private fun SessionList(analysis: StudyReviewAnalysis, zone: ZoneId) {
    if (analysis.sessions.isEmpty()) {
        Column(
            Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(18.dp)).padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            RuolinSticker(RuolinFace.OpenBook, Modifier.size(76.dp))
            Text("这一天还没有专注记录", style = MaterialTheme.typography.titleMedium)
            Text("完成一轮后，时长和备注会出现在这里。", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }
    val clock = remember(zone) { DateTimeFormatter.ofPattern("HH:mm").withZone(zone) }
    Text("${analysis.rounds} 轮专注 · ${formatStudyDuration(analysis.focusMinutes)}", style = MaterialTheme.typography.titleMedium)
    analysis.sessions.forEach { session ->
        HorizontalDivider()
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(clock.format(Instant.ofEpochMilli(session.timestamp)), color = MaterialTheme.colorScheme.primary)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(session.label.takeUnless { it == Label.DEFAULT_LABEL_NAME } ?: "专注", style = MaterialTheme.typography.titleSmall)
                if (session.notes.isNotBlank()) Text(session.notes, style = MaterialTheme.typography.bodyMedium)
                if (session.interruptions > 0) Text("暂停 ${formatStudyDuration(session.interruptions)}", style = MaterialTheme.typography.bodySmall)
            }
            Text(formatStudyDuration(session.duration), style = MaterialTheme.typography.titleSmall)
        }
    }
}

@Composable
private fun ReviewResults(analysis: StudyReviewAnalysis) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ReviewMetric("专注时间", formatStudyDuration(analysis.focusMinutes), Modifier.weight(1.25f))
        ReviewMetric("专注轮数", "${analysis.rounds} 轮", Modifier.weight(0.85f))
        ReviewMetric(
            "清单完成",
            if (analysis.plannedTasks == 0) "未安排" else "${analysis.completedTasks} / ${analysis.plannedTasks}",
            Modifier.weight(1f),
        )
    }
    val face = when {
        analysis.plannedTasks > 0 && analysis.completedTasks == analysis.plannedTasks -> RuolinFace.Medal
        analysis.rounds > 0 -> RuolinFace.Clap
        else -> RuolinFace.Ready
    }
    Row(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(18.dp)).padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (face == RuolinFace.Medal) GifSticker(StickerAction.Trophy, Modifier.size(64.dp))
        else RuolinSticker(face, Modifier.size(64.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(analysis.assessment, style = MaterialTheme.typography.titleMedium)
            analysis.observations.forEach {
                Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp)) {
            Text("下一步建议", color = PlannerAccent, style = MaterialTheme.typography.labelMedium)
            Text(analysis.suggestion, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun ReviewMetric(label: String, value: String, modifier: Modifier) {
    Surface(modifier, shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
            Text(value, color = PlannerAccent, style = MaterialTheme.typography.titleSmall)
        }
    }
}
