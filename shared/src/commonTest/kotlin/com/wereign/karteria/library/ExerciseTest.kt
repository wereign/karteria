package com.wereign.karteria.library

import com.wereign.karteria.data.Equipment
import com.wereign.karteria.data.Exercise
import com.wereign.karteria.data.Muscle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ExerciseTest {
    private val incline = Exercise("Incline Développé", Equipment.Dumbbell, listOf(Muscle.Chest), listOf(Muscle.Triceps))

    @Test
    fun namesMatchWhateverTheCaseAccentsAndWordOrder() {
        for (typed in listOf("", " ", "incline", "DEVELOPPE", "développé", "loppe inc", " incline ")) {
            assertTrue(ExerciseFilter(typed).matches(incline), "'$typed' should match")
        }
        assertFalse(ExerciseFilter("incline bench").matches(incline))
    }

    @Test
    fun musclesMatchInEitherRoleAndFiltersCombine() {
        assertTrue(ExerciseFilter(muscle = Muscle.Chest).matches(incline))
        assertTrue(ExerciseFilter(muscle = Muscle.Triceps).matches(incline))
        assertFalse(ExerciseFilter(muscle = Muscle.Biceps).matches(incline))
        assertTrue(ExerciseFilter("inc", Muscle.Triceps, Equipment.Dumbbell).matches(incline))
        assertFalse(ExerciseFilter("inc", Muscle.Triceps, Equipment.Barbell).matches(incline))
        assertFalse(ExerciseFilter("curl", Muscle.Triceps, Equipment.Dumbbell).matches(incline))
    }

    @Test
    fun aMuscleHasOneRoleAtMost() {
        val primary = ExerciseDraft().toggle(Muscle.Abs, MuscleRole.Primary)
        assertEquals(MuscleRole.Primary, primary.roleOf(Muscle.Abs))
        val secondary = primary.toggle(Muscle.Abs, MuscleRole.Secondary)
        assertEquals(emptyList(), secondary.primary)
        assertEquals(listOf(Muscle.Abs), secondary.secondary)
        assertNull(secondary.toggle(Muscle.Abs, MuscleRole.Secondary).roleOf(Muscle.Abs))
    }

    @Test
    fun aDraftNeedsANameAndAPrimaryMuscle() {
        val named = ExerciseDraft(name = " Cable crunch ")
        assertNull(named.toExercise(null))
        assertNull(named.toggle(Muscle.Abs, MuscleRole.Secondary).toExercise(null))
        assertNull(ExerciseDraft(name = "  ", primary = listOf(Muscle.Abs)).toExercise(null))
        assertEquals("Cable crunch", named.toggle(Muscle.Abs, MuscleRole.Primary).toExercise(null)?.name)
    }

    @Test
    fun editingKeepsEverythingElse() {
        val archived = incline.copy(archived = true)
        val edited = ExerciseDraft(archived).copy(name = "Press").toExercise(archived)
        assertEquals(archived.copy(name = "Press"), edited)
    }
}
