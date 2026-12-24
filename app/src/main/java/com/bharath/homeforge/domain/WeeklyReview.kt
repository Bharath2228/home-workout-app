package com.bharath.homeforge.domain

import java.time.LocalDate
import kotlin.math.roundToInt

/** [extra] is the optional core day: its sets count, but it isn't one of the planned workouts. */
data class ReviewWorkout(val epochDay: Long, val minutes: Int, val efforts: List<Effort>, val extra: Boolean = false, val kcal: Double? = null)

data class WeekReview(
    val weekStart: Long,
    val workouts: Int,
    /** Training days in the week, not counting days before the plan began. */
    val planned: Int,
    val minutes: Int,
    val sets: Int,
    val volumeKg: Double,
    /** Rough calories burned. Null until a body weight is known. */
    val kcal: Int?,
    /** The week before, for comparison. Null when nothing was logged then. */
    val previousVolumeKg: Double?,
    val averageWeightKg: Double?,
    /** Change in average weight from the week before. Null unless both weeks have a weigh-in. */
    val weightChangeKg: Double?,
    val records: List<Effort>,
    /** The one thing to focus on next. */
    val suggestion: String,
)

/** Looks back over one week, Monday to Sunday. */
object WeeklyReview {

    private const val VOLUME_JUMP = 1.5
    private const val STEADY_KG = 0.1
    private const val FAST_LOSS = 0.01

    fun mondayOf(epochDay: Long): Long = epochDay - (LocalDate.ofEpochDay(epochDay).dayOfWeek.value - 1)

    fun build(
        weekStart: Long,
        today: Long,
        workouts: List<ReviewWorkout>,
        weighIns: List<WeightPoint>,
        trainingDays: Set<Int>,
        planStart: Long,
        targetKg: Double?,
    ): WeekReview {
        val week = weekStart..weekStart + 6
        val before = weekStart - 7..weekStart - 1
        val done = workouts.filter { it.epochDay in week }
        val count = done.count { !it.extra }
        val planned = week.count { it >= planStart && LocalDate.ofEpochDay(it).dayOfWeek.value in trainingDays }
        val volume = volume(done)
        val previousVolume = workouts.filter { it.epochDay in before }.takeIf { it.isNotEmpty() }?.let(::volume)
        val average = average(weighIns, week)
        val change = average?.let { now -> average(weighIns, before)?.let { now - it } }
        return WeekReview(
            weekStart = weekStart,
            workouts = count,
            planned = planned,
            minutes = done.sumOf { it.minutes },
            sets = done.sumOf { it.efforts.size },
            volumeKg = volume,
            kcal = done.mapNotNull { it.kcal }.takeIf { it.size == done.size }?.sum()?.roundToInt(),
            previousVolumeKg = previousVolume,
            averageWeightKg = average,
            weightChangeKg = change,
            records = records(workouts, week),
            suggestion = suggestion(
                count, planned, today <= week.last && today in week, volume, previousVolume, average, change, targetKg,
            ),
        )
    }

    private fun volume(workouts: List<ReviewWorkout>) =
        workouts.sumOf { workout -> workout.efforts.sumOf { ExerciseLibrary.liftedKg(it.exercise, it.weightKg, it.reps) } }

    private fun average(points: List<WeightPoint>, days: LongRange): Double? =
        points.filter { it.epochDay in days }.takeIf { it.isNotEmpty() }?.map { it.kg }?.average()

    /** The best new effort per exercise set during [week]. The first time you do an exercise isn't a record. */
    private fun records(workouts: List<ReviewWorkout>, week: LongRange): List<Effort> {
        val best = mutableMapOf<String, Double>()
        val records = linkedMapOf<String, Effort>()
        workouts.sortedBy { it.epochDay }.forEach { workout ->
            workout.efforts.groupBy { it.exercise }.forEach { (name, efforts) ->
                val top = PersonalRecords.best(efforts) ?: return@forEach
                val score = PersonalRecords.score(top)
                val old = best[name]
                if (old != null && score > old + 1e-9 && workout.epochDay in week) records[name] = top
                best[name] = maxOf(score, old ?: 0.0)
            }
        }
        return records.values.toList()
    }

    private fun suggestion(
        done: Int,
        planned: Int,
        inProgress: Boolean,
        volume: Double,
        previousVolume: Double?,
        average: Double?,
        change: Double?,
        targetKg: Double?,
    ): String {
        val missed = planned - done
        val losing = targetKg != null && (average == null || average > targetKg)
        return when {
            done == 0 && inProgress -> "A 15 minute workout is enough to get this week started."
            done == 0 -> "Start small: a single 15 minute workout gets you going again."
            missed > 0 && !inProgress ->
                "You missed $missed of $planned workouts. On a busy day, pick the 15 or 20 minute version instead of skipping."
            losing && average == null -> "Weigh in on three mornings a week so the app can show your trend."
            losing && change != null && average != null && change < -average * FAST_LOSS ->
                "You're losing over 1% of your body weight a week. Eat a little more to hold on to muscle."
            losing && change != null && change > -STEADY_KG ->
                "Your weight held steady. Add a 20 minute walk on two days, or eat slightly less."
            previousVolume != null && previousVolume > 0 && volume > previousVolume * VOLUME_JUMP ->
                "You lifted ${((volume / previousVolume - 1) * 100).roundToInt()}% more than the week before. Keep the weights the same for a week."
            inProgress && missed > 0 -> "$missed to go this week. Keep it up."
            else -> "Good week. Next time, add one rep to your first exercise."
        }
    }
}
