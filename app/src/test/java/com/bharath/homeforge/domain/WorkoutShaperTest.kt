package com.bharath.homeforge.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkoutShaperTest {

    private fun routines() = Split.entries.filter { it != Split.CUSTOM }.flatMap { split ->
        split.dayNames.indices.map { RoutineGenerator.generate(split, it, Equipment.Default) }
    }

    @Test
    fun shortVersionsFitTheTimeAndKeepAMainLift() {
        routines().forEach { full ->
            WorkoutShaper.SHORT_MINUTES.forEach { minutes ->
                listOf(false, true).forEach { circuit ->
                    val short = WorkoutShaper.shape(full, minutes, circuit)
                    val name = "${full.split} ${full.dayIndex} in $minutes, circuit $circuit"
                    assertTrue(name, WorkoutShaper.estimatedSeconds(short.items, circuit) <= minutes * 60)
                    assertTrue(name, short.items.isNotEmpty())
                    assertTrue(name, short.items.size >= 3)
                    // The first slot of every day is its main lift.
                    assertEquals(name, full.items.first().exercise, short.items.first().exercise)
                    // Same order, no exercise with more sets than before.
                    assertEquals(short.items.map { it.slotIndex }.sorted(), short.items.map { it.slotIndex })
                    short.items.forEach { item -> assertTrue(name, item.sets <= full.items.first { it.slotIndex == item.slotIndex }.sets) }
                }
            }
        }
    }

    @Test
    fun noLimitChangesNothing() {
        val full = routines().first()
        assertEquals(full, WorkoutShaper.shape(full, null, circuit = false))
        assertEquals(full, WorkoutShaper.shape(full, 600, circuit = false))
    }

    @Test
    fun circuitGoesRoundAllExercisesAndRestsLongerBetweenRounds() {
        val total = listOf(3, 2, 3)
        val done = mutableListOf(0, 0, 0)
        val order = mutableListOf<Int>()
        val rests = mutableListOf<Int>()
        while (true) {
            val next = Circuit.next(done, total) ?: break
            done[next]++
            order += next
            rests += Circuit.restSeconds(done, total, done[next])
        }
        assertEquals(listOf(0, 1, 2, 0, 1, 2, 0, 2), order)
        assertEquals(listOf(15, 15, 60, 15, 15, 60, 15, 0), rests)
        assertNull(Circuit.next(done, total))
    }
}
