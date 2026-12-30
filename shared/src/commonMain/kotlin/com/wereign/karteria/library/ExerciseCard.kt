package com.wereign.karteria.library

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wereign.karteria.data.Equipment
import com.wereign.karteria.data.Exercise
import com.wereign.karteria.data.Muscle
import com.wereign.karteria.data.RoutineExercise
import com.wereign.karteria.ui.IconAction
import com.wereign.karteria.ui.KarteriaIcons
import com.wereign.karteria.ui.KarteriaTheme
import com.wereign.karteria.ui.SectionTitle
import com.wereign.karteria.ui.Shapes
import com.wereign.karteria.ui.SmallPrimaryButton
import com.wereign.karteria.ui.focusOutline
import com.wereign.karteria.ui.strong
import com.wereign.karteria.weight.Weight
import com.wereign.karteria.weight.WeightUnit

/** The rows of the card. Tapping one opens the numbers behind it. */
internal enum class TargetGroup(val targets: List<Target>, val icon: ImageVector) {
    SetsAndReps(listOf(Target.Sets, Target.Reps), KarteriaIcons.Library),
    Weight(listOf(Target.Weight), KarteriaIcons.Workout),
    Rest(listOf(Target.Rest), KarteriaIcons.Stopwatch),
}

/** Shown while there is no weight. */
internal fun noWeight(isBodyweight: Boolean) = if (isBodyweight) "BW" else "–"

/**
 * An exercise in the routine being edited, with a row for each target. The numbers of the [open] row
 * can be changed below the rows. [color] is the routine's.
 */
@Composable
internal fun ExerciseCard(
    exercise: Exercise,
    item: RoutineExercise,
    index: Int,
    ids: List<String>,
    unit: WeightUnit,
    color: Color,
    reordering: Reordering,
    open: TargetGroup?,
    onOpen: (TargetGroup?) -> Unit,
    onChange: (RoutineExercise) -> Unit,
    onRemove: () -> Unit,
    onMove: (from: Int, to: Int) -> Unit,
) {
    val colors = KarteriaTheme.colors
    val isDragged = reordering.dragged == index
    val isBodyweight = exercise.equipment == Equipment.Bodyweight
    Column(
        modifier = Modifier
            .reorderable(reordering, item.id, index)
            .fillMaxWidth()
            .clip(Shapes.card)
            .background(colors.card)
            .drawBehind { drawRect(color, size = Size(6.dp.toPx(), size.height)) }
            .then(if (isDragged) Modifier.border(2.dp, colors.strongLine, Shapes.card) else Modifier)
            .padding(start = 6.dp, top = 12.dp, bottom = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Grip(exercise.name, index, ids, reordering, onMove)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SectionTitle(exercise.name)
                MuscleTags(exercise.primaryMuscles)
            }
            IconAction(KarteriaIcons.Delete, "Remove ${exercise.name}", onRemove, Modifier.size(48.dp), tint = colors.muted)
        }
        HorizontalDivider(Modifier.padding(12.dp), color = colors.line)
        Column(
            Modifier
                .padding(horizontal = 12.dp)
                .clip(Shapes.input)
                .border(1.dp, colors.line, Shapes.input),
        ) {
            for (group in TargetGroup.entries) {
                if (group.ordinal > 0) HorizontalDivider(color = colors.line)
                val isOpen = group == open
                val onClick = { onOpen(group.takeUnless { isOpen }) }
                when (group) {
                    TargetGroup.SetsAndReps -> TargetRow(
                        "Sets × reps", "${item.targetSets} × ${item.targetReps}", "Sets and reps of ${exercise.name}", group.icon, isOpen, onClick,
                    )
                    TargetGroup.Weight -> TargetRow(
                        Target.Weight.label(unit, isBodyweight),
                        item.targetWeight?.format(unit) ?: noWeight(isBodyweight),
                        "Weight of ${exercise.name}", group.icon, isOpen, onClick, isEmpty = item.targetWeight == null,
                    )
                    TargetGroup.Rest -> TargetRow(
                        "Rest", item.restSeconds?.takeIf { it > 0 }?.let(::minutes) ?: "Off",
                        "Rest after ${exercise.name}", group.icon, isOpen, onClick,
                    )
                }
            }
        }
        if (open != null) {
            key(open) { TargetEditor(open, exercise.name, item, unit, isBodyweight, onChange, onDone = { onOpen(null) }) }
        }
    }
}

@Composable
internal fun MuscleTags(muscles: List<Muscle>) {
    val shape = RoundedCornerShape(10.dp)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for (muscle in muscles) {
            Text(
                muscle.displayName,
                style = KarteriaTheme.type.secondary.strong.copy(fontSize = 13.sp),
                modifier = Modifier.border(1.dp, KarteriaTheme.colors.strongLine, shape).padding(horizontal = 9.dp, vertical = 3.dp),
            )
        }
    }
}

