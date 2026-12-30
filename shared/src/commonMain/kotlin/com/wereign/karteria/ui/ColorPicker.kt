package com.wereign.karteria.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import kotlin.math.max
import kotlin.math.min

/** A colour as the picker shows it. [hue] is in degrees, and the others go from 0 to 1. */
data class Hsv(val hue: Float, val saturation: Float, val value: Float) {
    val color: Color get() = Color.hsv(hue.coerceIn(0f, 360f), saturation, value)
}

fun Color.toHsv(): Hsv {
    val high = max(red, max(green, blue))
    val range = high - min(red, min(green, blue))
    val sixth = when {
        range == 0f -> 0f
        high == red -> ((green - blue) / range + 6) % 6
        high == green -> (blue - red) / range + 2
        else -> (red - green) / range + 4
    }
    return Hsv(sixth * 60, if (high == 0f) 0f else range / high, high)
}

/** The #RRGGBB form that routines are saved with. */
fun Color.toHex(): String = "#" + (toArgb() and 0xFFFFFF).toString(16).padStart(6, '0').uppercase()

/** Reads three or six hex digits, with or without a #. Null if it is neither. */
fun hexFromText(text: String): String? {
    val digits = text.trim().removePrefix("#").uppercase()
    if (digits.any { it !in '0'..'9' && it !in 'A'..'F' }) return null
    return when (digits.length) {
        3 -> "#" + digits.map { "$it$it" }.joinToString("")
        6 -> "#$digits"
        else -> null
    }
}

private const val STEP = 0.05f

/**
 * An area for how strong and bright the colour is, and a slider for its hue. [onChange] is also told
 * whether the colour is final, or the finger is still moving.
 */
@Composable
fun ColorPicker(color: Color, onChange: (Color, isFinal: Boolean) -> Unit, modifier: Modifier = Modifier) {
    // Greys have no hue and black has no saturation, so the picker remembers what was picked last.
    var picked by remember { mutableStateOf(color.toHsv()) }
    val hsv = if (picked.color.toHex() == color.toHex()) picked else color.toHsv()

    fun pick(new: Hsv, isFinal: Boolean) {
        picked = new
        onChange(new.color, isFinal)
    }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        ShadeArea(hsv, ::pick)
        HueSlider(hsv) { hue, isFinal ->
            // On a grey, moving the hue alone would change nothing that can be seen.
            val saturation = if (hsv.saturation < STEP) 1f else hsv.saturation
            val value = if (hsv.value < STEP) 1f else hsv.value
            pick(Hsv(hue, saturation, value), isFinal)
        }
    }
}

@Composable
private fun ShadeArea(hsv: Hsv, onPick: (Hsv, Boolean) -> Unit) {
    val current by rememberUpdatedState(hsv)
    val interactions = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(20.dp)

    fun nudge(saturation: Float, value: Float): Boolean {
        onPick(
            current.copy(
                saturation = (current.saturation + saturation).coerceIn(0f, 1f),
                value = (current.value + value).coerceIn(0f, 1f),
            ),
            true,
        )
        return true
    }

    Canvas(
        Modifier
            .fillMaxWidth()
            .height(150.dp)
            .focusOutline(interactions, shape)
            .semantics {
                contentDescription = "Shade"
                stateDescription = current.color.toHex()
                customActions = listOf(
                    CustomAccessibilityAction("Stronger") { nudge(STEP, 0f) },
                    CustomAccessibilityAction("Paler") { nudge(-STEP, 0f) },
                    CustomAccessibilityAction("Lighter") { nudge(0f, STEP) },
                    CustomAccessibilityAction("Darker") { nudge(0f, -STEP) },
                )
            }
            .onKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                when (event.key) {
                    Key.DirectionLeft -> nudge(-STEP, 0f)
                    Key.DirectionRight -> nudge(STEP, 0f)
                    Key.DirectionUp -> nudge(0f, STEP)
                    Key.DirectionDown -> nudge(0f, -STEP)
                    else -> false
                }
            }
            .focusable(interactionSource = interactions)
            .dragAnywhere { position, isFinal ->
                onPick(current.copy(saturation = position.x, value = 1 - position.y), isFinal)
            },
    ) {
        val corner = CornerRadius(20.dp.toPx())
        drawRoundRect(Color.hsv(hsv.hue.coerceIn(0f, 360f), 1f, 1f), cornerRadius = corner)
        drawRoundRect(Brush.horizontalGradient(listOf(Color.White, Color.White.copy(alpha = 0f))), cornerRadius = corner)
        drawRoundRect(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0f), Color.Black)), cornerRadius = corner)
        thumb(Offset(hsv.saturation * size.width, (1 - hsv.value) * size.height), hsv.color)
    }
}

