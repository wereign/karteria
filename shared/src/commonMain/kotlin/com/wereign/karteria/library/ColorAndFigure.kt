package com.wereign.karteria.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wereign.karteria.ui.ColorPicker
import com.wereign.karteria.ui.DarkColors
import com.wereign.karteria.ui.ExerciseFigure
import com.wereign.karteria.ui.FigureImage
import com.wereign.karteria.ui.KarteriaIcons
import com.wereign.karteria.ui.KarteriaTheme
import com.wereign.karteria.ui.MIN_FIGURE_CONTRAST_ON_BLACK
import com.wereign.karteria.ui.MutedText
import com.wereign.karteria.ui.RoutineColor
import com.wereign.karteria.ui.Shapes
import com.wereign.karteria.ui.colorFromHex
import com.wereign.karteria.ui.focusOutline
import com.wereign.karteria.ui.hexFromText
import com.wereign.karteria.ui.onColor
import com.wereign.karteria.ui.strong
import com.wereign.karteria.ui.toHex
import com.wereign.karteria.ui.visibleOn

/** How a routine looks. Folded away at first. [onColor] is also told whether the colour is final. */
@Composable
internal fun ColorAndFigure(
    hex: String,
    figure: ExerciseFigure,
    onColor: (hex: String, isFinal: Boolean) -> Unit,
    onFigure: (ExerciseFigure) -> Unit,
) {
    var open by rememberSaveable { mutableStateOf(false) }
    val interactions = remember { MutableInteractionSource() }
    Column(Modifier.fillMaxWidth().clip(Shapes.card).background(KarteriaTheme.colors.card)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .focusOutline(interactions, Shapes.card)
                .clickable(interactions, indication = null, role = Role.Button) { open = !open }
                .semantics {
                    heading()
                    stateDescription = if (open) "Open" else "Closed"
                }
                .padding(start = 12.dp, top = 12.dp, end = 16.dp, bottom = 12.dp),
        ) {
            FigureTile(figure, colorFromHex(hex), onColor(colorFromHex(hex)), Modifier.size(56.dp).clip(Shapes.input))
            Text("Colour and figure", style = KarteriaTheme.type.h3, modifier = Modifier.weight(1f))
            Icon(
                KarteriaIcons.Down,
                contentDescription = null,
                tint = KarteriaTheme.colors.ink,
                modifier = Modifier.rotate(if (open) 180f else 0f),
            )
        }
        if (open) {
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.padding(start = 16.dp, top = 6.dp, end = 16.dp, bottom = 16.dp),
            ) {
                Colors(hex, onColor)
                HexField(hex) { onColor(it, true) }
                Figures(figure, colorFromHex(hex), onFigure)
            }
        }
    }
}

@Composable
private fun Colors(hex: String, onPick: (String, Boolean) -> Unit) {
    var pickerOpen by rememberSaveable { mutableStateOf(false) }
    val preset = RoutineColor.entries.find { it.hex.equals(hex, ignoreCase = true) }
    val color = colorFromHex(hex)

    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        for (option in RoutineColor.entries) {
            ColorCircle(option.label, SolidColor(option.color), isSelected = option == preset, onClick = { onPick(option.hex, true) })
        }
        val isOwn = preset == null
        ColorCircle(
            "Colour picker",
            if (isOwn) SolidColor(color) else rainbow,
            isSelected = isOwn,
            modifier = Modifier.semantics { stateDescription = if (pickerOpen) "Open" else "Closed" },
            onClick = { pickerOpen = !pickerOpen },
        ) {
            Icon(KarteriaIcons.Edit, contentDescription = null, tint = if (isOwn) onColor(color) else DarkColors.background)
        }
    }
    if (pickerOpen) ColorPicker(color, onChange = { picked, isFinal -> onPick(picked.toHex(), isFinal) })
}

private val rainbow = Brush.sweepGradient(
    (RoutineColor.entries.map { it.color } + Color(0xFFC45CFF)).let { colors ->
        listOf(colors[0], colors[2], colors[3], colors[1], colors[4], colors[0])
    },
)

