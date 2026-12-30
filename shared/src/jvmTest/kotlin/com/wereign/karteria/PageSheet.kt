package com.wereign.karteria

import com.wereign.karteria.data.Muscle
import com.wereign.karteria.data.Equipment
import com.wereign.karteria.data.Exercise
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.DesktopComposeUiTest
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.Density
import com.wereign.karteria.data.KarteriaStore
import com.wereign.karteria.data.Routine
import com.wereign.karteria.data.RoutineExercise
import com.wereign.karteria.data.Settings
import com.wereign.karteria.data.Theme
import com.wereign.karteria.data.openTestStore
import com.wereign.karteria.data.starterExercises
import com.wereign.karteria.pages.Page
import com.wereign.karteria.weight.Weight
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.time.Clock
import kotlinx.coroutines.runBlocking
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image

/** Renders every page and screen at phone size to build/look, for checking by eye. */
@OptIn(ExperimentalTestApi::class)
class PageSheet {
    private val icon = object : LauncherIcon {
        override val staysRed = true
        override fun change(staysRed: Boolean) = Unit
    }

    @Test
    fun renderEveryPageInBothThemes() {
        for (theme in listOf(Theme.Dark, Theme.Light)) render(theme.name.lowercase(), theme, fontScale = 1f)
    }

    @Test
    fun renderWithVeryLargeText() = render("large-text", Theme.Dark, fontScale = 1.8f)

    private fun render(suffix: String, theme: Theme, fontScale: Float) {
        val directory = Files.createTempDirectory("karteria-look").toFile()
        val store = openTestStore(File(directory, "look.db"), Clock.System)
        try {
            runBlocking {
                store.save(Settings(theme = theme))
                store.addStarterExercises()
                store.addRoutines()
            }
            runDesktopComposeUiTest(width = 720, height = 1560) {
                setContent {
                    CompositionLocalProvider(LocalDensity provides Density(2f, fontScale)) { App(store, icon) }
                }
                waitUntil(timeoutMillis = 10_000) { onAllNodes(isSelectable()).fetchSemanticsNodes().isNotEmpty() }
                visitEverything { name -> picture("$name-$suffix") }
            }
        } finally {
            store.close()
            directory.deleteRecursively()
        }
    }

    private fun DesktopComposeUiTest.visitEverything(picture: (String) -> Unit) {
        fun tab(name: String) = onNode(isSelectable() and (hasText(name) or hasContentDescription(name))).performClick()

        for (page in Page.entries) {
            tab(page.title)
            picture("page-${page.route}")
        }
        tab("Library")
        tab("Exercises")
        picture("exercises")
        onNodeWithContentDescription("Muscle").performClick()
        picture("exercises-muscles")
        onNodeWithText("Chest").performClick()
        onNodeWithText("Bench press").performClick()
        picture("exercise")
        onNodeWithContentDescription("Edit").performClick()
        picture("exercise-edit")
        onNodeWithContentDescription("Back").performClick()
        onNodeWithText("Archive exercise").performClick()
        onNodeWithText("New exercise").performClick()
        onNodeWithText("Save").performClick()
        picture("exercise-new")
        onNodeWithContentDescription("Back").performClick()

        tab("Routines")
        picture("routines")
        onNodeWithText("Push day").performClick()
        picture("routine-edit")
        onNodeWithContentDescription("Bench press, 4 sets, 8 reps, 60 kilograms, 2 minutes rest").performScrollTo().performClick()
        picture("routine-card-open")
        onNodeWithContentDescription("Sets and reps of Bench press, 4 × 8").performScrollTo().performClick()
        picture("routine-edit-open")
        onNodeWithContentDescription("Incline dumbbell press, 3 sets, 9 reps, 22.5 kilograms, 1 minute 30 seconds rest").performScrollTo().performClick()
        onNodeWithContentDescription("Weight of Incline dumbbell press, 22.5").performScrollTo().performClick()
        onNodeWithContentDescription("Weight of Incline dumbbell press").performScrollTo().performClick()
        picture("routine-edit-typing")
        onNodeWithContentDescription("Reorder Lateral raise, 3 of 4").performScrollTo().performTouchInput {
            down(center)
            repeat(12) { moveBy(Offset(0f, -30f)) }
        }
        picture("routine-edit-dragging")
        onNodeWithContentDescription("Reorder Lateral raise, 3 of 4").performTouchInput { up() }
        onNodeWithText("Duplicate").performScrollTo()
        picture("routine-edit-end")
        onNodeWithText("Colour and figure").performScrollTo().performClick()
        onNodeWithContentDescription("Colour picker").performScrollTo().performClick()
        onNodeWithContentDescription("Raise").performScrollTo()
        picture("routine-look")
        onNodeWithText("Add exercise").performScrollTo().performClick()
        waitForIdle()
        picture("add-browse")
        onNodeWithContentDescription("Exercise name").performTextInput("curl")
        picture("add-search")
        onNodeWithText("Barbell curl").performClick()
        picture("add-picked")
        onNodeWithContentDescription("Exercise name").performTextInput(" on a bench")
        onNodeWithText("New exercise").performClick()
        onNodeWithText("Add to routine").performScrollTo().performClick()
        picture("add-new")
        onNodeWithContentDescription("Close").performClick()
        waitForIdle()
        onNodeWithContentDescription("Back").performClick()
        onNodeWithText("Arms").performClick()
        onNodeWithText("Duplicate").performScrollTo()
        picture("routine-arms")
        onNodeWithContentDescription("Back").performClick()
        onNodeWithText("New routine").performClick()
        waitUntil(timeoutMillis = 10_000) { onAllNodes(hasText("Name") or hasContentDescription("Name")).fetchSemanticsNodes().isNotEmpty() }
        picture("routine-new")
        onNodeWithContentDescription("Name").performTextInput("Old day")
        picture("routine-new-archived-name")
        onNodeWithContentDescription("Back").performClick()
        tab("Workout")
        picture("workout-routines")
        onNodeWithText("Push day").performClick()
        picture("routine-view")
    }

