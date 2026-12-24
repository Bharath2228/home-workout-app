package com.bharath.homeforge.reminders

import com.bharath.homeforge.data.HealthSync
import android.Manifest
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
import com.bharath.homeforge.LaunchRequest
import com.bharath.homeforge.R
import com.bharath.homeforge.data.ActiveWorkoutStore
import com.bharath.homeforge.data.HomeForgeDatabase
import com.bharath.homeforge.data.UserPrefsRepository
import com.bharath.homeforge.data.observeSchedule
import com.bharath.homeforge.data.reviewWeek
import com.bharath.homeforge.domain.WeeklyReview
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        ReminderScheduler.schedule(app)
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (intent.action == ReminderScheduler.ACTION_CHECK_IN) checkIn(app) else remind(app)
            } finally {
                pending.finish()
            }
        }
    }

    /** Stays quiet if you already trained today or are training right now. */
    private suspend fun remind(context: Context) {
        val dao = HomeForgeDatabase.get(context).workoutDao()
        val midnight = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val activeSince = ActiveWorkoutStore.get(context).load()?.startedAt
        // A workout forgotten on an earlier day doesn't count as training now.
        if (dao.sessionCountSince(midnight) > 0 || (activeSince != null && activeSince >= midnight)) return

        val prefs = UserPrefsRepository.get(context).userPrefs
        val today = LocalDate.now()
        if (today.dayOfWeek.value !in prefs.value.trainingDays || today.toEpochDay() < prefs.value.startEpochDay) return
        val next = prefs.value.program.dayNames[dao.observeSchedule(prefs).first().nextDayIndex]
        show(context, TRAIN_ID, "Time to train", "$next is up next. No time? Pick the 15 minute version.", null)
    }

    private suspend fun checkIn(context: Context) {
        // An alarm set before it was turned off can still arrive once.
        if (!UserPrefsRepository.get(context).userPrefs.value.weeklyCheckIn) return
        val dao = HomeForgeDatabase.get(context).workoutDao()
        val sessions = dao.allSessions()
        if (sessions.isEmpty()) return
        val review = reviewWeek(
            WeeklyReview.mondayOf(LocalDate.now().toEpochDay()),
            sessions,
            dao.allSetsOnce(),
            dao.allMeasurementsOnce(),
            UserPrefsRepository.get(context).userPrefs.value,
            HealthSync.savedBodyWeight(context),
        )
        val done = "${review.workouts} ${if (review.workouts == 1) "workout" else "workouts"}"
        show(context, CHECK_IN_ID, "Your week: $done", review.suggestion, LaunchRequest.CHECK_IN)
    }

    private fun show(context: Context, id: Int, title: String, text: String, request: LaunchRequest?) {
        val canPost = Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (!canPost) return

        context.getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Workout reminders", NotificationManager.IMPORTANCE_DEFAULT),
        )
        val open = PendingIntent.getActivity(
            context,
            id,
            LaunchRequest.intent(context, request),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(id, notification)
    }

    private companion object {
        const val CHANNEL_ID = "workout_reminders"
        const val TRAIN_ID = 1
        const val CHECK_IN_ID = 3
    }
}
