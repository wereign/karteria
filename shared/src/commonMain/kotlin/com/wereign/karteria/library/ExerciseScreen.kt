package com.wereign.karteria.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.wereign.karteria.data.Exercise
import com.wereign.karteria.ui.IconAction
import com.wereign.karteria.ui.KarteriaIcons
import com.wereign.karteria.ui.KarteriaTheme
import com.wereign.karteria.ui.QuietButton
import com.wereign.karteria.ui.Screen
import com.wereign.karteria.ui.Spacing

@Composable
internal fun ExerciseScreen(
    exercise: Exercise,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onArchive: () -> Unit,
    onRestore: () -> Unit,
) {
    val colors = KarteriaTheme.colors
    Screen(
        exercise.name,
        onBack,
        action = { IconAction(KarteriaIcons.Edit, "Edit", onEdit, size = 48.dp, background = colors.raisedCard) },
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(Spacing.gap),
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 24.dp),
        ) {
            val secondary = exercise.secondaryMuscles.names().ifEmpty { "None" }
            Text(
                "${exercise.equipment}. Primary: ${exercise.primaryMuscles.names()}. Secondary: $secondary.",
                color = colors.muted,
            )
            Text("No sessions yet. Its history starts the first time you log it.", color = colors.muted)
            if (exercise.archived) {
                QuietButton("Restore exercise", KarteriaIcons.Restore, onRestore, Modifier.align(Alignment.CenterHorizontally))
            } else {
                QuietButton("Archive exercise", KarteriaIcons.Archive, onArchive, Modifier.align(Alignment.CenterHorizontally))
            }
        }
    }
}
