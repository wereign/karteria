package com.wereign.karteria.library

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.dp
import com.wereign.karteria.data.Exercise
import com.wereign.karteria.data.Routine
import com.wereign.karteria.data.RoutineExercise
import com.wereign.karteria.data.Settings
import com.wereign.karteria.data.starterExercises
import com.wereign.karteria.ui.RoutineColor
import com.wereign.karteria.weight.Weight
import com.wereign.karteria.weight.WeightUnit
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking

@OptIn(ExperimentalTestApi::class)
class RoutineLibraryTest : LibraryTest() {
    private fun exercise(name: String): Exercise = starterExercises.single { it.name == name }

    private val push = Routine("Push day", RoutineColor.Red.hex, "press", "Go heavy on bench.")

    /** Push day: three exercises, of which the last has neither a weight nor a rest time. */
    private fun savePushDay(archived: Boolean = false) = runBlocking {
        store.save(push.copy(archived = archived))
        store.save(RoutineExercise(push.id, exercise("Bench press").id, 0, 4, 8, Weight(60.0), 90))
        store.save(RoutineExercise(push.id, exercise("Lateral raise").id, 1, 3, 12, Weight(10.0), 60))
        store.save(RoutineExercise(push.id, exercise("Push-up").id, 2, 2, 15))
    }

    private fun names(routine: Routine) = saved().let { all -> all.exercisesOf(routine).map { all.exercise(it.exerciseId)?.name } }
    private fun routine(name: String) = saved().routines.single { it.name == name }

    private fun ComposeUiTest.back() = onNodeWithContentDescription("Back").performClick()

    private fun ComposeUiTest.newRoutine() {
        onNodeWithText("New routine").performClick()
        waitFor("Add your first exercises")
    }

    private fun ComposeUiTest.edit(name: String) {
        waitFor(name)
        onNodeWithText(name).performClick()
        waitForHeading("Edit routine")
        waitFor("Name")
    }

    private fun ComposeUiTest.replaceText(label: String, text: String) {
        input(label).performScrollTo().performClick()
        waitForIdle()
        input(label).performTextClearance()
        input(label).performTextInput(text)
    }

    /** Taps an exercise in the picker. */
    private fun ComposeUiTest.pick(name: String) {
        onNode(hasScrollAction()).performScrollToNode(hasText(name))
        onNodeWithText(name).performClick()
    }

    // WER-26

    @Test
    fun theListLeavesOutExercisesAndTheViewShowsThem() {
        savePushDay()
        library(LibraryTab.Routines) {
            onNodeWithText("Push day").assertIsDisplayed()
            onNodeWithText("3 exercises").assertIsDisplayed()
            onAllNodes(hasText("Bench press")).assertCountEquals(0)

            page("Workout").performClick()
            onNodeWithText("Go heavy on bench.").assertIsDisplayed()
            onAllNodes(hasText("Bench press")).assertCountEquals(0)
            onNodeWithText("Push day").performClick()
            waitForHeading("Push day")
            for (text in listOf(
                "3 exercises", "Go heavy on bench.",
                "Bench press", "4 sets × 8 reps at 60 kg", "Rest 1:30 · Chest",
                "Push-up", "2 sets × 15 reps", "No rest timer · Chest",
            )) onNodeWithText(text).assertIsDisplayed()

            onNodeWithText("Bench press").performClick()
            waitForHeading("Bench press")
            back()
            waitForHeading("Push day")
        }
    }

    @Test
    fun withoutRoutinesTheWorkoutPageSaysWhereToMakeOne() = library(LibraryTab.Routines) {
        page("Workout").performClick()
        onNodeWithText("No routines yet. Create one in the Library.").assertIsDisplayed()
    }

    // WER-27

