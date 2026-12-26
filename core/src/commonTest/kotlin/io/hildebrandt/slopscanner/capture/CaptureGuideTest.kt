package io.hildebrandt.slopscanner.capture

import io.hildebrandt.slopscanner.page.CHALK
import io.hildebrandt.slopscanner.page.GREEN_BOARD
import io.hildebrandt.slopscanner.page.PaintedBoard
import io.hildebrandt.slopscanner.page.Pixels
import io.hildebrandt.slopscanner.page.opaqueColor
import io.hildebrandt.slopscanner.recognition.Corner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val WIDTH = 300
private const val HEIGHT = 400
private const val PICTURE_MILLIS = 100L
private const val OFFICE = 8.0
private const val DIM = 4.0

class CaptureGuideTest {
    /** Searching the same picture again and again would take minutes in the simulator. */
    private val seenPages = mutableMapOf<Pixels, SeenPage?>()
    private val guide = CaptureGuide {
        if (it !in seenPages) seenPages[it] = it.seePage()
        seenPages[it]
    }
    private var millis = 0L

    @Test
    fun `takes a page that is large and still exactly once`() {
        val seen = watch(paper())
        assertEquals(1, seen.count { it.takesPhoto })
        assertEquals(Hint.NEXT_PAGE, seen.last().hint)
    }

    @Test
    fun `asks to come closer until the page is large enough`() {
        val far = watch(paper(left = 80, top = 100, right = 220, bottom = 300))
        assertEquals(Hint.CLOSER, far.last().hint)
        assertFalse(far.any { it.takesPhoto })
        assertTrue(watch(paper()).any { it.takesPhoto })
    }

    @Test
    fun `takes a small page if the camera cannot focus on anything closer`() {
        val page = paper(left = 80, top = 100, right = 220, bottom = 300)
        assertTrue(watch(page, isAtNearLimit = true).any { it.takesPhoto })
    }

    @Test
    fun `asks to come closer to a page that is too small to be cut out`() {
        val page = paper(left = 110, top = 140, right = 190, bottom = 250)
        assertEquals(Hint.CLOSER, watch(page, isAtNearLimit = true).last().hint)
    }

    @Test
    fun `asks for distance if the camera cannot get the page in focus`() =
        assertEquals(Hint.FARTHER, watch(paper(), isFocused = false, isAtNearLimit = true).last().hint)

    @Test
    fun `asks for distance if the page is cut off`() =
        assertEquals(Hint.FARTHER, watch(paper(top = 0)).last().hint)

    @Test
    fun `asks for a page on an empty table`() = assertEquals(Hint.FIND_PAGE, watch(table()).last().hint)

    @Test
    fun `waits for a page that moves`() {
        val seen = (0 until 20).flatMap { watch(paper(left = 25 + it % 2 * 8), count = 1) }
        assertFalse(seen.any { it.takesPhoto })
        assertEquals(Hint.HOLD_STILL, seen.last().hint)
    }

    @Test
    fun `waits for the focus`() = assertFalse(watch(paper(), isFocused = false).any { it.takesPhoto })

    @Test
    fun `takes the next page of a book without a break`() {
        watch(paper(inkedLines = 3..12))
        assertTrue(watch(paper(inkedLines = 8..20)).any { it.takesPhoto })
    }

    @Test
    fun `takes a page that looks the same after the first one was gone`() {
        watch(paper())
        watch(table())
        assertTrue(watch(paper()).any { it.takesPhoto })
    }

    @Test
    fun `does not take a page again because the camera has moved`() {
        watch(paper())
        val seen = watch(paper(left = 20, top = 24, right = 268, bottom = 374))
        assertFalse(seen.any { it.takesPhoto })
    }

    @Test
    fun `takes a page again if its photo is discarded`() {
        watch(paper())
        guide.photoDiscarded()
        assertTrue(watch(paper()).any { it.takesPhoto })
    }

    @Test
    fun `only outlines the page if the user takes the photos`() {
        val seen = watch(paper(), CaptureMode.MANUAL, light = DIM)
        assertFalse(seen.any { it.takesPhoto || it.needsLamp })
        assertNull(seen.last().hint)
        assertNotNull(seen.last().corners)
    }

