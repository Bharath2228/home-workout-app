package com.bharath.homeforge.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WeightTrendTest {

    private fun daily(days: Int, startKg: Double, perDay: Double) =
        (0 until days).map { WeightPoint(100L + it, startKg + perDay * it) }

    @Test
    fun noWeighInsGivesNothing() = assertNull(WeightTrend.summary(emptyList(), 70.0))

    @Test
    fun aFewDaysIsNotEnoughForARate() {
        val s = WeightTrend.summary(daily(4, 80.0, -0.2), 70.0)!!
        assertNull(s.kgPerWeek)
        assertEquals(WeightPace.NOT_ENOUGH_DATA, s.pace)
        assertNull(s.weeksToTarget)
    }

    @Test
    fun steadyLossIsOnTrackAndProjectsAFinish() {
        val s = WeightTrend.summary(daily(15, 80.0, -0.5 / 7), 75.0)!!
        assertEquals(-0.5, s.kgPerWeek!!, 1e-6)
        assertEquals(WeightPace.ON_TRACK, s.pace)
        // Average of the last seven days is about 79.21 kg, so 4.21 kg at 0.5 kg a week.
        assertEquals(9, s.weeksToTarget)
    }

    @Test
    fun losingOverOnePercentAWeekIsTooFast() {
        assertEquals(WeightPace.TOO_FAST, WeightTrend.summary(daily(15, 80.0, -1.4 / 7), 70.0)!!.pace)
    }

    @Test
    fun flatAndRisingWeightHaveNoFinishDate() {
        val flat = WeightTrend.summary(daily(15, 80.0, 0.0), 70.0)!!
        assertEquals(WeightPace.STEADY, flat.pace)
        assertNull(flat.weeksToTarget)
        assertEquals(WeightPace.GAINING, WeightTrend.summary(daily(15, 80.0, 0.1), 70.0)!!.pace)
    }

    @Test
    fun progressIsClamped() {
        assertEquals(0.5f, WeightTrend.progress(80.0, 75.0, 70.0), 1e-6f)
        assertEquals(0f, WeightTrend.progress(80.0, 82.0, 70.0), 0f)
        assertEquals(1f, WeightTrend.progress(80.0, 69.0, 70.0), 0f)
    }

    @Test
    fun healthyMinimumFollowsHeight() = assertEquals(56.7, WeightTrend.healthyMinimumKg(175.0), 0.1)
}