    @Test
    fun everythingIsSavedWhileTyping() {
        savePushDay()
        library(LibraryTab.Routines) {
            edit("Push day")
            onNodeWithText("3 exercises · 9 sets").assertIsDisplayed()
            input("Rest after Bench press").assertTextEquals("1:30")
            onNodeWithText("BW").assertExists()
            replaceText("Name", "Press day")
            replaceText("Description", "Light")
            replaceText("Sets of Bench press", "5")
            replaceText("Reps of Bench press", "6")
            replaceText("Weight of Bench press", "62,5")
            replaceText("Rest after Bench press", "120")
            onNodeWithText("3 exercises · 10 sets").assertExists()

            // Still in the editor, so this is what would be there if the app were closed now.
            val routine = routine("Press day")
            assertEquals(push.id, routine.id)
            assertEquals("Light", routine.description)
            val bench = saved().exercisesOf(routine).first()
            assertEquals(listOf(5, 6, 120), listOf(bench.targetSets, bench.targetReps, bench.restSeconds))
            assertEquals(Weight(62.5), bench.targetWeight)
        }
    }

    @Test
    fun tappingATileSelectsItsNumber() {
        savePushDay()
        library(LibraryTab.Routines) {
            edit("Push day")
            val rest = input("Rest after Bench press").performScrollTo()
            // Near the edge of the tile, away from the number itself.
            rest.performTouchInput { click(Offset(4f, 4f)) }
            waitForIdle()
            assertEquals(TextRange(0, 2), rest.fetchSemanticsNode().config[SemanticsProperties.TextSelectionRange])
            rest.performTextInput("45")
            val sets = input("Sets of Bench press")
            // A mouse click on the laptop, and another tap on Android.
            sets.performClick()
            waitForIdle()
            assertEquals(TextRange(0, 1), sets.fetchSemanticsNode().config[SemanticsProperties.TextSelectionRange])
            assertEquals(45, saved().exercisesOf(push).first().restSeconds)
        }
    }

    @Test
    fun emptyNumbersFallBackToSomethingUsable() {
        savePushDay()
        library(LibraryTab.Routines) {
            edit("Push day")
            for (label in listOf("Sets of", "Reps of", "Weight of", "Rest after")) {
                input("$label Bench press").performScrollTo().performClick()
                input("$label Bench press").performTextClearance()
            }
            input("Name").performScrollTo().performClick()
            input("Sets of Bench press").assertTextEquals("1")
            input("Rest after Bench press").assertTextEquals("Off")
            val bench = saved().exercisesOf(push).first()
            assertEquals(listOf(1, 1, 0), listOf(bench.targetSets, bench.targetReps, bench.restSeconds))
            assertNull(bench.targetWeight)
        }
    }

    @Test
    fun weightsFollowTheUnitSetting() {
        savePushDay()
        runBlocking { store.save(Settings(weightUnit = WeightUnit.Pounds)) }
        library(LibraryTab.Routines) {
            edit("Push day")
            onAllNodes(hasText("Weight (lb)")).assertCountEquals(2)
            onAllNodes(hasText("Added lb")).assertCountEquals(1)
            replaceText("Weight of Bench press", "135")
            assertEquals("135", saved().exercisesOf(push).first().targetWeight?.format(WeightUnit.Pounds))
        }
    }

    @Test
    fun anUntouchedNewRoutineLeavesNothingBehind() = library(LibraryTab.Routines) {
        newRoutine()
        back()
        waitForHeading("Library")
        newRoutine()
        input("Name").performTextInput("Oops")
        assertEquals(1, saved().routines.size)
        input("Name").performTextClearance()
        back()
        waitForHeading("Library")
        assertEquals(emptyList(), saved().routines)
        onNodeWithText("0 exercises").assertDoesNotExist()
    }

    @Test
    fun aNewRoutineWithoutANameGetsOne() = library(LibraryTab.Routines) {
        newRoutine()
        input("Description").performTextInput("For later")
        back()
        waitFor("0 exercises")
        assertEquals("New routine", saved().routines.single().name)
    }

    @Test
    fun newRoutinesTakeTurnsWithTheColours() = library(LibraryTab.Routines) {
        for (number in 1..5) {
            newRoutine()
            input("Name").performTextInput("Routine $number")
            back()
            waitFor("Routine $number")
        }
        val expected = RoutineColor.entries.map { it.hex } + RoutineColor.Red.hex
        assertEquals(expected, saved().routines.map { it.color })
    }

    // WER-28

