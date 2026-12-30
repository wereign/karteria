package com.wereign.karteria.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.wereign.karteria.data.Equipment
import com.wereign.karteria.data.Exercise
import com.wereign.karteria.data.Muscle
import com.wereign.karteria.data.RoutineExercise
import com.wereign.karteria.ui.IconAction
import com.wereign.karteria.ui.KarteriaIcons
import com.wereign.karteria.ui.KarteriaTheme
import com.wereign.karteria.ui.Labeled
import com.wereign.karteria.ui.ListRow
import com.wereign.karteria.ui.MutedText
import com.wereign.karteria.ui.PrimaryButton
import com.wereign.karteria.ui.ProblemText
import com.wereign.karteria.ui.RowText
import com.wereign.karteria.ui.SectionTitle
import com.wereign.karteria.ui.SelectField
import com.wereign.karteria.ui.TextInput
import com.wereign.karteria.ui.strong
import com.wereign.karteria.weight.Weight
import com.wereign.karteria.weight.WeightUnit

/**
 * An exercise on its way into a routine: either [picked] from the library, by its ID, or new and
 * described by [created]. While it is neither, [name] searches the library.
 */
internal data class AddDraft(
    val name: String = "",
    val picked: String? = null,
    val created: ExerciseDraft? = null,
    val muscle: Muscle? = null,
    val item: RoutineExercise = RoutineExercise("", "", 0, targetSets = 3, targetReps = 10, restSeconds = 60),
) {
    companion object {
        /** A list with nothing in it stands for no draft. */
        val Saver: Saver<AddDraft?, Any> = listSaver(
            save = { draft ->
                if (draft == null) return@listSaver emptyList()
                listOf(
                    draft.name, draft.picked, draft.created?.let { with(ExerciseDraft.Saver) { save(it) } }, draft.muscle?.key,
                    draft.item.targetSets, draft.item.targetReps, draft.item.targetWeight?.kilograms, draft.item.restSeconds,
                )
            },
            restore = { saved ->
                if (saved.isEmpty()) return@listSaver null
                AddDraft(
                    name = saved[0] as String,
                    picked = saved[1] as String?,
                    created = saved[2]?.let(ExerciseDraft.Saver::restore),
                    muscle = (saved[3] as String?)?.let(Muscle::fromKey),
                    item = RoutineExercise(
                        "", "", 0, saved[4] as Int, saved[5] as Int, (saved[6] as Double?)?.let(::Weight), saved[7] as Int?,
                    ),
                )
            },
        )
    }
}

