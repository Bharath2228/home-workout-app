package com.bharath.homeforge.domain

enum class Movement(val label: String) {
    SQUAT("Squat"),
    HINGE("Hinge"),
    LUNGE("Lunge"),
    HORIZONTAL_PUSH("Horizontal push"),
    VERTICAL_PUSH("Vertical push"),
    HORIZONTAL_PULL("Horizontal pull"),
    VERTICAL_PULL("Vertical pull"),
    BICEP("Biceps"),
    TRICEP("Triceps"),
    SHOULDER_ISOLATION("Shoulder isolation"),
    CORE("Core"),
    CALF("Calves"),
    CONDITIONING("Cardio"),
}

/**
 * [rig] is null for bodyweight exercises. For DUMBBELL_PAIR, [startKg] is per dumbbell.
 * [timed] exercises are measured in seconds instead of reps.
 * [level] is the lowest level that uses the exercise. [prop] names everyday furniture it needs, if any.
 * [equipmentFree] is true when it needs none of your plates or rods.
 */
data class Exercise(
    val name: String,
    val movement: Movement,
    val rig: Rig?,
    val startKg: Double = 0.0,
    val timed: Boolean = false,
    val level: Level = Level.BEGINNER,
    val prop: String? = null,
    val equipmentFree: Boolean = rig == null,
) {
    /** One leg or arm works at a time, so the target is for each side. */
    val eachSide: Boolean get() = name in ONE_SIDE_AT_A_TIME

    private companion object {
        val ONE_SIDE_AT_A_TIME = setOf(
            "Assisted pistol squat", "Single-leg glute bridge", "Single-leg Romanian deadlift", "Donkey kick",
            "Dumbbell reverse lunge", "Split squat", "Goblet reverse lunge", "Bodyweight reverse lunge", "Step-up",
            "Dumbbell step-up", "Rear-foot elevated split squat", "Jumping lunge", "Lateral lunge", "Archer push-up",
            "One-arm dumbbell row", "Towel curl", "Concentration curl", "Cross-body hammer curl", "Plank shoulder tap",
            "Pike shoulder tap", "Single-arm lateral raise", "Russian twist", "Dead bug", "Side plank", "Bicycle crunch",
            "Bird dog", "Single-leg calf raise",
        )
    }
}

object ExerciseLibrary {

    private val byName by lazy { all.associateBy { it.name } }

    fun find(name: String): Exercise? = byName[name]

    /** What a logged count means for this exercise: "sec" for holds, "reps" for everything else. */
    fun unitFor(name: String): String = if (all.find { it.name == name }?.timed == true) "sec" else "reps"

    /**
     * Total weight moved in a set. The logged weight is for one dumbbell of a pair, and reps are counted for one
     * side when [Exercise.eachSide], so both are doubled where they apply.
     */
    fun liftedKg(name: String, weightKg: Double?, reps: Int): Double {
        if (weightKg == null) return 0.0
        val exercise = all.find { it.name == name } ?: return weightKg * reps
        // The other dumbbell waits while one crosses over.
        val dumbbells = if (exercise.rig == Rig.DUMBBELL_PAIR && name != "Cross-body hammer curl") 2 else 1
        return weightKg * reps * dumbbells * if (exercise.eachSide) 2 else 1
    }

    private const val MIN_POOL = 2
    private const val PULL_UP_BAR = "a pull-up bar"

    private val B = Level.BEGINNER
    private val I = Level.INTERMEDIATE
    private val A = Level.ADVANCED