    @Test
    fun severalExercisesCanBeAddedAtOnceInTheOrderTheyArePicked() = library(LibraryTab.Routines) {
        newRoutine()
        input("Name").performTextInput("Mix")
        onNodeWithText("Add your first exercises").performScrollTo().performClick()
        waitForHeading("Add exercises")
        onNodeWithText("Pick exercises to add").assertIsNotEnabled()
        pick("Push-up")
        pick("Barbell row")
        pick("Back squat")
        pick("Push-up")
        onNodeWithText("Add 2 exercises").performClick()
        waitForHeading("New routine")
        waitFor("2 exercises · 6 sets")
        val mix = routine("Mix")
        assertEquals(listOf<String?>("Barbell row", "Back squat"), names(mix))
        val added = saved().exercisesOf(mix).first()
        assertEquals(listOf(3, 10, 90), listOf(added.targetSets, added.targetReps, added.restSeconds))
        assertNull(added.targetWeight)

        onNodeWithText("Add exercises").performScrollTo().performClick()
        waitForHeading("Add exercises")
        pick("Back squat")
        onNodeWithText("Barbell · Quads, Glutes · Already in").assertIsDisplayed()
        onNodeWithText("Add 1 exercise").performClick()
        waitFor("3 exercises · 9 sets")
        assertEquals(listOf<String?>("Barbell row", "Back squat", "Back squat"), names(mix))
    }

    @Test
    fun aNewExerciseCanBeMadeWhilePickingWithoutLosingTheSelection() = library(LibraryTab.Routines) {
        newRoutine()
        onNodeWithText("Add your first exercises").performScrollTo().performClick()
        waitForHeading("Add exercises")
        pick("Back squat")
        onNode(hasScrollAction()).performScrollToNode(hasContentDescription("Search exercises"))
        input("Search exercises").performTextInput("Zercher squat")
        onNodeWithText("No match. Tap New to create it.").assertIsDisplayed()
        onNodeWithText("New").performClick()
        waitForHeading("New exercise")
        onNode(isToggleable() and hasText("Quads")).performScrollTo().performClick()
        onNodeWithText("Save").performClick()
        waitFor("Add 2 exercises")
        onNodeWithText("Add 2 exercises").performClick()
        waitFor("2 exercises · 6 sets")
        assertEquals(listOf<String?>("Back squat", "Zercher squat"), names(saved().routines.single()))
    }

    @Test
    fun theBinRemovesAnExerciseAtOnce() {
        savePushDay()
        library(LibraryTab.Routines) {
            edit("Push day")
            onNodeWithContentDescription("Remove Lateral raise").performScrollTo().performClick()
            onNodeWithText("Lateral raise").assertDoesNotExist()
            assertEquals(listOf<String?>("Bench press", "Push-up"), names(push))
        }
    }

    @Test
    fun exercisesAreDraggedIntoOrderByTheirGrip() {
        savePushDay()
        library(LibraryTab.Routines) {
            edit("Push day")
            val grip = onNodeWithContentDescription("Reorder Push-up, 3 of 3").performScrollTo()
            val distance = with(density) { 800.dp.toPx() }
            grip.performTouchInput {
                down(center)
                repeat(20) { moveBy(Offset(0f, -distance / 20)) }
            }
            // Nothing is saved until the finger lifts.
            assertEquals(listOf<String?>("Bench press", "Lateral raise", "Push-up"), names(push))
            onNodeWithContentDescription("Reorder Push-up, 3 of 3").performTouchInput { up() }
            waitFor("Reorder Push-up, 1 of 3")
            assertEquals(listOf<String?>("Push-up", "Bench press", "Lateral raise"), names(push))
            assertEquals(listOf(0, 1, 2), saved().exercisesOf(push).map { it.position })
        }
    }

    /** Tests on the laptop ignore cancel(), as only Android takes a touch away from an app. */
    private val hasTouchCancel = System.getProperty("java.vm.name") == "Dalvik"

