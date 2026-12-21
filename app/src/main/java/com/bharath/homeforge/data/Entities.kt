package com.bharath.homeforge.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "sessions")
data class WorkoutSession(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startedAt: Long,
    val endedAt: Long,
    val splitName: String,
    val dayIndex: Int,
    val warmUpDone: Boolean = false,
    /** The name of a workout the user made. Null for days of a built-in plan. */
    val title: String? = null,
)

@Entity(tableName = "measurements")
data class Measurement(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val time: Long,
    val type: String,
    val value: Double,
)

@Entity(
    tableName = "logged_sets",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutSession::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("sessionId"), Index("exerciseName")],
)
data class LoggedSet(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val exerciseName: String,
    val setNumber: Int,
    val weightKg: Double?,
    val reps: Int,
    val loggedAt: Long,
    /** How hard the set felt: "EASY", "OK" or "HARD" from [com.bharath.homeforge.domain.Difficulty]. Optional. */
    val difficulty: String? = null,
)
