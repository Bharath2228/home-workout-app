package com.bharath.homeforge.data

import com.bharath.homeforge.domain.Effort
import com.bharath.homeforge.domain.MeasurementType
import com.bharath.homeforge.domain.ReviewWorkout
import com.bharath.homeforge.domain.Split
import com.bharath.homeforge.domain.WeekReview
import com.bharath.homeforge.domain.WeeklyReview
import com.bharath.homeforge.domain.WeightPoint
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

fun epochDayOf(millis: Long): Long =
    Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay()

fun reviewWeek(
    weekStart: Long,
    sessions: List<WorkoutSession>,
    sets: List<LoggedSet>,
    measurements: List<Measurement>,
    prefs: UserPrefs,
    savedKg: Double?,
): WeekReview {
    val bySession = sets.groupBy { it.sessionId }
    return WeeklyReview.build(
        weekStart = weekStart,
        today = LocalDate.now().toEpochDay(),
        workouts = sessions.sortedBy { it.startedAt }.map { session ->
            ReviewWorkout(
                epochDay = epochDayOf(session.startedAt),
                minutes = ((session.endedAt - session.startedAt) / 60_000.0).roundToInt(),
                efforts = bySession[session.id].orEmpty().map { Effort(it.exerciseName, it.weightKg, it.reps) },
                kcal = session.kcal(bySession[session.id].orEmpty(), measurements, savedKg),
                extra = session.splitName == Split.CORE_DAY.name,
            )
        },
        weighIns = measurements.filter { it.type == MeasurementType.BODY_WEIGHT.name }.map { WeightPoint(epochDayOf(it.time), it.value) },
        trainingDays = prefs.trainingDays,
        planStart = prefs.startEpochDay,
        targetKg = prefs.targetWeightKg,
    )
}
