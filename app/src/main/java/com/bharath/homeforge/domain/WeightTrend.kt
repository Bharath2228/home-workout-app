package com.bharath.homeforge.domain

import kotlin.math.ceil

data class WeightPoint(val epochDay: Long, val kg: Double)

enum class WeightPace { NOT_ENOUGH_DATA, TOO_FAST, ON_TRACK, STEADY, GAINING }

data class WeightSummary(
    /** Average of the last week of weigh-ins, which smooths out daily water swings. */
    val currentKg: Double,
    /** Change per week, negative when losing. Null until there is at least a week of weigh-ins. */
    val kgPerWeek: Double?,
    val pace: WeightPace,
    /** Whole weeks to the target at the current rate. Null without a target or while not losing. */
    val weeksToTarget: Int?,
)

object WeightTrend {

    private const val AVERAGE_DAYS = 7
    private const val RATE_DAYS = 28
    private const val MIN_POINTS = 3
    private const val MIN_SPAN_DAYS = 7
    private const val MAX_WEEKS = 104

    /** Losing more than about 1% of body weight a week tends to cost muscle. */
    private const val MAX_WEEKLY_LOSS = 0.01
    private const val STEADY_KG = 0.1

    const val HEALTHY_BMI_MIN = 18.5

    fun summary(points: List<WeightPoint>, targetKg: Double?): WeightSummary? {
        val sorted = points.sortedBy { it.epochDay }
        val last = sorted.lastOrNull() ?: return null
        val current = sorted.filter { it.epochDay > last.epochDay - AVERAGE_DAYS }.map { it.kg }.average()
        val rate = weeklyRate(sorted.filter { it.epochDay > last.epochDay - RATE_DAYS })
        val pace = when {
            rate == null -> WeightPace.NOT_ENOUGH_DATA
            rate < -current * MAX_WEEKLY_LOSS -> WeightPace.TOO_FAST
            rate < -STEADY_KG -> WeightPace.ON_TRACK
            rate <= STEADY_KG -> WeightPace.STEADY
            else -> WeightPace.GAINING
        }
        val weeks = if (targetKg != null && rate != null && rate < -STEADY_KG && current > targetKg) {
            ceil((current - targetKg) / -rate).toInt().takeIf { it <= MAX_WEEKS }
        } else {
            null
        }
        return WeightSummary(current, rate, pace, weeks)
    }

    /** How far from [startKg] to [targetKg] the current weight is, from 0 to 1. */
    fun progress(startKg: Double, currentKg: Double, targetKg: Double): Float =
        if (startKg <= targetKg) {
            if (currentKg <= targetKg) 1f else 0f
        } else {
            ((startKg - currentKg) / (startKg - targetKg)).coerceIn(0.0, 1.0).toFloat()
        }

    /** The lowest weight in the healthy BMI range for this height. */
    fun healthyMinimumKg(heightCm: Double): Double = HEALTHY_BMI_MIN * (heightCm / 100) * (heightCm / 100)

    /** Least-squares slope, so one odd weigh-in doesn't decide the trend. */
    private fun weeklyRate(points: List<WeightPoint>): Double? {
        if (points.size < MIN_POINTS || points.last().epochDay - points.first().epochDay < MIN_SPAN_DAYS) return null
        val meanX = points.map { it.epochDay.toDouble() }.average()
        val meanY = points.map { it.kg }.average()
        val spread = points.sumOf { (it.epochDay - meanX) * (it.epochDay - meanX) }
        return points.sumOf { (it.epochDay - meanX) * (it.kg - meanY) } / spread * 7
    }
}
