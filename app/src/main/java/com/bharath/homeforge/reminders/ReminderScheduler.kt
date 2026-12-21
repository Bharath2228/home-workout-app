package com.bharath.homeforge.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.bharath.homeforge.data.UserPrefsRepository
import com.bharath.homeforge.domain.ReminderTime
import java.time.LocalDateTime
import java.time.ZoneId

object ReminderScheduler {

    const val ACTION_TRAIN = "com.bharath.homeforge.REMIND_TRAIN"
    const val ACTION_CHECK_IN = "com.bharath.homeforge.REMIND_CHECK_IN"

    private const val SUNDAY = 7
    private const val CHECK_IN_HOUR = 19

    /** Replaces pending alarms with the next training-day reminder and the next Sunday check-in, if they are on. */
    fun schedule(context: Context) {
        val app = context.applicationContext
        val prefs = UserPrefsRepository.get(app).userPrefs.value
        val now = LocalDateTime.now()
        set(app, ACTION_TRAIN, if (prefs.remindersEnabled) ReminderTime.next(prefs.trainingDays, prefs.reminderHour, prefs.reminderMinute, now) else null)
        set(app, ACTION_CHECK_IN, if (prefs.weeklyCheckIn) ReminderTime.next(setOf(SUNDAY), CHECK_IN_HOUR, 0, now) else null)
    }

    private fun set(context: Context, action: String, time: LocalDateTime?) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val pending = PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, ReminderReceiver::class.java).setAction(action),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        alarmManager.cancel(pending)
        if (time == null) return
        // Inexact on purpose: exact alarms need a special permission, and a few minutes of drift is fine here.
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            time.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
            pending,
        )
    }
}
