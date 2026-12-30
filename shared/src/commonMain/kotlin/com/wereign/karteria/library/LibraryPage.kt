package com.wereign.karteria.library

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import com.wereign.karteria.data.Exercise
import com.wereign.karteria.data.Routine
import com.wereign.karteria.pages.Page
import com.wereign.karteria.pages.PageTitle
import com.wereign.karteria.ui.KarteriaIcons
import com.wereign.karteria.ui.KarteriaTheme
import com.wereign.karteria.ui.ListRow
import com.wereign.karteria.ui.QuietButton
import com.wereign.karteria.ui.RowText
import com.wereign.karteria.ui.SectionTitle
import com.wereign.karteria.ui.SegmentedControl
import com.wereign.karteria.ui.Spacing
import com.wereign.karteria.ui.WideButton

internal enum class LibraryTab { Routines, Exercises }

/** What the library page can ask for. Everything else happens on the page itself. */
internal interface LibraryActions {
    fun openExercise(id: String)

    /** [name] is a first guess, from what was searched for. */
    fun newExercise(name: String)
    fun restoreExercise(id: String)
    fun newRoutine()
    fun editRoutine(id: String)
    fun restoreRoutine(id: String)
}

@Composable
internal fun LibraryPage(library: LibraryData, actions: LibraryActions) {
    var tab by rememberSaveable { mutableStateOf(LibraryTab.Routines) }
    var filter by rememberSaveable(stateSaver = ExerciseFilter.Saver) { mutableStateOf(ExerciseFilter()) }
    val routinesList = rememberLazyListState()
    val exercisesList = rememberLazyListState()

    LazyColumn(
        state = if (tab == LibraryTab.Routines) routinesList else exercisesList,
        contentPadding = PaddingValues(start = 16.dp, top = 28.dp, end = 16.dp, bottom = 24.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item("title") { PageTitle(Page.Library) }
        item("tabs") {
            SegmentedControl(LibraryTab.entries, tab, { tab = it }, { it.name }, Role.Tab, Modifier.padding(top = Spacing.gap))
        }
        when (tab) {
            LibraryTab.Routines -> routines(library, actions)
            LibraryTab.Exercises -> exercises(library.exercises.filter(filter::matches), filter, { filter = it }, actions)
        }
    }
}

private fun LazyListScope.routines(library: LibraryData, actions: LibraryActions) {
    val (archived, current) = library.routines.partition { it.archived }
    fun size(routine: Routine) = count(library.exercisesOf(routine).size, "exercise")

    item("routines space") { Spacer(Modifier.height(Spacing.gap)) }
    itemsIndexed(current, key = { _, routine -> routine.id }, contentType = { _, _ -> "routine" }) { index, routine ->
        ListRow(
            index,
            current.size,
            onClick = { actions.editRoutine(routine.id) },
            minHeight = 68.dp,
        ) {
            RoutineRing(routine)
            RowText(routine.displayName, size(routine))
            Icon(KarteriaIcons.Edit, contentDescription = "Edit", tint = KarteriaTheme.colors.ink)
        }
    }
    item("new routine") {
        WideButton("New routine", KarteriaIcons.Plus, actions::newRoutine, Modifier.padding(top = if (current.isEmpty()) 0.dp else Spacing.gap))
    }
    archived("routine", archived, { it.id }, { it.displayName }, ::size, actions::restoreRoutine)
}

private fun LazyListScope.exercises(
    matching: List<Exercise>,
    filter: ExerciseFilter,
    onFilter: (ExerciseFilter) -> Unit,
    actions: LibraryActions,
) {
    val (archived, current) = matching.partition { it.archived }
    item("new") {
        WideButton("New exercise", KarteriaIcons.Plus, { actions.newExercise(filter.name.trim()) }, Modifier.padding(top = Spacing.gap))
    }
    item("filter") { ExerciseFilterFields(filter, onFilter, Modifier.padding(vertical = Spacing.gap)) }
    exerciseRows(current, "No exercises match. Clear a filter or create a new one.") { index, exercise ->
        ListRow(index, current.size, onClick = { actions.openExercise(exercise.id) }) { RowText(exercise.name, exercise.summary) }
    }
    archived("exercise", archived, { it.id }, { it.name }, { it.summary }, actions::restoreExercise)
}

/** The rows of a list of exercises, or [none] if there aren't any. */
internal fun LazyListScope.exerciseRows(
    exercises: List<Exercise>,
    none: String,
    row: @Composable (Int, Exercise) -> Unit,
) {
    if (exercises.isEmpty()) {
        item("none") {
            Text(
                none,
                color = KarteriaTheme.colors.muted,
                style = KarteriaTheme.type.secondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
    itemsIndexed(exercises, key = { _, exercise -> exercise.id }, contentType = { _, _ -> "exercise" }) { index, exercise ->
        row(index, exercise)
    }
}

private fun <T> LazyListScope.archived(
    kind: String,
    items: List<T>,
    id: (T) -> String,
    name: (T) -> String,
    detail: (T) -> String,
    onRestore: (String) -> Unit,
) {
    if (items.isEmpty()) return
    item("archived $kind title") { SectionTitle("Archived", Modifier.padding(top = 26.dp, bottom = Spacing.gap)) }
    itemsIndexed(items, key = { _, item -> "archived ${id(item)}" }, contentType = { _, _ -> "archived" }) { index, item ->
        ListRow(index, items.size) {
            RowText(name(item), detail(item))
            QuietButton("Restore", KarteriaIcons.Restore, { onRestore(id(item)) }, label = "Restore ${name(item)}")
        }
    }
}
