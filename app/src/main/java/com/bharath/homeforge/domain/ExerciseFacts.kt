package com.bharath.homeforge.domain

enum class Muscle(val label: String) {
    QUADS("Quads"),
    HAMSTRINGS("Hamstrings"),
    GLUTES("Glutes"),
    INNER_THIGHS("Inner thighs"),
    CALVES("Calves"),
    CHEST("Chest"),
    UPPER_BACK("Upper back"),
    LATS("Lats"),
    TRAPS("Upper traps"),
    LOWER_BACK("Lower back"),
    SHOULDERS("Shoulders"),
    BICEPS("Biceps"),
    TRICEPS("Triceps"),
    FOREARMS("Forearms"),
    ABS("Abs"),
    OBLIQUES("Side abs"),
    HIP_FLEXORS("Hip flexors"),
}

/**
 * How hard an exercise is, in MET (1 MET is sitting still). The values come from the 2024 Adult Compendium of
 * Physical Activities, https://pacompendium.com/conditioning-exercise/, using the closest activity it lists.
 * They describe the exercise with its normal rests, not only the seconds spent moving.
 */
enum class Intensity(val met: Double) {
    /** 02024: crunches and planks, light effort. */
    LIGHT(2.8),

    /** 02054: weight training, 8 to 15 reps. */
    LIFTING(3.5),

    /** 02022: push-ups, pull-ups and lunges, moderate effort. */
    BODYWEIGHT(3.8),

    /** 02052: weighted squats and deadlifts. Also 02035: moderate circuit training, used for low-impact cardio. */
    HEAVY(5.0),

    /** 02057: bodyweight exercises, high intensity. */
    JUMPING(6.5),

    /** 02020: jumping jacks and burpees, vigorous effort. */
    CARDIO(7.5),
}

data class ExerciseFacts(
    val intensity: Intensity,
    val main: List<Muscle>,
    val also: List<Muscle>,
)

object ExerciseFactsLibrary {

    fun forExercise(name: String): ExerciseFacts? = facts[name]

    private fun facts(intensity: Intensity, main: List<Muscle>, also: List<Muscle> = emptyList()) = ExerciseFacts(intensity, main, also)

