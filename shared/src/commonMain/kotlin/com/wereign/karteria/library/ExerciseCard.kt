package com.wereign.karteria.library

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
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
import com.wereign.karteria.ui.focusOutline
import com.wereign.karteria.ui.strong
import com.wereign.karteria.ui.tabular
import com.wereign.karteria.weight.Weight
import com.wereign.karteria.weight.WeightUnit
import kotlinx.coroutines.flow.first

/** An exercise in the routine being edited, with a row for each target. [color] is the routine's. */
@Composable
internal fun ExerciseCard(
    exercise: Exercise,
    item: RoutineExercise,
    index: Int,
    ids: List<String>,
    unit: WeightUnit,
    color: Color,
    reordering: Reordering,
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
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    for (muscle in exercise.primaryMuscles) MuscleChip(muscle)
                }
            }
            IconAction(KarteriaIcons.Delete, "Remove ${exercise.name}", onRemove, Modifier.size(48.dp), tint = colors.muted)
        }
        HorizontalDivider(Modifier.padding(start = 12.dp, top = 12.dp, end = 12.dp, bottom = 12.dp), color = colors.line)
        Column(
            Modifier
                .padding(horizontal = 12.dp)
                .clip(Shapes.input)
                .border(1.dp, colors.line, Shapes.input),
        ) {
            TargetRow("Sets × reps", KarteriaIcons.Library) { focus ->
                ValuePill {
                    NumberField(
                        "Sets of ${exercise.name}", "${item.targetSets}", wholeNumber(2),
                        { onChange(item.copy(targetSets = it.atLeastOne())) }, Modifier.focusRequester(focus),
                    )
                    Text("×", color = colors.muted, style = valueStyle())
                    NumberField(
                        "Reps of ${exercise.name}", "${item.targetReps}", wholeNumber(3),
                        { onChange(item.copy(targetReps = it.atLeastOne())) },
                    )
                }
            }
            HorizontalDivider(color = colors.line)
            TargetRow(
                if (isBodyweight) "Added ${unit.symbol}" else "Weight (${unit.symbol})",
                KarteriaIcons.Workout,
            ) { focus ->
                ValuePill {
                    NumberField(
                        "Weight of ${exercise.name}", item.targetWeight?.format(unit).orEmpty(), weightNumber,
                        { onChange(item.copy(targetWeight = Weight.parse(it, unit))) }, Modifier.focusRequester(focus),
                        placeholder = if (isBodyweight) "BW" else "–",
                        keyboard = KeyboardType.Decimal,
                    )
                }
            }
            HorizontalDivider(color = colors.line)
            var isEditingRest by remember { mutableStateOf(false) }
            TargetRow(if (isEditingRest) "Rest (sec)" else "Rest", KarteriaIcons.Stopwatch) { focus ->
                ValuePill {
                    val seconds = item.restSeconds ?: 0
                    NumberField(
                        "Rest after ${exercise.name}", "$seconds", wholeNumber(4),
                        { onChange(item.copy(restSeconds = it.toIntOrNull() ?: 0)) },
                        Modifier.focusRequester(focus).onFocusChanged { isEditingRest = it.isFocused },
                        shown = if (seconds == 0) "Off" else minutes(seconds),
                    )
                }
            }
        }
    }
}

private fun wholeNumber(digits: Int) = Regex("[0-9]{0,$digits}")
private val weightNumber = Regex("[0-9]{0,5}([.,][0-9]{0,2})?")
private fun String.atLeastOne() = (toIntOrNull() ?: 1).coerceAtLeast(1)

@Composable
private fun MuscleChip(muscle: Muscle) {
    val colors = KarteriaTheme.colors
    val shape = RoundedCornerShape(10.dp)
    Text(
        muscle.displayName,
        style = KarteriaTheme.type.secondary.strong.copy(fontSize = 13.sp),
        modifier = Modifier.border(1.dp, KarteriaTheme.colors.strongLine, shape).padding(horizontal = 9.dp, vertical = 3.dp),
    )
}

