package com.bodyos.data

import java.time.DayOfWeek
import java.time.LocalDate

data class WeightEntry(val date: String, val pounds: Double)

data class BodyState(
    val date: String = LocalDate.now().toString(),
    val water: Int = 0,
    val proteinOne: Boolean = false,
    val proteinTwo: Boolean = false,
    val shake: Boolean = false,
    val creatine: Boolean = false,
    val steps: Boolean = false,
    val sleep: Double = 0.0,
    val exercise: Boolean = false,
    val weight: Double? = null,
    val weights: List<WeightEntry> = emptyList(),
    val streaks: Map<String, Int> = habitIds.associateWith { 0 },
    val completedToday: Set<String> = emptySet(),
    val streakBeforeToday: Map<String, Int> = emptyMap(),
    val weightPage: Boolean = false
) {
    val liftingDay: Boolean get() = LocalDate.parse(date).dayOfWeek in setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY)
    val workout: String get() = when (LocalDate.parse(date).dayOfWeek) {
        DayOfWeek.MONDAY -> "Upper A"
        DayOfWeek.TUESDAY -> "Lower A & Abs"
        DayOfWeek.WEDNESDAY -> "Cardio"
        DayOfWeek.THURSDAY -> "Upper B"
        DayOfWeek.FRIDAY -> "Lower B & Abs"
        DayOfWeek.SATURDAY -> "Cardio"
        DayOfWeek.SUNDAY -> "Recovery Walk"
    }
    val proteinDone: Boolean get() = proteinOne && proteinTwo
    val sleepDone: Boolean get() = sleep >= 7.0
    val dueCount: Int get() = if (liftingDay) 7 else 6
    val completedCount: Int get() =
        listOf(water >= 12, proteinDone, if (liftingDay) shake else true, creatine, steps, sleepDone, exercise).count { it }
    val perfectDay: Boolean get() = completedCount == dueCount

    fun isDone(id: String): Boolean = when (id) {
        "water" -> water >= 12
        "protein" -> proteinDone
        "shake" -> shake
        "creatine" -> creatine
        "steps" -> steps
        "sleep" -> sleepDone
        "exercise" -> exercise
        else -> false
    }

    companion object {
        val habitIds = listOf("water", "protein", "shake", "creatine", "steps", "sleep", "exercise")
    }
}
val habitIds = BodyState.habitIds