    private val facts: Map<String, ExerciseFacts> = with(Muscle.entries.associateBy { it.name }) {
        fun m(text: String) = text.split(" ").filter { it.isNotEmpty() }.map { getValue(it) }
        fun f(intensity: Intensity, main: String, also: String = "") = facts(intensity, m(main), m(also))
        val light = Intensity.LIGHT
        val lift = Intensity.LIFTING
        val body = Intensity.BODYWEIGHT
        val heavy = Intensity.HEAVY
        val jump = Intensity.JUMPING
        val cardio = Intensity.CARDIO
        mapOf(
            "March or jog in place" to f(heavy, "HIP_FLEXORS CALVES", "QUADS"),
            "Leg swings" to f(light, "HIP_FLEXORS HAMSTRINGS", "GLUTES"),
            "Hip circles" to f(light, "GLUTES HIP_FLEXORS", "LOWER_BACK"),
            "Cat-cow" to f(light, "LOWER_BACK", "ABS UPPER_BACK"),
            "Shoulder rolls" to f(light, "TRAPS", "SHOULDERS"),

            "Goblet squat" to f(heavy, "QUADS GLUTES", "ABS UPPER_BACK"),
            "Barbell back squat" to f(heavy, "QUADS GLUTES", "HAMSTRINGS LOWER_BACK ABS"),
            "Barbell front squat" to f(heavy, "QUADS GLUTES", "UPPER_BACK ABS"),
            "Dumbbell squat" to f(heavy, "QUADS GLUTES", "HAMSTRINGS FOREARMS"),
            "Dumbbell sumo squat" to f(heavy, "GLUTES INNER_THIGHS QUADS", "HAMSTRINGS FOREARMS"),
            "Bodyweight squat" to f(body, "QUADS GLUTES", "HAMSTRINGS"),
            "Wall sit" to f(light, "QUADS", "GLUTES"),
            "Jump squat" to f(jump, "QUADS GLUTES", "CALVES HAMSTRINGS"),
            "Assisted pistol squat" to f(body, "QUADS GLUTES", "HAMSTRINGS ABS"),

            "Romanian deadlift" to f(heavy, "HAMSTRINGS GLUTES", "LOWER_BACK FOREARMS"),
            "Dumbbell Romanian deadlift" to f(heavy, "HAMSTRINGS GLUTES", "LOWER_BACK FOREARMS"),
            "Barbell deadlift" to f(heavy, "GLUTES HAMSTRINGS LOWER_BACK", "QUADS TRAPS FOREARMS"),
            "Barbell glute bridge" to f(lift, "GLUTES", "HAMSTRINGS"),
            "Dumbbell glute bridge" to f(lift, "GLUTES", "HAMSTRINGS"),
            "Glute bridge" to f(light, "GLUTES", "HAMSTRINGS"),
            "Good morning" to f(light, "HAMSTRINGS GLUTES", "LOWER_BACK"),
            "Single-leg glute bridge" to f(body, "GLUTES", "HAMSTRINGS ABS"),
            "Single-leg Romanian deadlift" to f(body, "HAMSTRINGS GLUTES", "LOWER_BACK ABS"),
            "Donkey kick" to f(light, "GLUTES", "HAMSTRINGS ABS"),

            "Dumbbell reverse lunge" to f(heavy, "QUADS GLUTES", "HAMSTRINGS FOREARMS"),
            "Split squat" to f(heavy, "QUADS GLUTES", "HAMSTRINGS FOREARMS"),
            "Goblet reverse lunge" to f(heavy, "QUADS GLUTES", "HAMSTRINGS ABS"),
            "Bodyweight reverse lunge" to f(body, "QUADS GLUTES", "HAMSTRINGS"),
            "Step-up" to f(body, "QUADS GLUTES", "HAMSTRINGS CALVES"),
            "Dumbbell step-up" to f(heavy, "QUADS GLUTES", "HAMSTRINGS CALVES FOREARMS"),
            "Lateral lunge" to f(body, "QUADS GLUTES INNER_THIGHS", "HAMSTRINGS"),
            "Rear-foot elevated split squat" to f(body, "QUADS GLUTES", "HAMSTRINGS"),
            "Jumping lunge" to f(jump, "QUADS GLUTES", "HAMSTRINGS CALVES"),

            "Dumbbell floor press" to f(lift, "CHEST", "TRICEPS SHOULDERS"),
            "Barbell floor press" to f(lift, "CHEST", "TRICEPS SHOULDERS"),
            "Push-up" to f(body, "CHEST", "TRICEPS SHOULDERS ABS"),
            "Close-grip push-up" to f(body, "CHEST TRICEPS", "SHOULDERS ABS"),
            "Incline push-up" to f(body, "CHEST", "TRICEPS SHOULDERS"),
            "Knee push-up" to f(body, "CHEST", "TRICEPS SHOULDERS"),
            "Diamond push-up" to f(body, "TRICEPS CHEST", "SHOULDERS ABS"),
            "Decline push-up" to f(body, "CHEST SHOULDERS", "TRICEPS ABS"),
            "Archer push-up" to f(body, "CHEST", "TRICEPS SHOULDERS ABS"),

            "Barbell overhead press" to f(lift, "SHOULDERS", "TRICEPS TRAPS ABS"),
            "Dumbbell shoulder press" to f(lift, "SHOULDERS", "TRICEPS TRAPS"),
            "Arnold press" to f(lift, "SHOULDERS", "TRICEPS TRAPS"),
            "Pike push-up" to f(body, "SHOULDERS", "TRICEPS CHEST"),
            "Hands-elevated pike push-up" to f(body, "SHOULDERS", "TRICEPS CHEST"),
            "Pike hold" to f(light, "SHOULDERS", "TRICEPS ABS"),
            "Feet-elevated pike push-up" to f(body, "SHOULDERS", "TRICEPS CHEST"),

            "Barbell bent-over row" to f(lift, "UPPER_BACK LATS", "BICEPS LOWER_BACK"),
            "One-arm dumbbell row" to f(lift, "LATS UPPER_BACK", "BICEPS"),
            "Dumbbell bent-over row" to f(lift, "UPPER_BACK LATS", "BICEPS LOWER_BACK"),
            "Superman" to f(light, "LOWER_BACK GLUTES", "HAMSTRINGS UPPER_BACK"),
            "Reverse snow angel" to f(light, "UPPER_BACK", "SHOULDERS LOWER_BACK"),
            "Prone Y raise" to f(light, "UPPER_BACK", "SHOULDERS"),
            "Table inverted row" to f(body, "UPPER_BACK LATS", "BICEPS ABS"),
            "Feet-elevated inverted row" to f(body, "UPPER_BACK LATS", "BICEPS ABS"),

            "Dumbbell pullover" to f(lift, "LATS CHEST", "TRICEPS ABS"),
            "Prone lat pulldown" to f(light, "LATS UPPER_BACK", "SHOULDERS LOWER_BACK"),
            "Dead hang" to f(light, "FOREARMS LATS", "SHOULDERS"),
            "Scapular pull-up" to f(light, "LATS UPPER_BACK", "FOREARMS"),
            "Negative pull-up" to f(body, "LATS", "BICEPS UPPER_BACK FOREARMS"),
            "Chin-up" to f(body, "LATS BICEPS", "UPPER_BACK FOREARMS"),
            "Pull-up" to f(body, "LATS", "BICEPS UPPER_BACK FOREARMS"),
            "Wide-grip pull-up" to f(body, "LATS", "UPPER_BACK BICEPS FOREARMS"),

            "Dumbbell curl" to f(lift, "BICEPS", "FOREARMS"),
            "Hammer curl" to f(lift, "BICEPS FOREARMS"),
            "Barbell curl" to f(lift, "BICEPS", "FOREARMS"),
            "Reverse curl" to f(lift, "FOREARMS BICEPS"),
            "Towel curl" to f(light, "BICEPS", "FOREARMS"),
            "Underhand inverted row" to f(body, "BICEPS UPPER_BACK", "LATS"),
            "Concentration curl" to f(lift, "BICEPS", "FOREARMS"),
            "Cross-body hammer curl" to f(lift, "BICEPS FOREARMS"),
            "Zottman curl" to f(lift, "BICEPS FOREARMS"),

            "Overhead triceps extension" to f(lift, "TRICEPS", "SHOULDERS ABS"),
            "Close-grip floor press" to f(lift, "TRICEPS", "CHEST SHOULDERS"),
            "Triceps kickback" to f(lift, "TRICEPS", "UPPER_BACK"),
            "Lying triceps extension" to f(lift, "TRICEPS"),
            "Chair dip" to f(body, "TRICEPS", "CHEST SHOULDERS"),
            "Close-grip incline push-up" to f(body, "TRICEPS", "CHEST SHOULDERS"),
            "Table triceps extension" to f(body, "TRICEPS", "ABS SHOULDERS"),
            "Feet-elevated chair dip" to f(body, "TRICEPS", "CHEST SHOULDERS"),

            "Lateral raise" to f(lift, "SHOULDERS", "TRAPS"),
            "Rear delt fly" to f(lift, "SHOULDERS UPPER_BACK", "TRAPS"),
            "Front raise" to f(lift, "SHOULDERS", "CHEST"),
            "Barbell upright row" to f(lift, "SHOULDERS TRAPS", "BICEPS"),
            "Dumbbell shrug" to f(lift, "TRAPS", "FOREARMS"),
            "Plank shoulder tap" to f(body, "SHOULDERS ABS", "OBLIQUES CHEST"),
            "Arm circles" to f(light, "SHOULDERS"),
            "Pike shoulder tap" to f(body, "SHOULDERS", "ABS TRICEPS"),
            "Single-arm lateral raise" to f(lift, "SHOULDERS", "TRAPS OBLIQUES"),
            "Wall handstand hold" to f(body, "SHOULDERS", "TRAPS TRICEPS ABS"),

            "Plank" to f(light, "ABS", "OBLIQUES SHOULDERS GLUTES"),
            "Russian twist" to f(light, "OBLIQUES", "ABS HIP_FLEXORS"),
            "Dead bug" to f(light, "ABS", "OBLIQUES HIP_FLEXORS"),
            "Side plank" to f(light, "OBLIQUES", "ABS GLUTES SHOULDERS"),
            "Leg raise" to f(light, "ABS", "HIP_FLEXORS"),
            "Bicycle crunch" to f(light, "ABS OBLIQUES", "HIP_FLEXORS"),
            "Weighted crunch" to f(light, "ABS", "OBLIQUES"),
            "Barbell rollout" to f(body, "ABS", "LATS SHOULDERS"),
            "Mountain climber" to f(cardio, "ABS", "HIP_FLEXORS SHOULDERS QUADS"),
            "Crunch" to f(light, "ABS", "OBLIQUES"),
            "Reverse crunch" to f(light, "ABS", "HIP_FLEXORS"),
            "Bird dog" to f(light, "LOWER_BACK ABS", "GLUTES SHOULDERS"),
            "Bear hold" to f(light, "ABS", "SHOULDERS QUADS"),
            "Flutter kicks" to f(light, "ABS", "HIP_FLEXORS"),
            "V-up" to f(body, "ABS", "HIP_FLEXORS"),
            "Hollow hold" to f(light, "ABS", "HIP_FLEXORS QUADS"),

            "Dumbbell calf raise" to f(lift, "CALVES", "FOREARMS"),
            "Bodyweight calf raise" to f(light, "CALVES"),
            "Barbell calf raise" to f(lift, "CALVES"),
            "Single-leg calf raise" to f(light, "CALVES"),
            "Seated calf raise" to f(light, "CALVES"),
            "Pogo hop" to f(jump, "CALVES", "QUADS"),

            "Step jack" to f(heavy, "SHOULDERS QUADS", "CALVES GLUTES"),
            "Shadow boxing" to f(heavy, "SHOULDERS", "OBLIQUES TRICEPS CALVES"),
            "Marching knee drive" to f(heavy, "HIP_FLEXORS QUADS", "ABS CALVES"),
            "Inchworm" to f(heavy, "ABS SHOULDERS", "HAMSTRINGS CHEST"),
            "Jumping jack" to f(cardio, "CALVES SHOULDERS", "QUADS GLUTES"),
            "Butt kicks" to f(cardio, "HAMSTRINGS CALVES", "QUADS"),
            "Skater hop" to f(cardio, "GLUTES QUADS", "CALVES INNER_THIGHS"),
            "Squat thrust" to f(cardio, "QUADS ABS", "SHOULDERS GLUTES"),
            "Burpee" to f(cardio, "QUADS CHEST", "SHOULDERS TRICEPS ABS GLUTES"),
            "High knees" to f(cardio, "HIP_FLEXORS QUADS", "CALVES ABS"),
        )
    }
}
