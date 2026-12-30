package com.wereign.karteria.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp

private val LocalUsingKeyboard = compositionLocalOf<MutableState<Boolean>> { mutableStateOf(true) }

/** Remembers whether [content] was last used with the keyboard, or with a mouse or finger. */
@Composable
internal fun TrackKeyboardUse(content: @Composable () -> Unit) {
    val usingKeyboard = remember { mutableStateOf(true) }
    CompositionLocalProvider(LocalUsingKeyboard provides usingKeyboard) {
        Box(
            propagateMinConstraints = true,
            modifier = Modifier
                .onPreviewKeyEvent {
                    usingKeyboard.value = true
                    false
                }
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            if (event.type == PointerEventType.Press) usingKeyboard.value = false
                        }
                    }
                },
        ) { content() }
    }
}

/** Shows where the keyboard focus is. Clicking also moves focus, but doesn't need an outline. */
@Composable
fun Modifier.focusOutline(interactions: InteractionSource, shape: Shape): Modifier {
    val focused by interactions.collectIsFocusedAsState()
    val usingKeyboard by LocalUsingKeyboard.current
    return if (focused && usingKeyboard) border(3.dp, KarteriaTheme.colors.focus, shape) else this
}
