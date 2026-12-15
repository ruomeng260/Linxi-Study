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

import android.content.Context
import android.os.SystemClock
import android.util.Log
import com.apps.adrcotfas.goodtime.bl.Event
import com.apps.adrcotfas.goodtime.bl.EventListener
import com.apps.adrcotfas.goodtime.bl.TimerType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate

internal enum class CompanionAction(
    val asset: String,
    val title: String,
    val trigger: String,
    val line: CompanionVoice,
    val feedbackMillis: Int,
) {
    WRITING("focus-flow", "专注常驻", "指读后持续演算，收笔后穿插翻页", CompanionVoice.CALCULATE, 6540),
    ROCKING("rest-flow", "休息常驻", "闭眼坐稳，轻轻晃脚", CompanionVoice.SWING, 640),
    READING("reading-flow", "书边常驻", "安静地沿着书页指读", CompanionVoice.TRACE, 470),
    SOLVE("study-solve", "连续解题", "指读、执笔、演算、收笔、举手", CompanionVoice.TRACE, 470),
    BLOW_TEA("cushion-tea", "坐垫吹茶", "休息时捧杯吹茶", CompanionVoice.TEA, 620),
    STRETCH("cushion-stretch", "松肩远眺", "在坐垫上舒展肩背", CompanionVoice.STRETCH, 350),
    CELEBRATE("cheer", "坐姿欢呼", "完成一轮或勾完任务", CompanionVoice.CHEER, 150),
    LISTEN("listening", "侧耳听歌", "书桌空闲时开始播放音乐", CompanionVoice.LISTEN, 200),
    TRACE("trace", "书页定位", "开始专注、选任务或回到书页", CompanionVoice.TRACE, 470),
    REMIND("point", "轻敲提醒", "固定安排到点", CompanionVoice.POINT, 500),
    PEEK("peek", "偷瞄被发现", "空闲时悄悄看向你", CompanionVoice.PEEK, 480),
    WINDOW("window", "窗外有动静", "空闲时好奇地张望", CompanionVoice.WINDOW, 360),
    PIANO("piano", "膝上空气琴", "空闲听歌时轮换", CompanionVoice.PIANO, 420),
    ANSWER("answer", "这题我会", "解题后举手回应", CompanionVoice.ANSWER, 350),
    QUICK_NOTE("calculate", "笔尖演算", "专注中低头演算", CompanionVoice.CALCULATE, 470),
    PAGE_PEEK("page", "翻页找题", "专注时翻页继续读", CompanionVoice.PAGE, 370),
    RUB_EYES("rub-eyes", "揉眼醒神", "休息时揉眼睛", CompanionVoice.EYES, 450),
    SWING("swing", "悠闲晃脚", "休息时轻轻晃脚", CompanionVoice.SWING, 500),
    BLINK("blink-eyes", "眨眼", "专注时放松一下眼睛", CompanionVoice.BLINK, 100),
    READ_CLOSELY("read-closely", "低头细读", "专注时跟读一行", CompanionVoice.CLOSE, 180),
    THINK_TILT("think-tilt", "侧头思考", "陪读时短暂停顿", CompanionVoice.TILT, 200),
    LOOK_UP("look-up", "抬头回应", "轻触若霖或暂停计时", CompanionVoice.ACKNOWLEDGE, 360),
    WAVE("hello", "挥手", "回到书桌时问候", CompanionVoice.GREETING, 2150),
    SKETCH_SAILBOAT("sketch-sailboat", "书页小帆船", "空闲时在书上画一艘小船", CompanionVoice.BOAT, 1000),
    REST("rest-enter", "坐垫休息", "休息开始", CompanionVoice.REST, 300),
    READ("rest-exit", "返回读书", "休息结束或退出休息", CompanionVoice.READ, 360),
    TURN_PAGE("page-peek", "轻翻一页", "专注时慢慢翻书", CompanionVoice.PAGE, 600),
    NOTE("quick-note", "随手笔记", "专注时在书边记两笔", CompanionVoice.CALCULATE, 730),
    TEA_AT_BOOK("blow-tea", "书边捧茶", "空闲时捧杯小憩", CompanionVoice.TEA, 1750),
    NOD("soft-nod", "垂头小憩", "休息时轻轻点头", CompanionVoice.EYES, 720),
    SWAY("rest-sway", "坐垫轻晃", "休息时放松肩膀", CompanionVoice.SWING, 680),
    REST_PEEK("rest-peek", "睁眼看看", "休息时探头看书", CompanionVoice.EYES, 1200),
    HAT("hat", "扶正帽檐", "空闲时起身整理帽子", CompanionVoice.ACKNOWLEDGE, 4800),
    JUMP("celebrate", "跳起来庆祝", "完成任务后起身庆祝", CompanionVoice.CHEER, 5260),
    STAND("break", "起身舒展", "离开书本活动一下", CompanionVoice.STRETCH, 4680),
    POINT_UP("reminder", "起身提醒", "站起来提醒待办", CompanionVoice.POINT, 4680),
}

