package com.wereign.karteria.library

import com.wereign.karteria.data.RoutineExercise
import com.wereign.karteria.weight.Weight
import com.wereign.karteria.weight.WeightUnit
import kotlin.test.Test
import kotlin.test.assertEquals

class RoutinesTest {
    @Test
    fun copiesGetTheFirstFreeName() {
        assertEquals("Push day copy", copyName("Push day", listOf("Push day")))
        assertEquals("Push day copy 2", copyName("Push day", listOf("Push day", "push day COPY ")))
        assertEquals("Push day copy 3", copyName("Push day", listOf("Push day copy", "Push day copy 2")))
        assertEquals("Push day copy", copyName("Push day", listOf("Push day copy 2")))
    }

    @Test
    fun targetsReadWell() {
        val planned = RoutineExercise("routine", "exercise", 0, targetSets = 4, targetReps = 8, targetWeight = Weight(60.0), restSeconds = 90)
        assertEquals("4 sets × 8 reps at 60 kg", planned.target(WeightUnit.Kilograms))
        assertEquals("4 sets × 8 reps at 132.28 lb", planned.target(WeightUnit.Pounds))
        assertEquals("1 set × 1 rep", planned.copy(targetSets = 1, targetReps = 1, targetWeight = null).target(WeightUnit.Kilograms))
        assertEquals("Rest 1:30", planned.rest)
        assertEquals("Rest 0:05", planned.copy(restSeconds = 5).rest)
        assertEquals("No rest timer", planned.copy(restSeconds = 0).rest)
        assertEquals("No rest timer", planned.copy(restSeconds = null).rest)
    }
}
