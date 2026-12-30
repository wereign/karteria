package com.wereign.karteria.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.wereign.karteria.data.Routine
import com.wereign.karteria.ui.ExerciseFigure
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
import kotlinx.coroutines.flow.first

private val CARD_GAP = 10.dp

@Composable
internal fun RoutineEditorScreen(
    editor: RoutineEditor,
    library: LibraryData,
    onBack: () -> Unit,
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

    var adding by rememberSaveable(stateSaver = AddDraft.Saver) { mutableStateOf<AddDraft?>(null) }
    // The one card that is open, by the ID of its item.
    var openItem by rememberSaveable { mutableStateOf<String?>(null) }
    val room = rememberRoomForClosing(scroll, reordering, index = exercises.indexOfFirst { it.id == openItem }, onClose = { openItem = null })
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = openItem != null,
        onBackCompleted = { openItem = null },
    )

    // A new exercise takes a moment to reach the library, and shows up only then.
    if (editor.hasNewExercise && exercises.all { library.exercise(it.exerciseId) != null }) {
        LaunchedEffect(editor) {
            // It has to be on the page before it can scroll there.
            withFrameNanos { }
            scroll.scrollTo(Int.MAX_VALUE)
            editor.hasNewExercise = false
        }
    }
    adding?.let { draft ->
        AddExerciseSheet(
            draft,
            library,
            alreadyIn = exercises.map { it.exerciseId }.toSet(),
            onChange = { change -> adding = adding?.let(change) },
            onClose = { adding = null },
            onAdd = { exercise, targets ->
                editor.add(exercise, isChanged = exercise != library.exercise(exercise.id), targets)
                adding = null
            },
        )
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
            Column(Modifier.padding(top = room.above, bottom = room.below), verticalArrangement = Arrangement.spacedBy(CARD_GAP)) {
                val ids = exercises.map { it.id }
                exercises.forEachIndexed { index, item ->
                    val exercise = library.exercise(item.exerciseId) ?: return@forEachIndexed
                    key(item.id) {
                        ExerciseCard(
                            exercise, item, index, ids, library.settings.weightUnit, routine.visibleColor(), reordering,
                            isOpen = item.id == openItem,
                            onToggle = { openItem = item.id.takeIf { it != openItem } },
                            onExtraHeight = { room.extraHeight = it },
                            onChange = editor::change,
                            onRemove = { editor.remove(item) },
                            onMove = editor::move,
                        )
                    }
                }
                AddExerciseButton(isFirst = exercises.isEmpty(), color = routine.visibleColor(), onClick = { adding = AddDraft() })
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

/**
 * Dragging starts by closing the open card. Until the drag is over, empty space takes the place of what is
 * gone, so that nothing moves under the finger.
 */
private class RoomForClosing {
    var above by mutableStateOf(0.dp)
    var below by mutableStateOf(0.dp)
    var extraHeight = 0
}

/** [index] is that of the open card, or -1. */
@Composable
private fun rememberRoomForClosing(scroll: ScrollState, reordering: Reordering, index: Int, onClose: () -> Unit): RoomForClosing {
    val room = remember { RoomForClosing() }
    val density = LocalDensity.current
    val dragged = reordering.dragged
    LaunchedEffect(dragged != null) {
        if (dragged != null && index >= 0) {
            val height = with(density) { room.extraHeight.toDp() }
            if (index < dragged) room.above = height else room.below = height
            onClose()
        } else if (dragged == null) {
            // At the start of a frame, so that the page scrolls and shrinks at once.
            withFrameNanos {
                scroll.dispatchRawDelta(-with(density) { room.above.toPx() })
                room.above = 0.dp
                room.below = 0.dp
            }
        }
    }
    return room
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
private fun AddExerciseButton(isFirst: Boolean, color: Color, onClick: () -> Unit) {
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
            Text("Add your first exercise", style = KarteriaTheme.type.h3, textAlign = TextAlign.Center)
            MutedText("Pick one and set its targets.")
        }
    } else {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
            modifier = frame.heightIn(min = 56.dp).padding(horizontal = 14.dp),
        ) {
            PlusCircle(color, Modifier.size(32.dp))
            Text("Add exercise", style = KarteriaTheme.type.body.copy(fontWeight = FontWeight.Bold))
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
