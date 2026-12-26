package io.hildebrandt.slopscanner.recognition

import io.hildebrandt.slopscanner.page.BLACK_BOARD
import io.hildebrandt.slopscanner.page.CHALK
import io.hildebrandt.slopscanner.page.GREEN_BOARD
import io.hildebrandt.slopscanner.page.Paint
import io.hildebrandt.slopscanner.page.PaintedBoard
import io.hildebrandt.slopscanner.page.Pixels
import io.hildebrandt.slopscanner.page.WHITEBOARD
import io.hildebrandt.slopscanner.page.YELLOW_CHALK
import io.hildebrandt.slopscanner.page.opaqueColor
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

private const val WIDTH = 400
private const val HEIGHT = 300
private const val PAPER = 225
private const val INK = 40
private val PEN = Paint(30, 30, 35)

class BoardFinderTest {
    @Test
    fun `finds a green board in fading light`() =
        assertFinds(PaintedBoard(GREEN_BOARD, listOf(CHALK, YELLOW_CHALK), dust = 0.15, fading = 0.4), isDark = true)

    @Test
    fun `finds a black board in a wooden frame`() =
        assertFinds(PaintedBoard(BLACK_BOARD, listOf(CHALK), frameColor = Paint(150, 105, 65)), isDark = true)

    @Test
    fun `finds a board on a wall of bricks`() =
        assertFinds(PaintedBoard(BLACK_BOARD, listOf(CHALK), wall = Paint(150, 90, 70)), isDark = true)

    @Test
    fun `finds a whiteboard on a white wall`() = assertFinds(PaintedBoard(WHITEBOARD, listOf(PEN)), isDark = false)

    @Test
    fun `a whiteboard without a frame is not cropped`() =
        assertNull(findPage(PaintedBoard(WHITEBOARD, listOf(PEN), frame = 0.0, wall = WHITEBOARD).photograph(WIDTH, HEIGHT)))

    @Test
    fun `a dark box is not cut out of a page that fills the photo`() = assertNull(findPage(photo { x, y ->
        if (x in 60..340 && y in 90..250) (if (isWriting(x, y)) PAPER else INK) else if (isWriting(x, y)) INK else PAPER
    }))

    @Test
    fun `a page that fills the photo is not cropped to a box around its text`() = listOf(1, 3).forEach { line ->
        assertNull(findPage(photo { x, y ->
            val isInside = x in 30..370 && y in 60..270
            val isLine = isInside && !(x in 30 + line..370 - line && y in 60 + line..270 - line)
            if (isLine || isWriting(x, y) && (isInside || y < 40)) INK else PAPER
        }))
    }

    @Test
    fun `a thin line around all of the text is no frame`() = assertNull(findPage(photo { x, y ->
        val isInside = x in 30..370 && y in 30..270
        if (isInside && (x == 30 || x == 370 || y == 30 || y == 270 || isWriting(x, y))) INK else PAPER
    }))

    @Test
    fun `a dark thing without writing is no board`() =
        assertNull(findPage(photo { x, y -> if (x in 60..340 && y in 50..250) INK else PAPER }))

    private fun assertFinds(board: PaintedBoard, isDark: Boolean) {
        val page = checkNotNull(findPage(board.photograph(WIDTH, HEIGHT)))
        assertEquals(isDark, page.isDark)
        board.corners(WIDTH, HEIGHT).corners.zip(page.outline.corners).forEach { (corner, found) ->
            assertEquals(0.0, corner.distanceTo(found), 8.0)
        }
    }

    /** Lines of words. */
    private fun isWriting(x: Int, y: Int) = x in 15..385 && y % 14 < 4 && (x + y / 14 * 17) % 23 < 15 && x % 3 != 0

    private fun photo(level: (x: Int, y: Int) -> Int): Pixels {
        val random = Random(1)
        return Pixels(WIDTH, HEIGHT, IntArray(WIDTH * HEIGHT) { index ->
            (level(index % WIDTH, index / WIDTH) + random.nextInt(-5, 6)).let { opaqueColor(it, it, it) }
        })
    }
}
