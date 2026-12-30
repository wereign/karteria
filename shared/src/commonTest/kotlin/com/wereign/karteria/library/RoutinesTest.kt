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
    fun targetsAreReadOutInWords() {
        val plan = RoutineExercise("routine", "exercise", 0, targetSets = 3, targetReps = 12, targetWeight = Weight(25.0), restSeconds = 60)
        assertEquals("3 sets, 12 reps, 25 kilograms, 1 minute rest", plan.inWords(WeightUnit.Kilograms, isBodyweight = false))
        assertEquals("3 sets, 12 reps, 25 kilograms added, 1 minute rest", plan.inWords(WeightUnit.Kilograms, isBodyweight = true))
        val one = plan.copy(targetSets = 1, targetReps = 1, targetWeight = Weight.of(1.0, WeightUnit.Pounds), restSeconds = 135)
        assertEquals("1 set, 1 rep, 1 pound, 2 minutes 15 seconds rest", one.inWords(WeightUnit.Pounds, isBodyweight = false))
        val bare = plan.copy(targetWeight = null, restSeconds = 0)
        assertEquals("3 sets, 12 reps", bare.inWords(WeightUnit.Kilograms, isBodyweight = false))
        assertEquals("3 sets, 12 reps, bodyweight", bare.inWords(WeightUnit.Kilograms, isBodyweight = true))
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