@Composable
private fun TargetRow(
    label: String,
    value: String,
    description: String,
    icon: ImageVector,
    isOpen: Boolean,
    onClick: () -> Unit,
    isEmpty: Boolean = false,
) {
    val colors = KarteriaTheme.colors
    val interactions = remember { MutableInteractionSource() }
    // On the open row the two card colours change places, so its parts still stand out.
    val raised = if (isOpen) colors.card else colors.raisedCard
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .focusOutline(interactions, Shapes.input)
            .background(if (isOpen) colors.raisedCard else Color.Transparent)
            .clickable(interactions, indication = null, role = Role.Button, onClick = onClick)
            .semantics {
                contentDescription = "$description, $value"
                stateDescription = if (isOpen) "Open" else "Closed"
            }
            .heightIn(min = 56.dp)
            .padding(start = 12.dp, top = 8.dp, end = 10.dp, bottom = 8.dp),
    ) {
        Box(Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(raised), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
        }
        Text(label, Modifier.weight(1f), style = KarteriaTheme.type.body.strong)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.clip(CircleShape).background(raised).heightIn(min = 40.dp).padding(horizontal = 16.dp),
        ) {
            Text(value, color = if (isEmpty) colors.muted else colors.ink, style = numberStyle())
        }
    }
}

/** Changes the numbers of one row, by typing or in steps. */
@Composable
private fun TargetEditor(
    group: TargetGroup,
    name: String,
    item: RoutineExercise,
    unit: WeightUnit,
    isBodyweight: Boolean,
    onChange: (RoutineExercise) -> Unit,
    onDone: () -> Unit,
) {
    val view = remember { BringIntoViewRequester() }
    // All of it stays in view, also once the keyboard has come up.
    LaunchedEffect(view, WindowInsets.ime.getBottom(LocalDensity.current)) {
        // It has to have its place on the page before that can be scrolled to.
        withFrameNanos { }
        view.bringIntoView()
    }
    Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .bringIntoViewRequester(view)
            .padding(start = 12.dp, top = 12.dp, end = 12.dp)
            .border(1.dp, KarteriaTheme.colors.strongLine, Shapes.input)
            .padding(start = 14.dp, top = 8.dp, end = 8.dp, bottom = 8.dp),
    ) {
        for (target in group.targets) {
            val description = if (target == Target.Rest) "Rest after $name" else "${target.name} of $name"
            var steps by remember { mutableIntStateOf(0) }
            fun step(direction: Int) {
                onChange(item.stepped(target, direction, unit))
                steps++
            }
            FlowRow(
                horizontalArrangement = Arrangement.SpaceBetween,
                itemVerticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(target.label(unit, isBodyweight), style = KarteriaTheme.type.body.strong)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    val background = KarteriaTheme.colors.raisedCard
                    IconAction(KarteriaIcons.Minus, "Lower: $description", { step(-1) }, size = 48.dp, background = background)
                    NumberField(
                        target, item, unit, description, noWeight(isBodyweight), onChange,
                        Modifier.width(with(LocalDensity.current) { 76.sp.toDp() }), steps,
                    )
                    IconAction(KarteriaIcons.Plus, "Raise: $description", { step(1) }, size = 48.dp, background = background)
                }
            }
        }
        SmallPrimaryButton("Done", onDone, Modifier.heightIn(min = 48.dp))
    }
}

@Composable
private fun Grip(name: String, index: Int, ids: List<String>, reordering: Reordering, onMove: (Int, Int) -> Unit) {
    val interactions = remember { MutableInteractionSource() }
    val haptics = LocalHapticFeedback.current

    fun moveBy(step: Int): Boolean {
        if (index + step !in ids.indices) return false
        onMove(index, index + step)
        haptics.performHapticFeedback(PASSING_FEEDBACK)
        return true
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(48.dp)
            .focusOutline(interactions, RoundedCornerShape(12.dp))
            .semantics {
                contentDescription = "Reorder $name, ${index + 1} of ${ids.size}"
                customActions = buildList {
                    if (index > 0) add(CustomAccessibilityAction("Move up") { moveBy(-1) })
                    if (index < ids.lastIndex) add(CustomAccessibilityAction("Move down") { moveBy(1) })
                }
            }
            .onKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                when (event.key) {
                    Key.DirectionUp -> moveBy(-1)
                    Key.DirectionDown -> moveBy(1)
                    else -> false
                }
            }
            .focusable(interactionSource = interactions)
            .dragHandle(reordering, index, ids, onMove),
    ) {
        Icon(KarteriaIcons.Grip, contentDescription = null, tint = KarteriaTheme.colors.muted)
    }
}