    val all: List<Exercise> = listOf(
        // Squat
        Exercise("Goblet squat", Movement.SQUAT, Rig.SINGLE_DUMBBELL, 12.0, level = B),
        Exercise("Barbell back squat", Movement.SQUAT, Rig.BARBELL, 30.0, level = I),
        Exercise("Barbell front squat", Movement.SQUAT, Rig.BARBELL, 20.0, level = A),
        Exercise("Dumbbell squat", Movement.SQUAT, Rig.DUMBBELL_PAIR, 8.0, level = B),
        Exercise("Bodyweight squat", Movement.SQUAT, null, level = B),
        Exercise("Wall sit", Movement.SQUAT, null, timed = true, level = B, prop = "a wall"),
        Exercise("Jump squat", Movement.SQUAT, null, level = I),
        Exercise("Assisted pistol squat", Movement.SQUAT, null, level = A, prop = "a sturdy chair or doorframe to hold"),
        Exercise("Dumbbell sumo squat", Movement.SQUAT, Rig.SINGLE_DUMBBELL, 12.0, level = B),

        // Hinge
        Exercise("Romanian deadlift", Movement.HINGE, Rig.BARBELL, 30.0, level = I),
        Exercise("Dumbbell Romanian deadlift", Movement.HINGE, Rig.DUMBBELL_PAIR, 10.0, level = B),
        Exercise("Barbell deadlift", Movement.HINGE, Rig.BARBELL, 40.0, level = I),
        Exercise("Barbell glute bridge", Movement.HINGE, Rig.BARBELL, 30.0, level = B),
        Exercise("Glute bridge", Movement.HINGE, null, level = B),
        Exercise("Good morning", Movement.HINGE, null, level = B),
        Exercise("Single-leg glute bridge", Movement.HINGE, null, level = I),
        Exercise("Single-leg Romanian deadlift", Movement.HINGE, null, level = A),
        Exercise("Dumbbell glute bridge", Movement.HINGE, Rig.SINGLE_DUMBBELL, 12.0, level = B),
        Exercise("Donkey kick", Movement.HINGE, null, level = B),

        // Lunge
        Exercise("Dumbbell reverse lunge", Movement.LUNGE, Rig.DUMBBELL_PAIR, 6.0, level = B),
        Exercise("Split squat", Movement.LUNGE, Rig.DUMBBELL_PAIR, 6.0, level = I, prop = "a sturdy chair"),
        Exercise("Goblet reverse lunge", Movement.LUNGE, Rig.SINGLE_DUMBBELL, 10.0, level = B),
        Exercise("Bodyweight reverse lunge", Movement.LUNGE, null, level = B),
        Exercise("Step-up", Movement.LUNGE, null, level = B, prop = "a sturdy chair or step"),
        Exercise("Rear-foot elevated split squat", Movement.LUNGE, null, level = I, prop = "a sturdy chair"),
        Exercise("Jumping lunge", Movement.LUNGE, null, level = A),
        Exercise("Dumbbell step-up", Movement.LUNGE, Rig.DUMBBELL_PAIR, 5.0, level = I, prop = "a sturdy chair or step"),
        Exercise("Lateral lunge", Movement.LUNGE, null, level = B),

        // Horizontal push
        Exercise("Dumbbell floor press", Movement.HORIZONTAL_PUSH, Rig.DUMBBELL_PAIR, 8.0, level = B),
        Exercise("Barbell floor press", Movement.HORIZONTAL_PUSH, Rig.BARBELL, 25.0, level = I),
        Exercise("Push-up", Movement.HORIZONTAL_PUSH, null, level = B),
        Exercise("Close-grip push-up", Movement.HORIZONTAL_PUSH, null, level = I),
        Exercise("Incline push-up", Movement.HORIZONTAL_PUSH, null, level = B, prop = "a sturdy table or counter"),
        Exercise("Knee push-up", Movement.HORIZONTAL_PUSH, null, level = B),
        Exercise("Diamond push-up", Movement.HORIZONTAL_PUSH, null, level = I),
        Exercise("Decline push-up", Movement.HORIZONTAL_PUSH, null, level = A, prop = "a sturdy chair"),
        Exercise("Archer push-up", Movement.HORIZONTAL_PUSH, null, level = A),

        // Vertical push
        Exercise("Barbell overhead press", Movement.VERTICAL_PUSH, Rig.BARBELL, 20.0, level = I),
        Exercise("Dumbbell shoulder press", Movement.VERTICAL_PUSH, Rig.DUMBBELL_PAIR, 6.0, level = B),
        Exercise("Pike push-up", Movement.VERTICAL_PUSH, null, level = I),
        Exercise("Hands-elevated pike push-up", Movement.VERTICAL_PUSH, null, level = B, prop = "a sturdy chair"),
        Exercise("Pike hold", Movement.VERTICAL_PUSH, null, timed = true, level = B),
        Exercise("Feet-elevated pike push-up", Movement.VERTICAL_PUSH, null, level = A, prop = "a sturdy chair"),
        Exercise("Arnold press", Movement.VERTICAL_PUSH, Rig.DUMBBELL_PAIR, 5.0, level = I),

        // Horizontal pull
        Exercise("Barbell bent-over row", Movement.HORIZONTAL_PULL, Rig.BARBELL, 30.0, level = I),
        Exercise("One-arm dumbbell row", Movement.HORIZONTAL_PULL, Rig.SINGLE_DUMBBELL, 12.0, level = B, prop = "a sturdy chair"),
        Exercise("Dumbbell bent-over row", Movement.HORIZONTAL_PULL, Rig.DUMBBELL_PAIR, 8.0, level = B),
        Exercise("Superman", Movement.HORIZONTAL_PULL, null, level = B),
        Exercise("Reverse snow angel", Movement.HORIZONTAL_PULL, null, level = B),
        Exercise("Table inverted row", Movement.HORIZONTAL_PULL, null, level = I, prop = "a very sturdy table"),
        Exercise("Feet-elevated inverted row", Movement.HORIZONTAL_PULL, null, level = A, prop = "a very sturdy table and a chair"),
        Exercise("Prone Y raise", Movement.HORIZONTAL_PULL, null, level = B),

        // Vertical pull (lats). Real vertical pulling needs an overhead bar, so the equipment-free
        // beginner steps are holds and partial reps, not full reps — that's a genuine beginner
        // regression (building grip and shoulder-blade control), not padding. The one loadable
        // option that needs no bar at all is the dumbbell pullover.
        Exercise("Dumbbell pullover", Movement.VERTICAL_PULL, Rig.SINGLE_DUMBBELL, 8.0, level = B),
        Exercise("Dead hang", Movement.VERTICAL_PULL, null, timed = true, level = B, prop = PULL_UP_BAR),
        Exercise("Scapular pull-up", Movement.VERTICAL_PULL, null, level = B, prop = PULL_UP_BAR),
        Exercise("Negative pull-up", Movement.VERTICAL_PULL, null, level = I, prop = PULL_UP_BAR),
        Exercise("Chin-up", Movement.VERTICAL_PULL, null, level = I, prop = PULL_UP_BAR),
        Exercise("Pull-up", Movement.VERTICAL_PULL, null, level = A, prop = PULL_UP_BAR),
        Exercise("Wide-grip pull-up", Movement.VERTICAL_PULL, null, level = A, prop = PULL_UP_BAR),
        Exercise("Prone lat pulldown", Movement.VERTICAL_PULL, null, level = B),

        // Biceps
        Exercise("Dumbbell curl", Movement.BICEP, Rig.DUMBBELL_PAIR, 5.0, level = B),
        Exercise("Hammer curl", Movement.BICEP, Rig.DUMBBELL_PAIR, 5.0, level = B),
        Exercise("Barbell curl", Movement.BICEP, Rig.BARBELL, 15.0, level = B),
        Exercise("Towel curl", Movement.BICEP, null, level = B, prop = "a towel"),
        Exercise("Underhand inverted row", Movement.BICEP, null, level = I, prop = "a very sturdy table"),
        Exercise("Concentration curl", Movement.BICEP, Rig.SINGLE_DUMBBELL, 5.0, level = I, prop = "a sturdy chair"),
        Exercise("Cross-body hammer curl", Movement.BICEP, Rig.DUMBBELL_PAIR, 5.0, level = I),
        Exercise("Zottman curl", Movement.BICEP, Rig.DUMBBELL_PAIR, 4.0, level = A),
        Exercise("Reverse curl", Movement.BICEP, Rig.BARBELL, 10.0, level = I),

        // Triceps
        Exercise("Overhead triceps extension", Movement.TRICEP, Rig.SINGLE_DUMBBELL, 8.0, level = B),
        Exercise("Close-grip floor press", Movement.TRICEP, Rig.BARBELL, 20.0, level = I),
        Exercise("Triceps kickback", Movement.TRICEP, Rig.DUMBBELL_PAIR, 3.0, level = B),
        Exercise("Chair dip", Movement.TRICEP, null, level = B, prop = "a sturdy chair"),
        Exercise("Close-grip incline push-up", Movement.TRICEP, null, level = B, prop = "a sturdy table or counter"),
        Exercise("Table triceps extension", Movement.TRICEP, null, level = I, prop = "a very sturdy table"),
        Exercise("Feet-elevated chair dip", Movement.TRICEP, null, level = A, prop = "two sturdy chairs"),
        Exercise("Lying triceps extension", Movement.TRICEP, Rig.DUMBBELL_PAIR, 4.0, level = I),

        // Shoulder isolation
        Exercise("Lateral raise", Movement.SHOULDER_ISOLATION, Rig.DUMBBELL_PAIR, 3.0, level = B),
        Exercise("Rear delt fly", Movement.SHOULDER_ISOLATION, Rig.DUMBBELL_PAIR, 3.0, level = B),
        Exercise("Front raise", Movement.SHOULDER_ISOLATION, Rig.DUMBBELL_PAIR, 3.0, level = B),
        Exercise("Plank shoulder tap", Movement.SHOULDER_ISOLATION, null, level = B),
        Exercise("Arm circles", Movement.SHOULDER_ISOLATION, null, level = B),
        Exercise("Pike shoulder tap", Movement.SHOULDER_ISOLATION, null, level = I),
        Exercise("Single-arm lateral raise", Movement.SHOULDER_ISOLATION, Rig.SINGLE_DUMBBELL, 3.0, level = I),
        Exercise("Wall handstand hold", Movement.SHOULDER_ISOLATION, null, timed = true, level = A, prop = "a wall"),
        Exercise("Barbell upright row", Movement.SHOULDER_ISOLATION, Rig.BARBELL, 10.0, level = I),
        Exercise("Dumbbell shrug", Movement.SHOULDER_ISOLATION, Rig.DUMBBELL_PAIR, 10.0, level = I),

        // Core
        Exercise("Plank", Movement.CORE, null, timed = true, level = B),
        Exercise("Russian twist", Movement.CORE, Rig.SINGLE_DUMBBELL, 5.0, level = I),
        Exercise("Dead bug", Movement.CORE, null, level = B),
        Exercise("Side plank", Movement.CORE, null, timed = true, level = B),
        Exercise("Leg raise", Movement.CORE, null, level = I),
        Exercise("Bicycle crunch", Movement.CORE, null, level = B),
        Exercise("Weighted crunch", Movement.CORE, Rig.SINGLE_DUMBBELL, 5.0, level = I),
        Exercise("Barbell rollout", Movement.CORE, null, level = A, equipmentFree = false),
        Exercise("Mountain climber", Movement.CORE, null, timed = true, level = B),
        Exercise("Crunch", Movement.CORE, null, level = B),
        Exercise("Bird dog", Movement.CORE, null, level = B),
        Exercise("Flutter kicks", Movement.CORE, null, timed = true, level = I),
        Exercise("V-up", Movement.CORE, null, level = A),
        Exercise("Hollow hold", Movement.CORE, null, timed = true, level = A),
        Exercise("Reverse crunch", Movement.CORE, null, level = B),
        Exercise("Bear hold", Movement.CORE, null, timed = true, level = I),

        // Calves
        Exercise("Dumbbell calf raise", Movement.CALF, Rig.DUMBBELL_PAIR, 8.0, level = B),
        Exercise("Bodyweight calf raise", Movement.CALF, null, level = B),
        Exercise("Barbell calf raise", Movement.CALF, Rig.BARBELL, 20.0, level = B),
        Exercise("Single-leg calf raise", Movement.CALF, null, level = I),
        Exercise("Seated calf raise", Movement.CALF, null, level = I, prop = "a sturdy chair"),
        Exercise("Pogo hop", Movement.CALF, null, timed = true, level = A),

        // Conditioning: the cardio finisher. The beginner moves are all low impact, with no jumping.
        Exercise("Step jack", Movement.CONDITIONING, null, timed = true, level = B),
        Exercise("Shadow boxing", Movement.CONDITIONING, null, timed = true, level = B),
        Exercise("Marching knee drive", Movement.CONDITIONING, null, timed = true, level = B),
        Exercise("Jumping jack", Movement.CONDITIONING, null, timed = true, level = I),
        Exercise("Skater hop", Movement.CONDITIONING, null, timed = true, level = I),
        Exercise("Squat thrust", Movement.CONDITIONING, null, timed = true, level = I),
        Exercise("Burpee", Movement.CONDITIONING, null, timed = true, level = A),
        Exercise("High knees", Movement.CONDITIONING, null, timed = true, level = A),
        Exercise("Inchworm", Movement.CONDITIONING, null, timed = true, level = B),
        Exercise("Butt kicks", Movement.CONDITIONING, null, timed = true, level = I),
    )

