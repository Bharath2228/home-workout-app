package com.bharath.homeforge.domain

enum class Split(
    val label: String,
    val dayNames: List<String>,
    val tagline: String,
    val bestFor: String,
    val schedule: String,
) {
    FULL_BODY(
        "Full body",
        listOf("Day 1", "Day 2", "Day 3"),
        "Every workout trains your whole body.",
        "Beginners, or anyone who can train 2 to 3 days a week.",
        "3 days a week with a rest day between, such as Monday, Wednesday and Friday.",
    ),
    BODY_PART_SPLIT(
        "Body-part split",
        listOf("Chest", "Back", "Legs", "Shoulders", "Arms", "Core"),
        "One body part gets your full focus each day, six days a week.",
        "Experienced lifters who can train 5 to 6 days a week and recover well.",
        "6 days a week with one rest day. Do not skip your rest day.",
    ),

    /** An optional extra session for a rest day; every other split already ends with core work. */
    CORE_DAY(
        "Core day",
        listOf("Core"),
        "An extra session that only trains your abs.",
        "An optional add-on for a rest day, on top of any plan.",
        "15 to 20 minutes, any time.",
    ),

    /** A workout the user put together. Its name is stored with the session, see [CustomWorkout]. */
    CUSTOM(
        "Your own",
        listOf("Your workout"),
        "A workout you put together yourself.",
        "Anyone who knows what they want to train.",
        "Any time.",
    ),
    ;

    companion object {
        /** The plans a user can follow. The core day is an extra, not a plan. */
        val programs: List<Split> = listOf(FULL_BODY, BODY_PART_SPLIT)
    }
}

data class Slot(
    val movement: Movement,
    val sets: Int,
    val reps: IntRange,
    val pick: Int = 0,
)

data class PlannedExercise(
    val slotIndex: Int,
    val exercise: Exercise,
    val sets: Int,
    val reps: IntRange,
    val weightKg: Double?,
    val restSeconds: Int = 90,
)

data class Routine(
    val split: Split,
    val dayIndex: Int,
    val items: List<PlannedExercise>,
)

object RoutineGenerator {

