package com.bharath.homeforge.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CalorieEstimatorTest {

    private fun sets(name: String, count: Int) = List(count) { name }

    @Test
    fun anHourOfWeightTrainingAt70kg() {
        // 3.5 MET, less 1 for resting: 2.5 x 70 kg x 1 hour.
        assertEquals(175.0, CalorieEstimator.forWorkout(70.0, 60.0, sets("Dumbbell curl", 20)), 1e-9)
    }

    @Test
    fun harderExercisesBurnMore() {
        fun burned(name: String) = CalorieEstimator.forWorkout(70.0, 30.0, sets(name, 10))
        assertTrue(burned("Burpee") > burned("Barbell back squat"))
        assertTrue(burned("Barbell back squat") > burned("Push-up"))
        assertTrue(burned("Push-up") > burned("Crunch"))
    }

    @Test
    fun aTimerLeftRunningDoesNotCount() {
        val real = CalorieEstimator.forWorkout(70.0, 25.0, sets("Push-up", 3))
        assertEquals(real, CalorieEstimator.forWorkout(70.0, 170.0, sets("Push-up", 3)), 1e-9)
    }

    @Test
    fun aFastCircuitCountsAsCircuitTraining() {
        val circuit = CalorieEstimator.forWorkout(70.0, 15.0, sets("Crunch", 12))
        assertEquals((5.0 - 1) * 70 * 15 / 60, circuit, 1e-9)
    }

    @Test
    fun noSetsBurnNothingAndUnknownExercisesStillCount() {
        assertEquals(0.0, CalorieEstimator.forWorkout(70.0, 30.0, emptyList()), 1e-9)
        assertTrue(CalorieEstimator.forWorkout(70.0, 30.0, sets("Something old", 10)) > 0)
    }
}
