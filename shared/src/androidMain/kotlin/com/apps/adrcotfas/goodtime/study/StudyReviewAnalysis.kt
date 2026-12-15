package com.apps.adrcotfas.goodtime.study

import com.apps.adrcotfas.goodtime.data.model.Session
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

internal data class StudyReviewAnalysis(
    val focusMinutes: Long,
    val sessions: List<Session>,
    val completedTasks: Int,
    val plannedTasks: Int,
    val assessment: String,
    val observations: List<String>,
    val suggestion: String,
) {
    val rounds: Int get() = sessions.size
}

internal fun analyzeStudyDay(
    date: LocalDate,
    zone: ZoneId,
    records: List<Session>,
    checklist: List<DeskTask>,
    roundGoal: Int?,
): StudyReviewAnalysis {
    val history = records.asSequence()
        .filter { it.isWork && !it.isArchived }
        .groupBy { Instant.ofEpochMilli(it.timestamp).atZone(zone).toLocalDate() }
    val focus = history[date].orEmpty()
    val minutes = focus.sumOf { it.duration }
    val paused = focus.sumOf { it.interruptions }
    val previousDays = (1L..7L).mapNotNull { day ->
        history[date.minusDays(day)]?.sumOf { it.duration }
    }.sorted()
    val baseline = if (previousDays.size >= 3) {
        val lower = previousDays[(previousDays.size - 1) / 2]
        val upper = previousDays[previousDays.size / 2]
        lower + (upper - lower) / 2
    } else null

    val planned = checklist.filter { it.planDate == date.toString() }
    val done = planned.count { it.done }
    val next = planned.filterNot { it.done }
        .minWithOrNull(compareBy<DeskTask>({ -it.priority }, { it.dueDate ?: "9999-12-31" }))
    val goalMet = roundGoal != null && focus.size >= roundGoal
    val interruptionsHigh = paused >= 3 && paused.toDouble() / (minutes + paused) >= 0.25
    val assessment = when {
        focus.isEmpty() && done == 0 -> "暂无可回顾的专注记录"
        focus.isEmpty() -> "清单有进展，暂未记录专注时长"
        next == null && planned.isNotEmpty() && goalMet -> "专注目标和学习清单均已完成"
        next == null && planned.isNotEmpty() -> "这一天的学习清单已完成"
        goalMet && next != null -> "已达专注目标，清单还有待续"
        goalMet -> "专注轮数已达每日目标"
        next != null && done > 0 -> "已推进学习清单"
        else -> "已记录本日的专注投入"
    }
    val observations = buildList {
        if (roundGoal != null) add("已记录 ${focus.size} / $roundGoal 轮，按当前每日目标计算。")
        if (focus.isNotEmpty()) {
            val longest = focus.maxOf { it.duration }
            add("最长一轮 ${formatStudyDuration(longest)}。累计记录暂停 ${formatStudyDuration(paused)}。")
        }
        if (baseline != null && focus.isNotEmpty()) {
            val difference = minutes - baseline
            val comparison = when {
                difference > 0 -> "本日多 ${formatStudyDuration(difference)}"
                difference < 0 -> "本日少 ${formatStudyDuration(-difference)}"
                else -> "本日与中位数相同"
            }
            add("前 7 天有 ${previousDays.size} 天记录专注，日时长中位数为 ${formatStudyDuration(baseline)}，$comparison。")
        }
        if (interruptionsHigh) add("暂停约占已记录计时的四分之一或更多。")
    }
    val suggestion = when {
        interruptionsHigh && next != null ->
            "接着做「${next.title}」前，先处理一次常见的中断来源，再给这轮定一个小目标。"
        interruptionsHigh ->
            "记下最常打断你的事情。下一轮开始前，先关掉一条会分心的通知，或提前备好资料。"
        next?.estimatedRounds != null && next.completedRounds >= next.estimatedRounds ->
            "「${next.title}」已用完预计轮数。写下卡点，把剩下的部分拆成一轮能完成的小步骤。"
        next != null ->
            "给「${next.title}」留一个明确的接续点，例如写下下一页、下一题或要核对的一个问题。"
        planned.isNotEmpty() && done == planned.size ->
            "用一句话写下最有用的学习方法，作为下一次的起点。"
        focus.isEmpty() ->
            "从清单挑一件小事，给它留一轮专注，再回来记一句做到了什么。"
        else ->
            "把本日最清楚的收获写成一句话，需要时补到下一次的任务清单。"
    }
    return StudyReviewAnalysis(minutes, focus.sortedByDescending { it.timestamp }, done, planned.size, assessment, observations, suggestion)
}

internal fun formatStudyDuration(minutes: Long): String =
    if (minutes < 60) "${minutes} 分钟" else "${minutes / 60} 小时 ${minutes % 60} 分钟"
