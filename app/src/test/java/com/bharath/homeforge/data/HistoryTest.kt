package com.bharath.homeforge.data

import com.bharath.homeforge.domain.Difficulty
import org.junit.Assert.assertEquals
import org.junit.Test

class HistoryTest {

    private fun set(session: Long, number: Int, kg: Double, reps: Int, felt: String? = null) =
        LoggedSet(sessionId = session, exerciseName = "Dumbbell curl", setNumber = number, weightKg = kg, reps = reps, loggedAt = session, difficulty = felt)

    @Test
    fun pastResultsAreNewestFirstWithSetsInOrder() {
        val past = pastResults(listOf(set(1, 1, 3.0, 12), set(2, 2, 4.0, 9), set(2, 1, 4.0, 10, "EASY"))).getValue("Dumbbell curl")
        assertEquals(listOf(listOf(10, 9), listOf(12)), past.map { session -> session.map { it.reps } })
        assertEquals(Difficulty.EASY, past[0][0].difficulty)
    }
}
