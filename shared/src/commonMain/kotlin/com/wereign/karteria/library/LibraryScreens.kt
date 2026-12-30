package com.wereign.karteria.library

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.savedstate.read
import com.wereign.karteria.data.KarteriaStore
import com.wereign.karteria.data.newId
import com.wereign.karteria.pages.screen
import kotlinx.coroutines.launch

private const val ID = "id"
private const val MODE = "mode"
private const val EXERCISE = "exercise"
private const val EXERCISE_FORM = "exercise-form"
private const val ROUTINE = "routine"
private const val ROUTINE_EDITOR = "routine-editor"
private const val ROUTINE_EDITOR_ROUTE = "$ROUTINE_EDITOR/{$ID}/{$MODE}"
private const val EXERCISE_PICKER = "exercise-picker"

// Handed between screens in their saved state, because a typed name can't safely be part of a route.

private const val FIRST_NAME = "firstName"
private const val CREATED = "created"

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

    /** Goes back, and tells the screen there about the exercise that was just created. */
    fun backWithNewExercise(id: String) = ifShown {
        controller.previousBackStackEntry?.savedStateHandle?.set(CREATED, id)
        controller.popBackStack()
    }

    fun openRoutine(id: String) = ifShown { controller.navigate("$ROUTINE/$id") }
    fun editRoutine(id: String, mode: EditorMode) = ifShown { controller.navigate("$ROUTINE_EDITOR/$id/$mode") }

    /** Edits another routine instead, so going back doesn't return to the first one. */
    fun switchEditor(id: String, mode: EditorMode) = ifShown {
        controller.navigate("$ROUTINE_EDITOR/$id/$mode") { popUpTo(ROUTINE_EDITOR_ROUTE) { inclusive = true } }
    }

    fun pickExercises() = ifShown { controller.navigate(EXERCISE_PICKER) }

    /** The editor that the exercise picker was opened from. */
    fun editorEntry(): NavBackStackEntry = controller.getBackStackEntry(ROUTINE_EDITOR_ROUTE)
}

@Composable
internal fun rememberLibraryActions(store: KarteriaStore, navigation: LibraryNavigation): LibraryActions =
    remember(store, navigation) {
        object : LibraryActions {
            override fun openExercise(id: String) = navigation.openExercise(id)
            override fun newExercise(name: String) = navigation.newExercise(name)
            override fun restoreExercise(id: String) = store.setExerciseArchived(id, false)
            override fun newRoutine() = navigation.editRoutine(newId(), EditorMode.New)
            override fun editRoutine(id: String) = navigation.editRoutine(id, EditorMode.Edit)
            override fun restoreRoutine(id: String) = store.change { routine(id)?.let { save(it.copy(archived = false)) } }
        }
    }

private fun KarteriaStore.setExerciseArchived(id: String, archived: Boolean) = change {
    exercise(id)?.let { save(it.copy(archived = archived)) }
}

private fun NavBackStackEntry.argument(name: String): String? = arguments?.read { getStringOrNull(name) }

@Composable
private fun routineEditor(store: KarteriaStore, entry: NavBackStackEntry): RoutineEditor {
    val editor = viewModel(entry) {
        RoutineEditor(store, checkNotNull(entry.argument(ID)), EditorMode.valueOf(checkNotNull(entry.argument(MODE))))
    }
    LaunchedEffect(editor) { editor.load() }
    return editor
}

/** [library] is passed as a state, so that only the screens on show redraw when it changes. */
internal fun NavGraphBuilder.libraryScreens(store: KarteriaStore, library: State<LibraryData?>, navigation: LibraryNavigation) {
    exerciseScreens(store, library, navigation)
    routineScreens(store, library, navigation)
}

private fun NavGraphBuilder.exerciseScreens(store: KarteriaStore, library: State<LibraryData?>, navigation: LibraryNavigation) {
    screen("$EXERCISE/{$ID}") { entry ->
        val exercise = library.value?.exercise(entry.argument(ID).orEmpty()) ?: return@screen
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
        val existing = entry.argument(ID)?.let { id -> library.value?.exercise(id) ?: return@screen }
        ExerciseForm(
            existing,
            name = entry.savedStateHandle.get<String>(FIRST_NAME).orEmpty(),
            onBack = navigation::back,
            onSave = { exercise ->
                store.afterChanges { save(exercise) }
                if (existing == null) navigation.backWithNewExercise(exercise.id) else navigation.back()
            },
        )
    }
}

private fun NavGraphBuilder.routineScreens(store: KarteriaStore, library: State<LibraryData?>, navigation: LibraryNavigation) {
    screen("$ROUTINE/{$ID}") { entry ->
        val data = library.value ?: return@screen
        val routine = data.routine(entry.argument(ID).orEmpty()) ?: return@screen
        RoutineScreen(routine, data, onBack = navigation::back, onOpenExercise = navigation::openExercise)
    }
    screen(ROUTINE_EDITOR_ROUTE) { entry ->
        val editor = routineEditor(store, entry)
        val scope = rememberCoroutineScope()
        RoutineEditorScreen(
            editor,
            library.value ?: return@screen,
            onBack = navigation::back,
            onAddExercises = navigation::pickExercises,
            onDuplicate = { scope.launch { navigation.switchEditor(editor.duplicate(), EditorMode.Copy) } },
            onArchive = {
                editor.archive()
                navigation.back()
            },
            onRestoreInstead = { namesake ->
                editor.restoreInstead(namesake)
                navigation.switchEditor(namesake.id, EditorMode.Edit)
            },
        )
    }
    screen(EXERCISE_PICKER) { entry ->
        val editor = routineEditor(store, remember(entry) { navigation.editorEntry() })
        val routine = editor.routine ?: return@screen
        val created by entry.savedStateHandle.getStateFlow<String?>(CREATED, null).collectAsState()
        ExercisePicker(
            library.value ?: return@screen,
            alreadyIn = editor.exercises.map { it.exerciseId }.toSet(),
            accent = routine.visibleColor(),
            created = created,
            onCreatedSeen = { entry.savedStateHandle[CREATED] = null },
            onBack = navigation::back,
            onNew = navigation::newExercise,
            onAdd = { picked ->
                editor.add(picked)
                navigation.back()
            },
        )
    }
}
