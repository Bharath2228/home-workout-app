package com.bharath.homeforge.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Builds every plan the settings allow and checks each one makes sense. */
class EveryPlanTest {

    private val noPlates = Equipment(Equipment.Default.plates.map { it.copy(count = 0) })
    private val switches = listOf(false, true)

    @Test
    fun everyPlanIsUsable() {
        val problems = sortedSetOf<String>()
        var plans = 0
        for (split in Split.entries.filter { it != Split.CUSTOM }) for (day in split.dayNames.indices) for (goal in Goal.entries)
            for (level in Level.entries) for (none in switches) for (bar in switches) for (rotation in 0..5)
                for (equipment in listOf(Equipment.Default, noPlates)) {
                    val routine = RoutineGenerator.generate(split, day, equipment, emptyMap(), rotation, goal, level, none, bar)
                    val label = "$split day $day $goal $level noEquipment=$none bar=$bar"
                    val names = routine.items.map { it.exercise.name }
                    if (names.isEmpty()) problems += "$label: empty"
                    if (names.size != names.toSet().size) problems += "$label: repeats an exercise"
                    routine.items.forEach { item ->
                        val name = "$label ${item.exercise.name}"
                        if (none && !item.exercise.equipmentFree) problems += "$name: needs equipment"
                        if (!bar && item.exercise.prop == "a pull-up bar") problems += "$name: needs a bar"
                        if (item.sets !in 2..5) problems += "$name: ${item.sets} sets"
                        if (item.exercise.timed && item.reps.first < 15) problems += "$name: ${item.reps} seconds"
                        if (!item.exercise.timed && item.reps.last > 25) problems += "$name: ${item.reps} reps"
                        if (item.reps.isEmpty()) problems += "$name: no reps"
                        val rig = item.exercise.rig
                        if (rig != null && item.weightKg !in LoadCalculator.achievableWeights(equipment, rig)) problems += "$name: can't build ${item.weightKg}"
                        if (rig == null && item.weightKg != null) problems += "$name: weight on a bodyweight exercise"
                    }
                    for (minutes in WorkoutShaper.SHORT_MINUTES + null) for (circuit in switches) {
                        plans++
                        val shaped = WorkoutShaper.shape(routine, minutes, circuit)
                        if (shaped.items.isEmpty()) problems += "$label $minutes min: empty"
                        if (minutes != null && WorkoutShaper.estimatedMinutes(shaped, circuit) > minutes) problems += "$label: over $minutes min"
                        if (shaped.items.map { it.slotIndex } != shaped.items.map { it.slotIndex }.sorted()) problems += "$label: order changed"
                    }
                }
        println("EveryPlanTest checked $plans plans")
        assertTrue("${problems.size} problems:\n" + problems.take(40).joinToString("\n"), problems.isEmpty())
    }

    /** Two years of hitting, missing and shortening workouts must never give a weight or target that makes no sense. */
    @Test
    fun longTrainingStaysSensible() {
        val random = kotlin.random.Random(7)
        ExerciseLibrary.all.forEach { exercise ->
            repeat(5) {
                var history = listOf<List<SetResult>>()
                val reps = if (exercise.timed) 30..45 else 8..12
                repeat(200) {
                    val next = Adaptation.suggest(Equipment.Default, exercise, history, 3, reps)
                    val rig = exercise.rig
                    assertEquals(exercise.name, rig == null, next.weightKg == null)
                    if (rig != null) assertTrue(exercise.name, next.weightKg in LoadCalculator.achievableWeights(Equipment.Default, rig))
                    assertTrue("${exercise.name} ${next.reps}", next.reps.first >= reps.first && next.reps.last in reps.last..120)
                    assertTrue("${exercise.name} ${next.sets}", next.sets in 3..5)
                    val sets = if (random.nextInt(4) == 0) 2 else next.sets
                    val session = List(sets) { SetResult(next.weightKg, (next.reps.last + random.nextInt(-5, 4)).coerceAtLeast(1), Difficulty.entries.randomOrNull(random)) }
                    history = (listOf(session) + history).take(5)
                }
            }
        }
    }

    /** Meeting every target must keep moving the weight up until the heaviest one you can build. */
    @Test
    fun hittingEveryTargetAlwaysReachesTheHeaviestLoad() {
        ExerciseLibrary.all.filter { it.rig != null }.forEach { exercise ->
            var weight = Adaptation.suggest(Equipment.Default, exercise, emptyList(), 3, 8..12).weightKg!!
            val all = LoadCalculator.achievableWeights(Equipment.Default, exercise.rig!!)
            repeat(all.size) {
                weight = Adaptation.suggest(Equipment.Default, exercise, listOf(List(3) { SetResult(weight, 12) }), 3, 8..12).weightKg!!
            }
            assertEquals(exercise.name, all.last(), weight, 1e-9)
        }
    }
}
