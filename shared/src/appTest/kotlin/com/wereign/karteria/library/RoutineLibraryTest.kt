package com.wereign.karteria.library

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import com.wereign.karteria.data.Exercise
import com.wereign.karteria.data.Muscle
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
        waitFor("Add your first exercise")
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

    /** Taps something on the sheet once it has stopped moving, as it does while a real keyboard comes or goes. */
    private fun ComposeUiTest.tapOnSheet(text: String) {
        val node = onNodeWithText(text).performScrollTo()
        var place = Rect.Zero
        var since = 0L
        waitUntil("\"$text\" stays in place", timeoutMillis = 10_000) {
            val now = node.fetchSemanticsNode().boundsInWindow
            if (now != place) since = System.currentTimeMillis()
            place = now
            System.currentTimeMillis() - since > 300
        }
        node.performClick()
    }

    /** The part of a card that is always there. It is read out as one item that starts with the name. */
    private fun ComposeUiTest.card(name: String) = onNode(
        SemanticsMatcher("Card of $name") { node ->
            node.config.getOrNull(SemanticsProperties.ContentDescription)?.any { it.startsWith("$name, ") } == true
        },
    )

    private fun ComposeUiTest.tapCard(name: String) {
        card(name).performScrollTo().performClick()
        waitForIdle()
    }

    /** Taps a row of an open card, which opens or closes the numbers behind it. */
    private fun ComposeUiTest.open(row: String) {
        onNodeWithContentDescription("$row,", substring = true).performScrollTo().performClick()
        waitForIdle()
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
            card("Bench press").assertContentDescriptionEquals("Bench press, 4 sets, 8 reps, 60 kilograms, 1 minute 30 seconds rest")
            card("Push-up").assertContentDescriptionEquals("Push-up, 2 sets, 15 reps, bodyweight")
            tapCard("Bench press")
            replaceText("Name", "Press day")
            replaceText("Description", "Light")
            open("Sets and reps of Bench press")
            replaceText("Sets of Bench press", "5")
            replaceText("Reps of Bench press", "6")
            open("Weight of Bench press")
            replaceText("Weight of Bench press", "62,5")
            open("Rest after Bench press")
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
    fun tappingANumberSelectsIt() {
        savePushDay()
        library(LibraryTab.Routines) {
            edit("Push day")
            tapCard("Bench press")
            open("Rest after Bench press")
            // The keyboard stays away until the number itself is tapped.
            input("Rest after Bench press").assertIsNotFocused()
            val rest = input("Rest after Bench press").performScrollTo()
            // Near the edge of the field, away from the number itself.
            rest.performTouchInput { click(Offset(4f, 4f)) }
            waitForIdle()
            assertEquals(TextRange(0, 2), rest.fetchSemanticsNode().config[SemanticsProperties.TextSelectionRange])
            rest.performTextInput("45")
            open("Sets and reps of Bench press")
            val sets = input("Sets of Bench press")
            // A mouse click on the laptop, and another tap on Android.
            sets.performClick()
            waitForIdle()
            assertEquals(TextRange(0, 1), sets.fetchSemanticsNode().config[SemanticsProperties.TextSelectionRange])
            assertEquals(45, saved().exercisesOf(push).first().restSeconds)
        }
    }

    @Test
    fun numbersChangeInStepsAndStayInTheirLimits() {
        savePushDay()
        library(LibraryTab.Routines) {
            edit("Push day")
            tapCard("Bench press")
            fun step(direction: String, target: String, times: Int = 1) = repeat(times) {
                onNodeWithContentDescription("$direction: $target").performScrollTo().performClick()
                waitForIdle()
            }
            fun bench() = saved().exercisesOf(push).first()

            open("Sets and reps of Bench press")
            step("Raise", "Sets of Bench press")
            step("Lower", "Reps of Bench press", 2)
            assertEquals(5 to 6, bench().targetSets to bench().targetReps)
            step("Lower", "Sets of Bench press", 7)
            assertEquals(1, bench().targetSets)

            open("Rest after Bench press")
            step("Raise", "Rest after Bench press")
            assertEquals(105, bench().restSeconds)
            step("Lower", "Rest after Bench press", 9)
            assertEquals(0, bench().restSeconds)
            onNodeWithContentDescription("Rest after Bench press, Off").assertExists()

            open("Weight of Bench press")
            // Also while the number is being typed.
            replaceText("Weight of Bench press", "4")
            step("Raise", "Weight of Bench press")
            input("Weight of Bench press").assertTextEquals("6.5")
            assertEquals(Weight(6.5), bench().targetWeight)
            step("Lower", "Weight of Bench press", 3)
            assertNull(bench().targetWeight)
            input("Weight of Bench press").assertTextEquals("–", "")
            onNodeWithContentDescription("Weight of Bench press, –").assertExists()
        }
    }

    @Test
    fun onlyOneCardAndOneRowAreOpenAtATime() {
        savePushDay()
        library(LibraryTab.Routines) {
            edit("Push day")
            onNodeWithText("Remove").assertDoesNotExist()
            tapCard("Bench press")
            card("Bench press").assert(hasStateDescription("Expanded"))
            open("Sets and reps of Bench press")
            open("Rest after Bench press")
            onAllNodes(hasText("Done")).assertCountEquals(1)
            input("Rest after Bench press").assertExists()
            // Tapping the row again closes it, and so does Done.
            open("Rest after Bench press")
            onNodeWithText("Done").assertDoesNotExist()
            open("Weight of Bench press")
            onNodeWithText("Done").performScrollTo().performClick()
            onNodeWithText("Done").assertDoesNotExist()

            open("Weight of Bench press")
            tapCard("Lateral raise")
            card("Bench press").assert(hasStateDescription("Collapsed"))
            // It opens without any of its numbers.
            onNodeWithText("Done").assertDoesNotExist()
            onNodeWithContentDescription("Remove Lateral raise").assertExists()
            tapCard("Lateral raise")
            onNodeWithContentDescription("Remove Lateral raise").assertDoesNotExist()
        }
    }

    @Test
    fun theCardNamesItsUnitsAndLeavesOutWhatIsNotSet() {
        runBlocking {
            store.save(push)
            store.save(RoutineExercise(push.id, exercise("Bench press").id, 0, 1, 1))
            store.save(RoutineExercise(push.id, exercise("Dip").id, 1, 3, 10, Weight(10.0), 120))
        }
        library(LibraryTab.Routines) {
            edit("Push day")
            card("Bench press").assertContentDescriptionEquals("Bench press, 1 set, 1 rep")
            card("Dip").assertContentDescriptionEquals("Dip, 3 sets, 10 reps, 10 kilograms added, 2 minutes rest")
        }
    }

    /** Neither a long name nor long numbers get cut off, whatever the size of the text. */
    @Test
    fun theNumbersGoBelowTheNameWhenTheyDoNotFitBesideIt() = runComposeUiTest {
        var width by mutableStateOf(260.dp)
        setContent {
            Box(Modifier.width(width)) {
                BesideOrBelow(
                    gap = 10.dp,
                    first = { Box(Modifier.widthIn(min = 90.dp).height(40.dp).testTag("name")) },
                    second = { Box(Modifier.size(130.dp, 30.dp).testTag("numbers")) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        // Sizes are rounded to whole pixels, hence the small differences allowed below.
        fun place(tag: String) = onNodeWithTag(tag).getUnclippedBoundsInRoot()
        assertEquals(260f, place("numbers").right.value, 0.9f)
        assertTrue(place("name").right <= place("numbers").left)
        width = 200.dp
        waitForIdle()
        assertEquals(0f, place("numbers").left.value, 0.9f)
        assertTrue(place("name").bottom <= place("numbers").top)
        assertEquals(130f, place("numbers").width.value, 0.9f)
    }

    /** Whichever card is open, the grabbed one stays at the finger and in its place until the finger moves. */
    @Test
    fun grabbingACardClosesTheOpenOneWithoutMoving() {
        savePushDay()
        library(LibraryTab.Routines) {
            edit("Push day")
            for (open in listOf("Bench press", "Lateral raise", "Push-up")) {
                tapCard(open)
                val grip = onNodeWithContentDescription("Reorder Lateral raise, 2 of 3").performScrollTo()
                waitForIdle()
                felt.clear()
                val before = grip.fetchSemanticsNode().positionInRoot.y
                grip.performTouchInput { down(center) }
                waitForIdle()
                onNodeWithText("Remove").assertDoesNotExist()
                assertEquals(before, grip.fetchSemanticsNode().positionInRoot.y, 2 * density.density, "with $open open")
                grip.performTouchInput { up() }
                waitForIdle()
                assertEquals(listOf(HapticFeedbackType.GestureThresholdActivate), felt.toList())
                assertEquals(listOf<String?>("Bench press", "Lateral raise", "Push-up"), names(push))
            }
        }
    }

    @Test
    fun emptyNumbersFallBackToSomethingUsable() {
        savePushDay()
        library(LibraryTab.Routines) {
            edit("Push day")
            tapCard("Bench press")
            for (label in listOf("Sets of", "Reps of", "Weight of", "Rest after")) {
                if (label != "Reps of") open(if (label == "Sets of") "Sets and reps of Bench press" else "$label Bench press")
                input("$label Bench press").performScrollTo().performClick()
                input("$label Bench press").performTextClearance()
            }
            input("Name").performScrollTo().performClick()
            input("Rest after Bench press").assertTextEquals("0")
            onNodeWithContentDescription("Sets and reps of Bench press, 1 × 1").assertExists()
            onNodeWithContentDescription("Rest after Bench press, Off").assertExists()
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
            tapCard("Push-up")
            onNodeWithText("Added lb").assertExists()
            tapCard("Bench press")
            onNodeWithText("Weight (lb)").assertExists()
            open("Weight of Bench press")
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
    fun anExerciseIsAddedFromTheLibraryWithItsTargets() = library(LibraryTab.Routines) {
        newRoutine()
        input("Name").performTextInput("Mix")
        onNodeWithText("Add your first exercise").performScrollTo().performClick()
        waitForHeading("Add exercise")
        input("Exercise name").performTextInput("row barb")
        waitFor("Barbell · Upper back, Lats")
        tapOnSheet("Barbell row")
        input("Exercise name").assertTextEquals("Barbell row")
        for ((label, number) in listOf("Sets" to "4", "Reps" to "8", "Weight" to "62.5", "Rest" to "120")) replaceText(label, number)
        tapOnSheet("Add to routine")
        waitUntilGone("Add to routine")
        waitFor("1 exercise · 4 sets")
        val added = saved().exercisesOf(routine("Mix")).single()
        assertEquals(exercise("Barbell row").id, added.exerciseId)
        assertEquals(listOf(4, 8, 120), listOf(added.targetSets, added.targetReps, added.restSeconds))
        assertEquals(Weight(62.5), added.targetWeight)

        // The next one starts afresh, and says what is in the routine already.
        onNodeWithText("Add exercise").performScrollTo().performClick()
        waitFor("Exercise name")
        input("Sets").assertTextEquals("3")
        input("Exercise name").performTextInput("barbell row")
        waitFor("Barbell · Upper back, Lats · Already in")
        input("Exercise name").performTextClearance()
        input("Exercise name").performTextInput("push-up")
        tapOnSheet("Push-up")
        waitFor("Added kg")
        tapOnSheet("Add to routine")
        waitFor("2 exercises · 7 sets")
        val second = saved().exercisesOf(routine("Mix")).last()
        assertEquals(listOf(3, 10, 60), listOf(second.targetSets, second.targetReps, second.restSeconds))
        assertNull(second.targetWeight)
    }

    @Test
    fun aNewExerciseIsMadeAndAddedInOneGo() = library(LibraryTab.Routines) {
        newRoutine()
        onNodeWithText("Add your first exercise").performScrollTo().performClick()
        waitForHeading("Add exercise")
        tapOnSheet("Add to routine")
        waitFor("Pick an exercise, or type a new name and create it.")
        input("Exercise name").performTextInput("Zercher squat")
        tapOnSheet("Create “Zercher squat”")
        tapOnSheet("Add to routine")
        waitFor("Pick at least one muscle.")
        onNode(isToggleable() and hasText("Quads")).performScrollTo().performClick()
        replaceText("Reps", "5")
        tapOnSheet("Add to routine")
        waitFor("1 exercise · 3 sets")
        val made = saved().exercises.single { it.name == "Zercher squat" }
        assertEquals(listOf(Muscle.Quads), made.primaryMuscles)
        val added = saved().exercisesOf(saved().routines.single()).single()
        assertEquals(made.id to 5, added.exerciseId to added.targetReps)
        waitFor("Reorder Zercher squat, 1 of 1")
    }

    @Test
    fun aNameThatIsTakenIsNotUsedTwice() = library(LibraryTab.Routines) {
        newRoutine()
        onNodeWithText("Add your first exercise").performScrollTo().performClick()
        waitForHeading("Add exercise")
        input("Exercise name").performTextInput("BENCH press")
        waitFor("Bench press")
        onNodeWithText("New exercise").assertDoesNotExist()
        input("Exercise name").performTextInput(" two")
        tapOnSheet("New exercise")
        onNode(isToggleable() and hasText("Chest")).performScrollTo().performClick()
        replaceText("Exercise name", "bench press")
        tapOnSheet("Add to routine")
        waitFor("You already have an exercise with this name.")
        assertEquals(1, saved().exercises.count { it.name.equals("bench press", ignoreCase = true) })
        assertEquals(emptyList(), saved().routines)
    }

    @Test
    fun closingTheSheetSavesNothing() = library(LibraryTab.Routines) {
        val before = saved()
        newRoutine()
        onNodeWithText("Add your first exercise").performScrollTo().performClick()
        waitForHeading("Add exercise")
        input("Exercise name").performTextInput("Zercher squat")
        tapOnSheet("New exercise")
        onNode(isToggleable() and hasText("Quads")).performScrollTo().performClick()
        onNodeWithContentDescription("Close").performClick()
        waitUntilGone("Add to routine")
        assertEquals(before.exercises to before.routines, saved().exercises to saved().routines)
        onNodeWithText("Add your first exercise").performScrollTo().performClick()
        waitForHeading("Add exercise")
        input("Exercise name").assertTextEquals("Search, or type a new name", "")
    }

    @Test
    fun aDraftOutlivesTheScreen() {
        val drafts = listOf(
            AddDraft("Row", picked = "some-id", muscle = Muscle.Lats),
            AddDraft(
                "Zercher", created = ExerciseDraft(primary = listOf(Muscle.Quads)),
                item = RoutineExercise("", "", 0, 5, 6, Weight(62.5), 90),
            ),
        )
        for (draft in drafts) {
            val kept = with(AddDraft.Saver) { SaverScope { true }.save(draft) }
            // Items get an ID of their own only when they are added.
            fun AddDraft.comparable() = copy(item = item.copy(id = ""))
            assertEquals(draft.comparable(), checkNotNull(AddDraft.Saver.restore(checkNotNull(kept))).comparable())
        }
    }

    @Test
    fun theBinRemovesAnExerciseAtOnce() {
        savePushDay()
        library(LibraryTab.Routines) {
            edit("Push day")
            onNodeWithContentDescription("Remove Lateral raise").assertDoesNotExist()
            tapCard("Lateral raise")
            onNodeWithContentDescription("Remove Lateral raise").performScrollTo().performClick()
            card("Lateral raise").assertDoesNotExist()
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
            tapCard("Bench press")
            open("Sets and reps of Bench press")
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
