package com.wereign.karteria.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

class StarterExercisesTest {
    @Test
    fun coversEveryMuscleAndEquipment() {
        assertEquals(20, Muscle.entries.size)
        assertEquals(Muscle.entries.toSet(), starterExercises.flatMap { it.primaryMuscles }.toSet())
        assertEquals(Equipment.entries.toSet(), starterExercises.map { it.equipment }.toSet())
    }

    @Test
    fun hasNoDuplicatesOrOverlappingMuscles() {
        assertEquals(starterExercises.size, starterExercises.map { it.id }.toSet().size)
        assertEquals(starterExercises.size, starterExercises.map { it.name.lowercase() }.toSet().size)
        for (exercise in starterExercises) {
            val muscles = exercise.primaryMuscles + exercise.secondaryMuscles
            assertEquals(muscles.size, muscles.toSet().size, exercise.name)
        }
    }

    // Phone and laptop must create the same records, now and in later versions.
    @Test
    fun idsStayTheSameAndRealEditsAreAlwaysNewer() {
        assertEquals("00000000-0000-4000-8000-000000001001", starterExercises.first { it.name == "Bench press" }.id)
        assertEquals("00000000-0000-4000-8000-000000001042", starterExercises.first { it.name == "Cable woodchop" }.id)
        assertTrue(starterExercises.all { it.updatedAt == Instant.fromEpochMilliseconds(0) })
    }

    @Test
    fun includesTheRequiredExercises() {
        val required = """
            Bench press|Barbell|Chest|Front delts, Triceps
            Incline dumbbell press|Dumbbell|Chest, Front delts|Triceps
            Lateral raise|Dumbbell|Side delts|Traps
            Triceps pushdown|Cable|Triceps|
            Pull-up|Bodyweight|Lats|Biceps, Upper back
            Barbell row|Barbell|Upper back, Lats|Biceps, Rear delts
            Face pull|Cable|Rear delts|Traps
            Biceps curl|Dumbbell|Biceps|Forearms
            Back squat|Barbell|Quads, Glutes|Hamstrings, Lower back
            Romanian deadlift|Barbell|Hamstrings|Glutes, Lower back
            Standing calf raise|Machine|Calves|
            Tibialis raise|Bodyweight|Tibialis|
        """.trimIndent().lines()
        fun names(muscles: List<Muscle>) = muscles.joinToString { it.displayName }
        val actual = starterExercises.map {
            "${it.name}|${it.equipment}|${names(it.primaryMuscles)}|${names(it.secondaryMuscles)}"
        }
        assertEquals(emptyList(), required - actual.toSet())
    }
}
