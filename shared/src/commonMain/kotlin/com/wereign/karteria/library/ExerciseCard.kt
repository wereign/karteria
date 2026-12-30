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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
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
import com.wereign.karteria.ui.focusOutline
import com.wereign.karteria.ui.strong
import com.wereign.karteria.ui.tabular
import com.wereign.karteria.weight.WeightUnit

/** Shown while there is no weight. */
internal fun noWeight(isBodyweight: Boolean) = if (isBodyweight) "BW" else "–"

/**
 * An exercise in the routine being edited. Closed it is short, so that dragging it past others takes
 * little. Open it has its targets ready to change, in place of the ones it shows when closed.
 * [color] is the routine's, and [onExtraHeight] gets how much shorter the open card would be if closed.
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
    onToggle: () -> Unit,
    onExtraHeight: (Int) -> Unit,
    onChange: (RoutineExercise) -> Unit,
    onRemove: () -> Unit,
    onMove: (from: Int, to: Int) -> Unit,
) {
    val colors = KarteriaTheme.colors
    val isDragged = reordering.dragged == index
    val isBodyweight = exercise.equipment == Equipment.Bodyweight
    val closedHeight = remember { intArrayOf(0) }
    Column(
        modifier = Modifier
            .reorderable(reordering, item.id, index)
            .onSizeChanged { if (isOpen) onExtraHeight(it.height - closedHeight[0]) }
            .fillMaxWidth()
            .clip(ReorderableShape)
            .background(colors.card)
            .drawBehind { drawRect(color, size = Size(6.dp.toPx(), size.height)) }
            .then(if (isDragged) Modifier.border(2.dp, colors.strongLine, ReorderableShape) else Modifier)
            .padding(start = 6.dp),
    ) {
        // Aligned to the top, so the grip stays at the finger when the card opens or closes.
        Row {
            Grip(exercise.name, index, ids, reordering, onMove, Modifier.padding(vertical = 10.dp))
            Header(exercise.name, item, unit, isBodyweight, isOpen, onToggle, onClosedHeight = { closedHeight[0] = it })
        }
        if (isOpen) {
            TargetEditor(exercise.name, item, unit, isBodyweight, onChange)
            QuietButton(
                "Remove", KarteriaIcons.Delete, onRemove,
                Modifier.padding(start = 6.dp, bottom = 6.dp).heightIn(min = 48.dp), label = "Remove ${exercise.name}",
            )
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
    onClosedHeight: (Int) -> Unit,
) {
    val interactions = remember { MutableInteractionSource() }
    val rest = item.restSeconds?.takeIf { it > 0 }
    val title = @Composable {
        Text(name, style = KarteriaTheme.type.body.copy(fontSize = 15.5.sp, lineHeight = 19.sp, fontWeight = FontWeight.Bold))
    }
    HeaderLayout(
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
            .padding(end = 14.dp),
        onClosedHeight = onClosedHeight,
        details = {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                title()
                if (rest != null) {
                    Text(
                        "${minutes(rest)} rest",
                        color = KarteriaTheme.colors.muted,
                        style = KarteriaTheme.type.secondary.tabular.copy(fontWeight = FontWeight.SemiBold),
                    )
                }
            }
        },
        numbers = { Formula(item, unit, isBodyweight) },
        title = title.takeIf { isOpen },
    )
}

/**
 * [numbers] go to the right of [details], or below them when too little width would be left for [details].
 * With a [title] only that is shown, at the place where the details would begin.
 */
