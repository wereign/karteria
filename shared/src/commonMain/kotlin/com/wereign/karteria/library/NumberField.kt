package com.wereign.karteria.library

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wereign.karteria.data.RoutineExercise
import com.wereign.karteria.ui.KarteriaTheme
import com.wereign.karteria.ui.fieldBox
import com.wereign.karteria.ui.tabular
import com.wereign.karteria.weight.WeightUnit
import kotlinx.coroutines.flow.first

@Composable
internal fun numberStyle(): TextStyle =
    KarteriaTheme.type.body.tabular.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)

/**
 * One of the numbers of [item]. Going to the field selects its number, so typing replaces it. While
 * typing it may be empty or unfinished, and afterwards it shows what was saved.
 *
 * It shows [shown] instead of the number, if there is any, while nobody is typing.
 * [steps] has to change whenever the number is changed in another way while it may be being typed.
 */
@Composable
internal fun NumberField(
    target: Target,
    item: RoutineExercise,
    unit: WeightUnit,
    description: String,
    placeholder: String,
    onChange: (RoutineExercise) -> Unit,
    modifier: Modifier = Modifier,
    steps: Int = 0,
    shown: String? = null,
) {
    val style = numberStyle()
    val color = KarteriaTheme.colors.ink
    val number = item.number(target, unit)
    var typed by remember { mutableStateOf<TextFieldValue?>(null) }
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    if (typed != null) {
        LaunchedEffect(steps) {
            // The tap or click that gives focus also places the cursor, so select once it is over.
            snapshotFlow { pressed }.first { !it }
            withFrameNanos { }
            typed = typed?.let { TextFieldValue(if (steps > 0) number else it.text).run { copy(selection = TextRange(0, text.length)) } }
        }
    }
    BasicTextField(
        value = typed ?: TextFieldValue(shown ?: number),
        onValueChange = { new ->
            if (target.allowed.matches(new.text)) {
                val isChanged = new.text != (typed?.text ?: number)
                typed = new
                if (isChanged) onChange(item.typed(target, new.text, unit))
            }
        },
        singleLine = true,
        textStyle = style.copy(color = color),
        cursorBrush = SolidColor(color),
        keyboardOptions = KeyboardOptions(keyboardType = target.keyboard, imeAction = if (target == Target.Rest) ImeAction.Done else ImeAction.Next),
        interactionSource = interactions,
        modifier = modifier
            .onFocusChanged { typed = if (it.isFocused) typed ?: TextFieldValue(number) else null }
            .semantics {
                contentDescription = description
                // Says the new number after a step. While typing, the keyboard says enough.
                if (typed == null) liveRegion = LiveRegionMode.Polite
            },
        decorationBox = { field ->
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).fieldBox(interactions).padding(horizontal = 4.dp),
            ) {
                if ((typed?.text ?: number).isEmpty()) Text(placeholder, color = KarteriaTheme.colors.muted, style = style)
                field()
            }
        },
    )
}
