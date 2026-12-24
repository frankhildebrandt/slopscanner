package io.hildebrandt.slopscanner.page

import io.hildebrandt.slopscanner.recognition.Box
import io.hildebrandt.slopscanner.recognition.TextLine
import io.hildebrandt.slopscanner.recognition.Word
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val WIDTH = 800
private const val HEIGHT = 600
private const val PAPER = 230

class LineStraightenerTest {
    /** A ridge from the top to the bottom, which is not where any fold would be. */
    private fun ridge(x: Int, y: Int): Int = (24 - abs(x - 320 - y / 6) / 8).coerceAtLeast(0)

    /** Five rules from left to right. */
    private fun form(shift: (x: Int, y: Int) -> Int) = page { x, y -> x in 60..740 && (y + shift(x, y)) % 120 in 58..61 }

    private fun page(hasInk: (x: Int, y: Int) -> Boolean) = Pixels(WIDTH, HEIGHT, IntArray(WIDTH * HEIGHT) { index ->
        val gray = if (hasInk(index % WIDTH, index / WIDTH)) 30 else PAPER
        opaqueColor(gray, gray, gray)
    })

    private fun lit(page: Pixels) = LitPage(page, checkNotNull(PaperLight.measure(page)))

    private fun List<LinePoint>.spread() = maxOf { it.across } - minOf { it.across }

    @Test
    fun `rules on crumpled paper get straight`() {
        val page = form(::ridge)
        val bent = lit(page).horizontalRules()
        assertEquals(5, bent.count { it.spread() > 20 }, "${bent.map { it.spread() }}")
        val flat = page.straightened(assertNotNull(lit(page).findWarp(lines = emptyList())))
        flat.cleanMargins(checkNotNull(PaperLight.measure(page)))
        val straight = lit(flat).horizontalRules()
        assertEquals(5, straight.size)
        assertTrue(straight.all { it.spread() <= 4 }, "${straight.map { it.spread() }}")
    }

    @Test
    fun `straight rules stay where they are`() {
        val warp = assertNotNull(lit(form { _, _ -> 0 }).findWarp(lines = emptyList()))
        assertEquals(0.0, warp.shiftY(400.0, 300.0), 0.1)
        assertEquals(0.0, warp.shiftX(400.0, 300.0), 0.1)
    }

    /** A letter that is wider at one fold and narrower at the other, so that both margins of its text zigzag. */
    private fun zigzag(y: Int): Double = if (y < 200) y / 10.0 else if (y < 400) 20 - (y - 200) / 5.0 else (y - 600) / 10.0

    private fun zigzagLines() = (20..580 step 20).map { y ->
        val shift = zigzag(y).toInt()
        TextLine(listOf(Word("words", Box(100 - shift, y - 10, 700 + shift, y + 10))), centerY = y, height = 20)
    }

    private fun assertFlattensZigzag(page: Pixels) {
        val warp = assertNotNull(lit(page).findWarp(zigzagLines()))
        val margin = zigzagLines().map { it.left - warp.shiftX(it.left.toDouble(), it.centerY.toDouble()) }
        assertEquals(margin.min(), margin.max(), 8.0)
    }

    @Test
    fun `margins get straight although the edge of the paper looks like a rule`() =
        assertFlattensZigzag(page { x, y -> y > 420 && x - (22 - zigzag(y)).toInt() in 0..3 })

    @Test
    fun `a rule gets straight together with the margins`() {
        val page = page { x, y -> x - (100 - zigzag(y)).toInt() in 0..3 }
        assertFlattensZigzag(page)
        val flat = page.straightened(assertNotNull(lit(page).findWarp(zigzagLines())))
        assertTrue(lit(flat).verticalRules().single().spread() <= 4)
    }

    @Test
    fun `slanted strokes are no rules`() = assertEquals(emptyList(), lit(page { x, y -> (y + x / 4) % 150 in 0..3 }).horizontalRules())

    @Test
    fun `a blank page has no lines to follow`() = assertNull(lit(page { _, _ -> false }).findWarp(lines = emptyList()))

    @Test
    fun `lines of text are followed by their ink`() {
        val text = page { x, y -> x in 60..740 && x % 14 < 6 && (y + ridge(x, y)) % 60 in 20..39 }
        val lines = lit(text).traceText(letterHeight = 20.0).filter { it.size > 40 }
        assertTrue(lines.size >= 7, "${lines.size}")
        for (line in lines) {
            val straightened = line.map { LinePoint(it.along, it.across + ridge(it.along.toInt(), it.across.toInt())) }
            assertTrue(straightened.spread() <= 8, "${straightened.spread()}")
        }
    }
}
