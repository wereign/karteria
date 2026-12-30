package com.wereign.karteria.ui

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class LookTest {
    private val black = Color(0xFF0B0B0C)
    private val white = Color(0xFFFFFFFF)

    @Test
    fun contrastFollowsWcag() {
        assertEquals(21f, contrast(Color.Black, Color.White), absoluteTolerance = 0.01f)
        assertEquals(1f, contrast(Color.Red, Color.Red), absoluteTolerance = 0.01f)
        assertEquals(4.48f, contrast(Color(0xFF777777), Color.White), absoluteTolerance = 0.01f)
    }

    @Test
    fun textOnAColourUsesTheStrongerContrast() {
        for (routine in RoutineColor.entries) assertEquals(black, onColor(routine.color), routine.label)
        assertEquals(white, onColor(Color(0xFF1B2A6B)))
        assertEquals(black, onColor(white))
        assertEquals(white, onColor(black))
    }

    @Test
    fun routineColoursStayVisibleOnEveryPage() {
        for (theme in listOf(DarkColors, LightColors)) {
            for (routine in RoutineColor.entries) {
                val shown = visibleOn(routine.color, theme.background, theme.ink)
                assertTrue(contrast(shown, theme.background) >= MIN_CONTRAST_ON_PAGE, routine.label)
                if (contrast(routine.color, theme.background) >= MIN_CONTRAST_ON_PAGE) assertEquals(routine.color, shown)
            }
        }
        val yellow = RoutineColor.Yellow.color
        assertNotEquals(yellow, visibleOn(yellow, LightColors.background, LightColors.ink))
    }

    @Test
    fun aDarkRoutineColourIsLightenedOnBlack() {
        val navy = Color(0xFF101840)
        val shown = visibleOn(navy, DarkColors.background, DarkColors.ink, MIN_FIGURE_CONTRAST_ON_BLACK)
        assertTrue(contrast(shown, DarkColors.background) >= MIN_FIGURE_CONTRAST_ON_BLACK)
        assertTrue(contrast(shown, DarkColors.background) < 4f, "Blended no further than needed")
    }

    @Test
    fun hexIsReadAsAnOpaqueColour() {
        assertEquals(Color(0xFFFF4B3E), colorFromHex("#FF4B3E"))
        assertEquals(Color(0xFF2BD967), colorFromHex("#2bd967"))
    }

    @Test
    fun figuresKeepTheirKeys() {
        val keys = listOf("press", "pull", "squat", "curl", "hinge", "raise")
        assertEquals(keys, ExerciseFigure.entries.map { it.key })
        for (figure in ExerciseFigure.entries) assertEquals(figure, ExerciseFigure.fromKey(figure.key))
        assertTrue(ExerciseFigure.entries.all { figure -> figure.shapes.any { it.part != FigurePart.Still } })
    }
}
