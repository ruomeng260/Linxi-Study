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

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId

class StudyAlarmScheduler(private val context: Context) {
    private val alarmManager = context.getSystemService(AlarmManager::class.java)
    private val prefs = context.getSharedPreferences("study_alarm_registry", Context.MODE_PRIVATE)

    init {
        StudyNotifications.ensureChannels(context)
    }

    fun canScheduleExact(): Boolean = Build.VERSION.SDK_INT < 31 || alarmManager.canScheduleExactAlarms()

    @Synchronized
    fun rescheduleAll(now: Instant = Instant.now()): Boolean {
        val tasks = StudyRepository.get(context).tasks.value
        val oldIds = prefs.getStringSet("ids", emptySet()).orEmpty()
        (oldIds + tasks.map { it.id }).forEach { id -> alarmManager.cancel(pendingIntent(id)) }
        prefs.edit().putStringSet("ids", tasks.map { it.id }.toSet()).apply()
        if (!canScheduleExact()) return false
        return try {
            tasks.forEach { task ->
                task.nextOccurrence(now, ZoneId.systemDefault())?.let { due ->
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        due.toEpochMilli(),
                        pendingIntent(task.id, task.revision, due.toEpochMilli()),
                    )
                }
            }
            true
        } catch (_: SecurityException) {
            // Permissions may be revoked between the check and the call.
            false
        }
    }

    private fun pendingIntent(id: String, revision: Long = 0, due: Long = 0): PendingIntent {
        val intent = Intent(context, StudyAlarmReceiver::class.java).apply {
            action = ACTION_TASK
            data = Uri.Builder().scheme("study-focus").authority("task").appendPath(id).build()
            putExtra("id", id)
            putExtra("revision", revision)
            putExtra("due", due)
        }
        return PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    companion object {
        const val ACTION_TASK = "com.apps.adrcotfas.goodtime.STUDY_TASK"
    }
}

class StudyAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        scope.launch {
            try {
                val scheduler = StudyAlarmScheduler(context)
                if (intent.action == StudyAlarmScheduler.ACTION_TASK) deliverTask(context, intent)
                scheduler.rescheduleAll()
            } finally {
                pending.finish()
            }
        }
    }

    private fun deliverTask(context: Context, intent: Intent) {
        val repo = StudyRepository.get(context)
        val task = repo.tasks.value.find { it.id == intent.getStringExtra("id") } ?: return
        if (!task.enabled || task.revision != intent.getLongExtra("revision", -1)) return
        val due = intent.getLongExtra("due", 0)
        val now = System.currentTimeMillis()
        // Ignore stale broadcasts after a clock change or a long period powered off.
        if (now < due || now - due > 15 * 60_000L) return
        if (!task.matchesOccurrence(Instant.ofEpochMilli(due), ZoneId.systemDefault())) return
        val prefs = context.getSharedPreferences("study_alarm_delivery", Context.MODE_PRIVATE)
        val deliveryKey = "${task.id}:${task.revision}"
        if (prefs.getLong(deliveryKey, 0) >= due) return
        if (!prefs.edit().putLong(deliveryKey, due).commit()) return
        repo.remind(task)
        showNotification(context, task)
    }

    private fun showNotification(context: Context, task: StudyTask) {
        val channelId = if (task.sound) "study_tasks_sound_v1" else "study_tasks_silent_v1"
        StudyNotifications.ensureChannels(context)
        val openApp = context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?.setClassName(context, "com.apps.adrcotfas.goodtime.MainActivity")
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("现在该做：${task.title}")
            .setContentText("按计划开始；点击返回专注计时")
            .setStyle(NotificationCompat.BigTextStyle().bigText(task.title))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
        if (openApp != null) {
            notification.setContentIntent(
                PendingIntent.getActivity(context, 0, openApp, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE),
            )
        }
        try {
            NotificationManagerCompat.from(context).notify(task.id, 4100, notification.build())
        } catch (_: SecurityException) {
            // The in-app permission status explains disabled notifications; never crash the receiver.
        }
    }

    companion object {
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }
}

internal object StudyNotifications {
    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        listOf(true, false).forEach { sound ->
            val id = if (sound) "study_tasks_sound_v1" else "study_tasks_silent_v1"
            val channel = NotificationChannel(id, if (sound) "日程有声提醒" else "日程静音提醒", NotificationManager.IMPORTANCE_HIGH)
            channel.description = "按每周安排提醒现在该做什么"
            channel.enableVibration(sound)
            channel.setSound(
                if (sound) RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION) else null,
                AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT).build(),
            )
            manager.createNotificationChannel(channel)
        }
    }
}