    @Test
    fun draggingIsFelt() {
        savePushDay()
        library(LibraryTab.Routines) {
            edit("Push day")
            val pulse = HapticFeedbackType.GestureThresholdActivate
            val tick = HapticFeedbackType.VirtualKey
            val dp = density.density
            // To the end of the page, so the card is not at an edge, where the page scrolls by itself.
            onNodeWithText("Archive").performScrollTo()
            val grip = onNodeWithContentDescription("Reorder Push-up, 3 of 3")
            waitForIdle()
            fun feels(expected: List<HapticFeedbackType>) {
                waitForIdle()
                assertEquals(expected, felt.toList())
                felt.clear()
            }
            /** Moves slowly, stopping as soon as something is felt, and returns how far that was. */
            fun moveUntilFelt(step: Float): Float {
                var moved = 0f
                while (felt.isEmpty() && moved < 1200 * dp) {
                    grip.performTouchInput { moveBy(Offset(0f, step)) }
                    moved += abs(step)
                }
                return moved
            }
            felt.clear()

            grip.performTouchInput { down(center) }
            feels(listOf(pulse))
            moveUntilFelt(-dp)
            feels(listOf(tick))
            // Resting on the boundary.
            repeat(10) { grip.performTouchInput { moveBy(Offset(0f, if (it % 2 == 0) 3 * dp else -3 * dp)) } }
            feels(emptyList())
            moveUntilFelt(-dp)
            feels(listOf(tick))
            // And back down again.
            assertTrue(moveUntilFelt(dp) >= 7 * dp)
            feels(listOf(tick))
            moveUntilFelt(dp)
            feels(listOf(tick))
            if (hasTouchCancel) {
                moveUntilFelt(-dp)
                feels(listOf(tick))
                grip.performTouchInput { cancel() }
            } else {
                grip.performTouchInput { up() }
            }
            feels(emptyList())
            assertEquals(listOf<String?>("Bench press", "Lateral raise", "Push-up"), names(push))

            // The next drag starts afresh, and dropping is silent.
            grip.performTouchInput {
                down(center)
                repeat(40) { moveBy(Offset(0f, -20 * dp)) }
                up()
            }
            waitFor("Reorder Push-up, 1 of 3")
            feels(listOf(pulse, tick, tick))
        }
    }

    @Test
    fun exercisesCanBeMovedWithoutDragging() {
        savePushDay()
        library(LibraryTab.Routines) {
            edit("Push day")
            fun act(grip: String, action: String) {
                val actions = onNodeWithContentDescription(grip).fetchSemanticsNode().config[SemanticsActions.CustomActions]
                runOnIdle { actions.single { it.label == action }.action() }
            }
            act("Reorder Bench press, 1 of 3", "Move down")
            waitFor("Reorder Bench press, 2 of 3")
            act("Reorder Push-up, 3 of 3", "Move up")
            waitFor("Reorder Push-up, 2 of 3")
            assertEquals(listOf<String?>("Lateral raise", "Push-up", "Bench press"), names(push))
        }
    }

    // WER-29

    @Test
    fun aRoutineGetsAPresetAHexCodeOrAPickedColourAndAFigure() {
        savePushDay()
        library(LibraryTab.Routines) {
            edit("Push day")
            onNodeWithContentDescription("Blue").assertDoesNotExist()
            onNodeWithText("Colour and figure").performScrollTo().performClick()
            onNodeWithContentDescription("Red").assertIsSelected()
            onNodeWithContentDescription("Blue").performScrollTo().performClick()
            onNodeWithContentDescription("Blue").assertIsSelected()
            assertEquals(RoutineColor.Blue.hex, routine("Push day").color)

            val hint = "A hex code has six digits, such as 4C8DFF."
            replaceText("Hex code", "#12")
            onNodeWithText(hint).assertExists()
            assertEquals(RoutineColor.Blue.hex, routine("Push day").color)
            replaceText("Hex code", "#c45cff")
            onNodeWithText(hint).assertDoesNotExist()
            assertEquals("#C45CFF", routine("Push day").color)
            onNodeWithContentDescription("Colour picker").assertIsSelected()
            replaceText("Hex code", "fa0")
            assertEquals("#C45CFF", routine("Push day").color)
            input("Hex code").performImeAction()
            waitForIdle()
            assertEquals("#FFAA00", routine("Push day").color)

            onNodeWithContentDescription("Colour picker").performScrollTo().performClick()
            onNodeWithContentDescription("Shade").performScrollTo().performTouchInput { click(topRight) }
            onNodeWithContentDescription("Hue").performScrollTo().performTouchInput { click(center) }
            waitForIdle()
            assertEquals("#00", routine("Push day").color.take(3))
            assertTrue(routine("Push day").color.takeLast(4).startsWith("F"), routine("Push day").color)

            onNodeWithContentDescription("Squat").performScrollTo().performClick()
            onNodeWithContentDescription("Squat").assertIsSelected()
            assertEquals("squat", routine("Push day").figure)
        }
    }

