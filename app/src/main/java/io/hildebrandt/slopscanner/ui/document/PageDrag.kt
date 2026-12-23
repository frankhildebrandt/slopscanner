package io.hildebrandt.slopscanner.ui.document

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.grid.LazyGridItemInfo
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.toOffset
import java.io.File

/** The share of the grid at its top and bottom where holding a page scrolls. */
private const val SCROLL_ZONE = 0.12f
private const val MAX_SCROLL_PER_FRAME = 24f

/**
 * Moves a page of a grid with the finger. The keys of pages are files, everything else in the grid stays
 * where it is. The grid must not have any content padding.
 */
@Stable
class PageDrag(private val grid: LazyGridState) {
    /** The page that is being held, or null. */
    var page by mutableStateOf<File?>(null)
        private set
    private var finger by mutableStateOf(Offset.Zero)
    private var grip = Offset.Zero
    private var expectedIndex = 0

    /** Picks up a page at a point inside of it. */
    fun start(page: File, grip: Offset) {
        this.page = page
        this.grip = grip
        val item = heldItem() ?: return stop()
        finger = item.offset.toOffset() + grip
        expectedIndex = item.index
    }

    fun move(amount: Offset) {
        finger += amount
    }

    fun stop() {
        page = null
    }

    /** How far the held page is away from its place in the grid. */
    fun offset(): Offset = heldItem()?.let { finger - grip - it.offset.toOffset() } ?: Offset.Zero

    /**
     * Has to be called whenever the grid gets a new order of pages. Otherwise it would scroll along with
     * the page at its top.
     */
    fun keepScrollPosition() {
        if (page != null) grid.requestScrollToItem(grid.firstVisibleItemIndex, grid.firstVisibleItemScrollOffset)
    }

    /** Scrolls at the edges and moves the held page to the place under the finger. Runs until it is let go. */
    suspend fun follow(onMove: (from: Int, to: Int) -> Unit) {
        while (page != null) {
            withFrameNanos {}
            grid.scrollBy(scrollStep())
            moveToFinger(onMove)
        }
    }

    /** Waits until the grid shows the last move before it makes the next one. */
    private fun moveToFinger(onMove: (from: Int, to: Int) -> Unit) {
        val from = heldItem()?.index?.takeIf { it == expectedIndex } ?: return
        val to = pageAt(finger)?.index?.takeIf { it != from } ?: return
        expectedIndex = to
        onMove(from, to)
    }

    private fun scrollStep(): Float {
        val height = grid.layoutInfo.viewportSize.height
        val zone = height * SCROLL_ZONE
        val depth = when {
            finger.y < zone -> finger.y / zone - 1
            finger.y > height - zone -> (finger.y - height) / zone + 1
            else -> 0f
        }
        return depth.coerceIn(-1f, 1f) * MAX_SCROLL_PER_FRAME
    }

    private fun heldItem(): LazyGridItemInfo? = page?.let { held ->
        grid.layoutInfo.visibleItemsInfo.find { it.key == held }
    }

    private fun pageAt(position: Offset): LazyGridItemInfo? = grid.layoutInfo.visibleItemsInfo.find { item ->
        val inside = position - item.offset.toOffset()
        item.key is File && inside.x in 0f..item.size.width.toFloat() && inside.y in 0f..item.size.height.toFloat()
    }
}

/** Calls [onMove] whenever a held page reaches another place. */
@Composable
fun rememberPageDrag(grid: LazyGridState, onMove: (from: Int, to: Int) -> Unit): PageDrag {
    val drag = remember(grid) { PageDrag(grid) }
    val currentOnMove by rememberUpdatedState(onMove)
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(drag.page) {
        if (drag.page == null) return@LaunchedEffect
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        drag.follow { from, to -> currentOnMove(from, to) }
    }
    return drag
}

/**
 * Lets a [page] be picked up by holding it. This belongs to the page and not to the grid, because the
 * grid would sometimes scroll instead.
 */
fun Modifier.dragPage(page: File, drag: PageDrag): Modifier = pointerInput(page, drag) {
    detectDragGesturesAfterLongPress(
        onDragStart = { drag.start(page, it) },
        onDragEnd = drag::stop,
        onDragCancel = drag::stop,
        onDrag = { change, amount -> change.consume(); drag.move(amount) },
    )
}
