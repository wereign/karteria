package com.wereign.karteria.ui

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ColorPickerTest {
    @Test
    fun hexCodesHaveThreeOrSixDigits() {
        assertEquals("#4C8DFF", hexFromText("4c8dff"))
        assertEquals("#4C8DFF", hexFromText(" #4C8DFF "))
        assertEquals("#44CC88", hexFromText("4c8"))
        for (wrong in listOf("", "#", "4C", "4C8D", "4C8DF", "4C8DFFF", "GGGGGG", "red")) assertNull(hexFromText(wrong), wrong)
    }

    @Test
    fun everyColourSurvivesTheTripThroughThePicker() {
        for (red in 0..255 step 15) for (green in 0..255 step 15) for (blue in 0..255 step 15) {
            val color = Color(red, green, blue)
            assertEquals(color.toHex(), color.toHsv().color.toHex())
        }
        for (preset in RoutineColor.entries) assertEquals(preset.hex, preset.color.toHex())
    }
}