internal class CompanionCue(
    val action: CompanionAction,
    val message: String? = null,
    val completedSession: Long? = null,
    val voice: CompanionVoice? = null,
    val subject: String? = null,
    val speaker: CompanionVoicePlayer? = null,
    val automatic: Boolean = false,
    val interaction: Boolean = false,
) {
    private val createdAt = SystemClock.elapsedRealtime()
    val expired: Boolean get() = SystemClock.elapsedRealtime() - createdAt >= (if (interaction) 9_000L else 60_000L)
}

@kotlinx.serialization.Serializable
data class DeskTask(
    val id: String,
    val title: String,
    val done: Boolean = false,
    val estimatedRounds: Int? = null,
    val completedRounds: Int = 0,
    val focusedMillis: Long = 0,
    val planDate: String? = null,
    val dueDate: String? = null,
    val subject: String = "综合",
    val priority: Int = 0,
    val fixedTaskId: String? = null,
) {
    init {
        require(title.isNotBlank() && title.length <= 100)
        require(estimatedRounds == null || estimatedRounds in 1..99)
        require(completedRounds >= 0 && focusedMillis >= 0)
        require(priority in 0..2)
        require(subject.isNotBlank() && subject.length <= 24)
        require(validStudyDate(planDate) && validStudyDate(dueDate))
    }
}

private fun validStudyDate(value: String?): Boolean = value == null || runCatching { LocalDate.parse(value) }.isSuccess

class StudyRepository private constructor(context: Context) : EventListener {
    private val prefs = context.applicationContext.getSharedPreferences("study_companion_v1", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }
    private val mutableTasks = MutableStateFlow(readTasks())
    val tasks = mutableTasks.asStateFlow()
    private val mutableCurrentTask = MutableStateFlow(prefs.getString("current_task", "").orEmpty())
    val currentTask = mutableCurrentTask.asStateFlow()
    private val mutableCurrentTaskId = MutableStateFlow(prefs.getString("current_desk_task_id", "").orEmpty())
    val currentTaskId = mutableCurrentTaskId.asStateFlow()
    private val mutableRoundTask = MutableStateFlow(prefs.getString("desk_round_task_title", "").orEmpty())
    val roundTask = mutableRoundTask.asStateFlow()

    private val mutableChecklist = MutableStateFlow(readChecklist())
    val checklist = mutableChecklist.asStateFlow()
    private val mutableCompanionCues = MutableStateFlow<List<CompanionCue>>(emptyList())
    internal val companionCues = mutableCompanionCues.asStateFlow()
    private var studying = false
    private val mutableLatestCompletion = MutableStateFlow<CompanionCue?>(null)
    internal val latestCompletion = mutableLatestCompletion.asStateFlow()

    internal fun cueCompanion(action: CompanionAction, message: String, voice: CompanionVoice? = null, subject: String? = null) {
        enqueue(CompanionCue(action, message, voice = voice, subject = subject))
    }

