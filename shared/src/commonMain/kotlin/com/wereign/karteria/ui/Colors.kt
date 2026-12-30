package com.wereign.karteria.ui

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

private val Black = Color(0xFF0B0B0C)
private val White = Color(0xFFFFFFFF)

@Immutable
data class KarteriaColors(
    val isDark: Boolean,
    val background: Color,
    val card: Color,
    /** For something that sits on a card. */
    val raisedCard: Color,
    val line: Color,
    val strongLine: Color,
    val ink: Color,
    val muted: Color,
    val primary: Color,
    val onPrimary: Color,
    val danger: Color,
    val focus: Color = Color(0xFF4C8DFF),
)

val DarkColors = KarteriaColors(
    isDark = true,
    background = Black,
    card = Color(0xFF1A1B1E),
    raisedCard = Color(0xFF2A2B30),
    line = Color(0xFF303237),
    strongLine = Color(0xFF6A6D75),
    ink = White,
    muted = Color(0xFFA9ACB4),
    primary = White,
    onPrimary = Black,
    danger = Color(0xFFFF7A70),
)

val LightColors = KarteriaColors(
    isDark = false,
    background = Color(0xFFF1F1EE),
    card = White,
    raisedCard = Color(0xFFE7E7E3),
    line = Color(0xFFDCDCD7),
    strongLine = Color(0xFF85888F),
    ink = Black,
    muted = Color(0xFF5A5D64),
    primary = Black,
    onPrimary = White,
    danger = Color(0xFFBE2419),
)

/** The colours a routine can have. */
enum class RoutineColor(val label: String, val hex: String) {
    Red("Red", "#FF4B3E"),
    Blue("Blue", "#4C8DFF"),
    Yellow("Yellow", "#F5D90A"),
    Green("Green", "#2BD967");

    val color: Color get() = colorFromHex(hex)
}

/** Reads the #RRGGBB form that routines are saved with. */
fun colorFromHex(hex: String): Color {
    require(hex.length == 7 && hex[0] == '#') { "Not a #RRGGBB colour: $hex" }
    return Color(0xFF000000 or hex.drop(1).toLong(16))
}

/** The WCAG contrast ratio, from 1 to 21. */
fun contrast(a: Color, b: Color): Float {
    val lighter = maxOf(a.luminance(), b.luminance())
    val darker = minOf(a.luminance(), b.luminance())
    return (lighter + 0.05f) / (darker + 0.05f)
}

/** The colour for text or a figure on top of [background]. */
fun onColor(background: Color): Color =
    if (contrast(Black, background) >= contrast(White, background)) Black else White

const val MIN_CONTRAST_ON_PAGE = 1.8f
const val MIN_FIGURE_CONTRAST_ON_BLACK = 3.0f

/**
 * [color] made visible on [background] by blending it towards [ink] in 5% steps until it reaches
 * [minContrast]. Colours that already do are returned unchanged.
 */
fun visibleOn(color: Color, background: Color, ink: Color, minContrast: Float = MIN_CONTRAST_ON_PAGE): Color {
    for (step in 0..20) {
        val blended = blend(color, ink, step / 20f)
        if (contrast(blended, background) >= minContrast) return blended
    }
    return ink
}

// Plain sRGB mixing, as CSS does. Compose's lerp mixes in another colour space.
private fun blend(from: Color, to: Color, amount: Float): Color {
    fun mix(a: Float, b: Float) = a + (b - a) * amount
    return Color(mix(from.red, to.red), mix(from.green, to.green), mix(from.blue, to.blue))
}
