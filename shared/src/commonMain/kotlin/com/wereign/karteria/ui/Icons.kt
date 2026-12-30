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
    val Next = icon("Next", "M9 5l7 7-7 7")
    val Close = icon("Close", "M6 6l12 12M18 6L6 18")
    val Edit = icon("Edit", "M4 20l1-4.5L16.5 4a1.5 1.5 0 0 1 2.2 0l1.3 1.3a1.5 1.5 0 0 1 0 2.2L8.5 19ZM14 6.5l3.5 3.5")
    val Copy = icon("Copy", "M9 9h9a2 2 0 0 1 2 2v7a2 2 0 0 1 -2 2h-7a2 2 0 0 1 -2 -2ZM15 9V6a2 2 0 0 0 -2 -2H6a2 2 0 0 0 -2 2v7a2 2 0 0 0 2 2h3")
    val Archive = icon("Archive", "M3.5 5h17v4h-17ZM5 9v9a2 2 0 0 0 2 2h10a2 2 0 0 0 2 -2V9M10 13h4")
}

private fun icon(name: String, pathData: String): ImageVector =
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
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        )
        .build()
