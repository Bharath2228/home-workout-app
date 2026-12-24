package com.bharath.homeforge.data

import com.bharath.homeforge.domain.SetResult
import com.bharath.homeforge.domain.Difficulty
import com.bharath.homeforge.domain.ExerciseLibrary

/** What you did in the last sessions of each exercise, newest first, for working out the next weight and reps. */
fun pastResults(sets: List<LoggedSet>): Map<String, List<List<SetResult>>> =
    sets.groupBy { it.exerciseName }.mapValues { (_, exerciseSets) ->
        exerciseSets.groupBy { it.sessionId }.toSortedMap(reverseOrder()).values.take(PAST_SESSIONS).map { session ->
            session.sortedBy { it.setNumber }.map { set ->
                SetResult(set.weightKg, set.reps, Difficulty.entries.find { it.name == set.difficulty })
            }
        }
    }

private const val PAST_SESSIONS = 5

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
