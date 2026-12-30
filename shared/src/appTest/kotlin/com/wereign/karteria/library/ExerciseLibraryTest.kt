package com.wereign.karteria.library

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.wereign.karteria.data.Equipment
import com.wereign.karteria.data.Muscle
import com.wereign.karteria.data.RoutineExercise
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking

@OptIn(ExperimentalTestApi::class)
class ExerciseLibraryTest : LibraryTest() {
    private fun ComposeUiTest.muscle(name: String) = onNode(isToggleable() and hasText(name))

    @Test
    fun exercisesCanBeFoundByNameMuscleAndEquipment() = library(LibraryTab.Exercises) {
        input("Search exercises").performTextInput("ROW bar")
        waitFor("Barbell row")
        onNodeWithText("Barbell · Upper back, Lats").assertIsDisplayed()
        onNodeWithText("Bench press").assertDoesNotExist()

        input("Search exercises").performTextClearance()
        choose("Muscle", "Triceps")
        choose("Equipment", "Cable")
        // Only its secondary muscle would be missed if the filter looked at primary ones alone.
        val expected = saved().exercises.filter { exercise ->
            exercise.equipment == Equipment.Cable && Muscle.Triceps in exercise.primaryMuscles + exercise.secondaryMuscles
        }
        assertTrue(expected.isNotEmpty())
        for (exercise in expected) row(exercise.name).assertIsDisplayed()
        onAllNodes(hasText("Cable · ", substring = true)).assertCountEquals(expected.size)
        onAllNodes(hasText("Barbell · ", substring = true)).assertCountEquals(0)

        input("Search exercises").performTextInput("zzz")
        onNodeWithText("No exercises match. Clear a filter or create a new one.").assertIsDisplayed()
    }

    @Test
    fun theTabAndFiltersAreRememberedAcrossPagesAndScreens() = library(LibraryTab.Exercises) {
        input("Search exercises").performTextInput("bench press")
        row("Dumbbell bench press").performClick()
        waitForHeading("Dumbbell bench press")
        page("Library").assertDoesNotExist()
        onNodeWithContentDescription("Back").performClick()
        input("Search exercises").assertTextContains("bench press")

        page("Account").performClick()
        page("Library").performClick()
        page("Exercises").assertIsSelected()
        input("Search exercises").assertTextContains("bench press")
    }

    @Test
    fun aNewExerciseIsSavedWithItsMuscles() = library(LibraryTab.Exercises) {
        input("Search exercises").performTextInput("Cable crunch")
        onNodeWithText("New exercise").performClick()
        waitForHeading("New exercise")
        input("Name").assertTextContains("Cable crunch")
        choose("Equipment", "Cable")
        muscle("Abs").performScrollTo().performClick()
        muscle("Lats").performScrollTo().performClick()
        page("Secondary").performScrollTo().performClick()
        muscle("Lats").performScrollTo().performClick()
        muscle("Obliques").performScrollTo().performClick()
        onNodeWithText("Primary: Abs. Secondary: Lats, Obliques").assertExists()
        muscle("Lats").performScrollTo().performClick()
        muscle("Lats").assertIsOff()
        muscle("Obliques").assertIsOn()
        onNodeWithText("Save").performClick()

        waitForHeading("Library")
        waitFor("Cable · Abs")
        val exercise = saved().exercises.single { it.name == "Cable crunch" }
        assertEquals(Equipment.Cable, exercise.equipment)
        assertEquals(listOf(Muscle.Abs), exercise.primaryMuscles)
        assertEquals(listOf(Muscle.Obliques), exercise.secondaryMuscles)
    }

    @Test
    fun savingSaysWhatIsMissing() = library(LibraryTab.Exercises) {
        val before = saved().exercises
        onNodeWithText("New exercise").performClick()
        waitForHeading("New exercise")
        onNodeWithText("Give the exercise a name.").assertDoesNotExist()
        onNodeWithText("Save").performClick()
        onNodeWithText("Give the exercise a name.").assertIsDisplayed()
        onNodeWithText("Pick at least one primary muscle.").assertExists()
        input("Name").performTextInput("Plank")
        onNodeWithText("Give the exercise a name.").assertDoesNotExist()
        onNodeWithText("Save").performClick()
        onNodeWithText("Pick at least one primary muscle.").assertExists()
        onNodeWithContentDescription("Back").performClick()
        waitForHeading("Library")
        assertEquals(before, saved().exercises)
    }

    @Test
    fun anExerciseCanBeEdited() = library(LibraryTab.Exercises) {
        row("Barbell row").performClick()
        waitForHeading("Barbell row")
        onNodeWithText("Barbell. Primary: Upper back, Lats. Secondary: Biceps, Rear delts.").assertIsDisplayed()
        onNodeWithText("No sessions yet. Its history starts the first time you log it.").assertIsDisplayed()
        onNodeWithContentDescription("Edit").performClick()
        waitForHeading("Edit exercise")
        input("Name").performTextClearance()
        input("Name").performTextInput("Pendlay row")
        muscle("Lats").performScrollTo().performClick()
        onNodeWithText("Save").performClick()
        waitForHeading("Pendlay row")
        waitFor("Barbell. Primary: Upper back. Secondary: Biceps, Rear delts.")
    }

    @Test
    fun anArchivedExerciseLeavesTheListKeepsItsPlaceInRoutinesAndCanBeRestored() = library(LibraryTab.Exercises) {
        val curl = saved().exercises.single { it.name == "Biceps curl" }
        val planned = runBlocking { store.save(RoutineExercise("routine", curl.id, 0, 3, 10)) }
        onNode(isHeading() and hasText("Archived")).assertDoesNotExist()
        input("Search exercises").performTextInput("biceps curl")
        row("Biceps curl").performClick()
        waitForHeading("Biceps curl")
        onNodeWithText("Archive exercise").performClick()
        waitForHeading("Library")
        waitForHeading("Archived")
        onNodeWithText("No exercises match. Clear a filter or create a new one.").assertIsDisplayed()
        assertTrue(saved().exercise(curl.id)!!.archived)
        runBlocking { assertEquals(planned, store.routineExercise(planned.id)) }

        onNodeWithContentDescription("Restore Biceps curl").performClick()
        waitUntilGone("Archived")
        onNodeWithText("Biceps curl").assertIsDisplayed()
        assertFalse(saved().exercise(curl.id)!!.archived)
    }
}
