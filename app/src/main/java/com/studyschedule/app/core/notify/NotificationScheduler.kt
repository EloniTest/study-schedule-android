package com.studyschedule.app.core.notify

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.studyschedule.app.domain.NotificationPlanner
import com.studyschedule.app.domain.NotificationSettings
import com.studyschedule.app.domain.model.ScheduleDocument
import java.time.Instant

/**
 * Планирует локальные будильники через AlarmManager.
 *
 * Мы храним только requestCode уже запланированных будильников, чтобы при
 * пересчёте отменить устаревшие и не получить дубли уведомлений.
 */
class NotificationScheduler(context: Context) {
    private val appContext = context.applicationContext
    private val alarmManager = appContext.getSystemService(AlarmManager::class.java)
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun schedule(document: ScheduleDocument?, settings: NotificationSettings) {
        cancelAll()
        if (document == null || !settings.enabled) return
        val triggers = NotificationPlanner.plan(
            document = document,
            settings = settings,
            now = Instant.now(),
            windowDays = 30,
        )
        val ids = mutableSetOf<String>()
        triggers.forEach { trigger ->
            val alarmId = trigger.id.hashCode()
            val intent = Intent(appContext, AlarmReceiver::class.java).apply {
                action = ACTION_ALARM
                putExtra(EXTRA_TITLE, trigger.title)
                putExtra(EXTRA_BODY, trigger.body)
                putExtra(EXTRA_NOTIFICATION_ID, alarmId)
            }
            val pendingIntent = PendingIntent.getBroadcast(
                appContext,
                alarmId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val atMillis = trigger.at.toEpochMilli()
            if (canUseExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pendingIntent)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pendingIntent)
            }
            ids += alarmId.toString()
        }
        prefs.edit().putStringSet(KEY_IDS, ids).apply()
    }

    fun cancelAll() {
        val ids = prefs.getStringSet(KEY_IDS, emptySet()).orEmpty()
        ids.forEach { raw ->
            val id = raw.toIntOrNull() ?: return@forEach
            val intent = Intent(appContext, AlarmReceiver::class.java).apply {
                action = ACTION_ALARM
            }
            val pendingIntent = PendingIntent.getBroadcast(
                appContext,
                id,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
            )
            if (pendingIntent != null) {
                alarmManager.cancel(pendingIntent)
                pendingIntent.cancel()
            }
        }
        prefs.edit().remove(KEY_IDS).apply()
    }

    private fun canUseExactAlarms(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        return alarmManager.canScheduleExactAlarms()
    }

    companion object {
        const val ACTION_ALARM = "com.studyschedule.app.ALARM"
        const val EXTRA_TITLE = "title"
        const val EXTRA_BODY = "body"
        const val EXTRA_NOTIFICATION_ID = "notification_id"
        private const val PREFS_NAME = "scheduled_alarms"
        private const val KEY_IDS = "ids"
    }
}

