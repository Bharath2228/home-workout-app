package com.bharath.homeforge.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WeeklyReviewTest {

    private val monday = LocalDate.of(2026, 12, 14).toEpochDay()
    private val sunday = monday + 6

    private fun workout(day: Long, kg: Double, reps: Int = 10) =
        ReviewWorkout(day, 40, List(3) { Effort("Barbell curl", kg, reps) })

    private fun review(
        workouts: List<ReviewWorkout>,
        weighIns: List<WeightPoint> = emptyList(),
        today: Long = sunday + 1,
        planStart: Long = 0,
        target: Double? = null,
    ) = WeeklyReview.build(monday, today, workouts, weighIns, setOf(1, 3, 5), planStart, target)

    @Test
    fun mondayOfEveryDayInTheWeekIsThatMonday() {
        (monday..sunday).forEach { assertEquals(monday, WeeklyReview.mondayOf(it)) }
        assertEquals(monday - 7, WeeklyReview.mondayOf(monday - 1))
    }

    @Test
    fun countsOnlyThisWeek() {
        val result = review(listOf(workout(monday - 1, 20.0), workout(monday, 20.0), workout(sunday, 20.0), workout(sunday + 1, 20.0)))
        assertEquals(2, result.workouts)
        assertEquals(3, result.planned)
        assertEquals(80, result.minutes)
        assertEquals(6, result.sets)
        assertEquals(1200.0, result.volumeKg, 1e-9)
        assertEquals(600.0, result.previousVolumeKg!!, 1e-9)
        assertTrue(result.suggestion, "missed 1 of 3" in result.suggestion)
    }

    @Test
    fun daysBeforeThePlanStartedArentMissed() {
        assertEquals(1, review(listOf(workout(monday + 4, 20.0)), planStart = monday + 3).planned)
    }

    @Test
    fun coreDaysDontCountAsWorkouts() {
        assertEquals(1, review(listOf(workout(monday, 20.0), workout(monday + 1, 20.0).copy(extra = true))).workouts)
    }

    @Test
    fun recordsNeedAnEarlierWorkoutToBeat() {
        assertTrue(review(listOf(workout(monday, 20.0))).records.isEmpty())
        assertTrue(review(listOf(workout(monday - 7, 20.0), workout(monday, 20.0))).records.isEmpty())
        val records = review(listOf(workout(monday - 7, 20.0), workout(monday, 22.0), workout(monday + 2, 24.0))).records
        assertEquals(listOf(Effort("Barbell curl", 24.0, 10)), records)
    }

    @Test
    fun weightComparesWeeklyAverages() {
        val points = listOf(WeightPoint(monday - 3, 85.0), WeightPoint(monday - 2, 84.0), WeightPoint(monday, 84.2), WeightPoint(monday + 3, 83.8))
        val result = review(listOf(workout(monday, 20.0)), points)
        assertEquals(84.0, result.averageWeightKg!!, 1e-9)
        assertEquals(-0.5, result.weightChangeKg!!, 1e-9)
        assertNull(review(emptyList(), points.takeLast(2)).weightChangeKg)
    }

    @Test
    fun suggestionFitsTheWeek() {
        val full = listOf(monday, monday + 2, monday + 4).map { workout(it, 20.0) }
        assertTrue("15 minute" in review(emptyList()).suggestion)
        assertTrue("Weigh in" in review(full, target = 75.0).suggestion)
        val steady = listOf(WeightPoint(monday - 2, 85.0), WeightPoint(monday + 2, 85.0))
        assertTrue("held steady" in review(full, steady, target = 75.0).suggestion)
        val fast = listOf(WeightPoint(monday - 2, 85.0), WeightPoint(monday + 2, 83.5))
        assertTrue("over 1%" in review(full, fast, target = 75.0).suggestion)
        assertTrue("2 to go" in review(full.take(1), today = monday + 1).suggestion)
        assertTrue("Good week" in review(full).suggestion)
    }
}
