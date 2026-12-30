package com.wereign.karteria.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class KeyboardFocusTest {
    private fun ComposeUiTest.outlineIsShown(): Boolean {
        waitForIdle()
        val pixels = onRoot().captureToImage().toPixelMap()
        return (0 until pixels.width).any { x -> (0 until pixels.height).any { y -> pixels[x, y] == DarkColors.focus } }
    }

    @Test
    fun outlineAppearsForTheKeyboardOnly() = runComposeUiTest {
        setContent {
            KarteriaTheme {
                Column {
                    SecondaryButton("First", {})
                    SecondaryButton("Second", {})
                }
            }
        }
        onNodeWithText("First").performClick()
        assertFalse(outlineIsShown(), "after a click")
        onRoot().performKeyInput { pressKey(Key.Tab) }
        assertTrue(outlineIsShown(), "after pressing Tab")
        onNodeWithText("First").performClick()
        assertFalse(outlineIsShown(), "after another click")
    }
}
