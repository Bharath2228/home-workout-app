package com.bharath.homeforge.domain

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExerciseFiguresTest {

    @Test
    fun everyExerciseHasADrawingThatStaysASensibleSize() {
        ExerciseLibrary.all.forEach { exercise ->
            val figure = ExerciseFigures.forExercise(exercise.name)
            assertNotNull("${exercise.name} has no drawing", figure)
            val renderer = FigureRenderer(figure!!, ExerciseFactsLibrary.forExercise(exercise.name)!!.main.toSet())
            val b = renderer.bounds
            listOf(b.left, b.bottom, b.right, b.top).forEach { assertTrue(exercise.name, it.isFinite()) }
            assertTrue("${exercise.name} is ${b.right - b.left} wide", b.right - b.left in 0.2f..1.7f)
            assertTrue("${exercise.name} is ${b.top - b.bottom} tall", b.top - b.bottom in 0.2f..1.5f)
            assertTrue(renderer.still().isNotEmpty())
        }
    }

    @Test
    fun nothingGoesThroughTheFloor() {
        ExerciseLibrary.all.forEach { exercise ->
            val figure = ExerciseFigures.forExercise(exercise.name)!!
            if (!figure.floor) return@forEach
            val renderer = FigureRenderer(figure, emptySet())
            (0..60).forEach { step ->
                val lowest = renderer.frame(step / 60f, withFloor = false)
                    .filter { it.role == InkRole.BODY || it.role == InkRole.BODY_FAR }
                    .minOf { if (it is Ink.Stroke) minOf(it.from.y, it.to.y) else 0f }
                assertTrue("${exercise.name} is at $lowest at step $step", lowest > -0.035f)
            }
        }
    }

    @Test
    fun weightedExercisesShowAWeight() {
        ExerciseLibrary.all.filter { it.rig != null }.forEach { exercise ->
            val figure = ExerciseFigures.forExercise(exercise.name)!!
            assertTrue("${exercise.name} shows no weight", figure.load != Load.NONE)
        }
    }
}
