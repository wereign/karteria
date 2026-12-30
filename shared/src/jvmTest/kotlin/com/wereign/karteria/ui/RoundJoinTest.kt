package com.wereign.karteria.ui

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.unit.dp
import androidx.compose.ui.use
import androidx.compose.runtime.Composable
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RoundJoinTest {
    private fun pixels(content: @Composable () -> Unit) =
        ImageComposeScene(200, 200, content = content).use { it.render().toComposeImageBitmap().toPixelMap() }

    @Test
    fun figureCornersAreRound() {
        val squat = pixels { FigureImage(ExerciseFigure.Squat, Color.Red, Modifier.size(200.dp)) }
        assertEquals(1f, squat[62, 134].alpha, "The knee is drawn")
        assertEquals(0f, squat[48, 140].alpha, "A sharp corner would reach here")
    }

    @Test
    fun iconCornersAreRound() {
        // At 200 pixels, the tip of the arrow is at 133, 100 and its stroke reaches about 142.
        val next = pixels { Icon(KarteriaIcons.Next, null, Modifier.size(200.dp), tint = Color.Red) }
        assertTrue(next[132, 100].alpha > 0.9f, "The tip is drawn")
        assertEquals(0f, next[143, 100].alpha, "A sharp corner would reach here")
    }
}
