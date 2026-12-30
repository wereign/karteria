package com.wereign.karteria.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.use
import com.wereign.karteria.data.Theme
import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue
import org.jetbrains.skia.EncodedImageFormat

/** Everything in the shared look on one sheet, for checking by eye. It isn't part of the app. */
class LookSheet {
    @Test
    fun renderBothThemes() {
        for (theme in listOf(Theme.Dark, Theme.Light)) {
            val file = File("build/look/look-${theme.name.lowercase()}.png")
            file.parentFile.mkdirs()
            ImageComposeScene(width = 840, height = 2620, density = Density(2f)) {
                KarteriaTheme(theme) { Sheet() }
            }.use { scene ->
                scene.render()
                file.writeBytes(checkNotNull(scene.render(1_000_000_000).encodeToData(EncodedImageFormat.PNG)).bytes)
            }
            assertTrue(file.length() > 0)
        }
    }
}

@Composable
private fun Sheet() {
    val colors = KarteriaTheme.colors
    val type = KarteriaTheme.type
    Column(
        verticalArrangement = Arrangement.spacedBy(Spacing.gap),
        modifier = Modifier.background(colors.background).padding(Spacing.page).padding(bottom = 28.dp),
    ) {
        Text("Heading one 34", style = type.h1)
        Text("Heading two 21", style = type.h2)
        Text("Heading three 18", style = type.h3)
        Text("Body text at 16, kartería.")
        Text("Secondary text at 14, muted.", style = type.secondary, color = colors.muted)
        Column {
            Text("111.25 kg  tabular", style = type.body.tabular)
            Text("888.88 kg  tabular", style = type.body.tabular)
            Text("111.25 kg  default", style = type.body)
            Text("888.88 kg  default", style = type.body)
        }
        Text("Danger text", color = colors.danger)

        val swatches = listOf(
            "bg" to colors.background, "card" to colors.card, "card2" to colors.raisedCard, "line" to colors.line,
            "line2" to colors.strongLine, "ink" to colors.ink, "muted" to colors.muted, "primary" to colors.primary,
        )
        for (row in swatches.chunked(4)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((name, color) in row) Swatch(name, color, Modifier.weight(1f))
            }
        }
        Text("Routine colours, then as drawn on the page", style = type.secondary, color = colors.muted)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (routine in RoutineColor.entries) Swatch(routine.label, routine.color, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (routine in RoutineColor.entries) {
                val shown = visibleOn(routine.color, colors.background, colors.ink)
                Box(Modifier.weight(1f).height(16.dp).background(shown))
            }
        }

        val icons = with(KarteriaIcons) { listOf(Workout, History, Library, Account, Plus, Next, Close, Edit, Copy, Archive) }
        for (row in icons.chunked(5)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                for (icon in row) IconSample(icon)
            }
        }

        val fills = RoutineColor.entries.map { it.color } + colors.card + colors.raisedCard
        for (row in ExerciseFigure.entries.zip(fills).chunked(3)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((figure, fill) in row) {
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.clip(Shapes.heroCard).background(fill).padding(12.dp)) {
                            FigureImage(figure, onColor(fill))
                        }
                        Text(figure.label, style = type.secondary)
                    }
                }
            }
        }

        Card(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.gap)) {
                Text("Card", style = type.h3)
                TextInput("62.5", {}, "Weight", Modifier.fillMaxWidth())
                SecondaryButton("Add set", {})
            }
        }
        PrimaryButton("Start workout", {})
    }
}

@Composable
private fun Swatch(name: String, color: Color, modifier: Modifier) {
    Box(modifier.height(44.dp).background(color).padding(6.dp)) {
        Text(name, color = onColor(color), style = KarteriaTheme.type.secondary)
    }
}

@Composable
private fun IconSample(icon: ImageVector) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, contentDescription = null, Modifier.size(40.dp))
        Text(icon.name, style = KarteriaTheme.type.secondary)
    }
}
