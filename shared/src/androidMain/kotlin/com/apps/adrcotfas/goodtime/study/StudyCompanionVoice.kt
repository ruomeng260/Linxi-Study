package com.apps.adrcotfas.goodtime.study

import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.apps.adrcotfas.goodtime.bl.TimerType
import com.apps.adrcotfas.goodtime.data.settings.SoundData

internal data class CompanionVoiceLine(val audio: String, val face: RuolinFace, val onsetMs: Long) {
    val text: String get() = CompanionPack.caption(audio)
}

internal enum class CompanionVoice(val title: String, vararg val lines: CompanionVoiceLine) {
    GREETING(
        "问候",
        CompanionVoiceLine("greeting_1", RuolinFace.Invite, 435),
        CompanionVoiceLine("greeting_2", RuolinFace.Star, 645),
        CompanionVoiceLine("greeting_3", RuolinFace.Curious, 465),
        CompanionVoiceLine("greeting_4", RuolinFace.Window, 475),
        CompanionVoiceLine("greeting_5", RuolinFace.Bookmark, 285),
        CompanionVoiceLine("greeting_6", RuolinFace.OpenBook, 255),
        CompanionVoiceLine("greeting_7", RuolinFace.Invite, 695),
        CompanionVoiceLine("greeting_8", RuolinFace.Peek, 425),
        CompanionVoiceLine("greeting_9", RuolinFace.Shy, 315),
        CompanionVoiceLine("greeting_10", RuolinFace.Curious, 615),
        CompanionVoiceLine("greeting_11", RuolinFace.Invite, 455),
        CompanionVoiceLine("greeting_12", RuolinFace.Touched, 266),
        CompanionVoiceLine("greeting_13", RuolinFace.Wave, 265),
        CompanionVoiceLine("greeting_14", RuolinFace.Attentive, 345),
    ),
    ACKNOWLEDGE(
        "回应",
        CompanionVoiceLine("acknowledge_1", RuolinFace.Listen, 495),
        CompanionVoiceLine("acknowledge_2", RuolinFace.Curious, 445),
        CompanionVoiceLine("acknowledge_3", RuolinFace.Think, 265),
        CompanionVoiceLine("acknowledge_4", RuolinFace.Think, 535),
        CompanionVoiceLine("acknowledge_5", RuolinFace.Peek, 285),
        CompanionVoiceLine("acknowledge_6", RuolinFace.Think, 355),
        CompanionVoiceLine("acknowledge_7", RuolinFace.Attentive, 265),
        CompanionVoiceLine("acknowledge_8", RuolinFace.Idea, 605),
        CompanionVoiceLine("acknowledge_9", RuolinFace.Curious, 475),
        CompanionVoiceLine("acknowledge_10", RuolinFace.Oops, 455),
        CompanionVoiceLine("acknowledge_11", RuolinFace.LendPen, 255),
        CompanionVoiceLine("acknowledge_12", RuolinFace.Trace, 505),
        CompanionVoiceLine("acknowledge_13", RuolinFace.Attentive, 285),
        CompanionVoiceLine("acknowledge_14", RuolinFace.Drowsy, 315),
    ),
    FOCUS(
        "开始专注",
        CompanionVoiceLine("focus_1", RuolinFace.OpenBook, 267),
        CompanionVoiceLine("focus_2", RuolinFace.Flip, 385),
        CompanionVoiceLine("focus_3", RuolinFace.Ready, 525),
        CompanionVoiceLine("focus_4", RuolinFace.Read, 465),
        CompanionVoiceLine("focus_5", RuolinFace.Quiet, 355),
        CompanionVoiceLine("focus_6", RuolinFace.Cheer, 555),
        CompanionVoiceLine("focus_7", RuolinFace.Quiet, 275),
        CompanionVoiceLine("focus_8", RuolinFace.Phone, 285),
        CompanionVoiceLine("focus_9", RuolinFace.Bookmark, 285),
        CompanionVoiceLine("focus_10", RuolinFace.Trace, 375),
        CompanionVoiceLine("focus_11", RuolinFace.Listen, 265),
        CompanionVoiceLine("focus_12", RuolinFace.Ready, 335),
        CompanionVoiceLine("focus_13", RuolinFace.Pencil, 255),
        CompanionVoiceLine("focus_14", RuolinFace.Bye, 265),
    ),
    RESUME(
        "继续专注",
        CompanionVoiceLine("resume_1", RuolinFace.OpenBook, 272),
        CompanionVoiceLine("resume_2", RuolinFace.Peek, 275),
        CompanionVoiceLine("resume_3", RuolinFace.Flip, 485),
        CompanionVoiceLine("resume_4", RuolinFace.Read, 275),
        CompanionVoiceLine("resume_5", RuolinFace.Idea, 255),
        CompanionVoiceLine("resume_6", RuolinFace.Trace, 345),
        CompanionVoiceLine("resume_7", RuolinFace.Curious, 275),
        CompanionVoiceLine("resume_8", RuolinFace.OpenBook, 415),
        CompanionVoiceLine("resume_9", RuolinFace.Ready, 255),
        CompanionVoiceLine("resume_10", RuolinFace.Trace, 475),
        CompanionVoiceLine("resume_11", RuolinFace.Flip, 435),
        CompanionVoiceLine("resume_12", RuolinFace.Pencil, 365),
        CompanionVoiceLine("resume_13", RuolinFace.Bookmark, 355),
        CompanionVoiceLine("resume_14", RuolinFace.Pencil, 505),
    ),
    SCHEDULE(
        "日程提醒",
        CompanionVoiceLine("schedule_1", RuolinFace.Watch, 445),
        CompanionVoiceLine("schedule_2", RuolinFace.Calendar, 525),
        CompanionVoiceLine("schedule_3", RuolinFace.Oops, 325),
        CompanionVoiceLine("schedule_4", RuolinFace.Alarm, 745),
        CompanionVoiceLine("schedule_5", RuolinFace.Watch, 795),
        CompanionVoiceLine("schedule_6", RuolinFace.Calendar, 365),
        CompanionVoiceLine("schedule_7", RuolinFace.Watch, 395),
        CompanionVoiceLine("schedule_8", RuolinFace.Calendar, 365),
        CompanionVoiceLine("schedule_9", RuolinFace.Alarm, 685),
        CompanionVoiceLine("schedule_10", RuolinFace.Watch, 325),
        CompanionVoiceLine("schedule_11", RuolinFace.Alarm, 285),
        CompanionVoiceLine("schedule_12", RuolinFace.Calendar, 265),
        CompanionVoiceLine("schedule_13", RuolinFace.Listen, 255),
        CompanionVoiceLine("schedule_14", RuolinFace.Watch, 315),
    ),
    COMPLETE(
        "一轮完成",
        CompanionVoiceLine("complete_1", RuolinFace.Watch, 285),
        CompanionVoiceLine("complete_2", RuolinFace.Touched, 485),
        CompanionVoiceLine("complete_3", RuolinFace.Tea, 315),
        CompanionVoiceLine("complete_4", RuolinFace.Clap, 295),
        CompanionVoiceLine("complete_5", RuolinFace.Bookmark, 605),
        CompanionVoiceLine("complete_6", RuolinFace.Confetti, 265),
        CompanionVoiceLine("complete_7", RuolinFace.Shoulder, 266),
        CompanionVoiceLine("complete_8", RuolinFace.Pencil, 435),
        CompanionVoiceLine("complete_9", RuolinFace.Victory, 325),
        CompanionVoiceLine("complete_10", RuolinFace.Medal, 305),
        CompanionVoiceLine("complete_11", RuolinFace.Walk, 305),
        CompanionVoiceLine("complete_12", RuolinFace.Water, 525),
        CompanionVoiceLine("complete_13", RuolinFace.Pencil, 655),
        CompanionVoiceLine("complete_14", RuolinFace.Clap, 455),
    ),
    TASK_DONE(
        "任务完成",
        CompanionVoiceLine("task_done_1", RuolinFace.Stamp, 291),
        CompanionVoiceLine("task_done_2", RuolinFace.Victory, 255),
        CompanionVoiceLine("task_done_3", RuolinFace.Check, 565),
        CompanionVoiceLine("task_done_4", RuolinFace.Thumb, 265),
        CompanionVoiceLine("task_done_5", RuolinFace.Breathe, 305),
        CompanionVoiceLine("task_done_6", RuolinFace.Stamp, 795),
        CompanionVoiceLine("task_done_7", RuolinFace.Confetti, 445),
        CompanionVoiceLine("task_done_8", RuolinFace.Breathe, 695),
        CompanionVoiceLine("task_done_9", RuolinFace.Check, 275),
        CompanionVoiceLine("task_done_10", RuolinFace.Clap, 325),
        CompanionVoiceLine("task_done_11", RuolinFace.CloseBook, 305),
        CompanionVoiceLine("task_done_12", RuolinFace.GoldStar, 515),
        CompanionVoiceLine("task_done_13", RuolinFace.Thumb, 285),
        CompanionVoiceLine("task_done_14", RuolinFace.Medal, 265),
    ),
    REST(
        "开始休息",
        CompanionVoiceLine("rest_1", RuolinFace.Stretch, 455),
        CompanionVoiceLine("rest_2", RuolinFace.Water, 315),
        CompanionVoiceLine("rest_3", RuolinFace.Window, 455),
        CompanionVoiceLine("rest_4", RuolinFace.Invite, 375),
        CompanionVoiceLine("rest_5", RuolinFace.Water, 265),
        CompanionVoiceLine("rest_6", RuolinFace.Eyes, 465),
        CompanionVoiceLine("rest_7", RuolinFace.Tea, 265),
        CompanionVoiceLine("rest_8", RuolinFace.Plant, 265),
        CompanionVoiceLine("rest_9", RuolinFace.Stretch, 265),
        CompanionVoiceLine("rest_10", RuolinFace.Shoulder, 335),
        CompanionVoiceLine("rest_11", RuolinFace.Walk, 695),
        CompanionVoiceLine("rest_12", RuolinFace.Cushion, 525),
        CompanionVoiceLine("rest_13", RuolinFace.Attentive, 255),
        CompanionVoiceLine("rest_14", RuolinFace.Breathe, 275),
    ),
    READ(
        "休息结束",
        CompanionVoiceLine("read_1", RuolinFace.Curious, 285),
        CompanionVoiceLine("read_2", RuolinFace.Walk, 255),
        CompanionVoiceLine("read_3", RuolinFace.Watch, 315),
        CompanionVoiceLine("read_4", RuolinFace.Invite, 735),
        CompanionVoiceLine("read_5", RuolinFace.Breathe, 355),
        CompanionVoiceLine("read_6", RuolinFace.Ready, 255),
        CompanionVoiceLine("read_7", RuolinFace.Alarm, 285),
        CompanionVoiceLine("read_8", RuolinFace.Wave, 435),
        CompanionVoiceLine("read_9", RuolinFace.OpenBook, 455),
        CompanionVoiceLine("read_10", RuolinFace.Peek, 485),
        CompanionVoiceLine("read_11", RuolinFace.Cheer, 275),
        CompanionVoiceLine("read_12", RuolinFace.Bookmark, 365),
        CompanionVoiceLine("read_13", RuolinFace.Trace, 285),
        CompanionVoiceLine("read_14", RuolinFace.Curious, 271),
    ),
    PAUSE(
        "暂停专注",
        CompanionVoiceLine("pause_1", RuolinFace.Listen, 265),
        CompanionVoiceLine("pause_2", RuolinFace.Wave, 265),
        CompanionVoiceLine("pause_3", RuolinFace.Bookmark, 405),
        CompanionVoiceLine("pause_4", RuolinFace.Tea, 365),
        CompanionVoiceLine("pause_5", RuolinFace.Bookmark, 375),
        CompanionVoiceLine("pause_6", RuolinFace.Heart, 273),
        CompanionVoiceLine("pause_7", RuolinFace.Bye, 365),
        CompanionVoiceLine("pause_8", RuolinFace.Breathe, 645),
        CompanionVoiceLine("pause_9", RuolinFace.Plant, 405),
        CompanionVoiceLine("pause_10", RuolinFace.Trace, 395),
        CompanionVoiceLine("pause_11", RuolinFace.Wave, 475),
    ),
    EXTEND(
        "增加时间",
        CompanionVoiceLine("extend_1", RuolinFace.Watch, 269),
        CompanionVoiceLine("extend_2", RuolinFace.Pencil, 275),
        CompanionVoiceLine("extend_3", RuolinFace.OpenBook, 395),
        CompanionVoiceLine("extend_4", RuolinFace.Curious, 425),
        CompanionVoiceLine("extend_5", RuolinFace.Watch, 455),
        CompanionVoiceLine("extend_6", RuolinFace.CloseBook, 515),
        CompanionVoiceLine("extend_7", RuolinFace.Heart, 475),
        CompanionVoiceLine("extend_8", RuolinFace.Pencil, 475),
        CompanionVoiceLine("extend_9", RuolinFace.Watch, 375),
        CompanionVoiceLine("extend_10", RuolinFace.Thumb, 335),
        CompanionVoiceLine("extend_11", RuolinFace.Flip, 535),
    ),
    CHOOSE(
        "选定任务",
        CompanionVoiceLine("choose_1", RuolinFace.Ready, 265),
        CompanionVoiceLine("choose_2", RuolinFace.Trace, 495),
        CompanionVoiceLine("choose_3", RuolinFace.OpenBook, 285),
        CompanionVoiceLine("choose_4", RuolinFace.Victory, 375),
        CompanionVoiceLine("choose_5", RuolinFace.Ready, 365),
        CompanionVoiceLine("choose_6", RuolinFace.Curious, 295),
        CompanionVoiceLine("choose_7", RuolinFace.Pencil, 345),
        CompanionVoiceLine("choose_8", RuolinFace.Cheer, 345),
        CompanionVoiceLine("choose_9", RuolinFace.Trace, 345),
        CompanionVoiceLine("choose_10", RuolinFace.Thumb, 355),
        CompanionVoiceLine("choose_11", RuolinFace.Heart, 365),
    ),
    STOP(
        "主动结束",
        CompanionVoiceLine("stop_1", RuolinFace.CloseBook, 265),
        CompanionVoiceLine("stop_2", RuolinFace.Bookmark, 275),
        CompanionVoiceLine("stop_3", RuolinFace.Bye, 325),
        CompanionVoiceLine("stop_4", RuolinFace.CloseBook, 625),
        CompanionVoiceLine("stop_5", RuolinFace.Victory, 445),
        CompanionVoiceLine("stop_6", RuolinFace.Touched, 305),
        CompanionVoiceLine("stop_7", RuolinFace.Bookmark, 271),
        CompanionVoiceLine("stop_8", RuolinFace.Wave, 285),
        CompanionVoiceLine("stop_9", RuolinFace.Bye, 255),
        CompanionVoiceLine("stop_10", RuolinFace.Pencil, 495),
        CompanionVoiceLine("stop_11", RuolinFace.CloseBook, 425),
    ),
    LONG_BREAK(
        "长休息结束",
        CompanionVoiceLine("long_break_1", RuolinFace.Invite, 305),
        CompanionVoiceLine("long_break_2", RuolinFace.Curious, 285),
        CompanionVoiceLine("long_break_3", RuolinFace.OpenBook, 395),
        CompanionVoiceLine("long_break_4", RuolinFace.Watch, 455),
        CompanionVoiceLine("long_break_5", RuolinFace.Tea, 565),
        CompanionVoiceLine("long_break_6", RuolinFace.Watch, 325),
        CompanionVoiceLine("long_break_7", RuolinFace.OpenBook, 705),
        CompanionVoiceLine("long_break_8", RuolinFace.Peek, 735),
        CompanionVoiceLine("long_break_9", RuolinFace.Curious, 305),
        CompanionVoiceLine("long_break_10", RuolinFace.Ready, 405),
        CompanionVoiceLine("long_break_11", RuolinFace.Attentive, 415),
    ),
    DAWN(
        "清早",
        CompanionVoiceLine("dawn_1", RuolinFace.Wake, 535),
        CompanionVoiceLine("dawn_2", RuolinFace.Dawn, 255),
        CompanionVoiceLine("dawn_3", RuolinFace.Invite, 255),
        CompanionVoiceLine("dawn_4", RuolinFace.OpenBook, 495),
        CompanionVoiceLine("dawn_5", RuolinFace.Breakfast, 255),
        CompanionVoiceLine("dawn_6", RuolinFace.Flip, 735),
        CompanionVoiceLine("dawn_7", RuolinFace.Drowsy, 485),
        CompanionVoiceLine("dawn_8", RuolinFace.Wake, 585),
        CompanionVoiceLine("dawn_9", RuolinFace.Ready, 265),
        CompanionVoiceLine("dawn_10", RuolinFace.Water, 855),
    ),
    MORNING(
        "上午",
        CompanionVoiceLine("morning_1", RuolinFace.Curious, 265),
        CompanionVoiceLine("morning_2", RuolinFace.Ready, 365),
        CompanionVoiceLine("morning_3", RuolinFace.Drowsy, 295),
        CompanionVoiceLine("morning_4", RuolinFace.Read, 395),
        CompanionVoiceLine("morning_5", RuolinFace.Watch, 255),
        CompanionVoiceLine("morning_6", RuolinFace.Tea, 405),
        CompanionVoiceLine("morning_7", RuolinFace.Pencil, 285),
        CompanionVoiceLine("morning_8", RuolinFace.Trace, 315),
        CompanionVoiceLine("morning_9", RuolinFace.Cheer, 255),
        CompanionVoiceLine("morning_10", RuolinFace.OpenBook, 305),
    ),
    NOON(
        "午间",
        CompanionVoiceLine("noon_1", RuolinFace.Snack, 715),
        CompanionVoiceLine("noon_2", RuolinFace.Cushion, 305),
        CompanionVoiceLine("noon_3", RuolinFace.Snack, 255),
        CompanionVoiceLine("noon_4", RuolinFace.Drowsy, 255),
        CompanionVoiceLine("noon_5", RuolinFace.Think, 275),
        CompanionVoiceLine("noon_6", RuolinFace.Invite, 485),
        CompanionVoiceLine("noon_7", RuolinFace.Curious, 395),
        CompanionVoiceLine("noon_8", RuolinFace.Flip, 385),
        CompanionVoiceLine("noon_9", RuolinFace.Cushion, 455),
        CompanionVoiceLine("noon_10", RuolinFace.Breathe, 335),
    ),
    AFTERNOON(
        "午后",
        CompanionVoiceLine("afternoon_1", RuolinFace.Wave, 255),
        CompanionVoiceLine("afternoon_2", RuolinFace.Tea, 685),
        CompanionVoiceLine("afternoon_3", RuolinFace.Snack, 285),
        CompanionVoiceLine("afternoon_4", RuolinFace.Curious, 395),
        CompanionVoiceLine("afternoon_5", RuolinFace.Flip, 495),
        CompanionVoiceLine("afternoon_6", RuolinFace.Trace, 705),
        CompanionVoiceLine("afternoon_7", RuolinFace.OpenBook, 275),
        CompanionVoiceLine("afternoon_8", RuolinFace.Heart, 605),
        CompanionVoiceLine("afternoon_9", RuolinFace.Invite, 695),
        CompanionVoiceLine("afternoon_10", RuolinFace.Attentive, 505),
    ),
    EVENING(
        "晚上",
        CompanionVoiceLine("evening_1", RuolinFace.Sunset, 275),
        CompanionVoiceLine("evening_2", RuolinFace.Cocoa, 255),
        CompanionVoiceLine("evening_3", RuolinFace.Snack, 435),
        CompanionVoiceLine("evening_4", RuolinFace.Moon, 325),
        CompanionVoiceLine("evening_5", RuolinFace.OpenBook, 255),
        CompanionVoiceLine("evening_6", RuolinFace.Lamp, 505),
        CompanionVoiceLine("evening_7", RuolinFace.Attentive, 275),
        CompanionVoiceLine("evening_8", RuolinFace.Lamp, 555),
        CompanionVoiceLine("evening_9", RuolinFace.Touched, 255),
        CompanionVoiceLine("evening_10", RuolinFace.Ready, 445),
    ),
    LATE(
        "深夜",
        CompanionVoiceLine("late_1", RuolinFace.Drowsy, 315),
        CompanionVoiceLine("late_2", RuolinFace.Quiet, 385),
        CompanionVoiceLine("late_3", RuolinFace.MoonHug, 275),
        CompanionVoiceLine("late_4", RuolinFace.Cushion, 435),
        CompanionVoiceLine("late_5", RuolinFace.CloseBook, 395),
        CompanionVoiceLine("late_6", RuolinFace.Flip, 615),
        CompanionVoiceLine("late_7", RuolinFace.Think, 415),
        CompanionVoiceLine("late_8", RuolinFace.Drowsy, 545),
        CompanionVoiceLine("late_9", RuolinFace.MoonHug, 425),
        CompanionVoiceLine("late_10", RuolinFace.Bookmark, 305),
    ),
    CLEAR(
        "晴天",
        CompanionVoiceLine("clear_1", RuolinFace.Sunshine, 295),
        CompanionVoiceLine("clear_2", RuolinFace.Window, 595),
        CompanionVoiceLine("clear_3", RuolinFace.Walk, 605),
        CompanionVoiceLine("clear_4", RuolinFace.Sun, 435),
        CompanionVoiceLine("clear_5", RuolinFace.OpenBook, 265),
        CompanionVoiceLine("clear_6", RuolinFace.Sunshine, 795),
        CompanionVoiceLine("clear_7", RuolinFace.Walk, 295),
        CompanionVoiceLine("clear_8", RuolinFace.Star, 385),
        CompanionVoiceLine("clear_9", RuolinFace.Bookmark, 275),
        CompanionVoiceLine("clear_10", RuolinFace.Breathe, 775),
    ),
    CLOUDY(
        "阴天",
        CompanionVoiceLine("cloudy_1", RuolinFace.Window, 275),
        CompanionVoiceLine("cloudy_2", RuolinFace.Read, 265),
        CompanionVoiceLine("cloudy_3", RuolinFace.Cloud, 735),
        CompanionVoiceLine("cloudy_4", RuolinFace.Lamp, 255),
        CompanionVoiceLine("cloudy_5", RuolinFace.Cushion, 435),
        CompanionVoiceLine("cloudy_6", RuolinFace.Cushion, 295),
        CompanionVoiceLine("cloudy_7", RuolinFace.Trace, 355),
        CompanionVoiceLine("cloudy_8", RuolinFace.Tea, 435),
        CompanionVoiceLine("cloudy_9", RuolinFace.Curious, 335),
        CompanionVoiceLine("cloudy_10", RuolinFace.Cloud, 295),
    ),
    RAIN(
        "雨天",
        CompanionVoiceLine("rain_1", RuolinFace.Rain, 475),
        CompanionVoiceLine("rain_2", RuolinFace.OpenBook, 275),
        CompanionVoiceLine("rain_3", RuolinFace.Umbrella, 475),
        CompanionVoiceLine("rain_4", RuolinFace.Pencil, 270),
        CompanionVoiceLine("rain_5", RuolinFace.Window, 485),
        CompanionVoiceLine("rain_6", RuolinFace.Umbrella, 335),
        CompanionVoiceLine("rain_7", RuolinFace.Listen, 435),
        CompanionVoiceLine("rain_8", RuolinFace.Music, 605),
        CompanionVoiceLine("rain_9", RuolinFace.Heart, 375),
        CompanionVoiceLine("rain_10", RuolinFace.Rain, 265),
    ),
    SNOW(
        "雪天",
        CompanionVoiceLine("snow_1", RuolinFace.Window, 265),
        CompanionVoiceLine("snow_2", RuolinFace.Scarf, 485),
        CompanionVoiceLine("snow_3", RuolinFace.Cocoa, 475),
        CompanionVoiceLine("snow_4", RuolinFace.Snow, 305),
        CompanionVoiceLine("snow_5", RuolinFace.Snowflake, 285),
        CompanionVoiceLine("snow_6", RuolinFace.Scarf, 325),
        CompanionVoiceLine("snow_7", RuolinFace.Snowflake, 345),
        CompanionVoiceLine("snow_8", RuolinFace.Snow, 445),
        CompanionVoiceLine("snow_9", RuolinFace.Cocoa, 295),
        CompanionVoiceLine("snow_10", RuolinFace.Scarf, 715),
    ),
    FOG(
        "雾天",
        CompanionVoiceLine("fog_1", RuolinFace.Fog, 415),
        CompanionVoiceLine("fog_2", RuolinFace.Fog, 275),
        CompanionVoiceLine("fog_3", RuolinFace.Scarf, 685),
        CompanionVoiceLine("fog_4", RuolinFace.Window, 645),
        CompanionVoiceLine("fog_5", RuolinFace.OpenBook, 455),
        CompanionVoiceLine("fog_6", RuolinFace.Lamp, 375),
        CompanionVoiceLine("fog_7", RuolinFace.Lamp, 765),
        CompanionVoiceLine("fog_8", RuolinFace.Scarf, 295),
        CompanionVoiceLine("fog_9", RuolinFace.Window, 505),
        CompanionVoiceLine("fog_10", RuolinFace.Read, 355),
    ),
    WEEKEND(
        "周末",
        CompanionVoiceLine("weekend_1", RuolinFace.Calendar, 755),
        CompanionVoiceLine("weekend_2", RuolinFace.Peek, 365),
        CompanionVoiceLine("weekend_3", RuolinFace.Music, 365),
        CompanionVoiceLine("weekend_4", RuolinFace.OpenBook, 475),
        CompanionVoiceLine("weekend_5", RuolinFace.Walk, 255),
        CompanionVoiceLine("weekend_6", RuolinFace.Breathe, 345),
        CompanionVoiceLine("weekend_7", RuolinFace.Curious, 265),
        CompanionVoiceLine("weekend_8", RuolinFace.Walk, 375),
        CompanionVoiceLine("weekend_9", RuolinFace.Window, 265),
    ),
    TEA(
        "坐垫吹茶",
        CompanionVoiceLine("action_tea_1", RuolinFace.Water, 273),
        CompanionVoiceLine("action_tea_2", RuolinFace.Water, 266),
        CompanionVoiceLine("action_tea_3", RuolinFace.Water, 266),
    ),
    STRETCH(
        "松肩远眺",
        CompanionVoiceLine("action_stretch_1", RuolinFace.Shoulder, 291),
        CompanionVoiceLine("action_stretch_2", RuolinFace.Shoulder, 265),
    ),
    CHEER(
        "坐姿欢呼",
        CompanionVoiceLine("action_cheer_1", RuolinFace.Confetti, 270),
    ),
    LISTEN(
        "侧耳听歌",
        CompanionVoiceLine("action_listen_1", RuolinFace.Singing, 266),
        CompanionVoiceLine("action_listen_2", RuolinFace.Singing, 703),
    ),
    TRACE(
        "书页定位",
        CompanionVoiceLine("action_trace_1", RuolinFace.OpenBook, 271),
    ),
    POINT(
        "轻敲提醒",
        CompanionVoiceLine("action_point_1", RuolinFace.Calendar, 265),
    ),
    PEEK(
        "偷瞄被发现",
        CompanionVoiceLine("action_peek_1", RuolinFace.Peek, 274),
        CompanionVoiceLine("action_peek_2", RuolinFace.Peek, 216),
        CompanionVoiceLine("action_peek_3", RuolinFace.Peek, 266),
    ),
    WINDOW(
        "窗外有动静",
        CompanionVoiceLine("action_window_1", RuolinFace.Window, 265),
        CompanionVoiceLine("action_window_2", RuolinFace.Window, 278),
    ),
    PIANO(
        "膝上空气琴",
        CompanionVoiceLine("action_piano_1", RuolinFace.Singing, 265),
    ),
    ANSWER(
        "这题我会",
        CompanionVoiceLine("action_answer_1", RuolinFace.Think, 324),
        CompanionVoiceLine("action_answer_2", RuolinFace.Think, 220),
    ),
    CALCULATE(
        "笔尖演算",
        CompanionVoiceLine("action_calculate_1", RuolinFace.Pencil, 265),
        CompanionVoiceLine("action_calculate_2", RuolinFace.Pencil, 344),
    ),
    PAGE(
        "翻页找题",
        CompanionVoiceLine("action_page_1", RuolinFace.OpenBook, 267),
        CompanionVoiceLine("action_page_2", RuolinFace.OpenBook, 269),
    ),
    EYES(
        "揉眼醒神",
        CompanionVoiceLine("action_eyes_1", RuolinFace.Goodnight, 270),
        CompanionVoiceLine("action_eyes_2", RuolinFace.Goodnight, 266),
        CompanionVoiceLine("action_eyes_3", RuolinFace.Goodnight, 284),
    ),
    SWING(
        "悠闲晃脚",
        CompanionVoiceLine("action_swing_1", RuolinFace.Goodnight, 271),
        CompanionVoiceLine("action_swing_2", RuolinFace.Goodnight, 266),
    ),
    BLINK(
        "眨眼",
        CompanionVoiceLine("action_blink_1", RuolinFace.Curious, 265),
    ),
    CLOSE(
        "低头细读",
        CompanionVoiceLine("action_close_1", RuolinFace.OpenBook, 265),
        CompanionVoiceLine("action_close_2", RuolinFace.OpenBook, 265),
    ),
    TILT(
        "侧头思考",
        CompanionVoiceLine("action_tilt_1", RuolinFace.Think, 265),
        CompanionVoiceLine("action_tilt_2", RuolinFace.Think, 265),
    ),
    BOAT(
        "书页小帆船",
        CompanionVoiceLine("action_boat_1", RuolinFace.Pencil, 278),
        CompanionVoiceLine("action_boat_2", RuolinFace.Pencil, 266),
    ),
}

