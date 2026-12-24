package com.bharath.homeforge.domain

object PlateLoader {

    /**
     * Fewest plates (heaviest first) for one end of the rod, so that both ends together weigh [targetKg].
     * Null if that exact weight can't be built.
     */
    fun platesFor(equipment: Equipment, rig: Rig, targetKg: Double): List<Double>? {
        val targetGrams = grams(targetKg)
        if (targetGrams < 0 || targetGrams % 2 != 0) return null
        val needed = targetGrams / 2

        val limits = equipment.plates
            .filter { it.count > 0 && it.weightKg > 0 }
            .sortedByDescending { it.weightKg }
            .map { grams(it.weightKg) to it.count / if (rig == Rig.DUMBBELL_PAIR) 4 else 2 }

        var best: Map<Int, List<Int>> = mapOf(0 to emptyList())
        for ((plateGrams, max) in limits) {
            val next = HashMap<Int, List<Int>>()
            for ((sum, used) in best) {
                for (n in 0..max) {
                    val total = sum + n * plateGrams
                    if (total > needed) break
                    val candidate = used + List(n) { plateGrams }
                    val existing = next[total]
                    if (existing == null || candidate.size < existing.size) next[total] = candidate
                }
            }
            best = next
        }
        return best[needed]?.map { it / 1000.0 }?.sortedDescending()
    }

    fun describe(equipment: Equipment, rig: Rig, targetKg: Double): String? {
        val plates = platesFor(equipment, rig, targetKg) ?: return null
        val list = plates.joinToString(" + ") { format(it) }
        return if (plates.isEmpty()) "No plates, just the rod" else "On each end: $list"
    }

    private fun format(kg: Double): String = if (kg == kg.toLong().toDouble()) kg.toLong().toString() else kg.toString()

    private fun grams(kg: Double): Int = Math.round(kg * 1000).toInt()
}
