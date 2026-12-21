package com.bharath.homeforge.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.widget.RemoteViews
import com.bharath.homeforge.LaunchRequest
import com.bharath.homeforge.R
import com.bharath.homeforge.data.HomeForgeDatabase
import com.bharath.homeforge.data.UserPrefsRepository
import com.bharath.homeforge.data.epochDayOf
import com.bharath.homeforge.data.observeSchedule
import com.bharath.homeforge.domain.DayStatus
import com.bharath.homeforge.domain.Split
import com.bharath.homeforge.domain.Streaks
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Home screen widget: the next workout, your weekly streak and a button that starts it. */
class NextWorkoutWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                refresh(context.applicationContext)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        private const val OPEN = 10
        private const val START = 11

        fun canPin(context: Context): Boolean =
            AppWidgetManager.getInstance(context)?.isRequestPinAppWidgetSupported == true

        /** Asks the home screen to add the widget. The phone shows its own confirmation. */
        fun pin(context: Context) {
            AppWidgetManager.getInstance(context)
                ?.requestPinAppWidget(ComponentName(context, NextWorkoutWidget::class.java), null, null)
        }

        suspend fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val component = ComponentName(context, NextWorkoutWidget::class.java)
            if (manager.getAppWidgetIds(component).isEmpty()) return

            val dao = HomeForgeDatabase.get(context).workoutDao()
            val prefs = UserPrefsRepository.get(context).userPrefs
            val program = prefs.value.program
            val schedule = dao.observeSchedule(prefs).first()
            val next = schedule.entries.firstOrNull { it.status == DayStatus.TODAY || it.status == DayStatus.PLANNED }
            val days = dao.allSessions().filter { it.splitName != Split.CORE_DAY.name }.map { epochDayOf(it.startedAt) }
            val streak = Streaks.weeklyStreak(days, LocalDate.now().toEpochDay())

            val views = RemoteViews(context.packageName, R.layout.widget_next_workout).apply {
                setTextViewText(R.id.widget_title, program.dayNames[next?.dayIndex ?: schedule.nextDayIndex])
                // The date rather than "today": the widget may not be redrawn right at midnight.
                setTextViewText(R.id.widget_day, next?.let { dayText(it.epochDay) } ?: "Any day")
                setTextViewText(R.id.widget_streak, streakText(streak))
                setOnClickPendingIntent(R.id.widget_root, open(context, OPEN, null))
                setOnClickPendingIntent(R.id.widget_start, open(context, START, LaunchRequest.START_WORKOUT))
            }
            manager.updateAppWidget(component, views)
        }

        private fun open(context: Context, code: Int, request: LaunchRequest?) = PendingIntent.getActivity(
            context,
            code,
            LaunchRequest.intent(context, request),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        private fun dayText(epochDay: Long): String =
            LocalDate.ofEpochDay(epochDay).format(DateTimeFormatter.ofPattern("EEEE d MMM", Locale.getDefault()))

        private fun streakText(weeks: Int): String = when (weeks) {
            0 -> "Start a new streak"
            1 -> "1 week in a row"
            else -> "$weeks weeks in a row"
        }
    }
}
