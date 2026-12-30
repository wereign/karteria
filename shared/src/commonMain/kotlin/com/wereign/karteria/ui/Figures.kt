package com.wereign.karteria.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser

/** Which parts of a figure move together. */
enum class FigurePart { Still, Moving, MovingLeft, MovingRight }

internal sealed interface FigureShape {
    val part: FigurePart
}

internal class Line(val pathData: String, val width: Float, override val part: FigurePart) : FigureShape {
    val path: Path by lazy { PathParser().parsePathString(pathData).toPath() }
}

internal class Head(val x: Float, val y: Float, override val part: FigurePart) : FigureShape

private const val FIGURE_SIZE = 200f
private const val LIMB_WIDTH = 19f
private const val HEAD_RADIUS = 17f

/** The pictures a routine can have, drawn on a 200 x 200 grid. Routines are saved with the [key]. */
enum class ExerciseFigure(val key: String, val label: String, internal val shapes: List<FigureShape>) {
    Press(
        "press", "Press",
        still(Head(100f, 74f, FigurePart.Still), "M100 108V150M100 150L76 194M100 150L124 194" to LIMB_WIDTH) +
            moving("M100 106L60 92V38M100 106L140 92V38" to LIMB_WIDTH, "M14 34H186" to 9f, "M22 14V54M178 14V54" to 17f),
    ),

    // The bar is wider than the grid on purpose, so it runs to the edges of whatever clips the figure.
    Pull(
        "pull", "Pull",
        still(null, "M-60 14H260" to 12f, "M100 98L58 66V18M100 98L142 66V18" to LIMB_WIDTH) +
            Head(100f, 64f, FigurePart.Moving) +
            moving("M100 98V144M100 144L84 176L98 196M100 144L118 174L132 192" to LIMB_WIDTH),
    ),
    Squat(
        "squat", "Squat",
        listOf(Head(118f, 44f, FigurePart.Moving)) + moving(
            "M102 80L62 134L122 142L102 192H126" to LIMB_WIDTH,
            "M102 84L156 92" to 14f,
            "M162 68V116" to 17f,
        ),
    ),
    Curl(
        "curl", "Curl",
        still(
            Head(84f, 42f, FigurePart.Still),
            "M84 78V130M84 130L66 194M84 130L108 160V194" to LIMB_WIDTH,
            "M84 80L90 122" to 15f,
        ) + moving("M90 122L136 98" to 15f, "M144 74V118" to 19f),
    ),
    Hinge(
        "hinge", "Deadlift",
        still(null, "M58 100L92 144L76 192H100" to LIMB_WIDTH) +
            Head(146f, 52f, FigurePart.Moving) +
            moving("M58 100L122 76L128 142" to LIMB_WIDTH, "M128 128V178" to 22f),
    ),
    Raise(
        "raise", "Raise",
        still(
            Head(100f, 44f, FigurePart.Still),
            "M100 78V130" to LIMB_WIDTH,
            "M100 128V146M100 146L76 194M100 146L124 194" to LIMB_WIDTH,
        ) +
            lines(FigurePart.MovingLeft, "M100 82L20 76" to LIMB_WIDTH, "M16 56V96" to 17f) +
            lines(FigurePart.MovingRight, "M100 82L180 76" to LIMB_WIDTH, "M184 56V96" to 17f),
    );

    companion object {
        fun fromKey(key: String): ExerciseFigure? = entries.find { it.key == key }
    }
}

private fun still(head: Head?, vararg lines: Pair<String, Float>) =
    listOfNotNull(head) + lines(FigurePart.Still, *lines)

private fun moving(vararg lines: Pair<String, Float>) = lines(FigurePart.Moving, *lines)

private fun lines(part: FigurePart, vararg lines: Pair<String, Float>): List<FigureShape> =
    lines.map { (pathData, width) -> Line(pathData, width, part) }

/** Draws [figure] in one colour. It is decorative, so it has no accessible name of its own. */
@Composable
fun FigureImage(figure: ExerciseFigure, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.aspectRatio(1f)) {
        val scale = size.minDimension / FIGURE_SIZE
        // Compose desktop 1.12 skips setting round joins because it wrongly assumes they are already on,
        // so corners come out sharp. Asking for another join first makes it apply the round ones.
        drawPath(Path(), color, style = Stroke(join = StrokeJoin.Bevel))
        withTransform({ scale(scale, scale, pivot = Offset.Zero) }) {
            for (shape in figure.shapes) drawShape(shape, color)
        }
    }
}

private fun DrawScope.drawShape(shape: FigureShape, color: Color) = when (shape) {
    is Head -> drawCircle(color, HEAD_RADIUS, Offset(shape.x, shape.y))
    is Line -> drawPath(shape.path, color, style = Stroke(shape.width, cap = StrokeCap.Round, join = StrokeJoin.Round))
}
