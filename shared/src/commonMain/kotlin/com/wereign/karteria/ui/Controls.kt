package com.wereign.karteria.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** A screen opened from a page, with its own way back. It fills the window and stays above the keyboard. */
@Composable
fun Screen(
    title: String,
    onBack: () -> Unit,
    subtitle: String? = null,
    action: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().heightIn(min = 68.dp).padding(start = 12.dp, top = 12.dp, end = 12.dp, bottom = 8.dp),
        ) {
            IconAction(KarteriaIcons.Back, "Back", onBack)
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    style = KarteriaTheme.type.h2,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() },
                )
                if (subtitle != null) MutedText(subtitle)
            }
            action()
        }
        content()
    }
}

/** A button that is only an icon. [label] is its accessible name. */
@Composable
fun IconAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    background: Color = Color.Transparent,
    tint: Color = KarteriaTheme.colors.ink,
) {
    val interactions = remember { MutableInteractionSource() }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .shrinkWhenPressed(interactions)
            .focusOutline(interactions, CircleShape)
            .clip(CircleShape)
            .background(background)
            .clickable(interactions, indication = null, role = Role.Button, onClick = onClick),
    ) {
        Icon(icon, contentDescription = label, tint = tint)
    }
}

@Composable
fun MutedText(text: String, modifier: Modifier = Modifier) =
    Text(text, modifier, color = KarteriaTheme.colors.muted, style = KarteriaTheme.type.secondary)

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, style: TextStyle = KarteriaTheme.type.h3) =
    Text(text, modifier.semantics { heading() }, style = style)

/** Says what needs fixing, next to where it can be fixed. Screen readers read it out as it appears. */
@Composable
fun ProblemText(text: String, modifier: Modifier = Modifier) = Text(
    text,
    modifier.semantics { liveRegion = LiveRegionMode.Polite },
    color = KarteriaTheme.colors.danger,
    style = KarteriaTheme.type.secondary.strong,
)

private val pill = RoundedCornerShape(26.dp)

/** A full-width button with an icon, either outlined or filled with [background]. */
@Composable
fun WideButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    background: Color? = null,
) {
    val colors = KarteriaTheme.colors
    val interactions = remember { MutableInteractionSource() }
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .shrinkWhenPressed(interactions)
            .focusOutline(interactions, pill)
            .clip(pill)
            .then(if (background == null) Modifier.border(1.5.dp, colors.strongLine, pill) else Modifier.background(background))
            .clickable(interactions, indication = null, role = Role.Button, onClick = onClick)
            .heightIn(min = 52.dp)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Icon(icon, contentDescription = null, tint = colors.ink)
        Text(text, style = KarteriaTheme.type.body.strong)
    }
}

/** A button without a box around it, for a quiet action. */
@Composable
fun QuietButton(text: String, icon: ImageVector, onClick: () -> Unit, modifier: Modifier = Modifier, label: String = text) {
    val interactions = remember { MutableInteractionSource() }
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .shrinkWhenPressed(interactions)
            .focusOutline(interactions, Shapes.button)
            .clip(Shapes.button)
            .clickable(interactions, indication = null, role = Role.Button, onClick = onClick)
            .heightIn(min = 44.dp)
            .padding(horizontal = 8.dp),
    ) {
        Icon(icon, contentDescription = null, tint = KarteriaTheme.colors.ink)
        Text(text, style = KarteriaTheme.type.body.strong, modifier = if (label == text) Modifier else Modifier.clearAndSetSemantics { contentDescription = label })
    }
}

/** Two or more choices side by side, of which one is always selected. */
@Composable
fun <T> SegmentedControl(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    text: (T) -> String,
    role: Role,
    modifier: Modifier = Modifier,
) {
    val colors = KarteriaTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .clip(pill)
            .background(colors.card)
            .border(1.dp, colors.strongLine, pill)
            .padding(4.dp)
            .selectableGroup(),
    ) {
        for (option in options) {
            val isSelected = option == selected
            val interactions = remember { MutableInteractionSource() }
            val shape = RoundedCornerShape(22.dp)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .focusOutline(interactions, shape)
                    .clip(shape)
                    .background(if (isSelected) colors.primary else Color.Transparent)
                    .selectable(isSelected, interactions, indication = null, role = role) { onSelect(option) }
                    .heightIn(min = 44.dp)
                    .padding(horizontal = 8.dp),
            ) {
                Text(
                    text(option),
                    color = if (isSelected) colors.onPrimary else colors.ink,
                    style = KarteriaTheme.type.body.strong,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** A field that opens a list to choose from. [label] is its accessible name. */
@Composable
fun <T> SelectField(
    label: String,
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    text: (T) -> String,
    modifier: Modifier = Modifier,
) {
    val colors = KarteriaTheme.colors
    val interactions = remember { MutableInteractionSource() }
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .fieldBox(interactions)
                .clickable(interactions, indication = null, role = Role.DropdownList) { open = true }
                .semantics { contentDescription = label }
                .heightIn(min = 52.dp)
                .padding(start = 14.dp, end = 15.dp),
        ) {
            Text(
                text(selected),
                style = KarteriaTheme.type.body.copy(fontWeight = FontWeight.Medium),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Icon(KarteriaIcons.Down, contentDescription = null, tint = colors.ink, modifier = Modifier.size(18.dp))
        }
        DropdownMenu(
            open,
            onDismissRequest = { open = false },
            shape = Shapes.input,
            containerColor = colors.raisedCard,
            modifier = Modifier.heightIn(max = 400.dp),
        ) {
            for (option in options) {
                val weight = if (option == selected) FontWeight.Bold else FontWeight.Medium
                DropdownMenuItem(
                    text = { Text(text(option), style = KarteriaTheme.type.body.copy(fontWeight = weight)) },
                    onClick = {
                        open = false
                        onSelect(option)
                    },
                )
            }
        }
    }
}

/** A visible name above an input. The input has the same accessible name, so this one isn't read out. */
@Composable
fun Labeled(label: String, modifier: Modifier = Modifier, input: @Composable () -> Unit) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            label,
            color = KarteriaTheme.colors.muted,
            style = KarteriaTheme.type.secondary.strong,
            modifier = Modifier.clearAndSetSemantics { },
        )
        input()
    }
}

/**
 * Row [index] of [count] in a list that looks like one card with lines between its rows. Rows are
 * separate so that a long list can draw only the visible ones.
 */
@Composable
fun ListRow(
    index: Int,
    count: Int,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    minHeight: Dp = 60.dp,
    content: @Composable RowScope.() -> Unit,
) {
    val colors = KarteriaTheme.colors
    val interactions = remember { MutableInteractionSource() }
    val shape = rowShape(index, count)
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .focusOutline(interactions, shape)
            .clip(shape)
            .background(colors.card)
            .drawBehind {
                if (index < count - 1) {
                    val y = size.height - 0.5.dp.toPx()
                    drawLine(colors.line, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
                }
            }
            .then(if (onClick == null) Modifier else Modifier.clickable(interactions, indication = null, role = Role.Button, onClick = onClick))
            .then(modifier)
            .heightIn(min = minHeight)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        content = content,
    )
}

private fun rowShape(index: Int, count: Int): Shape {
    val top = if (index == 0) 24.dp else 0.dp
    val bottom = if (index == count - 1) 24.dp else 0.dp
    return RoundedCornerShape(top, top, bottom, bottom)
}

/** The name in a row, with quieter lines below it. */
@Composable
fun RowScope.RowText(name: String, vararg details: String) {
    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(name, style = KarteriaTheme.type.body.strong)
        for (detail in details) MutedText(detail)
    }
}