    // WER-30

    @Test
    fun aDuplicateOpensForEditingAndLeavesTheOriginalAlone() {
        savePushDay()
        library(LibraryTab.Routines) {
            val before = saved()
            edit("Push day")
            onNodeWithText("Duplicate").performScrollTo().performClick()
            waitForHeading("Edit copy")
            waitFor("3 exercises · 9 sets")
            input("Name").assertTextEquals("Push day copy")
            replaceText("Sets of Bench press", "9")
            replaceText("Name", "Other day")
            back()
            waitForHeading("Library")

            val after = saved()
            assertEquals(before.routine(push.id), after.routine(push.id))
            assertEquals(before.exercisesOf(push), after.exercisesOf(push))
            val copy = routine("Other day")
            assertNotEquals(push.id, copy.id)
            assertEquals(names(push), names(copy))
            assertEquals(9, after.exercisesOf(copy).first().targetSets)
            assertEquals(push.color to push.description, copy.color to copy.description)
        }
    }

    // WER-31

    @Test
    fun anArchivedRoutineCanBeRestored() {
        savePushDay()
        library(LibraryTab.Routines) {
            onNode(isHeading() and hasText("Archived")).assertDoesNotExist()
            edit("Push day")
            onNodeWithText("Archive").performScrollTo().performClick()
            waitForHeading("Archived")
            assertTrue(routine("Push day").archived)
            page("Workout").performClick()
            onNodeWithText("Push day").assertDoesNotExist()
            page("Library").performClick()
            onNodeWithContentDescription("Restore Push day").performClick()
            waitUntilGone("Archived")
            assertFalse(routine("Push day").archived)
            assertEquals(3, saved().exercisesOf(push).size)
        }
    }

    @Test
    fun reusingAnArchivedNameOffersToRestoreIt() {
        savePushDay(archived = true)
        library(LibraryTab.Routines) {
            newRoutine()
            input("Name").performTextInput(" push DAY ")
            waitFor("You have an archived routine called Push day.")
            onNodeWithText("Restore it").performClick()
            waitForHeading("Edit routine")
            waitFor("3 exercises · 9 sets")
            back()
            waitForHeading("Library")
            val only = saved().routines.single()
            assertEquals(push.id, only.id)
            assertFalse(only.archived)
        }
    }

    @Test
    fun bothRoutinesWithOneNameCanBeKept() {
        savePushDay(archived = true)
        library(LibraryTab.Routines) {
            newRoutine()
            input("Name").performTextInput("Push day")
            waitFor("You have an archived routine called Push day.")
            onNodeWithText("Keep both").performClick()
            onNodeWithText("Keep both").assertDoesNotExist()
            back()
            waitForHeading("Library")
            assertEquals(listOf(false, true), saved().routines.filter { it.name == "Push day" }.map { it.archived }.sorted())
        }
    }

    @Test
    fun restoringInsteadKeepsARoutineThatHasExercises() {
        savePushDay(archived = true)
        val other = Routine("Other", RoutineColor.Blue.hex, "pull")
        runBlocking {
            store.save(other)
            store.save(RoutineExercise(other.id, exercise("Dip").id, 0, 3, 10))
        }
        library(LibraryTab.Routines) {
            edit("Other")
            replaceText("Name", "Push day")
            waitFor("Restore it")
            onNodeWithText("Restore it").performScrollTo().performClick()
            waitFor("3 exercises · 9 sets")
            assertEquals(2, saved().routines.count { !it.archived })
            assertEquals(listOf<String?>("Dip"), names(other))
        }
    }
}