internal const val RUOLIN_TIMER_ALERT = "ruolin_timer_alert"

internal fun Context.timerVoice(type: TimerType, advance: Boolean): SoundData {
    val voice = when (type) {
        TimerType.FOCUS -> CompanionVoice.COMPLETE
        TimerType.BREAK -> CompanionVoice.READ
        TimerType.LONG_BREAK -> CompanionVoice.LONG_BREAK
    }
    val prefs = scenePreferences(this)
    val key = "companion_voice_next_${voice.name}"
    val index = prefs.getInt(key, 0).mod(voice.lines.size)
    val line = voice.lines[index]
    if (advance) prefs.edit().putInt(key, (index + 1) % voice.lines.size).apply()
    return SoundData(name = line.text, uriString = "linxi://voice/${line.audio}")
}

@Composable
internal fun rememberCompanionVoicePlayer(active: Boolean): CompanionVoicePlayer {
    val context = LocalContext.current.applicationContext
    val player = remember(context) { CompanionVoicePlayer(context) }
    androidx.lifecycle.compose.LifecycleResumeEffect(player) {
        onPauseOrDispose { player.stop() }
    }
    DisposableEffect(player, active) {
        onDispose { player.stop() }
    }
    return player
}

internal class CompanionVoicePlayer(private val context: Context) {
    private val preferences = scenePreferences(context)
    // Rotate eligible topics on deliberate interactions. No clock or weather change starts playback.
    private fun topicFor(event: CompanionVoice): CompanionVoice {
        if (event != CompanionVoice.GREETING && event != CompanionVoice.ACKNOWLEDGE) return event
        val now = java.time.ZonedDateTime.now()
        val time = when (now.hour) {
            in 5..8 -> CompanionVoice.DAWN
            in 9..10 -> CompanionVoice.MORNING
            in 11..13 -> CompanionVoice.NOON
            in 14..17 -> CompanionVoice.AFTERNOON
            in 18..22 -> CompanionVoice.EVENING
            else -> CompanionVoice.LATE
        }
        val weather = preferences.weatherState().lookAt(now.toInstant())?.kind
        val topics = buildList {
            add(time)
            when (weather) {
                WindowWeather.Clear -> if (now.hour in 7..17) add(CompanionVoice.CLEAR)
                WindowWeather.Cloudy -> add(CompanionVoice.CLOUDY)
                WindowWeather.Rain -> add(CompanionVoice.RAIN)
                WindowWeather.Snow -> add(CompanionVoice.SNOW)
                WindowWeather.Fog -> add(CompanionVoice.FOG)
                null -> Unit
            }
            if (now.dayOfWeek.value >= 6) add(CompanionVoice.WEEKEND)
            add(event)
            if (event == CompanionVoice.ACKNOWLEDGE) add(event)
        }
        return topics[preferences.getInt("ruolin_topic", 0).mod(topics.size)]
    }