    // Rotate deliberate replies independently of the ambient loop.
    private val tapCounts = mutableMapOf<DeskCycle?, Int>()
    internal fun respondAtDesk(scene: DeskCycle?, task: String) {
        val replies = when (scene) {
            DeskCycle.REST -> listOf(CompanionAction.STRETCH, CompanionAction.BLOW_TEA,
                CompanionAction.SWING, CompanionAction.RUB_EYES, CompanionAction.REST_PEEK)
            DeskCycle.MUSIC -> listOf(CompanionAction.LISTEN, CompanionAction.PIANO)
            DeskCycle.IDLE -> listOf(CompanionAction.LOOK_UP, CompanionAction.PEEK,
                CompanionAction.WINDOW, CompanionAction.HAT, CompanionAction.ANSWER, CompanionAction.STAND)
            DeskCycle.FOCUS -> listOf(CompanionAction.LOOK_UP, CompanionAction.TRACE,
                CompanionAction.THINK_TILT, CompanionAction.PAGE_PEEK)
            null -> listOf(CompanionAction.LOOK_UP)
        }
        val index = tapCounts[scene] ?: 0
        tapCounts[scene] = (index + 1) % replies.size
        val action = replies[index]
        val title = task.takeIf { it.isNotBlank() && action == CompanionAction.LOOK_UP }
        val message = if (title != null) "我陪你做「$title」。一步一步来。" else action.line.lines.first().text
        enqueue(CompanionCue(action, message, voice = action.line, subject = title, interaction = true))
    }

    private val timerEvents = setOf(CompanionVoice.FOCUS, CompanionVoice.RESUME, CompanionVoice.REST,
        CompanionVoice.PAUSE, CompanionVoice.EXTEND, CompanionVoice.STOP)

    private fun enqueue(cue: CompanionCue) {
        mutableCompanionCues.update { queue ->
            val waiting = queue.filterNot {
                it.expired || (it.interaction && (cue.interaction || cue.voice in timerEvents)) ||
                    (cue.voice != null && it.voice == cue.voice) ||
                    (cue.voice in timerEvents && it.voice in timerEvents)
            }
            // Tap responses and timer changes are immediate. Do not replay obsolete requests.
            if (cue.voice in timerEvents || cue.interaction) {
                listOf(cue) + waiting.take(3)
            } else (waiting + cue).takeLast(4)

        }
    }

    internal fun consumeCompanionCue(cue: CompanionCue) {
        mutableCompanionCues.update { it - cue }
    }

    private fun readChecklist(): List<DeskTask> {
        val saved = try {
            json.decodeFromString<List<DeskTask>>(prefs.getString("checklist", "[]").orEmpty())
        } catch (failure: Exception) {
            Log.e("StudyRepository", "Cannot read saved checklist; keeping the stored data", failure)
            return emptyList()
        }
        if (prefs.getBoolean("planner_v2_migrated", false)) return saved
        val migrated = saved.map { task ->
            if (task.planDate == null) task.copy(planDate = LocalDate.now().toString()) else task
        }
        check(prefs.edit()
            .putString("checklist", json.encodeToString(migrated))
            .putBoolean("planner_v2_migrated", true)
            .commit()) { "迁移学习计划失败，请检查存储空间" }
        return migrated
    }

    @Synchronized
    fun updateChecklist(update: (List<DeskTask>) -> List<DeskTask>) {
        val previous = mutableChecklist.value
        val updated = update(previous)
        check(prefs.edit().putString("checklist", json.encodeToString(updated)).commit()) { "保存清单失败" }
        mutableChecklist.value = updated
        val unfinished = previous.filterNot { it.done }.mapTo(mutableSetOf()) { it.id }
        updated.firstOrNull { it.done && it.id in unfinished }?.let { task ->
            cueCompanion(
                if (studying) CompanionAction.CELEBRATE else CompanionAction.JUMP,
                "「${task.title}」可以打勾啦！",
                CompanionVoice.TASK_DONE, subject = task.title,
            )
        }
        val selected = mutableCurrentTaskId.value
        if (selected.isNotEmpty()) {
            val task = updated.find { it.id == selected && !it.done }
            setCurrent(task?.title.orEmpty(), task?.id)
        }
    }

