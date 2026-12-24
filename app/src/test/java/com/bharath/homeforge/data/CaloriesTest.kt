package com.bharath.homeforge.data

import com.bharath.homeforge.domain.MeasurementType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CaloriesTest {

    private fun weighIn(time: Long, kg: Double) = Measurement(time = time, type = MeasurementType.BODY_WEIGHT.name, value = kg)

    private val weighIns = listOf(weighIn(100, 90.0), weighIn(200, 85.0), weighIn(300, 80.0))

    @Test
    fun usesTheWeightYouHadThen() {
        assertEquals(85.0, weighIns.bodyWeightAt(250)!!, 1e-9)
        assertEquals(80.0, weighIns.bodyWeightAt(Long.MAX_VALUE)!!, 1e-9)
        assertEquals("before the first weigh-in", 90.0, weighIns.bodyWeightAt(1)!!, 1e-9)
        assertNull(emptyList<Measurement>().bodyWeightAt(1))
    }

    @Test
    fun aHeavierBodyBurnsMoreInTheSameWorkout() {
        val minute = 60_000L
        val session = WorkoutSession(id = 1, startedAt = 0, endedAt = 30 * minute, splitName = "FULL_BODY", dayIndex = 0)
        val sets = List(10) { LoggedSet(sessionId = 1, exerciseName = "Goblet squat", setNumber = 1, weightKg = 10.0, reps = 10, loggedAt = 0) }
        val heavy = session.kcal(sets, listOf(weighIn(0, 90.0)), 60.0)!!
        val light = session.kcal(sets, emptyList(), 60.0)!!
        assertEquals(1.5, heavy / light, 1e-9)
        assertTrue(session.kcal(sets, emptyList(), null) == null)
    }
}
