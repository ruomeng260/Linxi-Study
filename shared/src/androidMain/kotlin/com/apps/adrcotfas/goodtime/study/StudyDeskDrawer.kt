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

import android.app.DatePickerDialog
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.draw.clip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.MoreVert

@Composable
internal fun StudyDeskDrawer(
    repository: StudyRepository,
    open: Boolean,
    quickAdd: Boolean,
    onQuickAddOpened: () -> Unit,
    checklist: List<DeskTask>,
    schedule: List<StudyTask>,
    onReview: (LocalDate) -> Unit,
    onManageSchedule: () -> Unit,
    onDismiss: () -> Unit,
) {
    val visibility = remember { MutableTransitionState(false) }
    visibility.targetState = open
    if (!open && !visibility.currentState && visibility.isIdle) return

    val context = LocalContext.current.applicationContext
    val hostView = LocalView.current
    val scope = rememberCoroutineScope()
    val currentTaskId by repository.currentTaskId.collectAsStateWithLifecycle()
    var checklistEditor by rememberSaveable { mutableStateOf<String?>(null) }
    var scheduleEditor by rememberSaveable { mutableStateOf<String?>(null) }
    var syncSourceId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedDate by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    var showInbox by rememberSaveable { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(open, quickAdd) {
        if (open && quickAdd) {
            selectedDate = LocalDate.now().toString()
            showInbox = false
            checklistEditor = "new"
            onQuickAddOpened()
        }
    }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }

    fun update(
        onSaved: () -> Unit = {},
        change: () -> Unit,
    ) {
        if (saving) return
        saving = true
        error = ""
        scope.launch {
            try {
                withContext(Dispatchers.IO) { change() }
                onSaved()
            } catch (failure: IllegalStateException) {
                error = "保存失败，请检查存储空间"
            } catch (failure: SecurityException) {
                error = "安排已保存，请在周安排中检查提醒权限"
            } finally {
                saving = false
            }
        }
    }

    val now = rememberStudyTime()
    val shownDate = remember(selectedDate) { LocalDate.parse(selectedDate) }
    val dayLabel = shownDate.format(DateTimeFormatter.ofPattern("M月d日 · EEEE", Locale.CHINA))
    val todaysTasks = remember(checklist, selectedDate, showInbox) {
        checklist.filter { if (showInbox) it.planDate == null else it.planDate == selectedDate }
            .sortedWith(compareBy<DeskTask>({ it.done }, { -it.priority }, { it.title }))
    }
    val daySchedule = remember(schedule, shownDate.dayOfWeek) {
        val sorted = schedule.sortedWith(compareBy({ it.hour }, { it.minute }, { it.title }))
        sorted.filter { shownDate.dayOfWeek.value in it.weekdays }
    }
    val checklistRows: LazyListScope.() -> Unit = {
        item {
            DrawerSection(
                if (showInbox) "待安排" else "学习任务",
                if (showInbox) "${todaysTasks.size} 项 · 暂未放入日期" else "已完成 ${todaysTasks.count { it.done }} / ${todaysTasks.size}",
                "添加任务",
                enabled = !saving,
                onAction = { checklistEditor = "new" },
            )
        }
        if (todaysTasks.isEmpty()) item {
            PlannerEmpty(
                if (showInbox) RuolinFace.Peek else RuolinFace.Pencil,
                if (showInbox) "待安排清单是空的" else "这一天还没有任务",
                "添加学习任务", !saving,
            ) { checklistEditor = "new" }
        }
        items(todaysTasks, key = { "check-${it.id}" }) { task ->
            val fixed = schedule.firstOrNull { it.id == task.fixedTaskId }
            ChecklistRow(
                task = task,
                selectedDate = shownDate,
                today = now.toLocalDate(),
                currentTaskId = currentTaskId,
                saving = saving,
                linkedToFixed = fixed != null,
                onCheckedChange = { checked ->
                    update {
                        repository.updateChecklist { list ->
                            list.map { if (it.id == task.id) it.copy(done = checked) else it }
                        }
                    }
                },
                onSetCurrent = {
                    repository.selectTask(task)
                    onDismiss()
                },
                onEdit = { checklistEditor = task.id },
                onSyncFixed = {
                    syncSourceId = task.id
                    scheduleEditor = fixed?.id.orEmpty()
                },
            )
        }
    }
    val scheduleRows: LazyListScope.() -> Unit = {
        item {
            DrawerSection("固定安排", "每${shownDate.dayOfWeek.getDisplayName(java.time.format.TextStyle.SHORT, Locale.CHINA)} · ${daySchedule.count { it.enabled }} 项启用", "添加安排", enabled = !saving) {
                scheduleEditor = ""
            }
        }
        if (daySchedule.isEmpty()) item {
            PlannerEmpty(RuolinFace.Calendar, "这一天没有固定安排", "添加固定安排", !saving) {
                scheduleEditor = ""
            }
        }
        items(daySchedule, key = { "day-schedule-${it.id}" }) { task ->
            val inChecklist = todaysTasks.any { it.fixedTaskId == task.id }
            ScheduleRow(
                task, if (task.enabled) null else "已停用",
                onEdit = { scheduleEditor = task.id },
                onAddToChecklist = if (inChecklist || !task.enabled || saving) null else {
                    { update { repository.addToChecklist(task, shownDate) } }
                },
                inChecklist = inChecklist,
            )
        }
        item {
            TextButton(modifier = Modifier.fillMaxWidth(), onClick = onManageSchedule) { Text("管理周安排与提醒  ›", color = PlannerAccent) }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        MatchStudyDialogWindow(hostView)
        BoxWithConstraints(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 12.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            AnimatedVisibility(
                visibleState = visibility,
                enter = slideInVertically(tween(270)) { it },
                exit = slideOutVertically(tween(200)) { it },
            ) {
                PlannerSheet {
                    Column(Modifier.fillMaxSize().padding(start = 18.dp, end = 18.dp, bottom = 14.dp)) {
                        Row(
                            Modifier.fillMaxWidth().pointerInput(Unit) {
                                var distance = 0f
                                detectVerticalDragGestures(
                                    onDragStart = { distance = 0f },
                                    onDragEnd = { if (distance >= 40.dp.toPx()) onDismiss() },
                                ) { change, amount ->
                                    distance += amount
                                    change.consume()
                                }
                            }.padding(start = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f).padding(vertical = 10.dp)) {
                                Text(if (showInbox) "待安排" else "学习计划", style = MaterialTheme.typography.titleLarge)
                                Text(
                                    if (showInbox) "${todaysTasks.size} 项尚未安排"
                                    else dayLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                            TextButton(onClick = { showInbox = !showInbox }) {
                                Text(if (showInbox) "日期计划" else "待安排 ${checklist.count { it.planDate == null }}", color = PlannerAccent)
                            }
                            if (!showInbox && shownDate <= now.toLocalDate()) {
                                TextButton(onClick = { onReview(shownDate) }) { Text("回顾", color = PlannerAccent) }
                            }
                            IconButton(onClick = onDismiss) {
                                Icon(Icons.Outlined.Close, contentDescription = "返回书桌", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        if (!showInbox) PlannerDateStrip(
                            selected = shownDate,
                            today = now.toLocalDate(),
                            onSelect = { selectedDate = it.toString(); showInbox = false },
                            onToday = { selectedDate = now.toLocalDate().toString() },
                            onOpenCalendar = {
                                DatePickerDialog(
                                    hostView.context,
                                    { _, year, month, day ->
                                        selectedDate = LocalDate.of(year, month + 1, day).toString()
                                        showInbox = false
                                    },
                                    shownDate.year,
                                    shownDate.monthValue - 1,
                                    shownDate.dayOfMonth,
                                ).show()
                            },
                        )
                        if (!showInbox) {
                            val doneCount = todaysTasks.count { it.done }
                            Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                PlannerMetric("${todaysTasks.size - doneCount}", "待完成", Modifier.weight(1f))
                                PlannerMetric("${daySchedule.count { it.enabled }}", "固定安排", Modifier.weight(1f))
                                PlannerMetric("${todaysTasks.sumOf { it.focusedMillis } / 60_000}", "专注分钟", Modifier.weight(1f))
                            }
                            if (todaysTasks.isNotEmpty()) {
                                LinearProgressIndicator(
                                    progress = { doneCount.toFloat() / todaysTasks.size },
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp).height(3.dp),
                                    color = PlannerAccent,
                                    trackColor = PlannerAccent.copy(alpha = 0.16f),
                                )
                            }
                        }
                        val listPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                            if (!showInbox && maxWidth >= 680.dp) {
                                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                    LazyColumn(
                                        Modifier.weight(1f).plannerPane(),
                                        contentPadding = listPadding,
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                        content = checklistRows,
                                    )
                                    LazyColumn(
                                        Modifier.weight(1f).plannerPane(),
                                        contentPadding = listPadding,
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                        content = scheduleRows,
                                    )
                                }
                            } else {
                                LazyColumn(Modifier.plannerPane(), contentPadding = listPadding, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    checklistRows()
                                    if (!showInbox) scheduleRows()
                                }
                            }
                        }
                        if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(8.dp))
                    }
                }
            }
        }
    }

    if (!open) return
    checklistEditor?.let { id ->
        val task = checklist.firstOrNull { it.id == id }
        if (id == "new" || task != null) DeskTaskEditor(
            task = task,
            defaultDate = selectedDate.takeUnless { showInbox },
            saving = saving,
            error = error,
            onDismiss = { if (!saving) { checklistEditor = null; error = "" } },
            onSave = { updated ->
                update(onSaved = {
                    checklistEditor = null
                    updated.planDate?.let { selectedDate = it }
                    showInbox = updated.planDate == null
                }) {
                    repository.updateChecklist { list ->
                        if (task == null) list + updated
                        else list.map { if (it.id == id) updated.copy(completedRounds = it.completedRounds, focusedMillis = it.focusedMillis) else it }
                    }
                }
            },
            onDelete = {
                update(onSaved = { checklistEditor = null }) {
                    repository.updateChecklist { list -> list.filterNot { it.id == id } }
                }
            },
        )
    }
    scheduleEditor?.let { id ->
        val task = schedule.firstOrNull { it.id == id }
        val source = checklist.firstOrNull { it.id == syncSourceId }
        if (id.isEmpty() || task != null) TaskEditor(
            task = task,
            initialTitle = source?.title.orEmpty(),
            defaultWeekdays = setOf(shownDate.dayOfWeek.value),
            saving = saving,
            error = error,
            onSave = { updated ->
                var remindersScheduled = true
                update(onSaved = {
                    scheduleEditor = null
                    syncSourceId = null
                    if (!remindersScheduled) error = "固定任务已保存，请在周安排中开启准点提醒"
                }) {
                    repository.saveFixedTask(updated, source?.id)
                    remindersScheduled = StudyAlarmScheduler(context).rescheduleAll()
                }
            },
            onDismiss = { if (!saving) { scheduleEditor = null; syncSourceId = null; error = "" } },
        )
    }
}