    @kotlinx.serialization.Serializable
    private data class DeskImport(
        val checklist: List<String> = emptyList(),
        val schedule: List<StudyTask> = emptyList(),
        val checklistItems: List<DeskTask> = emptyList(),
        val plannerVersion: Int = 0,
    )

    @Synchronized
    fun exportDesk(): String = json.encodeToString(
        DeskImport(schedule = mutableTasks.value, checklistItems = mutableChecklist.value, plannerVersion = 2),
    )

    @Synchronized
    fun importDesk(text: String): Pair<Int, Int> {
        val incoming = json.decodeFromString<DeskImport>(text.removePrefix("\uFEFF"))
        require(incoming.checklist.isNotEmpty() || incoming.checklistItems.isNotEmpty() || incoming.schedule.isNotEmpty())
        val currentChecklist = mutableChecklist.value
        val currentSchedule = mutableTasks.value
        fun key(task: StudyTask) = listOf(task.title.trim(), task.hour, task.minute, task.weekdays)
        val scheduleKeys = currentSchedule.mapTo(mutableSetOf(), ::key)
        val addedSchedule = incoming.schedule.filter { scheduleKeys.add(key(it)) }.map {
            it.copy(id = java.util.UUID.randomUUID().toString(), title = it.title.trim(), revision = 1)
        }
        val schedule = (currentSchedule + addedSchedule).sortedWith(compareBy({ it.hour }, { it.minute }, { it.title }))
        fun checklistKey(task: DeskTask) = "${task.title.trim()}|${task.planDate.orEmpty()}"
        val titles = currentChecklist.mapTo(mutableSetOf(), ::checklistKey)
        val items = incoming.checklistItems + incoming.checklist.map { DeskTask("", it) }
        val legacyImportDate = LocalDate.now().toString()
        val addedChecklist = items.map { item ->
            val title = item.title.trim()
            require(title.isNotEmpty() && title.length <= 100)
            item.copy(
                id = java.util.UUID.randomUUID().toString(),
                title = title,
                planDate = item.planDate ?: legacyImportDate.takeIf { incoming.plannerVersion < 2 },
                fixedTaskId = item.fixedTaskId?.let { importedId ->
                    incoming.schedule.find { it.id == importedId }?.let { template ->
                        schedule.find { key(it) == key(template) }?.id
                    }
                },
            )
        }.filter { titles.add(checklistKey(it)) }
        val checklist = currentChecklist + addedChecklist
        check(prefs.edit()
            .putString("checklist", json.encodeToString(checklist))
            .putString("tasks", json.encodeToString(schedule))
            .commit())
        mutableChecklist.value = checklist
        mutableTasks.value = schedule
        return addedChecklist.size to addedSchedule.size
    }

    private fun readTasks(): List<StudyTask> = try {
        json.decodeFromString<List<StudyTask>>(prefs.getString("tasks", "[]").orEmpty())
    } catch (e: Exception) {
        Log.e("StudyRepository", "Cannot read saved schedule; keeping the stored data", e)
        emptyList()
    }

    @Synchronized
    fun save(task: StudyTask) {
        saveFixedTask(task, checklistId = null)
    }

