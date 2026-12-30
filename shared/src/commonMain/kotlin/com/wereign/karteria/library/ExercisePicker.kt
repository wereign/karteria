package com.wereign.karteria.library

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.wereign.karteria.ui.KarteriaTheme
import com.wereign.karteria.ui.ListRow
import com.wereign.karteria.ui.PrimaryButton
import com.wereign.karteria.ui.RowText
import com.wereign.karteria.ui.Screen
import com.wereign.karteria.ui.SecondaryButton
import com.wereign.karteria.ui.Spacing
import com.wereign.karteria.ui.onColor

/**
 * Picks any number of exercises, in the order they are tapped. [created] is an exercise that was just
 * made from here, which is picked too, and [alreadyIn] are the ones the routine has.
 */
@Composable
internal fun ExercisePicker(
    library: LibraryData,
    alreadyIn: Set<String>,
    accent: Color,
    created: String?,
    onCreatedSeen: () -> Unit,
    onBack: () -> Unit,
    onNew: (name: String) -> Unit,
    onAdd: (List<String>) -> Unit,
) {
    var picked by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var filter by rememberSaveable(stateSaver = ExerciseFilter.Saver) { mutableStateOf(ExerciseFilter()) }
    if (created != null) {
        LaunchedEffect(created) {
            if (created !in picked) picked = picked + created
            // Nothing should hide the new exercise.
            filter = ExerciseFilter()
            onCreatedSeen()
        }
    }

    Screen("Add exercises", onBack, action = { SecondaryButton("New", { onNew(filter.name.trim()) }) }) {
        val exercises = library.exercises.filter { !it.archived && filter.matches(it) }
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 24.dp),
            modifier = Modifier.weight(1f),
        ) {
            item("filter") { ExerciseFilterFields(filter, { filter = it }, Modifier.padding(bottom = Spacing.gap)) }
            exerciseRows(exercises, "No match. Tap New to create it.") { index, exercise ->
                val number = picked.indexOf(exercise.id) + 1
                ListRow(
                    index,
                    exercises.size,
                    modifier = Modifier.semantics {
                        selected = number > 0
                        if (number > 0) stateDescription = "Number $number"
                    },
                    onClick = { picked = if (number > 0) picked - exercise.id else picked + exercise.id },
                ) {
                    RowText(exercise.name, exercise.summary + if (exercise.id in alreadyIn) " · Already in" else "")
                    PickNumber(number, accent)
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(KarteriaTheme.colors.line))
        PrimaryButton(
            if (picked.isEmpty()) "Pick exercises to add" else "Add ${count(picked.size, "exercise")}",
            onClick = { onAdd(picked) },
            enabled = picked.isNotEmpty(),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        )
    }
}

@Composable
private fun PickNumber(number: Int, accent: Color) {
    val isPicked = number > 0
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .sizeIn(minWidth = 32.dp, minHeight = 32.dp)
            .clip(CircleShape)
            .background(if (isPicked) accent else Color.Transparent)
            .border(2.dp, if (isPicked) accent else KarteriaTheme.colors.strongLine, CircleShape)
            .clearAndSetSemantics { },
    ) {
        if (isPicked) Text("$number", color = onColor(accent), style = KarteriaTheme.type.label)
    }
}
