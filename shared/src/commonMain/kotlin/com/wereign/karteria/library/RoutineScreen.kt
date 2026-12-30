package com.wereign.karteria.library

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wereign.karteria.data.Routine
import com.wereign.karteria.data.RoutineExercise
import com.wereign.karteria.pages.Page
import com.wereign.karteria.pages.PageTitle
import com.wereign.karteria.ui.KarteriaTheme
import com.wereign.karteria.ui.ListRow
import com.wereign.karteria.ui.MutedText
import com.wereign.karteria.ui.RowText
import com.wereign.karteria.ui.Screen
import com.wereign.karteria.ui.SectionTitle
import com.wereign.karteria.ui.Shapes
import com.wereign.karteria.ui.Spacing
import com.wereign.karteria.ui.colorFromHex
import com.wereign.karteria.ui.onColor
import com.wereign.karteria.ui.visibleOn

/** Until workouts can be started, this page only opens routines. */
@Composable
internal fun WorkoutPage(library: LibraryData, onOpen: (Routine) -> Unit) {
    val routines = library.routines.filter { !it.archived }
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, top = 28.dp, end = 16.dp, bottom = 24.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item("title") { Box(Modifier.padding(bottom = Spacing.gap)) { PageTitle(Page.Workout) } }
        if (routines.isEmpty()) {
            item("none") { Text("No routines yet. Create one in the Library.", color = KarteriaTheme.colors.muted) }
        }
        itemsIndexed(routines, key = { _, routine -> routine.id }) { index, routine ->
            ListRow(index, routines.size, onClick = { onOpen(routine) }) {
                RoutineRing(routine)
                RowText(routine.displayName, *listOfNotNull(routine.description).toTypedArray())
            }
        }
    }
}

/** A routine to read, not to change. */
@Composable
internal fun RoutineScreen(routine: Routine, library: LibraryData, onBack: () -> Unit, onOpenExercise: (String) -> Unit) {
    val planned = library.exercisesOf(routine)
    Screen(routine.displayName, onBack) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, top = 4.dp, end = 16.dp, bottom = 24.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            item("card") { HeroCard(routine, count(planned.size, "exercise")) }
            item("title") { SectionTitle("Exercises", Modifier.padding(top = 20.dp, bottom = Spacing.gap)) }
            if (planned.isEmpty()) item("none") { MutedText("No exercises yet. Add some in the Library.") }
            itemsIndexed(planned, key = { _, exercise -> exercise.id }) { index, item ->
                PlannedExercise(index, planned.size, item, library, onOpenExercise)
            }
        }
    }
}

@Composable
private fun PlannedExercise(index: Int, count: Int, item: RoutineExercise, library: LibraryData, onOpen: (String) -> Unit) {
    val exercise = library.exercise(item.exerciseId) ?: return
    ListRow(index, count, onClick = { onOpen(exercise.id) }) {
        RowText(exercise.name, item.target(library.settings.weightUnit), "${item.rest} · ${exercise.primaryMuscles.names()}")
    }
}

@Composable
private fun HeroCard(routine: Routine, count: String) {
    val color = colorFromHex(routine.color)
    val content = onColor(color)
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(Shapes.heroCard)
            .background(color)
            .drawBehind { plate(Offset(size.width - 32.dp.toPx(), 72.dp.toPx()), 94.dp.toPx(), content) }
            .heightIn(min = 148.dp)
            .padding(18.dp),
    ) {
        Text(count, color = content, style = KarteriaTheme.type.h2.copy(fontSize = 22.sp, fontWeight = FontWeight.ExtraBold))
        routine.description?.let { description ->
            Text(
                description,
                color = content,
                style = KarteriaTheme.type.body.copy(fontSize = 15.sp, lineHeight = 21.sp, fontWeight = FontWeight.Medium),
                modifier = Modifier.widthIn(max = 196.dp),
            )
        }
    }
}

/** A weight plate that shows faintly through whatever is behind it. */
private fun DrawScope.plate(center: Offset, radius: Float, color: Color) {
    drawCircle(color.copy(alpha = 0.16f), radius, center)
    for (ring in listOf(0.88f, 0.52f)) {
        drawCircle(color.copy(alpha = 0.35f), radius * ring, center, style = Stroke(2.dp.toPx()))
    }
    drawCircle(color.copy(alpha = 0.35f), radius * 0.2f, center)
}

/** A routine's colour in the shape of a plate, made visible on the page it is on. */
@Composable
internal fun RoutineRing(routine: Routine) {
    val color = routine.visibleColor()
    Box(
        Modifier.size(36.dp).drawBehind {
            val width = 11.dp.toPx()
            drawCircle(color, (size.minDimension - width) / 2, style = Stroke(width))
        },
    )
}

@Composable
internal fun Routine.visibleColor(): Color {
    val colors = KarteriaTheme.colors
    return visibleOn(colorFromHex(color), colors.background, colors.ink)
}
