package com.bharath.homeforge.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import com.bharath.homeforge.data.CustomWorkoutRepository
import com.bharath.homeforge.data.UserPrefsRepository
import com.bharath.homeforge.domain.CustomExercise
import com.bharath.homeforge.domain.CustomWorkout
import com.bharath.homeforge.domain.Exercise

/** Edits one of your own workouts. Nothing is stored until [save]. */
class WorkoutEditorViewModel(app: Application, state: SavedStateHandle) : AndroidViewModel(app) {

    private val repo = CustomWorkoutRepository.get(app)
    private val original = state.get<Long>(ARG_ID)?.let { id -> repo.workouts.value.find { it.id == id } }

    val isNew = original == null
    val noEquipment = UserPrefsRepository.get(app).userPrefs.value.noEquipment

    var name by mutableStateOf(original?.name.orEmpty())
    val lines = mutableStateListOf<CustomExercise>().apply { addAll(original?.exercises.orEmpty()) }

    /** The exercise whose numbers are open for editing. */
    var openIndex by mutableStateOf<Int?>(null)

    val hasChanges: Boolean get() = name != original?.name.orEmpty() || lines.toList() != original?.exercises.orEmpty()

    fun add(exercise: Exercise) {
        lines += CustomExercise.from(exercise)
        openIndex = lines.lastIndex
    }

    fun move(index: Int, delta: Int) {
        val target = index + delta
        if (target !in lines.indices) return
        lines.add(target, lines.removeAt(index))
        if (openIndex == index) openIndex = target
    }

    fun remove(index: Int) {
        lines.removeAt(index)
        openIndex = null
    }

    fun save() {
        repo.save(CustomWorkout(original?.id ?: System.currentTimeMillis(), name.trim(), lines.toList()))
    }

    fun delete() {
        original?.let { repo.delete(it.id) }
    }

    companion object {
        const val ARG_ID = "id"
    }
}
