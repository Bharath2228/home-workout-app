package com.bharath.homeforge.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bharath.homeforge.data.HomeForgeDatabase
import com.bharath.homeforge.data.LoggedSet
import com.bharath.homeforge.data.Measurement
import com.bharath.homeforge.data.UserPrefs
import com.bharath.homeforge.data.UserPrefsRepository
import com.bharath.homeforge.data.WorkoutSession
import com.bharath.homeforge.data.epochDayOf
import com.bharath.homeforge.data.reviewWeek
import com.bharath.homeforge.domain.WeekReview
import com.bharath.homeforge.domain.WeeklyReview
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** Everything the weekly check-in is worked out from. */
data class CheckInData(
    val sessions: List<WorkoutSession>,
    val sets: List<LoggedSet>,
    val measurements: List<Measurement>,
    val prefs: UserPrefs,
) {
    /** Monday of the first week with a workout. */
    val firstWeek: Long? = sessions.minOfOrNull { it.startedAt }?.let { WeeklyReview.mondayOf(epochDayOf(it)) }

    fun review(weekStart: Long): WeekReview = reviewWeek(weekStart, sessions, sets, measurements, prefs)
}

class CheckInViewModel(app: Application) : AndroidViewModel(app) {

    private val dao = HomeForgeDatabase.get(app).workoutDao()

    /** Null until loaded. */
    val data: StateFlow<CheckInData?> = combine(
        dao.observeSessions(), dao.observeAllSets(), dao.observeMeasurements(), UserPrefsRepository.get(app).userPrefs, ::CheckInData,
    ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}
