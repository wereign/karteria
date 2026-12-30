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
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wereign.karteria.data.Equipment
import com.wereign.karteria.data.Exercise
import com.wereign.karteria.data.Muscle
import com.wereign.karteria.data.RoutineExercise
import com.wereign.karteria.ui.IconAction
import com.wereign.karteria.ui.KarteriaIcons
import com.wereign.karteria.ui.KarteriaTheme
import com.wereign.karteria.ui.QuietButton
import com.wereign.karteria.ui.Shapes
import com.wereign.karteria.ui.SmallPrimaryButton
import com.wereign.karteria.ui.focusOutline
import com.wereign.karteria.ui.strong
import com.wereign.karteria.ui.tabular
import com.wereign.karteria.weight.Weight
import com.wereign.karteria.weight.WeightUnit

/** The rows of an open card. Tapping one opens the numbers behind it. */
internal enum class TargetGroup(val targets: List<Target>, val icon: ImageVector) {
    SetsAndReps(listOf(Target.Sets, Target.Reps), KarteriaIcons.Library),
    Weight(listOf(Target.Weight), KarteriaIcons.Workout),
    Rest(listOf(Target.Rest), KarteriaIcons.Stopwatch),
}

/** Shown while there is no weight. */
internal fun noWeight(isBodyweight: Boolean) = if (isBodyweight) "BW" else "–"

/**
 * An exercise in the routine being edited. Closed it is short, so that dragging it past others takes
 * little. Open it has a row for each target, and the numbers of the row in [group] can be changed.
 * [color] is the routine's, and [onBodyHeight] gets the height of what closing the card takes away.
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
    isOpen: Boolean,
    group: TargetGroup?,
    onToggle: () -> Unit,
    onGroup: (TargetGroup?) -> Unit,
    onBodyHeight: (Int) -> Unit,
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
            .clip(ReorderableShape)
            .background(colors.card)
            .drawBehind { drawRect(color, size = Size(6.dp.toPx(), size.height)) }
            .then(if (isDragged) Modifier.border(2.dp, colors.strongLine, ReorderableShape) else Modifier)
            .padding(start = 6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Grip(exercise.name, index, ids, reordering, onMove)
            Header(exercise.name, item, unit, isBodyweight, isOpen, onToggle)
        }
        if (isOpen) {
            Column(Modifier.onSizeChanged { onBodyHeight(it.height) }) {
                Targets(exercise.name, item, unit, isBodyweight, group, onGroup)
                if (group != null) {
                    key(group) { TargetEditor(group, exercise.name, item, unit, isBodyweight, onChange, onDone = { onGroup(null) }) }
                }
                QuietButton(
                    "Remove", KarteriaIcons.Delete, onRemove,
                    Modifier.padding(horizontal = 12.dp, vertical = 6.dp).heightIn(min = 48.dp), label = "Remove ${exercise.name}",
                )
            }
        }
    }
}

/** What there is to know at a glance. It is read out as one item, and tapping it opens or closes the card. */
@Composable
private fun Header(
    name: String,
    item: RoutineExercise,
    unit: WeightUnit,
    isBodyweight: Boolean,
    isOpen: Boolean,
    onToggle: () -> Unit,
) {
    val interactions = remember { MutableInteractionSource() }
    val rest = item.restSeconds?.takeIf { it > 0 }
    BesideOrBelow(
        gap = 10.dp,
        modifier = Modifier
            .fillMaxWidth()
            .focusOutline(interactions, ReorderableShape)
            .clickable(interactions, indication = null, onClick = onToggle)
            .clearAndSetSemantics {
                contentDescription = "$name, ${item.inWords(unit, isBodyweight)}"
                stateDescription = if (isOpen) "Expanded" else "Collapsed"
                role = Role.Button
                onClick { onToggle(); true }
            }
            .heightIn(min = 68.dp)
            .padding(top = 8.dp, end = 14.dp, bottom = 8.dp),
        first = {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(name, style = KarteriaTheme.type.body.copy(fontSize = 15.5.sp, lineHeight = 19.sp, fontWeight = FontWeight.Bold))
                if (rest != null) {
                    Text(
                        "${minutes(rest)} rest",
                        color = KarteriaTheme.colors.muted,
                        style = KarteriaTheme.type.secondary.tabular.copy(fontWeight = FontWeight.SemiBold),
                    )
                }
            }
        },
        second = { Formula(item, unit, isBodyweight) },
    )
}

