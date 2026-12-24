package com.bharath.homeforge.reminders

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.bharath.homeforge.MainActivity
import com.bharath.homeforge.R

/**
 * One notification when a rest ends, and only while the app is off screen. On screen the countdown bar, the beep
 * and the vibration already say it.
 *
 * Android freezes an app soon after it leaves the screen, so its own countdown stops. An alarm is set for the end
 * of each rest instead.
 */
object RestTimerNotifier {

    private const val CHANNEL_ID = "rest_over"
    const val EXTRA_NEXT = "next_exercise"
    private const val NOTIFICATION_ID = 2002
    private const val VISIBLE_MILLIS = 60_000L

    /** Used by earlier versions, for a live countdown and for an alert after every rest. */
    private val OLD_CHANNEL_IDS = listOf("rest_timer_channel", "rest_timer_alert_channel")

    /** Set by [MainActivity] as it comes and goes. */
    var appOnScreen = false

    fun removeOldChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        OLD_CHANNEL_IDS.forEach(manager::deleteNotificationChannel)
    }

    /** Replaces the alarm for the end of the rest. */
    fun schedule(context: Context, endsAt: Long, nextExercise: String?) {
        val alarms = context.getSystemService(AlarmManager::class.java) ?: return
        val pending = alarmIntent(context, nextExercise)
        if (Build.VERSION.SDK_INT < 31 || alarms.canScheduleExactAlarms()) {
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endsAt, pending)
        } else {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endsAt, pending)
        }
    }

    private fun alarmIntent(context: Context, nextExercise: String?) = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, RestOverReceiver::class.java).putExtra(EXTRA_NEXT, nextExercise),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    fun notifyRestFinished(context: Context, nextExercise: String?) {
        if (appOnScreen || !canPostNotifications(context)) return

        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Rest over", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "When a rest ends while you are in another app"
                setSound(null, null)
                enableVibration(true)
                setShowBadge(false)
            },
        )
        val openIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Rest over")
            .setContentText(if (nextExercise != null) "Ready for $nextExercise" else "Time for your next set")
            .setContentIntent(openIntent)
            .setAutoCancel(true)
            .setTimeoutAfter(VISIBLE_MILLIS)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification) }
    }

    /** Drops the pending alarm, for a rest that was skipped or paused. */
    fun unschedule(context: Context) {
        context.getSystemService(AlarmManager::class.java)?.cancel(alarmIntent(context, null))
        dismiss(context)
    }

    fun dismiss(context: Context) {
        runCatching { NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID) }
    }

    private fun canPostNotifications(context: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
}

class RestOverReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) =
        RestTimerNotifier.notifyRestFinished(context, intent.getStringExtra(RestTimerNotifier.EXTRA_NEXT))
}