@Composable
internal fun HeaderLayout(
    details: @Composable () -> Unit,
    numbers: @Composable () -> Unit,
    title: (@Composable () -> Unit)?,
    onClosedHeight: (Int) -> Unit,
    modifier: Modifier,
) {
    Layout(
        content = {
            Box { details() }
            Box { numbers() }
            if (title != null) Box { title() }
        },
        modifier = modifier,
    ) { parts, constraints ->
        val (first, second) = parts
        val gap = 10.dp.roundToPx()
        val edge = 8.dp.roundToPx()
        val width = constraints.maxWidth
        val left = width - gap - second.maxIntrinsicWidth(Constraints.Infinity)
        // As narrow as they can get, the details are as wide as their longest word.
        val isBeside = left >= maxOf(width * 2 / 5, first.minIntrinsicWidth(Constraints.Infinity))
        val firstWidth = if (isBeside) left else width
        val firstHeight = first.maxIntrinsicHeight(firstWidth)
        val secondHeight = second.maxIntrinsicHeight(width)
        val content = if (isBeside) maxOf(firstHeight, secondHeight) else firstHeight + gap / 2 + secondHeight
        val closedHeight = maxOf(content + 2 * edge, constraints.minHeight)
        onClosedHeight(closedHeight)
        val firstTop = if (isBeside) (closedHeight - firstHeight) / 2 else (closedHeight - content) / 2
        if (parts.size > 2) {
            val alone = parts[2].measure(Constraints(maxWidth = width))
            layout(width, maxOf(firstTop + alone.height + edge, constraints.minHeight)) { alone.placeRelative(0, firstTop) }
        } else {
            val a = first.measure(Constraints(maxWidth = firstWidth))
            val b = second.measure(Constraints(maxWidth = width))
            layout(width, closedHeight) {
                a.placeRelative(0, firstTop)
                if (isBeside) b.placeRelative(width - b.width, (closedHeight - b.height) / 2)
                else b.placeRelative(0, firstTop + firstHeight + gap / 2)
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

/** A row for each target, to change by typing or in steps. */
@Composable
private fun TargetEditor(
    name: String,
    item: RoutineExercise,
    unit: WeightUnit,
    isBodyweight: Boolean,
    onChange: (RoutineExercise) -> Unit,
) {
    val all = remember { BringIntoViewRequester() }
    val rows = remember { Target.entries.associateWith { BringIntoViewRequester() } }
    var typing by remember { mutableStateOf<Target?>(null) }
    LaunchedEffect(all, WindowInsets.ime.getBottom(LocalDensity.current)) {
        // It has to have its place on the page before that can be scrolled to.
        withFrameNanos { }
        all.bringIntoView()
        // Next to a keyboard there may not be room for all of it.
        typing?.let { rows.getValue(it).bringIntoView() }
    }
    // With large text every label is above its number, so that the numbers still line up.
    val isRoomy = LocalDensity.current.fontScale <= 1.1f
    Column(Modifier.bringIntoViewRequester(all).padding(start = 14.dp, end = 12.dp)) {
        for (target in Target.entries) {
            val label = if (target == Target.Rest && typing != target) "Rest" else target.label(unit, isBodyweight)
            val row = Modifier
                .bringIntoViewRequester(rows.getValue(target))
                .onFocusChanged { if (it.hasFocus) typing = target else if (typing == target) typing = null }
                .fillMaxWidth()
                .heightIn(min = 52.dp)
            val stepper = @Composable { TargetStepper(target, name, item, unit, isBodyweight, onChange) }
            if (isRoomy) {
                Row(row, verticalAlignment = Alignment.CenterVertically) {
                    Text(label, Modifier.weight(1f), style = KarteriaTheme.type.body.strong)
                    stepper()
                }
            } else {
                Column(row.padding(bottom = 8.dp)) {
                    Text(label, style = KarteriaTheme.type.body.strong)
                    stepper()
                }
            }
        }
    }
}

@Composable
private fun TargetStepper(
    target: Target,
    name: String,
    item: RoutineExercise,
    unit: WeightUnit,
    isBodyweight: Boolean,
    onChange: (RoutineExercise) -> Unit,
) {
    var steps by remember { mutableIntStateOf(0) }
    fun step(direction: Int) {
        onChange(item.stepped(target, direction, unit))
        steps++
    }
    val what = target.name.lowercase()
    val background = KarteriaTheme.colors.raisedCard
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        IconAction(KarteriaIcons.Minus, "Decrease $what for $name", { step(-1) }, size = 48.dp, background = background)
        NumberField(
            target, item, unit, if (target == Target.Rest) "Rest after $name" else "${target.name} of $name", noWeight(isBodyweight), onChange,
            // Wide enough for any number, so the buttons stay where they are.
            Modifier.width(with(LocalDensity.current) { 76.sp.toDp() }), steps,
            shown = item.restSeconds?.takeIf { it > 0 }.let { if (it == null) "Off" else minutes(it) }.takeIf { target == Target.Rest },
        )
        IconAction(KarteriaIcons.Plus, "Increase $what for $name", { step(1) }, size = 48.dp, background = background)
    }
}

@Composable
private fun Grip(
    name: String,
    index: Int,
    ids: List<String>,
    reordering: Reordering,
    onMove: (Int, Int) -> Unit,
    modifier: Modifier,
) {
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
        modifier = modifier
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
