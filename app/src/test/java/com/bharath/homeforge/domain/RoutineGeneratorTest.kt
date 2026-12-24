package com.bharath.homeforge.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RoutineGeneratorTest {

    private val equipment = Equipment.Default

    @Test
    fun everyMovementHasAtLeastTwoExercises() {
        Movement.entries.forEach { movement ->
            assertTrue(movement.name, ExerciseLibrary.forMovement(movement).size >= 2)
        }
    }

    @Test
    fun everyDayHasExercisesAndNoDuplicates() {
        (Split.entries - Split.CUSTOM).forEach { split ->
            split.dayNames.indices.forEach { day ->
                val routine = RoutineGenerator.generate(split, day, equipment)
                assertTrue(routine.items.isNotEmpty())
                val names = routine.items.map { it.exercise.name }
                assertEquals("$split day $day", names.size, names.toSet().size)
            }
        }
    }

    @Test
    fun everyWeightIsLoadableWithOwnedPlates() {
        (Split.entries - Split.CUSTOM).forEach { split ->
            split.dayNames.indices.forEach { day ->
                RoutineGenerator.generate(split, day, equipment).items.forEach { item ->
                    val rig = item.exercise.rig
                    if (rig == null) {
                        assertEquals(null, item.weightKg)
                    } else {
                        val options = LoadCalculator.achievableWeights(equipment, rig)
                        assertTrue(item.exercise.name, options.any { Math.abs(it - item.weightKg!!) < 1e-9 })
                    }
                }
            }
        }
    }

    @Test
    fun everyTrainingDayEndsWithCoreWork() {
        (Split.entries - Split.CUSTOM).forEach { split ->
            split.dayNames.indices.forEach { day ->
                val items = RoutineGenerator.generate(split, day, equipment).items
                assertTrue("$split day $day", items.any { it.exercise.movement == Movement.CORE })
            }
        }
    }

    @Test
    fun coreDayHasSeveralDifferentCoreExercises() {
        val items = RoutineGenerator.generate(Split.CORE_DAY, 0, equipment).items
        assertTrue(items.size >= 5)
        assertTrue(items.all { it.exercise.movement == Movement.CORE })
    }

    @Test
    fun onlyWeightLossPlansEndWithACardioFinisher() {
        fun cardio(split: Split, goal: Goal, level: Level) = RoutineGenerator
            .generate(split, 0, equipment, goal = goal, level = level).items
            .filter { it.exercise.movement == Movement.CONDITIONING }
        Level.entries.forEach { level ->
            val items = cardio(Split.FULL_BODY, Goal.WEIGHT_LOSS, level)
            assertEquals(2, items.map { it.exercise.name }.toSet().size)
            assertTrue(items.all { it.exercise.timed && it.exercise.level.ordinal <= level.ordinal })
        }
        assertTrue(cardio(Split.FULL_BODY, Goal.MUSCLE_GAIN, Level.BEGINNER).isEmpty())
        assertTrue(cardio(Split.CORE_DAY, Goal.WEIGHT_LOSS, Level.BEGINNER).isEmpty())
    }

    @Test
    fun plansUsePlatesForTheMainLiftsWhenYouHaveThem() {
        val main = setOf(Movement.SQUAT, Movement.HINGE, Movement.LUNGE, Movement.HORIZONTAL_PUSH, Movement.VERTICAL_PUSH, Movement.HORIZONTAL_PULL)
        Level.entries.forEach { level ->
            Split.FULL_BODY.dayNames.indices.forEach { day ->
                for (block in 0..5) {
                    RoutineGenerator.generate(Split.FULL_BODY, day, equipment, rotation = block, level = level).items
                        .filter { it.exercise.movement in main }
                        .forEach { assertTrue("${it.exercise.name} $level", it.exercise.rig != null) }
                }
            }
        }
    }

    @Test
    fun swapOffsetChangesExerciseAndWraps() {
        val base = RoutineGenerator.generate(Split.FULL_BODY, 0, equipment)
        val swapped = RoutineGenerator.generate(Split.FULL_BODY, 0, equipment, mapOf(0 to 1))
        assertTrue(base.items[0].exercise != swapped.items[0].exercise)

        val count = ExerciseLibrary.poolFor(base.items[0].exercise.movement, Level.INTERMEDIATE, false).size
        val wrapped = RoutineGenerator.generate(Split.FULL_BODY, 0, equipment, mapOf(0 to count))
        assertEquals(base.items[0].exercise, wrapped.items[0].exercise)
    }

    @Test
    fun swappingNeverRepeatsAnExerciseInTheSameWorkout() {
        Split.programs.forEach { split ->
            split.dayNames.indices.forEach { day ->
                val slots = RoutineGenerator.slots(split, day).indices
                slots.forEach { slot ->
                    (1..8).forEach { offset ->
                        val names = RoutineGenerator.generate(split, day, equipment, mapOf(slot to offset, 1 to 2)).items.map { it.exercise.name }
                        assertEquals("$split $day slot $slot +$offset", names.size, names.toSet().size)
                    }
                }
            }
        }
    }
}
