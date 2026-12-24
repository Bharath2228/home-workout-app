package com.bharath.homeforge.data

import com.bharath.homeforge.domain.ExerciseLibrary

data class SessionPoint(
    val time: Long,
    val topWeightKg: Double?,
    val totalReps: Int,
    val volumeKg: Double,
)

fun buildHistory(sets: List<LoggedSet>): Map<String, List<SessionPoint>> =
    sets.groupBy { it.exerciseName }.mapValues { (_, exerciseSets) ->
        exerciseSets.groupBy { it.sessionId }.values.map { session ->
            SessionPoint(
                time = session.minOf { it.loggedAt },
                topWeightKg = session.mapNotNull { it.weightKg }.maxOrNull(),
                totalReps = session.sumOf { it.reps },
                volumeKg = session.sumOf { ExerciseLibrary.liftedKg(it.exerciseName, it.weightKg, it.reps) },
            )
        }.sortedBy { it.time }
    }