/**
 * Finds or makes an exercise and sets its targets, all in one place. Nothing is saved before [onAdd].
 * [onChange] gets what to do to the draft, so that changes close together can't undo each other.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AddExerciseSheet(
    draft: AddDraft,
    library: LibraryData,
    alreadyIn: Set<String>,
    onChange: ((AddDraft) -> AddDraft) -> Unit,
    onClose: () -> Unit,
    onAdd: (Exercise, RoutineExercise) -> Unit,
) {
    val colors = KarteriaTheme.colors
    var triedToAdd by remember { mutableStateOf(false) }
    val picked = draft.picked?.let(library::exercise)
    val isBodyweight = (draft.created?.equipment ?: picked?.equipment) == Equipment.Bodyweight

    fun add() {
        // An archived exercise comes back when it is used again.
        val exercise = picked?.copy(archived = false) ?: draft.created?.copy(name = draft.name)?.toExercise(null)
        if (exercise == null || (picked == null && library.exerciseNamed(draft.name) != null)) triedToAdd = true
        else onAdd(exercise, draft.item)
    }

    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.background,
        contentColor = colors.ink,
        dragHandle = null,
    ) {
        // The sheet is a window of its own, with its own focus.
        val focus = LocalFocusManager.current
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 20.dp, top = 12.dp, end = 12.dp, bottom = 4.dp),
        ) {
            SectionTitle("Add exercise", Modifier.weight(1f), style = KarteriaTheme.type.h2)
            IconAction(KarteriaIcons.Close, "Close", onClose, size = 48.dp)
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 20.dp),
        ) {
            Labeled("Exercise name") {
                TextInput(
                    draft.name,
                    // Typing on after picking one starts a new search.
                    onValueChange = { onChange { draft -> draft.copy(name = it, picked = null) } },
                    label = "Exercise name",
                    placeholder = "Search, or type a new name",
                    keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                )
                if (triedToAdd && draft.created != null) {
                    if (draft.name.isBlank()) ProblemText("Give the exercise a name.")
                    else if (library.exerciseNamed(draft.name) != null) ProblemText("You already have an exercise with this name.")
                }
            }
            when {
                picked != null -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MuscleTags(picked.primaryMuscles)
                    MutedText(picked.equipment.name)
                }
                draft.created != null -> NewExerciseFields(draft.created, triedToAdd) { change -> onChange { it.copy(created = it.created?.let(change)) } }
                else -> Matches(
                    draft, library, alreadyIn, onChange,
                    onPick = {
                        focus.clearFocus()
                        onChange { draft -> draft.copy(name = it.name, picked = it.id) }
                    },
                    onCreate = {
                        focus.clearFocus()
                        onChange { it.copy(name = it.name.trim(), created = ExerciseDraft()) }
                    },
                )
            }
            TargetFields(draft.item, library.settings.weightUnit, isBodyweight) { item -> onChange { it.copy(item = item) } }
            if (triedToAdd && picked == null && draft.created == null) ProblemText("Pick an exercise, or type a new name and create it.")
            PrimaryButton("Add to routine", ::add)
        }
    }
}

private fun LibraryData.exerciseNamed(name: String): Exercise? = exercises.find { it.name.isSameNameAs(name) }

@Composable
private fun Matches(
    draft: AddDraft,
    library: LibraryData,
    alreadyIn: Set<String>,
    onChange: ((AddDraft) -> AddDraft) -> Unit,
    onPick: (Exercise) -> Unit,
    onCreate: () -> Unit,
) {
    val filter = ExerciseFilter(draft.name, draft.muscle)
    val matches = library.exercises.filter { (!it.archived || it.name.isSameNameAs(draft.name)) && filter.matches(it) }
    val canCreate = draft.name.isNotBlank() && library.exerciseNamed(draft.name) == null
    val count = matches.size + if (canCreate) 1 else 0
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SelectField(
            "Muscle",
            listOf(null) + Muscle.entries,
            draft.muscle,
            onSelect = { muscle -> onChange { it.copy(muscle = muscle) } },
            text = { it?.displayName ?: "All muscles" },
        )
        if (count == 0) MutedText("No exercises match.")
        LazyColumn(Modifier.heightIn(max = 260.dp)) {
            // First, so it can't be missed below a long list.
            if (canCreate) {
                item("create") { ListRow(0, count, onClick = onCreate) { RowText("Create “${draft.name.trim()}”", "New exercise") } }
            }
            items(matches.size, key = { matches[it].id }) { index ->
                val exercise = matches[index]
                val note = when {
                    exercise.archived -> " · Archived"
                    exercise.id in alreadyIn -> " · Already in"
                    else -> ""
                }
                ListRow(index + count - matches.size, count, onClick = { onPick(exercise) }) { RowText(exercise.name, exercise.summary + note) }
            }
        }
    }
}

@Composable
private fun NewExerciseFields(exercise: ExerciseDraft, triedToAdd: Boolean, onChange: ((ExerciseDraft) -> ExerciseDraft) -> Unit) {
    Labeled("Equipment") {
        SelectField("Equipment", Equipment.entries, exercise.equipment, { equipment -> onChange { it.copy(equipment = equipment) } }, { it.name })
    }
    Labeled("Main muscles") {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (muscle in Muscle.entries) {
                MuscleChip(muscle, exercise.roleOf(muscle)) { onChange { it.toggle(muscle, MuscleRole.Primary) } }
            }
        }
        if (triedToAdd && exercise.needsMuscle) ProblemText("Pick at least one muscle.")
    }
}

/** The four targets side by side, or two by two when the text is large. */
@Composable
private fun TargetFields(item: RoutineExercise, unit: WeightUnit, isBodyweight: Boolean, onChange: (RoutineExercise) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        maxItemsInEachRow = if (LocalDensity.current.fontScale > 1.2f) 2 else 4,
    ) {
        for (target in Target.entries) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    if (target == Target.Rest) "Rest (s)" else target.label(unit, isBodyweight),
                    color = KarteriaTheme.colors.muted,
                    style = KarteriaTheme.type.secondary.strong,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.fillMaxWidth(),
                )
                NumberField(target, item, unit, target.name, noWeight(isBodyweight), onChange, Modifier.fillMaxWidth())
            }
        }
    }
}