    fun forMovement(movement: Movement): List<Exercise> = all.filter { it.movement == movement }

    /**
     * The exercises a plan with [slots] places for [movement] should choose from by default. With plates to use,
     * that is the loaded ones: they can keep getting heavier. Core stays mixed, and past beginner level
     * pull-ups beat the only loaded lat exercise. Where there are too few loaded ones they come first. Swapping still reaches everything in [poolFor].
     */
    fun defaultsFor(movement: Movement, level: Level, equipmentFree: Boolean, slots: Int, pullUpBar: Boolean = true): List<Exercise> {
        val pool = poolFor(movement, level, equipmentFree, pullUpBar)
        val mixed = movement == Movement.CORE || (movement == Movement.VERTICAL_PULL && level != Level.BEGINNER)
        val loaded = pool.filter { it.rig != null }
        return if (mixed || loaded.isEmpty()) pool else if (loaded.size >= slots) loaded else loaded + (pool - loaded.toSet())
    }

    /**
     * Exercises for [movement] that suit [level], best match first: your own level, then easier ones.
     * Harder exercises are only added if there would otherwise be fewer than two to rotate through.
     * With [equipmentFree], only exercises that need none of your plates or rods are used, and without a
     * [pullUpBar] none that need one.
     */
    fun poolFor(movement: Movement, level: Level, equipmentFree: Boolean, pullUpBar: Boolean = true): List<Exercise> {
        val candidates = all.filter {
            it.movement == movement && (!equipmentFree || it.equipmentFree) && (pullUpBar || it.prop != PULL_UP_BAR)
        }
        val suitable = candidates.filter { it.level.ordinal <= level.ordinal }.sortedByDescending { it.level.ordinal }
        if (suitable.size >= MIN_POOL) return suitable
        val harder = candidates.filter { it.level.ordinal > level.ordinal }.sortedBy { it.level.ordinal }
        return suitable + harder.take(MIN_POOL - suitable.size)
    }

    /**
     * What to do instead of [exercise] when it doesn't work out today: the same movement, so the same muscles.
     * Those that suit [level] come first, harder ones last. [taken] are already in the workout.
     * There are few lat exercises without a bar, so rows, which also train the lats, step in when none is left.
     */
    fun alternativesFor(
        exercise: Exercise,
        level: Level,
        equipmentFree: Boolean,
        pullUpBar: Boolean,
        taken: Set<String>,
    ): List<Exercise> {
        fun options(movement: Movement) = all.filter {
            it.movement == movement && it.name != exercise.name && it.name !in taken &&
                (!equipmentFree || it.equipmentFree) && (pullUpBar || it.prop != PULL_UP_BAR)
        }
        val similar = options(exercise.movement).ifEmpty {
            if (exercise.movement == Movement.VERTICAL_PULL) options(Movement.HORIZONTAL_PULL) else emptyList()
        }
        val (suitable, harder) = similar.partition { it.level.ordinal <= level.ordinal }
        return suitable.sortedByDescending { it.level.ordinal } + harder.sortedBy { it.level.ordinal }
    }
}