/** Tapping anywhere on the row goes to its number, which gets the focus requester. */
@Composable
private fun TargetRow(label: String, icon: ImageVector, value: @Composable (FocusRequester) -> Unit) {
    val focus = remember { FocusRequester() }
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(focus) { detectTapGestures { focus.requestFocus() } }
            .padding(start = 12.dp, top = 4.dp, end = 10.dp, bottom = 4.dp),
    ) {
        Box(
            Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(KarteriaTheme.colors.raisedCard),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
        }
        Text(label, Modifier.weight(1f), style = KarteriaTheme.type.body.strong)
        value(focus)
    }
}

/** Easier to hit than it looks: the numbers in it also take taps just above and below. */
@Composable
private fun ValuePill(content: @Composable () -> Unit) {
    var isFocused by remember { mutableStateOf(false) }
    val background = KarteriaTheme.colors.raisedCard
    val ring = KarteriaTheme.colors.ink
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .onFocusChanged { isFocused = it.hasFocus }
            .drawBehind {
                val top = 4.dp.toPx()
                val pill = Size(size.width, size.height - 2 * top)
                drawRoundRect(background, Offset(0f, top), pill, CornerRadius(pill.height / 2))
                if (isFocused) {
                    val line = 2.dp.toPx()
                    drawRoundRect(
                        ring,
                        topLeft = Offset(line / 2, top + line / 2),
                        size = Size(pill.width - line, pill.height - line),
                        cornerRadius = CornerRadius((pill.height - line) / 2),
                        style = Stroke(line),
                    )
                }
            },
    ) { content() }
}

@Composable
private fun valueStyle() =
    KarteriaTheme.type.body.tabular.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)

/**
 * Going to the field selects its number, so typing replaces it. While typing it may be empty or
 * unfinished, and afterwards it shows what was saved, as [shown].
 */
@Composable
private fun NumberField(
    description: String,
    number: String,
    allowed: Regex,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    shown: String = number,
    placeholder: String = "–",
    padding: PaddingValues = PaddingValues(horizontal = 14.dp),
    keyboard: KeyboardType = KeyboardType.Number,
) {
    val style = valueStyle()
    val color = KarteriaTheme.colors.ink
    var typed by remember { mutableStateOf<TextFieldValue?>(null) }
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    if (typed != null) {
        LaunchedEffect(Unit) {
            // The tap or click that gives focus also places the cursor, so select once it is over.
            snapshotFlow { pressed }.first { !it }
            withFrameNanos { }
            typed = typed?.let { it.copy(selection = TextRange(0, it.text.length)) }
        }
    }
    BasicTextField(
        value = typed ?: TextFieldValue(shown),
        onValueChange = { new ->
            if (allowed.matches(new.text)) {
                val isChanged = new.text != (typed?.text ?: number)
                typed = new
                if (isChanged) onChange(new.text)
            }
        },
        singleLine = true,
        textStyle = style.copy(color = color),
        cursorBrush = SolidColor(color),
        keyboardOptions = KeyboardOptions(keyboardType = keyboard, imeAction = ImeAction.Next),
        interactionSource = interactions,
        modifier = modifier
            .onFocusChanged { typed = if (it.isFocused) typed ?: TextFieldValue(number) else null }
            .semantics { contentDescription = description },
        decorationBox = { field ->
            val text = typed?.text ?: shown
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.heightIn(min = 48.dp).padding(padding).widthIn(min = 16.dp),
            ) {
                if (text.isEmpty()) Text(placeholder, color = KarteriaTheme.colors.muted, style = style)
                // An input is as wide as ten letters by itself, so this makes it as wide as its text and cursor.
                Text(text, Modifier.alpha(0f).clearAndSetSemantics { }.padding(horizontal = 2.dp), style = style, maxLines = 1)
                Box(Modifier.matchParentSize(), contentAlignment = Alignment.Center) { field() }
            }
        },
    )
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
