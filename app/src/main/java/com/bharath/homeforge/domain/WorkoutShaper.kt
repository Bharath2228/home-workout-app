package com.bharath.homeforge.domain

/** Fits a workout to the time you have, and lays it out as a circuit. */
object WorkoutShaper {

    /** Rest while moving to the next exercise of a circuit. */
    const val STATION_REST_SECONDS = 15

    /** Rest once every exercise of a round is done. */
    const val ROUND_REST_SECONDS = 60

    val SHORT_MINUTES = listOf(15, 20, 30)

    private const val WARM_UP_SECONDS = 5 * 60
    private const val SET_SECONDS = 45
    private const val BOTH_SIDES_SECONDS = 70
    private const val SHORT_SETS = 2
    private const val SHORT_REST_SECONDS = 60
    private const val SHORTEST_REST_SECONDS = 45
    private const val ONE_SIDE_REST_SECONDS = 30

    /** Sets and rests, with five minutes to warm up. */
    fun estimatedSeconds(items: List<PlannedExercise>, circuit: Boolean): Int {
        val sets = items.sumOf { it.sets * ((if (it.exercise.eachSide) BOTH_SIDES_SECONDS else SET_SECONDS) + it.restSeconds) }
        // The rest between rounds replaces one of the short ones.
        val rounds = items.maxOfOrNull { it.sets } ?: 0
        val roundRests = if (circuit) (rounds - 1).coerceAtLeast(0) * (ROUND_REST_SECONDS - STATION_REST_SECONDS) else 0
        return WARM_UP_SECONDS + sets + roundRests
    }

    fun estimatedMinutes(routine: Routine, circuit: Boolean): Int = estimatedSeconds(routine.items, circuit) / 60

    /** Shortens [routine] to [minutes] if given, keeping the main lifts, and applies circuit rests if [circuit]. */
    fun shape(routine: Routine, minutes: Int?, circuit: Boolean): Routine {
        val planned = if (circuit) routine.items.map { it.copy(restSeconds = STATION_REST_SECONDS) } else routine.items
        if (minutes == null || estimatedSeconds(planned, circuit) <= minutes * 60) return routine.copy(items = planned)

        // Long rests would leave room for only one or two exercises.
        val longestRest = if (minutes <= 20) SHORTEST_REST_SECONDS else SHORT_REST_SECONDS
        // One side rests while the other works, so those need less.
        val items = planned.map {
            it.copy(restSeconds = minOf(it.restSeconds, if (it.exercise.eachSide) minOf(longestRest, ONE_SIDE_REST_SECONDS) else longestRest))
        }

        // Most useful exercises first. Everything starts at two sets; leftover time then goes back to the main lifts.
        val order = items.indices.sortedWith(compareBy({ priority(items[it].exercise.movement) }, { it }))
        val sets = mutableMapOf<Int, Int>()
        fun fits(candidate: Map<Int, Int>) =
            estimatedSeconds(candidate.map { (index, count) -> items[index].copy(sets = count) }, circuit) <= minutes * 60
        order.forEach { index ->
            val count = minOf(items[index].sets, SHORT_SETS)
            if (sets.isEmpty() || fits(sets + (index to count))) sets[index] = count
        }
        order.filter { it in sets }.forEach { index ->
            while (sets.getValue(index) < items[index].sets && fits(sets + (index to sets.getValue(index) + 1))) {
                sets[index] = sets.getValue(index) + 1
            }
        }
        return routine.copy(items = items.indices.filter { it in sets }.map { items[it].copy(sets = sets.getValue(it)) })
    }

    private fun priority(movement: Movement): Int = when (movement) {
        Movement.SQUAT, Movement.HINGE, Movement.HORIZONTAL_PUSH, Movement.HORIZONTAL_PULL -> 0
        Movement.VERTICAL_PUSH, Movement.VERTICAL_PULL, Movement.LUNGE -> 1
        Movement.BICEP, Movement.TRICEP, Movement.SHOULDER_ISOLATION, Movement.CONDITIONING -> 2
        Movement.CORE, Movement.CALF -> 3
    }
}

/** Decides what comes next in a circuit from how many sets of each exercise are done. */
object Circuit {

    /** Index of the exercise to do next: the one furthest behind, in order. Null when everything is done. */
    fun next(done: List<Int>, total: List<Int>): Int? =
        done.indices.filter { done[it] < total[it] }.minByOrNull { done[it] }

    /** Rest after finishing set number [finishedSet] (from 1) of an exercise. */
    fun restSeconds(done: List<Int>, total: List<Int>, finishedSet: Int): Int {
        val next = next(done, total) ?: return 0
        return if (done[next] >= finishedSet) WorkoutShaper.ROUND_REST_SECONDS else WorkoutShaper.STATION_REST_SECONDS
    }
}
