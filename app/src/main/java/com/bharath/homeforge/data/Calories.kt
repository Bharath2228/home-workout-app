package com.bharath.homeforge.data

import com.bharath.homeforge.domain.CalorieEstimator
import com.bharath.homeforge.domain.MeasurementType

/** Your weight at [time]: the last weigh-in before it, or else the first one after. Null without any. */
fun List<Measurement>.bodyWeightAt(time: Long): Double? {
    val weighIns = filter { it.type == MeasurementType.BODY_WEIGHT.name }
    return (weighIns.filter { it.time <= time }.maxByOrNull { it.time } ?: weighIns.minByOrNull { it.time })?.value
}

/**
 * Rough calories burned in a saved workout, with the weight you had then. [savedKg] is used when there are no
 * weigh-ins. Null without either.
 */
fun WorkoutSession.kcal(sets: List<LoggedSet>, measurements: List<Measurement>, savedKg: Double?): Double? =
    (measurements.bodyWeightAt(endedAt) ?: savedKg)?.let { kg ->
        CalorieEstimator.forWorkout(kg, (endedAt - startedAt) / 60_000.0, sets.map { it.exerciseName })
    }
