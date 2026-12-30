package com.wereign.karteria.library

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.savedstate.read
import com.wereign.karteria.data.KarteriaStore
import com.wereign.karteria.pages.screen

private const val ID = "id"
private const val EXERCISE = "exercise"
private const val EXERCISE_FORM = "exercise-form"

/** Handed to the next screen in its saved state, because a typed name can't safely be part of a route. */
private const val FIRST_NAME = "firstName"

/** Moves between the screens of the library. IDs are UUIDs, so they are safe in a route. */
internal class LibraryNavigation(private val controller: NavHostController) {
    /** Ignores a second tap that arrives while the first one is already changing the screen. */
    private fun ifShown(move: () -> Unit) {
        if (controller.currentBackStackEntry?.lifecycle?.currentState == Lifecycle.State.RESUMED) move()
    }

    fun back() = ifShown { controller.popBackStack() }

    fun openExercise(id: String) = ifShown { controller.navigate("$EXERCISE/$id") }
    fun editExercise(id: String) = ifShown { controller.navigate("$EXERCISE_FORM?$ID=$id") }

    fun newExercise(name: String) = ifShown {
        controller.navigate(EXERCISE_FORM)
        controller.currentBackStackEntry?.savedStateHandle?.set(FIRST_NAME, name)
    }
}

@Composable
internal fun rememberLibraryActions(store: KarteriaStore, navigation: LibraryNavigation): LibraryActions =
    remember(store, navigation) {
        object : LibraryActions {
            override fun openExercise(id: String) = navigation.openExercise(id)
            override fun newExercise(name: String) = navigation.newExercise(name)
            override fun restoreExercise(id: String) = store.setExerciseArchived(id, false)
        }
    }

private fun KarteriaStore.setExerciseArchived(id: String, archived: Boolean) = change {
    exercise(id)?.let { save(it.copy(archived = archived)) }
}

private val NavBackStackEntry.recordId: String? get() = arguments?.read { getStringOrNull(ID) }

/** [library] is passed as a state, so that only the screens on show redraw when it changes. */
internal fun NavGraphBuilder.libraryScreens(store: KarteriaStore, library: State<LibraryData?>, navigation: LibraryNavigation) {
    screen("$EXERCISE/{$ID}") { entry ->
        val exercise = library.value?.exercise(entry.recordId.orEmpty()) ?: return@screen
        ExerciseScreen(
            exercise,
            onBack = navigation::back,
            onEdit = { navigation.editExercise(exercise.id) },
            onArchive = {
                store.setExerciseArchived(exercise.id, true)
                navigation.back()
            },
            onRestore = { store.setExerciseArchived(exercise.id, false) },
        )
    }
    screen("$EXERCISE_FORM?$ID={$ID}", listOf(navArgument(ID) { type = NavType.StringType; nullable = true })) { entry ->
        val existing = entry.recordId?.let { id -> library.value?.exercise(id) ?: return@screen }
        ExerciseForm(
            existing,
            name = entry.savedStateHandle.get<String>(FIRST_NAME).orEmpty(),
            onBack = navigation::back,
            onSave = { exercise ->
                store.afterChanges { save(exercise) }
                navigation.back()
            },
        )
    }
}
