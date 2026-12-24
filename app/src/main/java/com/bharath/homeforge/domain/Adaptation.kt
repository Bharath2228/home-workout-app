package com.bharath.homeforge.domain

enum class Difficulty(val label: String) {
    EASY("Easy"),
    OK("OK"),
    HARD("Hard"),
}

data class SetResult(val weightKg: Double?, val reps: Int, val difficulty: Difficulty? = null)

data class Suggestion(
    val weightKg: Double?,
    val sets: Int,
    val reps: IntRange,
    val reason: String?,
)

/** Rule-based adjustment of the next session from past results. No history means the plain starting plan. */
object Adaptation {

    private const val DELOAD_FACTOR = 0.9

    /** Past these a bodyweight exercise trains patience more than muscle. */
    private const val MOST_SECONDS = 120
    private const val MOST_REPS = 30

    /** [item] with the weight, sets and reps that [history] (most recent first) calls for. */
    fun adapt(item: PlannedExercise, equipment: Equipment, history: List<List<SetResult>>, startFactor: Double): PlannedExercise {
        val next = suggest(equipment, item.exercise, history, item.sets, item.reps, startFactor)
        return item.copy(sets = next.sets, reps = next.reps, weightKg = next.weightKg)
    }

    /** Leaves out the lighter sets before the first one at the top weight: those were warm-ups. */
    fun workingSets(session: List<SetResult>): List<SetResult> {
        val top = session.mapNotNull { it.weightKg }.maxOrNull() ?: return session
        return session.dropWhile { (it.weightKg ?: 0.0) < top }
    }

    /** [history] holds past sessions of this exercise, most recent first. */
    fun suggest(
        equipment: Equipment,
        exercise: Exercise,
        history: List<List<SetResult>>,
        plannedSets: Int,
        reps: IntRange,
        startFactor: Double = 1.0,
    ): Suggestion {
        val rig = exercise.rig
        val startKg = exercise.startKg * startFactor
        if (history.isEmpty()) {
            return Suggestion(rig?.let { LoadCalculator.snap(equipment, it, startKg) }, plannedSets, reps, null)
        }
        val sessions = history.map(::workingSets)
        val last = sessions.first()
        if (rig == null) return bodyweight(exercise, last, plannedSets, reps)

        val lastWeight = last.mapNotNull { it.weightKg }.maxOrNull()
            ?: return Suggestion(LoadCalculator.snap(equipment, rig, startKg), plannedSets, reps, null)
        // Equipment may have changed since last time, so start from the nearest weight you can still build.
        val base = LoadCalculator.snap(equipment, rig, lastWeight)

        if (hitAll(last, plannedSets, reps)) {
            if (feltHard(last)) {
                return Suggestion(base, plannedSets, reps, "Hit the reps but it felt hard: holding the weight.")
            }
            val up = LoadCalculator.nextUp(equipment, rig, base)
                ?: return Suggestion(
                    base,
                    minOf(maxOf(last.size, plannedSets) + 1, plannedSets + 2),
                    reps,
                    "Heaviest load reached: added a set.",
                )
            val wellAbove = last.all { it.reps >= reps.last + 2 } || feltEasy(last)
            val bigJump = if (wellAbove) LoadCalculator.nextUp(equipment, rig, up) else null
            return if (bigJump != null) {
                Suggestion(bigJump, plannedSets, reps, "Reps were well above target: bigger jump.")
            } else {
                Suggestion(up, plannedSets, reps, "All reps hit last time: weight up.")
            }
        }

        // A short version has fewer sets. That is a reason to hold the weight, not a missed target.
        val failedStreak = sessions
            .takeWhile { topWeight(equipment, rig, it) == base }
            .takeWhile { session -> session.any { it.reps < reps.last } }
            .size

        return when {
            failedStreak >= 3 -> {
                val target = LoadCalculator.snap(equipment, rig, base * DELOAD_FACTOR)
                val lighter = if (target < base) target else LoadCalculator.nextDown(equipment, rig, base) ?: base
                Suggestion(lighter, plannedSets, reps, "No progress for 3 sessions: deloading about 10% to rebuild.")
            }
            failedStreak >= 2 && last.any { it.reps < reps.first } ->
                Suggestion(
                    LoadCalculator.nextDown(equipment, rig, base) ?: base,
                    plannedSets,
                    reps,
                    "Missed the rep range twice: one step lighter.",
                )
            failedStreak == 0 -> Suggestion(base, plannedSets, reps, "Same weight: do all $plannedSets sets at ${reps.last} reps to go up.")
            else -> Suggestion(base, plannedSets, reps, "Same weight: hit ${reps.last} reps on every set to go up.")
        }
    }

    private fun bodyweight(exercise: Exercise, last: List<SetResult>, plannedSets: Int, reps: IntRange): Suggestion {
        val least = last.minOf { it.reps }
        if (least < reps.last) return Suggestion(null, plannedSets, reps, null)
        val most = maxOf(if (exercise.timed) MOST_SECONDS else MOST_REPS, reps.last)
        fun upTo(top: Int) = (reps.first + top - reps.last)..top
        // Holding means staying where you got to, not going back to the first target.
        if (feltHard(last)) return Suggestion(null, plannedSets, upTo(minOf(least, most)), "Hit the reps but it felt hard: holding the target.")
        if (last.size < plannedSets) return Suggestion(null, plannedSets, upTo(minOf(least, most)), "Same target: do all $plannedSets sets to go up.")
        val step = if (exercise.timed) 5 else 2
        val newTop = minOf(least + step, most)
        val unit = if (exercise.timed) "seconds" else "reps"
        return Suggestion(
            null,
            plannedSets,
            upTo(newTop),
            if (newTop > least) {
                "You did at least $least $unit on every set: aim for $newTop."
            } else {
                "You can do $newTop $unit now. Swap to a harder exercise to keep getting stronger."
            },
        )
    }

    private fun hitAll(session: List<SetResult>, plannedSets: Int, reps: IntRange): Boolean =
        session.size >= plannedSets && session.all { it.reps >= reps.last }

    /** More than half of the rated sets were rated hard. Unrated sets don't count either way. */
    private fun feltHard(session: List<SetResult>): Boolean {
        val rated = session.mapNotNull { it.difficulty }
        return rated.isNotEmpty() && rated.count { it == Difficulty.HARD } * 2 > rated.size
    }

    private fun feltEasy(session: List<SetResult>): Boolean {
        val rated = session.mapNotNull { it.difficulty }
        return rated.isNotEmpty() && rated.all { it == Difficulty.EASY }
    }

    private fun topWeight(equipment: Equipment, rig: Rig, session: List<SetResult>): Double? =
        session.mapNotNull { it.weightKg }.maxOrNull()?.let { LoadCalculator.snap(equipment, rig, it) }
}
