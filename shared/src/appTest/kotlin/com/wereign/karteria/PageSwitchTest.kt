package com.wereign.karteria

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventDispatcherOwner
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import androidx.compose.ui.unit.dp
import com.wereign.karteria.pages.Page
import com.wereign.karteria.pages.PhoneLayout
import com.wereign.karteria.ui.KarteriaTheme
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.fail

/** Pages switch instantly: every frame looks exactly like the old page or the new one, never in between. */
@OptIn(ExperimentalTestApi::class)
class PageSwitchTest {
    private val back = DirectNavigationEventInput()
    private val dispatcherOwner = object : NavigationEventDispatcherOwner {
        override val navigationEventDispatcher = NavigationEventDispatcher().apply { addInput(back) }
    }
    private val otherPages = Page.entries - Page.Workout

    /** The pixels above the navigation bar. */
    private fun ComposeUiTest.pagePixels(): IntArray {
        val barTop = onAllNodes(isSelectable()).fetchSemanticsNodes().minOf { it.boundsInRoot.top }
        val pixels = onRoot().captureToImage().toPixelMap()
        val height = (barTop - 20 * density.density).toInt()
        return pixels.buffer.copyOf(height * pixels.width)
    }

    private fun ComposeUiTest.open(page: Page) =
        onNode(isSelectable() and (hasText(page.title) or hasContentDescription(page.title))).performClick()

    private fun test(block: ComposeUiTest.(settled: Map<Page, IntArray>) -> Unit) = runComposeUiTest {
        setContent {
            CompositionLocalProvider(LocalNavigationEventDispatcherOwner provides dispatcherOwner) {
                KarteriaTheme { PhoneLayout { Text("${it.route} page", Modifier.padding(top = (it.ordinal * 40).dp)) } }
            }
        }
        val settled = Page.entries.associateWith { page ->
            open(page)
            waitForIdle()
            pagePixels()
        }
        assertEquals(Page.entries.size, settled.values.distinctBy { it.asList() }.size, "Every page looks different")
        block(settled)
    }

    /** Steps through [frames], where the page may change once from looking like [from] to looking like [to]. */
    private fun ComposeUiTest.checkFrames(what: String, from: IntArray, to: IntArray, frames: Int = 12) {
        var switched = false
        repeat(frames) { frame ->
            val shown = pagePixels()
            if (shown.looksLike(to)) switched = true
            if (!shown.looksLike(if (switched) to else from)) fail("$what: frame $frame is neither the old page nor the new one")
            mainClock.advanceTimeByFrame()
        }
        if (!pagePixels().looksLike(to)) fail("$what: the new page is not shown at the end")
    }

    @Test
    fun tappingThePagesSwitchesInstantly() = test { settled ->
        mainClock.autoAdvance = false
        for (from in Page.entries) for (to in Page.entries - from) {
            open(from)
            mainClock.advanceTimeBy(2_000)
            open(to)
            checkFrames("${from.title} to ${to.title}", settled.getValue(from), settled.getValue(to))
        }
    }

    @Test
    fun theBackButtonSwitchesInstantly() = test { settled ->
        mainClock.autoAdvance = false
        for (page in otherPages) {
            open(page)
            mainClock.advanceTimeBy(2_000)
            runOnUiThread { back.backCompleted() }
            checkFrames("Back from ${page.title}", settled.getValue(page), settled.getValue(Page.Workout))
        }
    }

    @Test
    fun theBackGestureSwitchesInstantlyWhenReleased() = test { settled ->
        mainClock.autoAdvance = false
        for (page in otherPages) {
            val here = settled.getValue(page)
            open(page)
            mainClock.advanceTimeBy(2_000)
            swipeBack(page, here)
            runOnUiThread { back.backCompleted() }
            checkFrames("Releasing back from ${page.title}", here, settled.getValue(Page.Workout))
        }
    }

    @Test
    fun aCancelledBackGestureChangesNothing() = test { settled ->
        mainClock.autoAdvance = false
        for (page in otherPages) {
            val here = settled.getValue(page)
            open(page)
            mainClock.advanceTimeBy(2_000)
            swipeBack(page, here)
            runOnUiThread { back.backCancelled() }
            checkFrames("Cancelling back from ${page.title}", here, here)
        }
    }

    private fun ComposeUiTest.swipeBack(page: Page, here: IntArray) {
        runOnUiThread { back.backStarted(NavigationEvent(NavigationEvent.EDGE_LEFT, 0f)) }
        for (step in 1..10) {
            runOnUiThread { back.backProgressed(NavigationEvent(NavigationEvent.EDGE_LEFT, step / 10f)) }
            checkFrames("Swiping back from ${page.title}, step $step", here, here, frames = 1)
        }
    }
}

/** Allows for rounding in how graphics chips smooth text. Text that moves or overlaps differs far more. */
private fun IntArray.looksLike(other: IntArray): Boolean {
    if (size != other.size) return false
    return indices.all { i ->
        this[i] == other[i] || listOf(0, 8, 16, 24).all { shift ->
            abs((this[i] shr shift and 0xFF) - (other[i] shr shift and 0xFF)) <= 8
        }
    }
}