@Composable
private fun ColorCircle(
    label: String,
    fill: Brush,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit = {},
) {
    val interactions = remember { MutableInteractionSource() }
    val ring = KarteriaTheme.colors.ink
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(48.dp)
            .drawBehind {
                // Outside the circle, with a gap in between.
                if (isSelected) drawCircle(ring, size.minDimension / 2 + 4.5.dp.toPx(), style = Stroke(3.dp.toPx()))
            }
            .focusOutline(interactions, CircleShape)
            .clip(CircleShape)
            .background(fill)
            .selectable(isSelected, interactions, indication = null, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = label },
    ) { content() }
}

@Composable
private fun HexField(hex: String, onPick: (String) -> Unit) {
    val colors = KarteriaTheme.colors
    val focus = LocalFocusManager.current
    val interactions = remember { MutableInteractionSource() }
    // What is being typed, which may not be a colour yet.
    var typed by rememberSaveable { mutableStateOf<String?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Hex code", style = KarteriaTheme.type.label.strong, modifier = Modifier.clearAndSetSemantics { })
            BasicTextField(
                value = typed ?: hex.removePrefix("#"),
                onValueChange = { new ->
                    val digits = new.uppercase().filter { it in '0'..'9' || it in 'A'..'F' }.take(6)
                    typed = digits
                    if (digits.length == 6) hexFromText(digits)?.let(onPick)
                },
                singleLine = true,
                textStyle = KarteriaTheme.type.body.copy(color = colors.ink, fontSize = 17.sp, letterSpacing = 0.7.sp),
                cursorBrush = SolidColor(colors.ink),
                keyboardOptions = KeyboardOptions(KeyboardCapitalization.Characters, autoCorrectEnabled = false, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions { focus.clearFocus() },
                interactionSource = interactions,
                modifier = Modifier
                    .weight(1f)
                    .onFocusChanged { state ->
                        if (state.isFocused) return@onFocusChanged
                        // Three digits could be the start of six, so they only count once typing is done.
                        typed?.let(::hexFromText)?.takeIf { it != hex }?.let(onPick)
                        typed = null
                    }
                    .semantics { contentDescription = "Hex code" },
                decorationBox = { field ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .heightIn(min = 52.dp)
                            .focusOutline(interactions, Shapes.input)
                            .clip(Shapes.input)
                            .background(colors.raisedCard)
                            .padding(start = 14.dp, end = 8.dp),
                    ) {
                        Text("#", color = colors.muted, style = KarteriaTheme.type.body.copy(fontSize = 17.sp))
                        Box(Modifier.weight(1f)) { field() }
                        Box(Modifier.size(34.dp).clip(RoundedCornerShape(12.dp)).background(colorFromHex(hex)))
                    }
                },
            )
        }
        if (typed != null && typed?.length != 3 && typed?.length != 6) MutedText("A hex code has six digits, such as 4C8DFF.")
    }
}

@Composable
private fun Figures(selected: ExerciseFigure, color: Color, onSelect: (ExerciseFigure) -> Unit) {
    val black = DarkColors.background
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        for (row in ExerciseFigure.entries.chunked(3)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (figure in row) {
                    val isSelected = figure == selected
                    val interactions = remember { MutableInteractionSource() }
                    val shape = RoundedCornerShape(20.dp)
                    FigureTile(
                        figure,
                        background = if (isSelected) color else black,
                        ink = if (isSelected) onColor(color) else visibleOn(color, black, onColor(black), MIN_FIGURE_CONTRAST_ON_BLACK),
                        modifier = Modifier
                            .weight(1f)
                            .height(88.dp)
                            .focusOutline(interactions, shape)
                            .clip(shape)
                            .selectable(isSelected, interactions, indication = null, role = Role.RadioButton) { onSelect(figure) }
                            .semantics { contentDescription = figure.label },
                    )
                }
            }
        }
    }
}

/** The figure keeps a small margin, except for a bar that runs off the edges of the tile. */
@Composable
private fun FigureTile(figure: ExerciseFigure, background: Color, ink: Color, modifier: Modifier) {
    Box(modifier.background(background).padding(5.dp), contentAlignment = Alignment.Center) { FigureImage(figure, ink) }
}
