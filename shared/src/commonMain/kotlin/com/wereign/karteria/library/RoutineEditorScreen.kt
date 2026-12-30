package com.wereign.karteria.library

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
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
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wereign.karteria.data.Equipment
import com.wereign.karteria.data.Exercise
import com.wereign.karteria.data.Routine
import com.wereign.karteria.data.RoutineExercise
import com.wereign.karteria.ui.ExerciseFigure
import com.wereign.karteria.ui.IconAction
import com.wereign.karteria.ui.KarteriaIcons
import com.wereign.karteria.ui.KarteriaTheme
import com.wereign.karteria.ui.Labeled
import com.wereign.karteria.ui.MutedText
import com.wereign.karteria.ui.Screen
import com.wereign.karteria.ui.SecondaryButton
import com.wereign.karteria.ui.SectionTitle
import com.wereign.karteria.ui.Shapes
import com.wereign.karteria.ui.TextInput
import com.wereign.karteria.ui.WideButton
import com.wereign.karteria.ui.focusOutline
import com.wereign.karteria.ui.onColor
import com.wereign.karteria.ui.shrinkWhenPressed
import com.wereign.karteria.ui.tabular
import com.wereign.karteria.weight.Weight
import com.wereign.karteria.weight.WeightUnit
import kotlinx.coroutines.flow.first

private val CARD_GAP = 12.dp

@Composable
internal fun RoutineEditorScreen(
    editor: RoutineEditor,
    library: LibraryData,
    onBack: () -> Unit,
    onAddExercises: () -> Unit,
    onDuplicate: () -> Unit,
    onArchive: () -> Unit,
    onRestoreInstead: (Routine) -> Unit,
) {
    val routine = editor.routine
    val exercises = editor.exercises
    val scroll = rememberScrollState()
    val reordering = rememberReordering(scroll, with(LocalDensity.current) { CARD_GAP.toPx() })
    val sets = exercises.sumOf { it.targetSets }
    val totals = count(exercises.size, "exercise") + if (sets > 0) " · ${count(sets, "set")}" else ""

    if (editor.hasNewExercises) {
        LaunchedEffect(editor) {
            // They have to be on the page before it can scroll to them.
            withFrameNanos { }
            scroll.scrollTo(Int.MAX_VALUE)
            editor.hasNewExercises = false
        }
    }

    Screen(editor.mode.title, onBack, subtitle = totals.takeIf { routine != null }) {
        if (routine == null) return@Screen
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .reorderingViewport(reordering)
                .verticalScroll(scroll)
                .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 24.dp),
        ) {
            Labeled("Name") {
                TextInput(
                    routine.name,
                    onValueChange = editor::rename,
                    label = "Name",
                    placeholder = "For example, Push day",
                    style = KarteriaTheme.type.body.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold),
                    keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                )
            }
            editor.archivedNamesake(library.routines)?.let { namesake ->
                NamesakeCard(namesake, onRestore = { onRestoreInstead(namesake) }, onKeepBoth = editor::keepBoth)
            }
            Labeled("Description") {
                TextInput(
                    routine.description.orEmpty(),
                    onValueChange = editor::describe,
                    label = "Description",
                    placeholder = "Optional, for example how heavy to go",
                    minLines = 2,
                    keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences),
                )
            }
            ColorAndFigure(
                routine.color,
                ExerciseFigure.fromKey(routine.figure) ?: ExerciseFigure.Press,
                onColor = editor::setColor,
                onFigure = editor::setFigure,
            )
            SectionTitle("Exercises", Modifier.padding(top = 6.dp), style = KarteriaTheme.type.h2)
            Column(verticalArrangement = Arrangement.spacedBy(CARD_GAP)) {
                val ids = exercises.map { it.id }
                exercises.forEachIndexed { index, item ->
                    val exercise = library.exercise(item.exerciseId) ?: return@forEachIndexed
                    key(item.id) {
                        ExerciseCard(
                            exercise, item, index, ids, library.settings.weightUnit, reordering,
                            onChange = editor::change,
                            onRemove = { editor.remove(item) },
                            onMove = editor::move,
                        )
                    }
                }
                AddExercisesButton(isFirst = exercises.isEmpty(), color = routine.visibleColor(), onClick = onAddExercises)
            }
            if (editor.isSaved) {
                Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    val background = KarteriaTheme.colors.card
                    WideButton("Duplicate", KarteriaIcons.Copy, onDuplicate, Modifier.weight(1f), background)
                    WideButton("Archive", KarteriaIcons.Archive, onArchive, Modifier.weight(1f), background)
                }
            }
        }
    }
}

