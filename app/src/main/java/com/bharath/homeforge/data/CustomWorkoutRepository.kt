package com.bharath.homeforge.data

import android.content.Context
import com.bharath.homeforge.domain.CustomExercise
import com.bharath.homeforge.domain.CustomWorkout
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

object CustomWorkoutCodec {

    fun encode(workouts: List<CustomWorkout>): JSONArray = JSONArray().apply {
        workouts.forEach { workout ->
            val lines = JSONArray()
            workout.exercises.forEach {
                lines.put(JSONObject().put("name", it.name).put("sets", it.sets).put("first", it.first).put("last", it.last))
            }
            put(JSONObject().put("id", workout.id).put("name", workout.name).put("exercises", lines))
        }
    }

    fun decode(array: JSONArray): List<CustomWorkout> = array.objects().map { workout ->
        CustomWorkout(
            id = workout.getLong("id"),
            name = workout.getString("name"),
            exercises = workout.getJSONArray("exercises").objects().map {
                CustomExercise(it.getString("name"), it.getInt("sets"), it.getInt("first"), it.getInt("last"))
            },
        )
    }

    private fun JSONArray.objects(): List<JSONObject> = (0 until length()).map { getJSONObject(it) }
}

/** The workouts you built yourself. */
class CustomWorkoutRepository private constructor(context: Context) {

    private val store = context.getSharedPreferences("custom_workouts", Context.MODE_PRIVATE)
    private val state = MutableStateFlow(load())

    val workouts: StateFlow<List<CustomWorkout>> = state.asStateFlow()

    /** Adds [workout], or replaces the one with the same id. */
    fun save(workout: CustomWorkout) {
        val current = state.value
        replaceAll(if (current.any { it.id == workout.id }) current.map { if (it.id == workout.id) workout else it } else current + workout)
    }

    fun delete(id: Long) = replaceAll(state.value.filter { it.id != id })

    fun replaceAll(workouts: List<CustomWorkout>) {
        state.value = workouts
        store.edit().putString(KEY, CustomWorkoutCodec.encode(workouts).toString()).apply()
    }

    private fun load(): List<CustomWorkout> {
        val text = store.getString(KEY, null) ?: return emptyList()
        return runCatching { CustomWorkoutCodec.decode(JSONArray(text)) }.getOrDefault(emptyList())
    }

    companion object {
        private const val KEY = "workouts"

        @Volatile
        private var instance: CustomWorkoutRepository? = null

        fun get(context: Context): CustomWorkoutRepository =
            instance ?: synchronized(this) {
                instance ?: CustomWorkoutRepository(context.applicationContext).also { instance = it }
            }
    }
}
