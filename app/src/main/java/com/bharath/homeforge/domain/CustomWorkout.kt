package com.bharath.homeforge.domain

/** One line of a workout the user made. [first]..[last] are reps, or seconds for timed exercises. */
data class CustomExercise(val name: String, val sets: Int, val first: Int, val last: Int) {
    val exercise: Exercise? get() = ExerciseLibrary.all.find { it.name == name }

    companion object {
        fun from(exercise: Exercise): CustomExercise =
            if (exercise.timed) CustomExercise(exercise.name, 3, 30, 45) else CustomExercise(exercise.name, 3, 8, 12)
    }
}

data class CustomWorkout(val id: Long, val name: String, val exercises: List<CustomExercise>) {

    /** Skips exercises that are no longer in the library. */
    fun toRoutine(equipment: Equipment, goal: Goal, level: Level): Routine = Routine(
        split = Split.CUSTOM,
        dayIndex = 0,
        items = exercises.mapIndexedNotNull { index, line ->
            val exercise = line.exercise ?: return@mapIndexedNotNull null
            PlannedExercise(
                slotIndex = index,
                exercise = exercise,
                sets = line.sets,
                reps = line.first..line.last,
                weightKg = exercise.rig?.let { LoadCalculator.snap(equipment, it, exercise.startKg * level.startFactor) },
                restSeconds = GoalProfile.restSeconds(goal, exercise.movement),
            )
        },
    )
}
