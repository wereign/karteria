package com.wereign.karteria.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object Shapes {
    val card = RoundedCornerShape(24.dp)
    val heroCard = RoundedCornerShape(28.dp)
    val input = RoundedCornerShape(18.dp)
    val button = RoundedCornerShape(24.dp)
}

object Spacing {
    val gap = 14.dp
    val page = PaddingValues(start = 16.dp, top = 28.dp, end = 16.dp)
}

@Composable
fun Card(modifier: Modifier = Modifier, shape: Shape = Shapes.card, content: @Composable BoxScope.() -> Unit) {
    Box(modifier.clip(shape).background(KarteriaTheme.colors.card).padding(16.dp), content = content)
}

/** The main action of a page. */
@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val colors = KarteriaTheme.colors
    ButtonBox(
        text, onClick, modifier.fillMaxWidth().heightIn(min = 56.dp),
        if (enabled) colors.primary else colors.card, if (enabled) colors.onPrimary else colors.muted,
        KarteriaTheme.type.button, enabled,
    )
}

/** The main action of a screen when it sits in the header. */
@Composable
fun SmallPrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = KarteriaTheme.colors
    ButtonBox(
        text, onClick, modifier.defaultMinSize(minHeight = 44.dp),
        colors.primary, colors.onPrimary, KarteriaTheme.type.button.copy(fontSize = 16.sp),
    )
}

@Composable
fun SecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = KarteriaTheme.colors
    ButtonBox(
        text, onClick, modifier.defaultMinSize(minHeight = 44.dp),
        colors.raisedCard, colors.ink, KarteriaTheme.type.label,
    )
}

@Composable
private fun ButtonBox(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier,
    background: Color,
    content: Color,
    style: TextStyle,
    enabled: Boolean = true,
) {
    val interactions = remember { MutableInteractionSource() }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .shrinkWhenPressed(interactions)
            .focusOutline(interactions, Shapes.button)
            .clip(Shapes.button)
            .background(background)
            .clickable(interactions, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 8.dp),
    ) {
        Text(text, color = content, style = style)
    }
}

/**
 * A text field. [label] is its accessible name, and [isWrong] marks it as needing attention.
 * It has one line unless [minLines] asks for more.
 */
@Composable
fun TextInput(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    style: TextStyle = KarteriaTheme.type.body.copy(fontWeight = FontWeight.Medium),
    minLines: Int = 1,
    isWrong: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
) {
    val colors = KarteriaTheme.colors
    val interactions = remember { MutableInteractionSource() }
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = minLines == 1,
        minLines = minLines,
        textStyle = style.tabular.copy(color = colors.ink),
        cursorBrush = SolidColor(colors.ink),
        keyboardOptions = keyboardOptions,
        interactionSource = interactions,
        modifier = modifier.semantics { contentDescription = label },
        decorationBox = { field ->
            Box(
                contentAlignment = Alignment.CenterStart,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .fieldBox(interactions, isWrong)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                if (value.isEmpty()) Text(placeholder, color = colors.muted, style = style)
                field()
            }
        },
    )
}

/** The look shared by everything that takes input. */
@Composable
internal fun Modifier.fieldBox(interactions: InteractionSource, isWrong: Boolean = false): Modifier {
    val colors = KarteriaTheme.colors
    return border(if (isWrong) 2.dp else 1.dp, if (isWrong) colors.danger else colors.strongLine, Shapes.input)
        .focusOutline(interactions, Shapes.input)
        .clip(Shapes.input)
        .background(colors.card)
}

@Composable
fun Modifier.shrinkWhenPressed(interactions: InteractionSource): Modifier {
    val pressed by interactions.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.97f else 1f)
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}
