package com.wereign.karteria.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.wereign.karteria.data.Equipment
import com.wereign.karteria.data.Exercise
import com.wereign.karteria.data.Muscle
import com.wereign.karteria.ui.SelectField
import com.wereign.karteria.ui.TextInput

/** Turns "Kartería" into "Karteria". */
internal expect fun String.withoutAccents(): String

private fun String.forSearch() = withoutAccents().lowercase()

/** Every part that is filled in has to match. */
data class ExerciseFilter(val name: String = "", val muscle: Muscle? = null, val equipment: Equipment? = null) {
    /** Every word has to be somewhere in the name, whatever the order, case and accents. */
    fun matches(exercise: Exercise): Boolean {
        val exerciseName = exercise.name.forSearch()
        return name.forSearch().split(' ').all { it in exerciseName } &&
            (muscle == null || muscle in exercise.primaryMuscles || muscle in exercise.secondaryMuscles) &&
            (equipment == null || equipment == exercise.equipment)
    }

    companion object {
        val Saver: Saver<ExerciseFilter, Any> = listSaver(
            save = { listOf(it.name, it.muscle?.key, it.equipment?.name) },
            restore = { (name, muscle, equipment) ->
                ExerciseFilter(name.orEmpty(), muscle?.let(Muscle::fromKey), equipment?.let(Equipment::valueOf))
            },
        )
    }
}

@Composable
internal fun ExerciseFilterFields(filter: ExerciseFilter, onChange: (ExerciseFilter) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        TextInput(
            filter.name,
            onValueChange = { onChange(filter.copy(name = it)) },
            label = "Search exercises",
            placeholder = "Search exercises",
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SelectField(
                "Muscle",
                listOf(null) + Muscle.entries,
                filter.muscle,
                onSelect = { onChange(filter.copy(muscle = it)) },
                text = { it?.displayName ?: "All muscles" },
                modifier = Modifier.weight(1f),
            )
            SelectField(
                "Equipment",
                listOf(null) + Equipment.entries,
                filter.equipment,
                onSelect = { onChange(filter.copy(equipment = it)) },
                text = { it?.name ?: "All equipment" },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

internal val Exercise.summary get() = "$equipment · ${primaryMuscles.names()}"

internal fun List<Muscle>.names() = joinToString(", ") { it.displayName }