    fun slots(split: Split, dayIndex: Int): List<Slot> = when (split) {
        Split.FULL_BODY -> when (dayIndex) {
            0 -> listOf(
                Slot(Movement.SQUAT, 3, 8..10),
                Slot(Movement.HORIZONTAL_PUSH, 3, 8..10),
                Slot(Movement.HORIZONTAL_PULL, 3, 8..10),
                Slot(Movement.SHOULDER_ISOLATION, 2, 12..15),
                Slot(Movement.BICEP, 2, 10..12),
                Slot(Movement.CORE, 3, 30..45),
            )
            1 -> listOf(
                Slot(Movement.HINGE, 3, 8..10),
                Slot(Movement.VERTICAL_PUSH, 3, 8..10),
                Slot(Movement.HORIZONTAL_PULL, 3, 8..10, pick = 1),
                Slot(Movement.VERTICAL_PULL, 3, 8..10),
                Slot(Movement.LUNGE, 3, 10..12),
                Slot(Movement.TRICEP, 2, 10..12),
                Slot(Movement.CORE, 3, 10..15, pick = 1),
            )
            else -> listOf(
                Slot(Movement.SQUAT, 3, 10..12, pick = 1),
                Slot(Movement.HORIZONTAL_PUSH, 3, 10..12, pick = 1),
                Slot(Movement.HORIZONTAL_PULL, 3, 10..12, pick = 2),
                Slot(Movement.VERTICAL_PUSH, 2, 10..12, pick = 1),
                Slot(Movement.BICEP, 2, 10..12, pick = 1),
                Slot(Movement.CALF, 3, 12..15),
                Slot(Movement.CORE, 3, 12..15, pick = 2),
            )
        }
        Split.BODY_PART_SPLIT -> when (dayIndex) {
            // Chest. 3 horizontal-push slots (11 sets/week, chest's only weekly exposure in this
            // split) clears the ~10 hard-sets-per-week floor the all-push-muscle PPL layout met
            // by spreading chest across 2 sessions; a 1x/week body-part day has to concentrate it.
            0 -> listOf(
                Slot(Movement.HORIZONTAL_PUSH, 4, 6..8),
                Slot(Movement.HORIZONTAL_PUSH, 4, 8..10, pick = 1),
                Slot(Movement.HORIZONTAL_PUSH, 3, 10..12, pick = 2),
                Slot(Movement.VERTICAL_PUSH, 3, 10..12),
                Slot(Movement.TRICEP, 3, 10..12),
                Slot(Movement.TRICEP, 2, 10..12, pick = 1),
                Slot(Movement.CORE, 3, 12..15, pick = 0),
            )
            // Back. Rows (horizontal pull) and lat work (vertical pull) are different muscles
            // doing different jobs, not duplicate volume — this day was the other one landing
            // under the weekly-volume floor with rows alone, and had no lat-specific work at all.
            1 -> listOf(
                Slot(Movement.HORIZONTAL_PULL, 4, 6..8),
                Slot(Movement.HORIZONTAL_PULL, 4, 8..10, pick = 1),
                Slot(Movement.VERTICAL_PULL, 3, 8..10),
                Slot(Movement.VERTICAL_PULL, 3, 10..12, pick = 1),
                Slot(Movement.HINGE, 3, 8..10),
                Slot(Movement.BICEP, 3, 8..10),
                Slot(Movement.BICEP, 2, 10..12, pick = 1),
                Slot(Movement.CORE, 3, 12..15, pick = 1),
            )
            // Legs
            2 -> listOf(
                Slot(Movement.SQUAT, 4, 6..8),
                Slot(Movement.HINGE, 3, 8..10, pick = 1),
                Slot(Movement.LUNGE, 3, 10..12),
                Slot(Movement.SQUAT, 3, 10..12, pick = 1),
                Slot(Movement.CALF, 4, 12..15),
                Slot(Movement.CORE, 3, 12..15, pick = 2),
            )
            // Shoulders
            3 -> listOf(
                Slot(Movement.VERTICAL_PUSH, 4, 6..8),
                Slot(Movement.VERTICAL_PUSH, 3, 10..12, pick = 1),
                Slot(Movement.SHOULDER_ISOLATION, 3, 12..15),
                Slot(Movement.SHOULDER_ISOLATION, 3, 12..15, pick = 1),
                Slot(Movement.TRICEP, 2, 10..12),
                Slot(Movement.CORE, 3, 12..15, pick = 3),
            )
            // Arms
            4 -> listOf(
                // Different curls and extensions from the ones on back and chest day.
                Slot(Movement.BICEP, 3, 8..10, pick = 2),
                Slot(Movement.BICEP, 3, 10..12, pick = 3),
                Slot(Movement.TRICEP, 3, 8..10, pick = 2),
                Slot(Movement.TRICEP, 3, 10..12, pick = 3),
                Slot(Movement.CORE, 3, 12..15, pick = 4),
            )
            // Core (and calves, which otherwise only show up on leg day)
            else -> listOf(
                Slot(Movement.CORE, 4, 12..15, pick = 5),
                Slot(Movement.CORE, 3, 30..45, pick = 6),
                Slot(Movement.CALF, 3, 12..15, pick = 1),
                Slot(Movement.CORE, 3, 12..15, pick = 7),
                Slot(Movement.CORE, 3, 12..15, pick = 8),
            )
        }
        Split.CUSTOM -> emptyList()
        Split.CORE_DAY -> List(6) { Slot(Movement.CORE, 3, 12..15, pick = it) }
    }

    /** Two short cardio blocks added to the end of every plan day when the goal is weight loss. */
    private fun finisher(dayIndex: Int) = listOf(
        // A different pair from the day before.
        Slot(Movement.CONDITIONING, 3, 30..40, pick = dayIndex * 2),
        Slot(Movement.CONDITIONING, 3, 30..40, pick = dayIndex * 2 + 1),
    )