@Composable
private fun NamesakeCard(namesake: Routine, onRestore: () -> Unit, onKeepBoth: () -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth().clip(Shapes.card).background(KarteriaTheme.colors.card).padding(16.dp),
    ) {
        Text("You have an archived routine called ${namesake.name}.")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SecondaryButton("Restore it", onRestore, Modifier.weight(1f))
            SecondaryButton("Keep both", onKeepBoth, Modifier.weight(1f))
        }
    }
}

@Composable
private fun AddExercisesButton(isFirst: Boolean, color: Color, onClick: () -> Unit) {
    val colors = KarteriaTheme.colors
    val interactions = remember { MutableInteractionSource() }
    val frame = Modifier
        .fillMaxWidth()
        .shrinkWhenPressed(interactions)
        .focusOutline(interactions, Shapes.card)
        .dashedBorder(colors.strongLine)
        .clip(Shapes.card)
        .clickable(interactions, indication = null, role = Role.Button, onClick = onClick)
    if (isFirst) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = frame.padding(horizontal = 20.dp, vertical = 30.dp),
        ) {
            PlusCircle(color, Modifier.size(52.dp))
            Text("Add your first exercises", style = KarteriaTheme.type.h3, textAlign = TextAlign.Center)
            MutedText("Pick as many as you like in one go.")
        }
    } else {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
            modifier = frame.heightIn(min = 56.dp).padding(horizontal = 14.dp),
        ) {
            PlusCircle(color, Modifier.size(32.dp))
            Text("Add exercises", style = KarteriaTheme.type.body.copy(fontWeight = FontWeight.Bold))
        }
    }
}

@Composable
private fun PlusCircle(color: Color, modifier: Modifier) {
    Box(modifier.clip(CircleShape).background(color), contentAlignment = Alignment.Center) {
        Icon(KarteriaIcons.Plus, contentDescription = null, tint = onColor(color))
    }
}

private fun Modifier.dashedBorder(color: Color) = drawBehind {
    val width = 2.dp.toPx()
    drawRoundRect(
        color,
        topLeft = Offset(width / 2, width / 2),
        size = Size(size.width - width, size.height - width),
        cornerRadius = CornerRadius(24.dp.toPx() - width / 2),
        style = Stroke(width, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx()))),
    )
}

@Composable
private fun ExerciseCard(
    exercise: Exercise,
    item: RoutineExercise,
    index: Int,
    ids: List<String>,
    unit: WeightUnit,
    reordering: Reordering,
    onChange: (RoutineExercise) -> Unit,
    onRemove: () -> Unit,
    onMove: (from: Int, to: Int) -> Unit,
) {
    val colors = KarteriaTheme.colors
    val isDragged = reordering.dragged == index
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .reorderable(reordering, item.id, index)
            .fillMaxWidth()
            .clip(Shapes.card)
            .background(colors.card)
            .then(if (isDragged) Modifier.border(2.dp, colors.strongLine, Shapes.card) else Modifier)
            .padding(top = 10.dp, bottom = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp)) {
            Grip(exercise.name, index, ids, reordering, onMove)
            Column(Modifier.weight(1f)) {
                SectionTitle(exercise.name)
                MutedText(exercise.primaryMuscles.names())
            }
            IconAction(KarteriaIcons.Delete, "Remove ${exercise.name}", onRemove, tint = colors.muted)
        }
        Row(Modifier.padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val tile = Modifier.weight(1f)
            NumberTile(
                "Sets", "Sets of ${exercise.name}", "${item.targetSets}", wholeNumber(2),
                { onChange(item.copy(targetSets = it.atLeastOne())) }, tile,
            )
            NumberTile(
                "Reps", "Reps of ${exercise.name}", "${item.targetReps}", wholeNumber(3),
                { onChange(item.copy(targetReps = it.atLeastOne())) }, tile,
            )
            NumberTile(
                if (exercise.equipment == Equipment.Bodyweight) "Added ${unit.symbol}" else "Weight (${unit.symbol})",
                "Weight of ${exercise.name}", item.targetWeight?.format(unit).orEmpty(), weightNumber,
                { onChange(item.copy(targetWeight = Weight.parse(it, unit))) }, tile, KeyboardType.Decimal,
            )
            NumberTile(
                "Rest (sec)", "Rest after ${exercise.name}", "${item.restSeconds ?: 0}", wholeNumber(4),
                { onChange(item.copy(restSeconds = it.toIntOrNull() ?: 0)) }, tile,
            )
        }
    }
}