@Composable
private fun PlannerDateStrip(
    selected: LocalDate,
    today: LocalDate,
    onSelect: (LocalDate) -> Unit,
    onToday: () -> Unit,
    onOpenCalendar: () -> Unit,
) {
    val monday = selected.with(DayOfWeek.MONDAY)
    val labels = listOf("一", "二", "三", "四", "五", "六", "日")
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            (0L..6L).forEach { offset ->
                val date = monday.plusDays(offset)
                val isSelected = date == selected
                Column(
                    Modifier.weight(1f)
                        .height(60.dp)
                        .background(
                            if (isSelected) PlannerAccent else Color(0xFF574F65),
                            RoundedCornerShape(12.dp),
                        )
                        .clickable { onSelect(date) }
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    Text(
                        labels[offset.toInt()],
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        date.dayOfMonth.toString(),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal),
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    )
                    Box(Modifier.size(4.dp).background(if (date != today) Color.Transparent else if (isSelected) MaterialTheme.colorScheme.onPrimary else PlannerGold, CircleShape))
                }
            }
        }
        if (selected.with(DayOfWeek.MONDAY) != today.with(DayOfWeek.MONDAY)) {
            TextButton(onClick = onToday, contentPadding = PaddingValues(horizontal = 6.dp)) { Text("今天") }
        }
        IconButton(onClick = onOpenCalendar) {
            Icon(Icons.Outlined.CalendarToday, contentDescription = "选择日期")
        }
    }
}

