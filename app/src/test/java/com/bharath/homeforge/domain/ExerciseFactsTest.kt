package com.bharath.homeforge.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExerciseFactsTest {

    @Test
    fun everyExerciseHasFacts() {
        val missing = ExerciseLibrary.all.filter { ExerciseFactsLibrary.forExercise(it.name)?.main.isNullOrEmpty() }.map { it.name }
        assertTrue("No facts for $missing", missing.isEmpty())
    }

    @Test
    fun noMuscleIsListedTwice() {
        ExerciseLibrary.all.forEach {
            val facts = ExerciseFactsLibrary.forExercise(it.name)!!
            assertTrue(it.name, (facts.main intersect facts.also.toSet()).isEmpty())
        }
    }

    @Test
    fun mainMusclesFitTheMovement() {
        val expected = mapOf(
            Movement.SQUAT to setOf(Muscle.QUADS),
            Movement.HINGE to setOf(Muscle.GLUTES, Muscle.HAMSTRINGS),
            Movement.LUNGE to setOf(Muscle.QUADS),
            Movement.HORIZONTAL_PUSH to setOf(Muscle.CHEST),
            Movement.VERTICAL_PUSH to setOf(Muscle.SHOULDERS),
            Movement.HORIZONTAL_PULL to setOf(Muscle.UPPER_BACK, Muscle.LOWER_BACK),
            Movement.VERTICAL_PULL to setOf(Muscle.LATS),
            Movement.BICEP to setOf(Muscle.BICEPS),
            Movement.TRICEP to setOf(Muscle.TRICEPS),
            Movement.SHOULDER_ISOLATION to setOf(Muscle.SHOULDERS, Muscle.TRAPS),
            Movement.CORE to setOf(Muscle.ABS, Muscle.OBLIQUES),
            Movement.CALF to setOf(Muscle.CALVES),
        )
        ExerciseLibrary.all.forEach { exercise ->
            val fits = expected[exercise.movement] ?: return@forEach
            assertTrue(exercise.name, ExerciseFactsLibrary.forExercise(exercise.name)!!.main.any { it in fits })
        }
    }

    @Test
    fun liftedWeightCountsBothDumbbellsAndBothSides() {
        assertEquals(100.0, ExerciseLibrary.liftedKg("Barbell curl", 10.0, 10), 1e-9)
        assertEquals(200.0, ExerciseLibrary.liftedKg("Dumbbell curl", 10.0, 10), 1e-9)
        assertEquals(200.0, ExerciseLibrary.liftedKg("One-arm dumbbell row", 10.0, 10), 1e-9)
        assertEquals(400.0, ExerciseLibrary.liftedKg("Dumbbell reverse lunge", 10.0, 10), 1e-9)
        assertEquals(200.0, ExerciseLibrary.liftedKg("Cross-body hammer curl", 10.0, 10), 1e-9)
        assertEquals(0.0, ExerciseLibrary.liftedKg("Push-up", null, 10), 1e-9)
    }
}