    @Test
    fun `only the assistant turns on the lamp in the dark`() {
        val table = table()
        assertFalse(watch(table, CaptureMode.AUTO, light = DIM).any { it.needsLamp })
        assertFalse(watch(table, CaptureMode.ASSISTED, light = OFFICE).any { it.needsLamp })
        val dark = watch(table, CaptureMode.ASSISTED, light = DIM)
        assertFalse(dark.first().needsLamp)
        assertTrue(dark.last().needsLamp)
        assertEquals(Hint.MORE_LIGHT, dark.last().hint)
        assertTrue(watch(table, CaptureMode.ASSISTED, light = OFFICE).all { it.needsLamp })
        assertFalse(watch(table, CaptureMode.AUTO).last().needsLamp)
    }

    @Test
    fun `asks to turn the device for a page that lies across`() {
        val page = paper(left = 15, top = 100, right = 285, bottom = 290)
        assertEquals(Hint.TURN, watch(page).last().hint)
        assertTrue(watch(page, isAtNearLimit = true).any { it.takesPhoto })
    }

    @Test
    fun `the assistant asks to hold the device above the page`() {
        val page = picture { x, y -> if (y in 25..375 && x in 80 - y / 6..220 + y / 6) PAPER else TABLE }
        assertEquals(Hint.FROM_ABOVE, watch(page, CaptureMode.ASSISTED).last().hint)
    }

    @Test
    fun `the assistant finds the reflection of a lamp`() {
        val page = picture { x, y ->
            when {
                x in 120..170 && y in 150..200 -> 255
                x in 25..275 && y in 25..375 -> PAPER
                else -> TABLE
            }
        }
        assertEquals(Hint.REFLECTION, watch(page, CaptureMode.ASSISTED).last().hint)
    }

    @Test
    fun `takes a blackboard once the device is held sideways`() {
        fun board(corners: List<Corner>) = PaintedBoard(GREEN_BOARD, listOf(CHALK), corners = corners).photograph(WIDTH, HEIGHT)
        val across = board(listOf(Corner(.05, .3), Corner(.95, .3), Corner(.95, .7), Corner(.05, .7)))
        assertEquals(Hint.TURN, watch(across).last().hint)
        val upright = board(listOf(Corner(.9, .05), Corner(.9, .95), Corner(.1, .95), Corner(.1, .05)))
        assertTrue(watch(upright, CaptureMode.ASSISTED).any { it.takesPhoto })
    }

    @Test
    fun `a hint that does not last is not shown`() {
        watch(paper(left = 80, top = 100, right = 220, bottom = 300))
        assertEquals(Hint.CLOSER, watch(table(), count = 1).last().hint)
    }

    private fun watch(
        picture: Pixels, mode: CaptureMode = CaptureMode.AUTO, count: Int = 20,
        light: Double = OFFICE, isFocused: Boolean = true, isAtNearLimit: Boolean = false,
    ): List<Guidance> = List(count) {
        millis += PICTURE_MILLIS
        guide.follow(CameraView(picture, millis, light, isFocused, isAtNearLimit), mode)
    }
}

private const val TABLE = 90
private const val PAPER = 205
private const val INK = 60

private fun table() = picture { _, _ -> TABLE }

/** A page with some lines of text, which stay at their places on the page wherever it is. */
private fun paper(left: Int = 25, top: Int = 25, right: Int = 275, bottom: Int = 375, inkedLines: IntRange = 3..15) = picture { x, y ->
    val line = (y - top) * 24 / (bottom - top)
    val isInRow = (y - top) * 72 / (bottom - top) % 3 == 1
    val across = (x - left) * 10 / (right - left)
    when {
        x !in left until right || y !in top until bottom -> TABLE
        isInRow && line in inkedLines && across in 1..8 -> INK
        else -> PAPER
    }
}

private fun picture(gray: (x: Int, y: Int) -> Int) = Pixels(WIDTH, HEIGHT, IntArray(WIDTH * HEIGHT) { index ->
    gray(index % WIDTH, index / WIDTH).let { opaqueColor(it, it, it) }
})
