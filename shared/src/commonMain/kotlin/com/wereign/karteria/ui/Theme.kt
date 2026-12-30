package com.wereign.karteria.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.wereign.karteria.data.Theme
import com.wereign.karteria.resources.Res
import com.wereign.karteria.resources.archivo
import org.jetbrains.compose.resources.Font

@Immutable
data class KarteriaType(
    val h1: TextStyle,
    val h2: TextStyle,
    val h3: TextStyle,
    val body: TextStyle,
    /** Secondary text. Use it with the muted colour. */
    val secondary: TextStyle,
    val button: TextStyle,
    val label: TextStyle,
    /** Large numbers that share a line with a name. */
    val figure: TextStyle,
)

/** For names in lists and other text that should stand out a little. */
val TextStyle.strong: TextStyle get() = copy(fontWeight = FontWeight.SemiBold)

/** Digits of equal width, so numbers line up and don't jump as they change. */
val TextStyle.tabular: TextStyle get() = copy(fontFeatureSettings = "tnum")

private val LocalColors = staticCompositionLocalOf { DarkColors }
private val LocalType = staticCompositionLocalOf<KarteriaType> { error("Wrap this in KarteriaTheme") }

object KarteriaTheme {
    val colors: KarteriaColors @Composable @ReadOnlyComposable get() = LocalColors.current
    val type: KarteriaType @Composable @ReadOnlyComposable get() = LocalType.current
}

@Composable
fun Theme.isDark(): Boolean = when (this) {
    Theme.Dark -> true
    Theme.Light -> false
    Theme.System -> isSystemInDarkTheme()
}

@Composable
fun KarteriaTheme(theme: Theme = Theme.Dark, content: @Composable () -> Unit) {
    val colors = if (theme.isDark()) DarkColors else LightColors
    val type = karteriaType()
    MaterialTheme(colorScheme = colors.toMaterial()) {
        CompositionLocalProvider(
            LocalColors provides colors,
            LocalType provides type,
            LocalContentColor provides colors.ink,
            LocalTextStyle provides type.body,
            content = { TrackKeyboardUse(content) },
        )
    }
}

@Composable
private fun karteriaType(): KarteriaType {
    val headings = archivo(width = 125f, FontWeight.Bold, FontWeight.ExtraBold)
    val text = archivo(width = 100f, FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold)
    return KarteriaType(
        h1 = TextStyle(
            fontFamily = headings,
            fontSize = 34.sp,
            fontWeight = FontWeight.ExtraBold,
            lineHeight = 1.1.em,
            letterSpacing = (-0.02).em,
        ),
        h2 = TextStyle(fontFamily = headings, fontSize = 21.sp, fontWeight = FontWeight.Bold),
        h3 = TextStyle(fontFamily = headings, fontSize = 18.sp, fontWeight = FontWeight.Bold),
        body = TextStyle(fontFamily = text, fontSize = 16.sp),
        secondary = TextStyle(fontFamily = text, fontSize = 14.sp),
        button = TextStyle(fontFamily = text, fontSize = 17.sp, fontWeight = FontWeight.Bold),
        label = TextStyle(fontFamily = text, fontSize = 15.sp, fontWeight = FontWeight.Bold),
        figure = TextStyle(
            fontFamily = archivo(width = 106f, FontWeight.ExtraBold),
            fontSize = 22.sp,
            fontWeight = FontWeight.ExtraBold,
            lineHeight = 25.sp,
        ).tabular,
    )
}

/** Archivo is one variable font, so each weight sets the font's own weight and width axes. */
@OptIn(ExperimentalTextApi::class)
@Composable
private fun archivo(width: Float, vararg weights: FontWeight): FontFamily = FontFamily(
    weights.map { weight ->
        Font(
            Res.font.archivo,
            weight = weight,
            variationSettings = FontVariation.Settings(
                FontVariation.weight(weight.weight),
                FontVariation.width(width),
            ),
        )
    },
)

/** Gives Material components the same colours. */
private fun KarteriaColors.toMaterial() = (if (isDark) darkColorScheme() else lightColorScheme()).copy(
    primary = primary,
    onPrimary = onPrimary,
    background = background,
    onBackground = ink,
    surface = card,
    onSurface = ink,
    surfaceVariant = raisedCard,
    onSurfaceVariant = muted,
    outline = strongLine,
    outlineVariant = line,
    error = danger,
)
