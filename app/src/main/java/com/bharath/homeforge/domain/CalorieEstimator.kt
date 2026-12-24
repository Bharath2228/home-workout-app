package com.bharath.homeforge.domain

object CalorieEstimator {

    private const val MIN_MINUTES = 1.0
    private const val MAX_MINUTES = 180.0

    /** Longer than a set and its rest ever takes. Anything beyond it was a break, or a timer left running. */
    private const val MAX_MINUTES_PER_SET = 5.0
    private const val WARM_UP_MINUTES = 10.0

    /** Going from set to set with hardly any rest is moderate circuit training, whatever the exercises are. */
    private const val CIRCUIT_MINUTES_PER_SET = 1.5
    private const val CIRCUIT_MIN_SETS = 8
    private val CIRCUIT_MET = Intensity.HEAVY.met

    /** Active calories only: what you would burn anyway while resting (1 MET) is left out. */
    private fun activeKcal(met: Double, bodyWeightKg: Double, minutes: Double) = (met - 1.0) * bodyWeightKg * minutes / 60.0

    private fun metOf(exercise: String): Double =
        (ExerciseFactsLibrary.forExercise(exercise)?.intensity ?: Intensity.LIFTING).met

    /** About how long one set and its rest takes, to weigh exercises against each other. */
    private fun secondsFor(exercise: String): Double {
        val found = ExerciseLibrary.find(exercise)
        val rest = if (found?.movement == Movement.CONDITIONING) 30.0 else 60.0
        return rest + if (found?.eachSide == true) 70.0 else 45.0
    }

    /** For doing just this exercise for [minutes], with its normal rests. */
    fun forExercise(exercise: String, bodyWeightKg: Double, minutes: Double): Double =
        activeKcal(metOf(exercise), bodyWeightKg, minutes)

    /**
     * A whole workout. [setExercises] has the exercise name of every finished set, so burpees count for more
     * than crunches. A rough estimate from published averages, not a measurement.
     */
    fun forWorkout(bodyWeightKg: Double, durationMinutes: Double, setExercises: List<String>): Double {
        if (setExercises.isEmpty()) return 0.0
        val busy = setExercises.size * MAX_MINUTES_PER_SET + WARM_UP_MINUTES
        val minutes = minOf(durationMinutes, busy).coerceIn(MIN_MINUTES, MAX_MINUTES)
        // A 35 second cardio set with a short rest takes less of the workout than a set of lunges for each leg.
        val average = setExercises.sumOf { metOf(it) * secondsFor(it) } / setExercises.sumOf(::secondsFor)
        val circuit = setExercises.size >= CIRCUIT_MIN_SETS && minutes / setExercises.size <= CIRCUIT_MINUTES_PER_SET
        return activeKcal(if (circuit) maxOf(average, CIRCUIT_MET) else average, bodyWeightKg, minutes)
    }
}