/** [second] goes to the right of [first], or below it when too little width would be left for [first]. */
@Composable
internal fun BesideOrBelow(gap: Dp, first: @Composable () -> Unit, second: @Composable () -> Unit, modifier: Modifier) {
    Layout(
        content = {
            Box { first() }
            Box { second() }
        },
        modifier = modifier,
    ) { (firstPart, secondPart), constraints ->
        val space = gap.roundToPx()
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val left = constraints.maxWidth - space - secondPart.maxIntrinsicWidth(Constraints.Infinity)
        // As narrow as it can get, the first part is as wide as its longest word.
        val isBeside = left >= maxOf(constraints.maxWidth * 2 / 5, firstPart.minIntrinsicWidth(Constraints.Infinity))
        val b = secondPart.measure(loose)
        val a = firstPart.measure(if (isBeside) loose.copy(maxWidth = left) else loose)
        val content = if (isBeside) maxOf(a.height, b.height) else a.height + space / 2 + b.height
        val height = maxOf(content, constraints.minHeight)
        layout(constraints.maxWidth, height) {
            if (isBeside) {
                a.placeRelative(0, (height - a.height) / 2)
                b.placeRelative(constraints.maxWidth - b.width, (height - b.height) / 2)
            } else {
                a.placeRelative(0, (height - content) / 2)
                b.placeRelative(0, (height - content) / 2 + a.height + space / 2)
            }
        }
    }
}

/** The targets for a screen reader, as far as they are set. */
internal fun RoutineExercise.inWords(unit: WeightUnit, isBodyweight: Boolean): String {
    val weight = targetWeight?.format(unit)?.let { number ->
        val name = if (unit == WeightUnit.Kilograms) "kilogram" else "pound"
        (if (number == "1") "1 $name" else "$number ${name}s") + if (isBodyweight) " added" else ""
    }
    val rest = (restSeconds ?: 0).let { seconds ->
        listOfNotNull(
            count(seconds / 60, "minute").takeIf { seconds >= 60 },
            count(seconds % 60, "second").takeIf { seconds % 60 > 0 },
        )
    }
    return listOfNotNull(
        count(targetSets, "set"),
        count(targetReps, "rep"),
        weight ?: "bodyweight".takeIf { isBodyweight },
        rest.takeIf { it.isNotEmpty() }?.joinToString(" ", postfix = " rest"),
    ).joinToString(", ")
}

/** Sets × reps × weight, on more than one line only if there is no other way to show all of it. */
@Composable
private fun Formula(item: RoutineExercise, unit: WeightUnit, isBodyweight: Boolean) {
    val weight = item.targetWeight?.format(unit)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        BigNumber("${item.targetSets}", if (item.targetSets == 1) "set" else "sets", isFirst = true)
        BigNumber("${item.targetReps}", if (item.targetReps == 1) "rep" else "reps")
        if (weight != null) {
            BigNumber(if (isBodyweight) "+$weight" else weight, unit.symbol)
        } else if (isBodyweight) {
            BigNumber(noWeight(true), unit = null)
        }
    }
}

/** A number with its unit below it, and a × in front unless it is the first. */
@Composable
private fun BigNumber(number: String, unit: String?, isFirst: Boolean = false) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        if (!isFirst) {
            Text(
                "×",
                color = KarteriaTheme.colors.muted,
                style = KarteriaTheme.type.body.copy(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
                modifier = Modifier.alignByBaseline(),
            )
        }
        Column(Modifier.alignByBaseline(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(number, style = KarteriaTheme.type.figure, maxLines = 1, softWrap = false)
            if (unit != null) {
                Text(
                    unit,
                    color = KarteriaTheme.colors.muted,
                    style = KarteriaTheme.type.secondary.copy(fontSize = 12.sp, lineHeight = 14.sp, fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

@Composable
private fun Targets(
    name: String,
    item: RoutineExercise,
    unit: WeightUnit,
    isBodyweight: Boolean,
    open: TargetGroup?,
    onOpen: (TargetGroup?) -> Unit,
) {
    val colors = KarteriaTheme.colors
    val view = remember { BringIntoViewRequester() }
    LaunchedEffect(view) {
        // It has to have its place on the page before that can be scrolled to.
        withFrameNanos { }
        view.bringIntoView()
    }
    Column(
        Modifier
            .bringIntoViewRequester(view)
            .padding(start = 12.dp, top = 4.dp, end = 12.dp)
            .clip(Shapes.input)
            .border(1.dp, colors.line, Shapes.input),
    ) {
        for (group in TargetGroup.entries) {
            if (group.ordinal > 0) HorizontalDivider(color = colors.line)
            val isOpen = group == open
            val onClick = { onOpen(group.takeUnless { isOpen }) }
            when (group) {
                TargetGroup.SetsAndReps -> TargetRow(
                    "Sets × reps", "${item.targetSets} × ${item.targetReps}", "Sets and reps of $name", group.icon, isOpen, onClick,
                )
                TargetGroup.Weight -> TargetRow(
                    Target.Weight.label(unit, isBodyweight),
                    item.targetWeight?.format(unit) ?: noWeight(isBodyweight),
                    "Weight of $name", group.icon, isOpen, onClick, isEmpty = item.targetWeight == null,
                )
                TargetGroup.Rest -> TargetRow(
                    "Rest", item.restSeconds?.takeIf { it > 0 }?.let(::minutes) ?: "Off",
                    "Rest after $name", group.icon, isOpen, onClick,
                )
            }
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