    /** Beginners start light, and six reps of a light weight does very little. */
    private val BEGINNER_REPS = 8..10

    /**
     * The exercise a slot starts with, or null when every suitable one is already taken. When there are fewer
     * loaded exercises than slots that day, each loaded one keeps a slot and the others fill the rest, so a
     * chest day never ends up with push-ups alone.
     */
    private fun defaultExercise(slot: Slot, ordinal: Int, slots: Int, rotation: Int, defaults: List<Exercise>): Exercise? {
        if (ordinal >= defaults.size) return null
        val loaded = defaults.takeWhile { it.rig != null }
        val unloaded = defaults.drop(loaded.size)
        val split = loaded.isNotEmpty() && loaded.size < slots && unloaded.none { it.rig != null }
        return when {
            !split -> defaults[(slot.pick + rotation) % defaults.size]
            ordinal < loaded.size -> loaded[(ordinal + rotation) % loaded.size]
            else -> unloaded[(ordinal - loaded.size + rotation) % unloaded.size]
        }
    }

    /** A rough length: 45 seconds a set plus its rest, and five minutes to warm up. */
    fun estimatedMinutes(routine: Routine): Int = WorkoutShaper.estimatedMinutes(routine, circuit = false)

    /** [pickOffsets] maps slot index to extra rotation used when the user swaps an exercise. */
    fun generate(
        split: Split,
        dayIndex: Int,
        equipment: Equipment,
        pickOffsets: Map<Int, Int> = emptyMap(),
        rotation: Int = 0,
        goal: Goal = Goal.MUSCLE_GAIN,
        level: Level = Level.INTERMEDIATE,
        noEquipment: Boolean = false,
        pullUpBar: Boolean = true,
    ): Routine {
        val extra = if (goal == Goal.WEIGHT_LOSS && split in Split.programs) finisher(dayIndex) else emptyList()
        val slots = slots(split, dayIndex) + extra
        val defaultPicks = slots.mapIndexed { index, slot ->
            val count = slots.count { it.movement == slot.movement }
            val defaults = ExerciseLibrary.defaultsFor(slot.movement, level, noEquipment, count, pullUpBar)
            val ordinal = slots.take(index).count { it.movement == slot.movement }
            defaultExercise(slot, ordinal, count, rotation, defaults)
        }
        val picks = defaultPicks.toMutableList()
        val items = slots.mapIndexedNotNull { index, slot ->
            val default = defaultPicks[index] ?: return@mapIndexedNotNull null
            // A swap goes on to the next exercise this workout doesn't have yet.
            val others = picks.filterIndexed { other, _ -> other != index }.toSet()
            val candidates = ExerciseLibrary.poolFor(slot.movement, level, noEquipment, pullUpBar).filter { it !in others }
            val exercise = candidates[(candidates.indexOf(default) + (pickOffsets[index] ?: 0)) % candidates.size]
            picks[index] = exercise
            // Core slots hold either seconds or reps depending on which exercise lands in them.
            val designed = when {
                exercise.timed && slot.reps.first < 20 -> 30..45
                !exercise.timed && slot.reps.first >= 20 -> 10..15
                level == Level.BEGINNER && !exercise.timed && slot.reps.first < BEGINNER_REPS.first -> BEGINNER_REPS
                else -> slot.reps
            }
            PlannedExercise(
                slotIndex = index,
                exercise = exercise,
                sets = level.setsFor(slot.sets),
                reps = GoalProfile.reps(goal, exercise.movement, designed, exercise.timed),
                weightKg = exercise.rig?.let { LoadCalculator.snap(equipment, it, exercise.startKg * level.startFactor) },
                restSeconds = GoalProfile.restSeconds(goal, exercise.movement),
            )
        }
        return Routine(split, dayIndex, items)
    }
}