    private suspend fun KarteriaStore.addRoutines() {
        fun exercise(name: String) = starterExercises.single { it.name == name }.id
        suspend fun add(routine: Routine, vararg plan: Triple<String, Weight?, Int>) {
            save(routine)
            plan.forEachIndexed { index, (name, weight, rest) ->
                save(RoutineExercise(routine.id, exercise(name), index, 4 - index % 2, 8 + index, weight, rest))
            }
        }
        add(
            Routine("Push day", "#FF4B3E", "press", "Chest, shoulders and triceps. Go heavy on bench, keep the rest controlled."),
            Triple("Bench press", Weight(60.0), 120), Triple("Incline dumbbell press", Weight(22.5), 90),
            Triple("Lateral raise", Weight(10.0), 60), Triple("Dip", null, 0),
        )
        val extension = Exercise("Overhead triceps extension", Equipment.Dumbbell, listOf(Muscle.Triceps), emptyList())
        save(extension)
        val arms = Routine("Arms", "#4C8DFF", "curl")
        save(arms)
        listOf(
            RoutineExercise(arms.id, exercise("Hammer curl"), 0, 3, 10, Weight(12.5), 60),
            RoutineExercise(arms.id, exercise("Dip"), 1, 3, 10, null, 90),
            RoutineExercise(arms.id, extension.id, 2, 3, 12, Weight(25.0), 60),
            RoutineExercise(arms.id, extension.id, 3, 10, 12, Weight(102.5), 60),
            RoutineExercise(arms.id, exercise("Dip"), 4, 3, 12, Weight(20.0), 120),
            RoutineExercise(arms.id, exercise("Barbell curl"), 5, 1, 12, null, 0),
        ).forEach { save(it) }
        add(Routine("Pull day", "#4C8DFF", "pull"), Triple("Pull-up", null, 120))
        add(Routine("Leg day with a very long name that needs more than one line", "#F5D90A", "squat", "Squat first."))
        add(Routine("Old day", "#2BD967", "curl", archived = true), Triple("Biceps curl", Weight(12.5), 60))
    }

    private fun DesktopComposeUiTest.picture(name: String) {
        waitForIdle()
        val roots = onAllNodes(isRoot())
        val image = Image.makeFromBitmap(roots[roots.fetchSemanticsNodes().lastIndex].captureToImage().asSkiaBitmap())
        val file = File("build/look/$name.png")
        file.parentFile.mkdirs()
        file.writeBytes(checkNotNull(image.encodeToData(EncodedImageFormat.PNG)).bytes)
    }
}