@Composable
private fun PlannerMetric(value: String, label: String, modifier: Modifier = Modifier) {
    Row(
        modifier.background(Color(0xFF574F65), RoundedCornerShape(12.dp)).padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(value, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = PlannerAccent)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    }
}

@Composable
private fun DrawerSection(title: String, caption: String, action: String, enabled: Boolean, onAction: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 10.dp, top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(caption, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        IconButton(
            modifier = Modifier.padding(end = 6.dp).background(Color(0xFF756B85), CircleShape),
            enabled = enabled, onClick = onAction,
        ) {
            Icon(Icons.Outlined.Add, contentDescription = action, tint = if (enabled) PlannerAccent else MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun PlannerSheet(content: @Composable () -> Unit) = StudyPlannerTheme {
    Surface(
        modifier = Modifier.widthIn(max = 960.dp).fillMaxWidth().fillMaxHeight(.91f),
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        color = Color(0xFF453E50),
        contentColor = MaterialTheme.colorScheme.onSurface,
        content = content,
    )
}

private fun Modifier.plannerPane() = fillMaxHeight().clip(RoundedCornerShape(18.dp))
    .background(Color(0xFF595268)).padding(horizontal = 6.dp)

@Composable
internal fun PlannerEmpty(face: RuolinFace, text: String, action: String, enabled: Boolean, onClick: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        GifSticker(if (face == RuolinFace.Calendar) StickerAction.Calendar else StickerAction.Pencil, Modifier.size(76.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        androidx.compose.material3.Button(enabled = enabled, onClick = onClick) {
            Icon(Icons.Outlined.Add, null, Modifier.size(18.dp))
            Text(action, Modifier.padding(start = 4.dp))
        }
    }
}

@Composable
private fun ChecklistRow(
    task: DeskTask,
    selectedDate: LocalDate,
    today: LocalDate,
    currentTaskId: String,
    saving: Boolean,
    linkedToFixed: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onSetCurrent: () -> Unit,
    onEdit: () -> Unit,
    onSyncFixed: () -> Unit,
) {
    var menuExpanded by rememberSaveable(task.id) { mutableStateOf(false) }
    val dueDate = task.dueDate?.let(LocalDate::parse)
    val rounds = task.estimatedRounds?.let { "${task.completedRounds}/$it 轮" }
        ?: if (task.completedRounds > 0) "已专注 ${task.completedRounds} 轮" else "未开始"
    val metadata = buildList {
        if (linkedToFixed) add("已关联固定任务")
        add(task.subject)
        add(rounds)
        if (task.focusedMillis > 0) add("累计 ${task.focusedMillis / 60_000} 分钟")
        if (!task.done && dueDate != null) {
            add(
                when {
                    dueDate < today -> "已逾期"
                    dueDate == selectedDate -> "当日截止"
                    else -> "${dueDate.monthValue}/${dueDate.dayOfMonth} 截止"
                },
            )
        }
        if (task.priority == 2) add("重要") else if (task.priority == 1) add("优先")
    }.joinToString(" · ")

    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(task.done, enabled = !saving, onCheckedChange = onCheckedChange)
            Column(Modifier.weight(1f).padding(start = 3.dp, top = 7.dp, bottom = 7.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        task.title,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = if (task.done) FontWeight.Normal else FontWeight.Medium),
                        textDecoration = if (task.done) TextDecoration.LineThrough else null,
                        color = if (task.done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                    if (task.id == currentTaskId && !task.done) {
                        Text("当前任务", Modifier.padding(start = 8.dp), style = MaterialTheme.typography.labelSmall, color = PlannerAccent)
                    }
                }
                Text(
                    metadata,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (dueDate != null && dueDate < today && !task.done) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
            }
            Box {
                IconButton(enabled = !saving, onClick = { menuExpanded = true }) {
                    Icon(Icons.Outlined.MoreVert, contentDescription = "${task.title} 的更多操作", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    if (!task.done && task.id != currentTaskId) {
                        DropdownMenuItem(
                            text = { Text("设为当前专注任务") },
                            onClick = { menuExpanded = false; onSetCurrent() },
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("编辑任务") },
                        onClick = { menuExpanded = false; onEdit() },
                    )
                    DropdownMenuItem(
                        text = { Text(if (linkedToFixed) "编辑固定任务" else "设为固定任务") },
                        onClick = { menuExpanded = false; onSyncFixed() },
                    )
                }
            }
        }
        HorizontalDivider(Modifier.padding(start = 54.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f), thickness = 0.5.dp)
    }
}

@Composable
private fun ScheduleRow(
    task: StudyTask,
    dateOrStatus: String?,
    onEdit: () -> Unit,
    onAddToChecklist: (() -> Unit)?,
    inChecklist: Boolean,
) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onEdit).padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                "%02d:%02d".format(task.hour, task.minute),
                style = MaterialTheme.typography.titleSmall,
                color = if (task.enabled) PlannerGold else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Column(Modifier.weight(1f)) {
                Text(task.title, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                val reminder = if (!task.enabled) null else if (task.sound) "有声提醒" else "静音提醒"
                Text(
                    listOfNotNull(
                        task.endMinuteOfDay?.let { "%02d:%02d 结束".format(it / 60, it % 60) },
                        dateOrStatus, reminder, "已加入清单".takeIf { inChecklist },
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (onAddToChecklist != null) {
                IconButton(onClick = onAddToChecklist) {
                    Icon(Icons.Outlined.Add, contentDescription = "将${task.title}加入这一天的清单")
                }
            }
        }
        HorizontalDivider(Modifier.padding(start = 10.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f), thickness = 0.5.dp)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DeskTaskEditor(
    task: DeskTask?,
    defaultDate: String?,
    saving: Boolean,
    error: String,
    onDismiss: () -> Unit,
    onSave: (DeskTask) -> Unit,
    onDelete: () -> Unit,
) = StudyPlannerTheme {
    val context = LocalContext.current
    var draft by rememberSaveable(task?.id, defaultDate) { mutableStateOf(task?.title.orEmpty()) }
    var estimate by rememberSaveable(task?.id, defaultDate) { mutableStateOf(task?.estimatedRounds?.toString().orEmpty()) }
    var planDate by rememberSaveable(task?.id, defaultDate) { mutableStateOf(task?.planDate ?: defaultDate) }
    var dueDate by rememberSaveable(task?.id) { mutableStateOf(task?.dueDate) }
    var subject by rememberSaveable(task?.id, defaultDate) { mutableStateOf(task?.subject ?: "综合") }
    var priority by rememberSaveable(task?.id, defaultDate) { mutableStateOf(task?.priority ?: 0) }
    var confirmingDelete by rememberSaveable { mutableStateOf(false) }
    val rounds = estimate.toIntOrNull()
    val today = LocalDate.now()
    val options = listOf("高数", "英语", "政治", "专业课", "综合")
    var custom by rememberSaveable(task?.id) { mutableStateOf(subject !in options) }
    val scheduled = planDate?.let(LocalDate::parse)
    val dateLabel = when (scheduled) {
        null -> "待安排"
        today -> "今天"
        today.plusDays(1) -> "明天"
        else -> scheduled.format(DateTimeFormatter.ofPattern("M月d日"))
    }
    val writing = recentlyChanged(draft to subject)
    val changedDate = recentlyChanged(planDate to dueDate)
    val pickedPriority = recentlyChanged(priority to estimate)
    PlannerEditor(
        title = if (task == null) "添加学习任务" else "编辑学习任务",
        summary = "$dateLabel  ·  ${subject.ifBlank { "综合" }}  ·  ${rounds?.let { "$it 轮" } ?: "不限轮数"}",
        action = when {
            writing -> StickerAction.Writing
            changedDate -> StickerAction.Calendar
            pickedPriority -> StickerAction.Alarm
            else -> StickerAction.Pencil
        },
        enabled = draft.isNotBlank() && (estimate.isEmpty() || (rounds ?: 0) in 1..99),
        saving = saving, error = error, onDismiss = onDismiss,
        onDelete = if (task != null) ({ confirmingDelete = true }) else null,
        onConfirm = {
                val updated = task?.copy(
                    title = draft.trim(),
                    estimatedRounds = rounds,
                    planDate = planDate,
                    dueDate = dueDate,
                    subject = subject.trim().ifEmpty { "综合" },
                    priority = priority,
                ) ?: DeskTask(
                    id = java.util.UUID.randomUUID().toString(),
                    title = draft.trim(),
                    estimatedRounds = rounds,
                    planDate = planDate,
                    dueDate = dueDate,
                    subject = subject.trim().ifEmpty { "综合" },
                    priority = priority,
                )
                onSave(updated)
        },
        first = {
            OutlinedTextField(draft, { draft = it.take(100) }, Modifier.fillMaxWidth(),
                label = { Text("任务名称") }, placeholder = { Text("例如，完成高数第三章习题") },
                shape = RoundedCornerShape(16.dp), singleLine = true)
            Text("安排到", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("今天" to today, "明天" to today.plusDays(1), "待安排" to null).forEach { (label, date) ->
                    FilterChip(selected = scheduled == date, onClick = { planDate = date?.toString() }, label = { Text(label) })
                }
                val other = scheduled != null && scheduled != today && scheduled != today.plusDays(1)
                FilterChip(selected = other, onClick = {
                    val initial = scheduled ?: today
                    DatePickerDialog(context, { _, year, month, day ->
                        planDate = LocalDate.of(year, month + 1, day).toString()
                    }, initial.year, initial.monthValue - 1, initial.dayOfMonth).show()
                }, label = { Text(if (other) dateLabel else "选日期") })
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("截止日期", Modifier.weight(1f))
                if (dueDate != null) TextButton(onClick = { dueDate = null }) { Text("清除") }
                TextButton(onClick = {
                    val initial = dueDate?.let(LocalDate::parse) ?: scheduled ?: today
                    DatePickerDialog(context, { _, year, month, day ->
                        dueDate = LocalDate.of(year, month + 1, day).toString()
                    }, initial.year, initial.monthValue - 1, initial.dayOfMonth).show()
                }) { Text(dueDate?.let { LocalDate.parse(it).format(DateTimeFormatter.ofPattern("M月d日")) } ?: "不设截止日") }
            }
        },
        second = {
            Text("科目", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                options.forEach { option ->
                    FilterChip(!custom && subject == option, { custom = false; subject = option }, { Text(option) })
                }
                FilterChip(custom, { if (!custom) subject = ""; custom = true }, { Text("自定义") })
            }
            if (custom) OutlinedTextField(subject, { subject = it.take(24) }, Modifier.fillMaxWidth(),
                label = { Text("自定义科目") }, singleLine = true, shape = RoundedCornerShape(14.dp))
            Text("优先级", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("普通", "优先", "重要").forEachIndexed { index, label ->
                    FilterChip(priority == index, { priority = index }, { Text(label) })
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("预计轮数", Modifier.weight(1f))
                IconButton(enabled = rounds != null, onClick = { estimate = rounds?.minus(1)?.takeIf { it > 0 }?.toString().orEmpty() }) {
                    Text("−", style = MaterialTheme.typography.titleLarge)
                }
                OutlinedTextField(estimate, { estimate = it.filter { ch -> ch in '0'..'9' }.take(2) },
                    Modifier.widthIn(max = 78.dp), placeholder = { Text("不限") }, singleLine = true,
                    isError = estimate.isNotEmpty() && (rounds ?: 0) !in 1..99,
                    shape = RoundedCornerShape(16.dp),
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number))
                IconButton(enabled = (rounds ?: 0) < 99, onClick = { estimate = ((rounds ?: 0) + 1).toString() }) {
                    Icon(Icons.Outlined.Add, "增加一轮")
                }
            }
        },
    )
    if (confirmingDelete) AlertDialog(
        onDismissRequest = { confirmingDelete = false },
        title = { Text("删除这项待办？") },
        confirmButton = {
            TextButton(onClick = {
                confirmingDelete = false
                onDelete()
            }) { Text("删除") }
        },
        dismissButton = { TextButton(onClick = { confirmingDelete = false }) { Text("取消") } },
    )
}


@Composable
internal fun PlannerEditor(
    title: String,
    summary: String,
    action: StickerAction,
    enabled: Boolean,
    saving: Boolean,
    error: String,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)? = null,
    onConfirm: () -> Unit,
    first: @Composable () -> Unit,
    second: @Composable () -> Unit,
) {
    val host = LocalView.current
    Dialog(
        onDismissRequest = { if (!saving) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        MatchStudyDialogWindow(host)
        StudyFinishTheme(false) {
            BoxWithConstraints(
                Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(12.dp),
                contentAlignment = Alignment.Center,
            ) {
                val wide = maxWidth >= 700.dp
                val short = maxHeight < 400.dp
                Surface(Modifier.widthIn(max = if (wide) 880.dp else 510.dp).fillMaxWidth(),
                    shape = RoundedCornerShape(26.dp), color = MaterialTheme.colorScheme.surface) {
                    Column(Modifier.padding(horizontal = 18.dp, vertical = 10.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            GifSticker(action, Modifier.size(if (short) 40.dp else 66.dp))
                            Column(Modifier.weight(1f)) {
                                Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                                if (!short) Text(summary, style = MaterialTheme.typography.bodyMedium, color = DeskHint, maxLines = 1)
                            }
                        }
                        val scroll = rememberScrollState()
                        val card: @Composable (Modifier, Color, @Composable () -> Unit) -> Unit = { modifier, color, content ->
                            Column(modifier.background(color, RoundedCornerShape(18.dp)).padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)) { content() }
                        }
                        val body = Modifier.weight(1f, fill = false).fillMaxWidth().verticalScroll(scroll).padding(vertical = 10.dp)
                        if (wide) {
                            Row(body, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                card(Modifier.weight(1f), Color(0xFFFFEDDF), first)
                                card(Modifier.weight(1f), Color(0xFFF0EAF7), second)
                            }
                        } else {
                            Column(body, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                card(Modifier.fillMaxWidth(), Color(0xFFFFEDDF), first)
                                card(Modifier.fillMaxWidth(), Color(0xFFF0EAF7), second)
                            }
                        }
                        if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            if (onDelete != null) TextButton(enabled = !saving, onClick = onDelete) {
                                Text("删除任务", color = MaterialTheme.colorScheme.error)
                            }
                            Box(Modifier.weight(1f))
                            TextButton(enabled = !saving, onClick = onDismiss) { Text("取消") }
                            androidx.compose.material3.Button(enabled = enabled && !saving, onClick = onConfirm) {
                                Text(if (saving) "保存中…" else "保存")
                            }
                        }
                    }
                }
            }
        }
    }
}