    @Synchronized
    fun saveFixedTask(task: StudyTask, checklistId: String?) {
        val old = mutableTasks.value
        val previous = old.find { it.id == task.id } ?: old.find {
            checklistId != null && it.title == task.title.trim() && it.hour == task.hour &&
                it.minute == task.minute && it.weekdays == task.weekdays
        }
        val updated = task.copy(id = previous?.id ?: task.id, title = task.title.trim(), revision = (previous?.revision ?: 0L) + 1)
        val schedule = (old.filterNot { it.id == updated.id } + updated).sortedWith(compareBy({ it.hour }, { it.minute }, { it.title }))
        val checklist = mutableChecklist.value
        if (checklistId != null) check(checklist.any { it.id == checklistId }) { "原任务已移除" }
        val linked = checklist.map { if (it.id == checklistId) it.copy(fixedTaskId = updated.id) else it }
        val edit = prefs.edit().putString("tasks", json.encodeToString(schedule))
        if (checklistId != null) edit.putString("checklist", json.encodeToString(linked))
        check(edit.commit()) { "保存固定任务失败" }
        mutableChecklist.value = linked
        mutableTasks.value = schedule
    }

    @Synchronized
    fun addToChecklist(task: StudyTask, date: LocalDate): DeskTask {
        val planDate = date.toString()
        val existing = mutableChecklist.value.firstOrNull { it.fixedTaskId == task.id && it.planDate == planDate }
        if (existing != null) return existing
        val matching = mutableChecklist.value.firstOrNull {
            it.fixedTaskId == null && it.title == task.title && it.planDate == planDate
        }
        val linked = matching?.copy(fixedTaskId = task.id) ?: DeskTask(
            id = java.util.UUID.randomUUID().toString(), title = task.title, planDate = planDate, fixedTaskId = task.id,
        )
        updateChecklist { list -> if (matching == null) list + linked else list.map { if (it.id == linked.id) linked else it } }
        return linked
    }

    @Synchronized
    fun delete(id: String) {
        writeTasks(mutableTasks.value.filterNot { it.id == id })
    }

    private fun writeTasks(tasks: List<StudyTask>) {
        check(prefs.edit().putString("tasks", json.encodeToString(tasks)).commit()) { "保存安排失败，请检查存储空间" }
        mutableTasks.value = tasks.sortedWith(compareBy({ it.hour }, { it.minute }, { it.title }))
    }

    @Synchronized
    fun selectTask(task: DeskTask) {
        if (task.done) return
        setCurrent(task.title, task.id)
        val message = if (prefs.contains("desk_round_started")) {
            "「${task.title}」留到下一轮。先把这轮的进度收个尾。"
        } else {
            "准备做「${task.title}」。想好这轮的一小步，准备好就开始。"
        }
        cueCompanion(CompanionAction.TRACE, message, CompanionVoice.CHOOSE.takeUnless { studying }, task.title)
    }

    internal fun remind(task: StudyTask) {
        cueCompanion(
            if (studying) CompanionAction.REMIND else CompanionAction.POINT_UP,
            "到点了，计划做「${task.title}」。手上的这段可以做完再切换。",
            CompanionVoice.SCHEDULE.takeIf { task.sound }, subject = task.title,
        )
    }

    private fun setCurrent(title: String, taskId: String?) {
        if (title == mutableCurrentTask.value && taskId.orEmpty() == mutableCurrentTaskId.value) return
        prefs.edit().putString("current_task", title).putString("current_desk_task_id", taskId).apply()
        mutableCurrentTask.value = title
        mutableCurrentTaskId.value = taskId.orEmpty()
    }

    fun readReview(date: LocalDate): String = prefs.getString("review_$date", "").orEmpty()

    fun saveReview(date: LocalDate, note: String) {
        val text = note.trim()
        val edit = prefs.edit()
        if (text.isEmpty()) edit.remove("review_$date") else edit.putString("review_$date", text)
        check(edit.commit()) { "保存回顾失败" }
    }