    private val nextPreview = mutableMapOf<CompanionVoice, Int>()
    private val audioManager = context.getSystemService(AudioManager::class.java)
    private val notifications = context.getSystemService(NotificationManager::class.java)
    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()
    private val captions = android.os.Handler(android.os.Looper.getMainLooper())
    private var media: MediaPlayer? = null

    private fun showWhenAudible(player: MediaPlayer, line: CompanionVoiceLine) {
        if (media !== player) return
        val remaining = line.onsetMs - player.currentPosition
        if (remaining > 0) {
            captions.postDelayed({ showWhenAudible(player, line) }, remaining)
        } else {
            currentLine = line
        }
    }
    private var focus: AudioFocusRequest? = null

    var currentLine by mutableStateOf<CompanionVoiceLine?>(null)
        private set
    var playing by mutableStateOf<CompanionVoice?>(null)
        private set
    var previewVoice by mutableStateOf<CompanionVoice?>(null)
        private set
    var previewIndex by mutableStateOf(0)
        private set
    var failureReason by mutableStateOf("暂时无法播放，请稍后重试。")
        private set
    var previewFailed by mutableStateOf(false)
        private set

    fun play(event: CompanionVoice, preview: Boolean = false, replay: Boolean = false, contextual: Boolean = false): String? {
        val voice = if (contextual) topicFor(event) else event
        // These clips use the media stream. Ring volume is unrelated on Wi-Fi tablets.
        if (audioManager.getStreamVolume(AudioManager.STREAM_MUSIC) == 0) {
            previewFailed = preview
            if (preview) failureReason = "媒体音量为零，请调高后重听。"
            Log.i(TAG, "Media volume is zero")
            return null
        }
        if (!preview && notifications.currentInterruptionFilter in setOf(
                NotificationManager.INTERRUPTION_FILTER_NONE, NotificationManager.INTERRUPTION_FILTER_ALARMS,
                NotificationManager.INTERRUPTION_FILTER_PRIORITY)) {
            Log.i(TAG, "Companion muted by Do Not Disturb")
            return null
        }

        stop()
        previewFailed = false
        failureReason = "暂时无法播放，请稍后重试。"
        val key = "companion_voice_next_${voice.name}"
        val index = when {
            !preview -> preferences.getInt(key, 0).mod(voice.lines.size)
            replay && previewVoice == voice -> previewIndex
            else -> nextPreview.getOrDefault(voice, 0)
        }
        val line = voice.lines[index]
        val clip = "${voice.name} ${index + 1}/${voice.lines.size}"
        val next = context.voicePlayer(line.audio, attributes)
        if (next == null) {
            Log.w(TAG, "Could not prepare $clip")
            previewFailed = preview
            return null
        }
        val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(attributes)
            .setWillPauseWhenDucked(true)
            .setOnAudioFocusChangeListener { change ->
                if (media === next && change < 0) stop()
            }
            .build()
        if (audioManager.requestAudioFocus(request) != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
            next.release()
            failureReason = "其他应用正在占用音频，请稍后重试。"
            Log.i(TAG, "Audio focus denied for $clip")
            previewFailed = preview
            return null
        }
        media = next
        focus = request
        next.setOnCompletionListener { if (media === it) stop() }
        next.setOnErrorListener { source, what, extra ->
            if (media === source) {
                Log.w(TAG, "Playback failed for $clip: $what/$extra")
                stop()
                previewFailed = preview
            }
            true
        }
        try {
            next.start()
            playing = event
            showWhenAudible(next, line)
            if (contextual) preferences.edit().putInt("ruolin_topic", preferences.getInt("ruolin_topic", 0) + 1).apply()
            val following = (index + 1) % voice.lines.size
            if (preview) {
                nextPreview[voice] = following
                previewVoice = voice
                previewIndex = index
            } else {
                preferences.edit().putInt(key, following).apply()
            }
            Log.d(TAG, "Playing $clip")
            return line.text
        } catch (failure: IllegalStateException) {
            Log.w(TAG, "Could not start $clip", failure)
            stop()
            previewFailed = preview
            return null
        }
    }

    fun stop() {
        captions.removeCallbacksAndMessages(null)
        val previous = media
        media = null
        previous?.release()
        focus?.let { audioManager.abandonAudioFocusRequest(it) }
        focus = null
        currentLine = null
        playing = null
    }

    private companion object {
        const val TAG = "DeskCompanionVoice"
    }
}
