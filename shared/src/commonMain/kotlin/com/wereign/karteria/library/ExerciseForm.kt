package com.wereign.karteria.library

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wereign.karteria.data.BodyRegion
import com.wereign.karteria.data.Equipment
import com.wereign.karteria.data.Exercise
import com.wereign.karteria.data.Muscle
import com.wereign.karteria.data.newId
import com.wereign.karteria.ui.KarteriaTheme
import com.wereign.karteria.ui.Labeled
import com.wereign.karteria.ui.MutedText
import com.wereign.karteria.ui.ProblemText
import com.wereign.karteria.ui.Screen
import com.wereign.karteria.ui.SectionTitle
import com.wereign.karteria.ui.SegmentedControl
import com.wereign.karteria.ui.SelectField
import com.wereign.karteria.ui.SmallPrimaryButton
import com.wereign.karteria.ui.Spacing
import com.wereign.karteria.ui.TextInput
import com.wereign.karteria.ui.focusOutline
import kotlinx.coroutines.launch

enum class MuscleRole { Primary, Secondary }

/** An exercise being written, which may not be complete yet. */
data class ExerciseDraft(
    val id: String = newId(),
    val name: String = "",
    val equipment: Equipment = Equipment.Barbell,
    val primary: List<Muscle> = emptyList(),
    val secondary: List<Muscle> = emptyList(),
) {
    constructor(exercise: Exercise) :
        this(exercise.id, exercise.name, exercise.equipment, exercise.primaryMuscles, exercise.secondaryMuscles)

    fun roleOf(muscle: Muscle): MuscleRole? = when (muscle) {
        in primary -> MuscleRole.Primary
        in secondary -> MuscleRole.Secondary
        else -> null
    }

    /** Gives [muscle] the [role], or takes it away if it already has it. A muscle has one role at most. */
    fun toggle(muscle: Muscle, role: MuscleRole): ExerciseDraft {
        val adding = roleOf(muscle) != role
        return copy(
            primary = primary - muscle + listOfNotNull(muscle.takeIf { adding && role == MuscleRole.Primary }),
            secondary = secondary - muscle + listOfNotNull(muscle.takeIf { adding && role == MuscleRole.Secondary }),
        )
    }

    val needsName get() = name.isBlank()
    val needsMuscle get() = primary.isEmpty()

    /** Adds the draft to [existing], or makes a new exercise. Null while something is missing. */
    fun toExercise(existing: Exercise?): Exercise? {
        if (needsName || needsMuscle) return null
        return existing?.copy(
            name = name.trim(), equipment = equipment, primaryMuscles = primary, secondaryMuscles = secondary,
        ) ?: Exercise(name.trim(), equipment, primary, secondary, id = id)
    }

    companion object {
        val Saver: Saver<ExerciseDraft, Any> = listSaver(
            save = { draft ->
                listOf(draft.id, draft.name, draft.equipment.name, draft.primary.keys(), draft.secondary.keys())
            },
            restore = { (id, name, equipment, primary, secondary) ->
                ExerciseDraft(id, name, Equipment.valueOf(equipment), muscles(primary), muscles(secondary))
            },
        )

        private fun List<Muscle>.keys() = joinToString(",") { it.key }
        private fun muscles(keys: String) = if (keys.isEmpty()) emptyList() else keys.split(",").map(Muscle::fromKey)
    }
}

/** Edits [existing], or makes a new exercise called [name] to begin with. [onSave] saves it and leaves. */
@Composable
internal fun ExerciseForm(existing: Exercise?, name: String, onBack: () -> Unit, onSave: suspend (Exercise) -> Unit) {
    var draft by rememberSaveable(stateSaver = ExerciseDraft.Saver) {
        mutableStateOf(existing?.let(::ExerciseDraft) ?: ExerciseDraft(name = name))
    }
    var role by rememberSaveable { mutableStateOf(MuscleRole.Primary) }
    var triedToSave by rememberSaveable { mutableStateOf(false) }
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current

    fun save() {
        val exercise = draft.toExercise(existing)
        triedToSave = true
        scope.launch {
            if (exercise != null) {
                onSave(exercise)
            } else {
                // Without the keyboard there is room to show what is missing.
                focus.clearFocus()
                scroll.animateScrollTo(0)
            }
        }
    }

    Screen(
        if (existing == null) "New exercise" else "Edit exercise",
        onBack,
        action = { SmallPrimaryButton("Save", ::save) },
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(Spacing.gap),
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scroll)
                .padding(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 24.dp),
        ) {
            val nameMissing = triedToSave && draft.needsName
            Labeled("Name") {
                TextInput(
                    draft.name,
                    onValueChange = { draft = draft.copy(name = it) },
                    label = "Name",
                    placeholder = "For example, Cable crunch",
                    isWrong = nameMissing,
                    keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                )
                if (nameMissing) ProblemText("Give the exercise a name.")
            }
            Labeled("Equipment") {
                SelectField("Equipment", Equipment.entries, draft.equipment, { draft = draft.copy(equipment = it) }, { it.name })
            }
            SectionTitle("Muscles it targets")
            SegmentedControl(MuscleRole.entries, role, { role = it }, { it.name }, Role.RadioButton)
            when {
                !draft.needsMuscle || !triedToSave -> MutedText(draft.muscleSummary)
                else -> ProblemText("Pick at least one primary muscle.")
            }
            for (region in BodyRegion.entries) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MutedText(region.displayName)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (muscle in Muscle.entries.filter { it.region == region }) {
                            MuscleChip(muscle, draft.roleOf(muscle)) { draft = draft.toggle(muscle, role) }
                        }
                    }
                }
            }
        }
    }
}

private val ExerciseDraft.muscleSummary: String
    get() {
        val first = if (primary.isEmpty()) "Pick at least one primary muscle" else "Primary: ${primary.names()}"
        return if (secondary.isEmpty()) first else "$first. Secondary: ${secondary.names()}"
    }

@Composable
internal fun MuscleChip(muscle: Muscle, role: MuscleRole?, onClick: () -> Unit) {
    val colors = KarteriaTheme.colors
    val interactions = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(22.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .focusOutline(interactions, shape)
            .clip(shape)
            .background(
                when (role) {
                    MuscleRole.Primary -> colors.primary
                    MuscleRole.Secondary -> colors.raisedCard
                    null -> Color.Transparent
                },
            )
            .border(1.5.dp, if (role == null) colors.strongLine else colors.primary, shape)
            .toggleable(role != null, interactions, indication = null, role = Role.Checkbox) { onClick() }
            .semantics { if (role != null) stateDescription = role.name }
            .heightIn(min = 44.dp)
            .padding(horizontal = 14.dp),
    ) {
        Text(
            muscle.displayName,
            color = if (role == MuscleRole.Primary) colors.onPrimary else colors.ink,
            style = KarteriaTheme.type.body.copy(fontSize = 15.sp, fontWeight = FontWeight.Medium),
        )
    }
}
