package com.wereign.karteria.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

object KarteriaIcons {
    val Workout = icon("Workout", "M7 7v10M4 9.5v5M17 7v10M20 9.5v5M7 12h10")
    val History = icon("History", "M6 5h12a2 2 0 0 1 2 2v11a2 2 0 0 1 -2 2H6a2 2 0 0 1 -2 -2V7a2 2 0 0 1 2 -2ZM4 10h16M9 3v4M15 3v4")
    val Library = icon("Library", "M4 6h16M4 12h16M4 18h10")
    val Account = icon("Account", "M12 12a4 4 0 1 0 0 -8a4 4 0 0 0 0 8ZM4.5 20c1.4-3.6 4.2-5 7.5-5s6.1 1.4 7.5 5")
    val Plus = icon("Plus", "M12 5v14M5 12h14")
    val Minus = icon("Minus", "M5 12h14")
    val Next = icon("Next", "M9 5l7 7-7 7")
    val Close = icon("Close", "M6 6l12 12M18 6L6 18")
    val Edit = icon("Edit", "M4 20l1-4.5L16.5 4a1.5 1.5 0 0 1 2.2 0l1.3 1.3a1.5 1.5 0 0 1 0 2.2L8.5 19ZM14 6.5l3.5 3.5")
    val Copy = icon("Copy", "M9 9h9a2 2 0 0 1 2 2v7a2 2 0 0 1 -2 2h-7a2 2 0 0 1 -2 -2ZM15 9V6a2 2 0 0 0 -2 -2H6a2 2 0 0 0 -2 2v7a2 2 0 0 0 2 2h3")
    val Archive = icon("Archive", "M3.5 5h17v4h-17ZM5 9v9a2 2 0 0 0 2 2h10a2 2 0 0 0 2 -2V9M10 13h4")
    val Back = icon("Back", "M15 5l-7 7 7 7")
    val Down = icon("Down", "M6 9l6 6 6-6")
    val Restore = icon("Restore", "M9 7L4 12l5 5M4 12h10a6 6 0 0 1 6 6")
    val Delete = icon("Delete", "M4 7h16M9 7V5a1 1 0 0 1 1 -1h4a1 1 0 0 1 1 1v2M6 7l1 12a1.5 1.5 0 0 0 1.5 1.4h7a1.5 1.5 0 0 0 1.5 -1.4L18 7M10 11v5.5M14 11v5.5")
    val Stopwatch = icon("Stopwatch", "M12 21a7.5 7.5 0 1 0 0 -15a7.5 7.5 0 0 0 0 15ZM12 9.5v4M9.5 2.5h5M12 2.5V6M18 6.5l1.5-1.5")

    /** Six dots, drawn as very short lines with round ends. */
    val Grip = icon("Grip", "M9 6h.01M15 6h.01M9 12h.01M15 12h.01M9 18h.01M15 18h.01", lineWidth = 3.6f)
}

private fun icon(name: String, pathData: String, lineWidth: Float = 2f): ImageVector =
    ImageVector.Builder(name, defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
        // Invisible, and only here so desktop draws the round joins below. See FigureImage.
        .addPath(
            pathData = addPathNodes("M0 0h0"),
            stroke = SolidColor(Color.Transparent),
            strokeLineWidth = 1f,
            strokeLineJoin = StrokeJoin.Bevel,
        )
        .addPath(
            pathData = addPathNodes(pathData),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = lineWidth,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        )
        .build()