@Composable
private fun HueSlider(hsv: Hsv, onPick: (Float, Boolean) -> Unit) {
    val current by rememberUpdatedState(hsv)
    val interactions = remember { MutableInteractionSource() }

    fun nudge(degrees: Float): Boolean {
        onPick((current.hue + degrees).coerceIn(0f, 360f), true)
        return true
    }

    Canvas(
        Modifier
            .fillMaxWidth()
            .height(44.dp)
            .focusOutline(interactions, RoundedCornerShape(22.dp))
            .semantics {
                contentDescription = "Hue"
                progressBarRangeInfo = ProgressBarRangeInfo(current.hue, 0f..360f)
                setProgress { nudge(it - current.hue) }
            }
            .onKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                when (event.key) {
                    Key.DirectionLeft, Key.DirectionDown -> nudge(-6f)
                    Key.DirectionRight, Key.DirectionUp -> nudge(6f)
                    else -> false
                }
            }
            .focusable(interactionSource = interactions)
            .dragAnywhere { position, isFinal -> onPick(position.x * 360, isFinal) },
    ) {
        val bar = Size(size.width, 28.dp.toPx())
        val hues = List(7) { Color.hsv(it * 60f, 1f, 1f) }
        drawRoundRect(
            Brush.horizontalGradient(hues),
            topLeft = Offset(0f, (size.height - bar.height) / 2),
            size = bar,
            cornerRadius = CornerRadius(bar.height / 2),
        )
        val radius = 16.dp.toPx()
        val x = (hsv.hue / 360 * size.width).coerceIn(radius, size.width - radius)
        thumb(Offset(x, center.y), Color.hsv(hsv.hue.coerceIn(0f, 360f), 1f, 1f))
    }
}

/** Reports where the finger is, from 0 to 1 in both directions, from the first touch on. */
@Composable
private fun Modifier.dragAnywhere(onDrag: (Offset, isFinal: Boolean) -> Unit): Modifier {
    val currentOnDrag by rememberUpdatedState(onDrag)
    return pointerInput(Unit) { reportDrags { position, isFinal -> currentOnDrag(position, isFinal) } }
}

private suspend fun PointerInputScope.reportDrags(onDrag: (Offset, isFinal: Boolean) -> Unit) {
    fun part(position: Offset) =
        Offset((position.x / size.width).coerceIn(0f, 1f), (position.y / size.height).coerceIn(0f, 1f))
    awaitEachGesture {
        val down = awaitFirstDown()
        // Taking the touch at once keeps the page from scrolling along.
        down.consume()
        var last = part(down.position)
        onDrag(last, false)
        drag(down.id) { change ->
            change.consume()
            last = part(change.position)
            onDrag(last, false)
        }
        onDrag(last, true)
    }
}

private fun DrawScope.thumb(position: Offset, color: Color) {
    drawCircle(color, 14.dp.toPx(), position)
    drawCircle(Color.White, 12.dp.toPx(), position, style = Stroke(4.dp.toPx()))
    drawCircle(Color(0xFF0B0B0C), 15.dp.toPx(), position, style = Stroke(2.dp.toPx()))
}
