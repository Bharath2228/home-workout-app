package com.bharath.homeforge.data

import android.content.Context
import com.bharath.homeforge.domain.MeasurementType

class HealthSync(context: Context, private val dao: WorkoutDao) {

    val manager = HealthConnectManager(context)
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    var enabled: Boolean
        get() = prefs.getBoolean(KEY_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_ENABLED, value).apply()

    var bodyWeightKg: Double?
        get() = prefs.getFloat(KEY_BODY_WEIGHT, 0f).takeIf { it > 0f }?.toDouble()
        set(value) = prefs.edit().putFloat(KEY_BODY_WEIGHT, (value ?: 0.0).toFloat()).apply()

    /** Saves the weight locally, and also writes it to Health Connect when access is granted. Returns true if written there. */
    suspend fun saveBodyWeight(kg: Double): Boolean {
        val now = System.currentTimeMillis()
        dao.insertMeasurement(Measurement(time = now, type = MeasurementType.BODY_WEIGHT.name, value = kg))
        bodyWeightKg = kg
        if (!manager.hasAllPermissions()) return false
        manager.writeWeight(kg, now)
        return true
    }

    /** Writes one saved workout if sync is on and permission is granted. Returns true if written. */
    suspend fun syncSessionIfEnabled(sessionId: Long): Boolean {
        if (!enabled || !manager.hasAllPermissions()) return false
        val session = dao.sessionById(sessionId) ?: return false
        manager.writeSessions(
            listOf(SessionWithSets(session, dao.setsForSession(sessionId), bodyWeightFor(session))),
        )
        return true
    }

    private suspend fun bodyWeightFor(session: WorkoutSession): Double? =
        dao.allMeasurementsOnce().bodyWeightAt(session.endedAt) ?: bodyWeightKg

    /** Removes a mistyped weigh-in everywhere, and goes back to the one before it. */
    suspend fun deleteBodyWeight(weighIn: Measurement) {
        dao.deleteMeasurement(weighIn)
        // With no other weigh-in to go back to, the deleted weight must not live on in calorie estimates.
        if (bodyWeightKg == weighIn.value.toFloat().toDouble()) bodyWeightKg = null
        useLatestBodyWeight()
        if (manager.hasAllPermissions()) manager.deleteWeight(weighIn.time)
    }

    /** After weigh-ins were deleted or restored. Keeps the saved weight if there are none left. */
    suspend fun useLatestBodyWeight() {
        dao.allMeasurementsOnce().bodyWeightAt(Long.MAX_VALUE)?.let { bodyWeightKg = it }
    }

    /** Removes a deleted workout from Health Connect, if access is granted. */
    suspend fun deleteSession(sessionId: Long) {
        if (manager.hasAllPermissions()) manager.deleteSession(sessionId)
    }

    /** Re-sends every saved workout. Safe to repeat: records are keyed by a client id, so no duplicates. */
    suspend fun syncAll(): Int {
        val sessions = dao.allSessions().map { SessionWithSets(it, dao.setsForSession(it.id), bodyWeightFor(it)) }
        manager.writeSessions(sessions)
        return sessions.size
    }

    companion object {
        private const val PREFS = "settings"
        private const val KEY_ENABLED = "hc_sync"
        private const val KEY_BODY_WEIGHT = "body_weight_kg"

        /** The last weight saved in the app, or null if there is none. */
        fun savedBodyWeight(context: Context): Double? =
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getFloat(KEY_BODY_WEIGHT, 0f).takeIf { it > 0f }?.toDouble()
    }
}
