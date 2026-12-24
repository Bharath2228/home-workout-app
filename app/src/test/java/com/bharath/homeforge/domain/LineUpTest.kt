package com.bharath.homeforge.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** What makes a week of workouts a good one, beyond each day being valid on its own. */
class LineUpTest {

    private fun day(
        split: Split, day: Int, level: Level = Level.BEGINNER, block: Int = 0, bar: Boolean = false, noEquipment: Boolean = false,
    ) = RoutineGenerator.generate(
        split, day, Equipment.Default, rotation = block, goal = Goal.WEIGHT_LOSS, level = level, noEquipment = noEquipment, pullUpBar = bar,
    ).items

    private fun names(items: List<PlannedExercise>, movement: Movement) = items.filter { it.exercise.movement == movement }.map { it.exercise.name }

    private fun everyWeek(check: (split: Split, level: Level, block: Int) -> Unit) =
        Split.programs.forEach { split -> Level.entries.forEach { level -> (0..5).forEach { check(split, level, it) } } }

    @Test
    fun cardioIsDifferentFromTheDayBefore() = everyWeek { split, level, block ->
        split.dayNames.indices.drop(1).forEach { d ->
            assertNotEquals(
                "$split $level block $block day $d",
                names(day(split, d - 1, level, block), Movement.CONDITIONING),
                names(day(split, d, level, block), Movement.CONDITIONING),
            )
        }
    }

    @Test
    fun chestAndShoulderDaysAlwaysHaveAWeightedPress() = everyWeek { split, level, block ->
        if (split != Split.BODY_PART_SPLIT) return@everyWeek
        assertTrue(day(split, 0, level, block).any { it.exercise.movement == Movement.HORIZONTAL_PUSH && it.exercise.rig != null })
        assertTrue(day(split, 3, level, block).any { it.exercise.movement == Movement.VERTICAL_PUSH && it.exercise.rig != null })
    }

    @Test
    fun armsDayDoesNotRepeatTheCurlsFromBackDay() = everyWeek { split, level, block ->
        if (split != Split.BODY_PART_SPLIT) return@everyWeek
        assertNotEquals(names(day(split, 1, level, block), Movement.BICEP).toSet(), names(day(split, 4, level, block), Movement.BICEP).toSet())
    }

    @Test
    fun withoutABarNothingNeedsOneAndNoDayRepeatsAnExercise() = everyWeek { split, level, block ->
        listOf(false, true).forEach { noEquipment ->
            split.dayNames.indices.forEach { d ->
                val items = day(split, d, level, block, noEquipment = noEquipment)
                assertTrue(items.none { it.exercise.prop == "a pull-up bar" })
                assertEquals("$split $level block $block day $d", items.size, items.map { it.exercise.name }.toSet().size)
            }
        }
    }

    @Test
    fun aBarAddsPullUps() {
        assertTrue(names(day(Split.BODY_PART_SPLIT, 1, Level.INTERMEDIATE, bar = true), Movement.VERTICAL_PULL).any { "pull-up" in it || "Chin-up" == it })
    }

    @Test
    fun beginnersNeverGetFewerThanEightReps() = Split.programs.forEach { split ->
        split.dayNames.indices.forEach { d ->
            assertTrue(day(split, d).all { it.exercise.timed || it.reps.first >= 8 })
        }
    }

    /** Main muscles count a full set, helping ones half. About ten a week is the usual aim; beginners need less. */
    @Test
    fun everyBigMuscleGetsWorkEveryWeek() = everyWeek { split, level, block ->
        val sets = mutableMapOf<Muscle, Double>()
        split.dayNames.indices.forEach { d ->
            day(split, d, level, block).forEach { item ->
                val facts = ExerciseFactsLibrary.forExercise(item.exercise.name)!!
                facts.main.forEach { sets.merge(it, item.sets.toDouble(), Double::plus) }
                facts.also.forEach { sets.merge(it, item.sets / 2.0, Double::plus) }
            }
        }
        val least = if (level == Level.BEGINNER) 4.0 else 6.0
        listOf(Muscle.QUADS, Muscle.GLUTES, Muscle.HAMSTRINGS, Muscle.CHEST, Muscle.UPPER_BACK, Muscle.LATS, Muscle.SHOULDERS, Muscle.BICEPS, Muscle.TRICEPS, Muscle.CALVES, Muscle.ABS)
            .forEach { assertTrue("$split $level block $block: $it gets ${sets[it]}", (sets[it] ?: 0.0) >= least) }
    }

    @Test
    fun everyExerciseHasSimilarAlternatives() {
        ExerciseLibrary.all.forEach { exercise ->
            Level.entries.forEach { level ->
                val options = ExerciseLibrary.alternativesFor(exercise, level, equipmentFree = true, pullUpBar = false, taken = emptySet())
                assertTrue("${exercise.name} has no alternative", options.isNotEmpty())
                assertTrue(options.all { (it.movement == exercise.movement || exercise.movement == Movement.VERTICAL_PULL && it.movement == Movement.HORIZONTAL_PULL) && it.equipmentFree && it.prop != "a pull-up bar" })
                assertTrue(exercise !in options)
            }
        }
        val squat = ExerciseLibrary.all.first { it.movement == Movement.SQUAT }
        val all = ExerciseLibrary.alternativesFor(squat, Level.BEGINNER, false, true, emptySet())
        assertTrue(all.first().name !in ExerciseLibrary.alternativesFor(squat, Level.BEGINNER, false, true, setOf(all.first().name)).map { it.name })
        assertTrue(all.first().level == Level.BEGINNER)
    }
}
