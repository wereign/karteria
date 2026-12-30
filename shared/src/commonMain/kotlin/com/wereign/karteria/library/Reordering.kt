package com.wereign.karteria.library

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.wereign.karteria.ui.Shapes
import kotlin.math.abs

private val EDGE = 70.dp
private val MAX_SCROLL_PER_FRAME = 12.dp

/** How far past a boundary the item has to go, so a finger resting on one does not swap back and forth. */
private val SLACK = 4.dp

/**
 * Felt when an item goes past another. Android plays a click for this one. The types made for ticks,
 * such as SegmentTick, play a weaker effect that is easy to miss.
 */
internal val PASSING_FEEDBACK = HapticFeedbackType.VirtualKey

/**
 * Dragging the items of a column into another order, inside a page that scrolls.
 *
 * The dragged item follows the finger and the others make room. Nothing changes in the list itself
 * until the finger lifts.
 *
 * The phone gives a pulse when an item is picked up and a tick for every place it passes.
 */
@Stable
internal class Reordering(
    private val scroll: ScrollState,
    private val haptics: HapticFeedback,
    private val gap: Float,
    private val edge: Float,
    private val maxScroll: Float,
    private val slack: Float,
) {
    /** The index of the item being dragged. */
    var dragged by mutableStateOf<Int?>(null)
        private set

    /** The finger is near the top or bottom of the page, so it should scroll. */
    var isAtEdge by mutableStateOf(false)
        private set
    private var target by mutableIntStateOf(0)
    private var offset by mutableFloatStateOf(0f)

    private val heights = mutableMapOf<String, Int>()
    private var ids = emptyList<String>()
    private var tops = emptyList<Float>()
    private var bottoms = emptyList<Float>()
    private var viewport = Rect.Zero

    // Measured from the top of the window, so they stay right while the page scrolls or the item moves.
    private var fingerStart = 0f
    private var finger = 0f
    private var scrollStart = 0

    fun setViewport(bounds: Rect) {
        viewport = bounds
    }

    /** Closing an open card while dragging moves the ones below it, but the dragged one stays at the finger. */
    fun setHeight(id: String, height: Int) {
        if (heights.put(id, height) == height) return
        val index = dragged ?: return
        val before = tops[index]
        measure()
        fingerStart += tops[index] - before
        update()
    }

    private fun measure() {
        var top = 0f
        tops = ids.map { id -> top.also { top += (heights[id] ?: 0) + gap } }
        bottoms = ids.mapIndexed { i, id -> tops[i] + (heights[id] ?: 0) }
    }

    fun start(index: Int, ids: List<String>, finger: Float) {
        this.ids = ids
        measure()
        fingerStart = finger
        this.finger = finger
        scrollStart = scroll.value
        offset = 0f
        target = index
        dragged = index
        haptics.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
    }

    fun moveTo(finger: Float) {
        this.finger = finger
        isAtEdge = edgeSpeed() != 0f
        update()
    }

    /** Stops dragging, and returns where the item should go. */
    fun stop(): Int {
        dragged = null
        isAtEdge = false
        return target
    }

    private fun update() {
        val index = dragged ?: return
        val moved = finger - fingerStart + scroll.value - scrollStart
        offset = moved.coerceIn(tops.first() - tops[index], bottoms.last() - bottoms[index])
        val previous = target
        target = previous.coerceIn(placeAt(index, offset - slack), placeAt(index, offset + slack))
        repeat(abs(target - previous)) { haptics.performHapticFeedback(PASSING_FEEDBACK) }
    }

    /** An item changes places when the dragged one covers more than half of it. */
    private fun placeAt(index: Int, offset: Float): Int {
        val passedBelow = (index + 1..tops.lastIndex).lastOrNull { bottoms[index] + offset > (tops[it] + bottoms[it]) / 2 }
        val passedAbove = (0..<index).firstOrNull { tops[index] + offset < (tops[it] + bottoms[it]) / 2 }
        return passedBelow ?: passedAbove ?: index
    }

    /** How far to scroll per frame while the finger is near an edge: faster the closer it gets. */
    private fun edgeSpeed(): Float = when {
        finger < viewport.top + edge -> -(viewport.top + edge - finger) / 6
        finger > viewport.bottom - edge -> (finger - viewport.bottom + edge) / 6
        else -> 0f
    }.coerceIn(-maxScroll, maxScroll)

    /** Scrolls until the finger leaves the edge or there is nothing left to scroll. */
    suspend fun scrollAtEdge() {
        while (isAtEdge) {
            withFrameNanos { }
            if (scroll.scrollBy(edgeSpeed()) == 0f) return
            update()
        }
    }

    fun offsetOf(index: Int): Float {
        val dragged = dragged ?: return 0f
        val room = bottoms[dragged] - tops[dragged] + gap
        return when (index) {
            dragged -> offset
            in dragged + 1..target -> -room
            in target..<dragged -> room
            else -> 0f
        }
    }
}

@Composable
internal fun rememberReordering(scroll: ScrollState, gap: Float): Reordering {
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val reordering = remember(scroll, density, haptics) {
        with(density) {
            Reordering(scroll, haptics, gap, EDGE.toPx(), MAX_SCROLL_PER_FRAME.toPx(), SLACK.toPx())
        }
    }
    if (reordering.isAtEdge) LaunchedEffect(reordering) { reordering.scrollAtEdge() }
    return reordering
}

/** For the area the page scrolls in. Goes before the scrolling itself. */
internal fun Modifier.reorderingViewport(reordering: Reordering) =
    onGloballyPositioned { reordering.setViewport(it.boundsInRoot()) }

@Composable
internal fun Modifier.reorderable(reordering: Reordering, id: String, index: Int): Modifier {
    val isDragged = reordering.dragged == index
    val isDragging = reordering.dragged != null
    val makingRoom by animateFloatAsState(
        if (isDragged) 0f else reordering.offsetOf(index),
        // Letting go puts every item in its new place, so there is nothing left to move.
        if (isDragging) tween(durationMillis = 160) else snap(),
    )
    return onSizeChanged { reordering.setHeight(id, it.height) }
        .zIndex(if (isDragged) 1f else 0f)
        .graphicsLayer {
            translationY = when {
                isDragged -> reordering.offsetOf(index)
                isDragging -> makingRoom
                else -> 0f
            }
            if (isDragged) {
                scaleX = 1.02f
                scaleY = 1.02f
                shadowElevation = 16.dp.toPx()
                shape = Shapes.card
            }
        }
}

/** The part of an item to drag it by. [ids] are all the items, in order. */
@Composable
internal fun Modifier.dragHandle(reordering: Reordering, index: Int, ids: List<String>, onMove: (from: Int, to: Int) -> Unit): Modifier {
    val currentIndex by rememberUpdatedState(index)
    val currentIds by rememberUpdatedState(ids)
    val currentOnMove by rememberUpdatedState(onMove)
    val position = remember { arrayOfNulls<LayoutCoordinates>(1) }
    return onGloballyPositioned { position[0] = it }.pointerInput(reordering) {
        awaitEachGesture {
            val down = awaitFirstDown()
            if (reordering.dragged != null) return@awaitEachGesture
            down.consume()
            val handle = position[0] ?: return@awaitEachGesture
            val from = currentIndex
            var finished = false
            reordering.start(from, currentIds, handle.localToRoot(down.position).y)
            try {
                finished = drag(down.id) { change ->
                    change.consume()
                    reordering.moveTo(handle.localToRoot(change.position).y)
                }
            } finally {
                val to = reordering.stop()
                if (finished) currentOnMove(from, to)
            }
        }
    }
}