private fun wholeNumber(digits: Int) = Regex("[0-9]{0,$digits}")
private val weightNumber = Regex("[0-9]{0,5}([.,][0-9]{0,2})?")
private fun String.atLeastOne() = (toIntOrNull() ?: 1).coerceAtLeast(1)

@Composable
private fun Grip(name: String, index: Int, ids: List<String>, reordering: Reordering, onMove: (Int, Int) -> Unit) {
    val interactions = remember { MutableInteractionSource() }
    val haptics = LocalHapticFeedback.current

    fun moveBy(step: Int): Boolean {
        if (index + step !in ids.indices) return false
        onMove(index, index + step)
        haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
        return true
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(44.dp)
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

/**
 * A number with its name above it. Tapping anywhere on the tile selects the number, so typing
 * replaces it. While typing it may be empty or unfinished, and afterwards it shows what was saved.
 */
@Composable
private fun NumberTile(
    label: String,
    description: String,
    number: String,
    allowed: Regex,
    onChange: (String) -> Unit,
    modifier: Modifier,
    keyboard: KeyboardType = KeyboardType.Number,
) {
    val colors = KarteriaTheme.colors
    val style = KarteriaTheme.type.body.tabular.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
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
        value = typed ?: TextFieldValue(number),
        onValueChange = { new ->
            if (allowed.matches(new.text)) {
                val isChanged = new.text != (typed?.text ?: number)
                typed = new
                if (isChanged) onChange(new.text)
            }
        },
        singleLine = true,
        textStyle = style.copy(color = colors.ink),
        cursorBrush = SolidColor(colors.ink),
        keyboardOptions = KeyboardOptions(keyboardType = keyboard, imeAction = ImeAction.Next),
        interactionSource = interactions,
        modifier = modifier
            .onFocusChanged { typed = if (it.isFocused) typed ?: TextFieldValue(number) else null }
            .semantics { contentDescription = description },
        decorationBox = { field ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier
                    .clip(Shapes.input)
                    .background(colors.raisedCard)
                    .then(if (typed != null) Modifier.border(2.dp, colors.ink, Shapes.input) else Modifier)
                    .padding(start = 2.dp, top = 9.dp, end = 2.dp, bottom = 9.dp),
            ) {
                // Shrinks rather than losing its end, which is where the unit is.
                BasicText(
                    label,
                    style = KarteriaTheme.type.secondary.copy(color = colors.muted, fontWeight = FontWeight.Medium),
                    maxLines = 1,
                    softWrap = false,
                    autoSize = TextAutoSize.StepBased(minFontSize = 6.sp, maxFontSize = 13.sp, stepSize = 0.5.sp),
                    // The same height at any size, so the numbers stay level.
                    modifier = Modifier.height(with(LocalDensity.current) { 16.sp.toDp() }).wrapContentHeight(),
                )
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    if ((typed?.text ?: number).isEmpty()) Text("–", color = colors.muted, style = style)
                    field()
                }
            }
        },
    )
}