    @Synchronized
    override fun onEvent(event: Event) {
        when (event) {
            is Event.Start -> {
                studying = event.isFocus
                val starting = event.runtimeState.lastStartTime == event.runtimeState.startTime
                if (event.isFocus) {
                    val title = if (starting) mutableCurrentTask.value else prefs.getString("desk_round_task_title", "").orEmpty()
                    if (prefs.getLong("desk_round_started", -1) != event.runtimeState.roundId) {
                        prefs.edit().putLong("desk_round_started", event.runtimeState.roundId)
                            .putString("desk_round_task_id", mutableCurrentTaskId.value)
                            .putString("desk_round_task_title", title).apply()
                        mutableRoundTask.value = title
                    }
                    if (starting && !event.autoStarted) {
                        val message = if (title.isBlank()) "那我也开始看书啦。" else "你忙「$title」，我也开始看书啦。"
                        cueCompanion(CompanionAction.WRITING, message, CompanionVoice.FOCUS, title)
                    } else if (!starting) {
                        val message = if (title.isBlank()) "回来啦？咱们接着看吧。" else "回来啦？咱们接着看「$title」吧。"
                        cueCompanion(CompanionAction.BLINK, message, CompanionVoice.RESUME, title)
                    }
                } else if (starting) {
                    if (prefs.contains("desk_round_task_title")) clearRound()
                    cueCompanion(
                        CompanionAction.REST,
                        "歇会儿吧，陪我伸个懒腰。",
                        CompanionVoice.REST.takeUnless { event.autoStarted },
                    )
                }
            }
            is Event.Pause -> if (event.runtimeState.type == TimerType.FOCUS) {
                cueCompanion(CompanionAction.LOOK_UP, "好，我等你。", CompanionVoice.PAUSE)
            }
            is Event.AddOneMinute -> if (event.runtimeState.type == TimerType.FOCUS) {
                cueCompanion(CompanionAction.BLINK, "再多一分钟。", CompanionVoice.EXTEND)
            }
            is Event.Finished -> {
                studying = false
                val runtime = event.runtimeState
                val title = prefs.getString("desk_round_task_title", "").orEmpty()
                val focus = event.type == TimerType.FOCUS
                val completion = CompanionCue(
                    action = if (focus) CompanionAction.CELEBRATE else CompanionAction.READ,
                    message = when {
                        !focus -> "休息结束。下一轮从上次标记的地方接上。"
                        title.isBlank() -> "这一轮专注完成了。记一笔刚才做到了什么。"
                        else -> "「$title」完成了一轮专注。给下次留一个接着做的标记。"
                    },
                    completedSession = runtime.startTime,
                    // The timer's audio player owns the alert, even when the desk is in the background.
                    subject = title.takeIf { focus },
                )
                mutableLatestCompletion.value = completion
                if (event.autostartNextSession) enqueue(completion)
                if (focus) clearRound()
            }
            is Event.FocusRecorded -> recordTaskFocus(event)
            Event.Reset -> {
                if (studying) cueCompanion(CompanionAction.LOOK_UP, "下次再接着看吧。", CompanionVoice.STOP)
                studying = false
                clearRound()
            }
            else -> Unit
        }
    }

    private fun recordTaskFocus(event: Event.FocusRecorded) {
        if (prefs.getLong("desk_round_started", -1) != event.sessionStartTime) return
        val taskId = prefs.getString("desk_round_task_id", null)
        val tasks = mutableChecklist.value
        if (tasks.none { it.id == taskId }) return
        val elapsed = event.durationMinutes * 60_000L
        val updated = tasks.map { task ->
            if (task.id == taskId) task.copy(
                completedRounds = (task.completedRounds.toLong() + 1).coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
                focusedMillis = task.focusedMillis + elapsed.coerceAtMost(Long.MAX_VALUE - task.focusedMillis),
            ) else task
        }
        val stored = prefs.edit().remove("desk_round_started").remove("desk_round_task_id")
            .putString("checklist", json.encodeToString(updated)).commit()
        if (stored) mutableChecklist.value = updated
        else Log.e("StudyRepository", "Could not save task focus statistics")
    }

    private fun clearRound() {
        prefs.edit().remove("desk_round_started").remove("desk_round_task_id").remove("desk_round_task_title").apply()
        mutableRoundTask.value = ""
    }

    companion object {
        @Volatile private var instance: StudyRepository? = null

        fun get(context: Context): StudyRepository = instance ?: synchronized(this) {
            instance ?: StudyRepository(context).also { instance = it }
        }
    }
}
