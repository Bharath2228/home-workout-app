package com.bharath.homeforge.ui

import com.bharath.homeforge.domain.ExerciseLibrary
import com.bharath.homeforge.domain.PlannedExercise
import com.bharath.homeforge.domain.Split
import org.junit.Assert.assertEquals
import org.junit.Test

class WorkoutDraftTest {

    private fun draft(circuit: Boolean) = WorkoutDraft(Split.CUSTOM, 0, 0L, emptyList(), "Mine", circuit).apply {
        ExerciseLibrary.all.take(2).forEachIndexed { index, exercise ->
            val planned = PlannedExercise(index, exercise, 2, 8..12, null, 90)
            exercises += ExerciseDraft(index, planned, null, null, List(2) { SetDraft("", "10") })
        }
    }

    /** Ticks whatever is current until done, noting the exercise and the rest after it. */
    private fun WorkoutDraft.play(): List<Pair<Int, Int>> = generateSequence {
        current?.let { exercise ->
            exercise.sets.first { !it.done }.done = true
            exercise.id to restAfter(exercise)
        }
    }.toList()

    @Test
    fun normalOrderFinishesOneExerciseFirst() {
        assertEquals(listOf(0 to 90, 0 to 90, 1 to 90, 1 to 0), draft(circuit = false).play())
    }

    @Test
    fun circuitAlternates() {
        assertEquals(listOf(0 to 15, 1 to 60, 0 to 15, 1 to 0), draft(circuit = true).play())
    }

    @Test
    fun supersetAlternatesAndRestsAfterThePair() {
        val draft = draft(circuit = false).apply { exercises[0].isSuperset = true }
        assertEquals(listOf(0 to 0, 1 to 90, 0 to 0, 1 to 0), draft.play())
    }

    @Test
    fun ownWorkoutUsesItsName() = assertEquals("Mine", draft(circuit = false).name)

    @Test
    fun supersetStillRestsOnceThePartnerIsFinished() {
        val draft = draft(circuit = false).apply {
            exercises[0].isSuperset = true
            exercises[1].sets.forEach { it.done = true }
            exercises[0].sets[0].done = true
        }
        assertEquals(90, draft.restAfter(draft.exercises[0]))
    }

    @Test
    fun aForgottenWorkoutEndsAfterItsLastSet() {
        val minute = 60_000L
        val draft = draft(circuit = false)
        draft.markSetDone(30 * minute)
        assertEquals(45 * minute, draft.lengthMs(45 * minute))
        assertEquals(31 * minute, draft.lengthMs(600 * minute))
    }
}
