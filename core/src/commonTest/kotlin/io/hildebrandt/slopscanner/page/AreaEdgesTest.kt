package io.hildebrandt.slopscanner.page

import kotlin.math.PI
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

private const val WIDTH = 800
private const val HEIGHT = 1100
private const val PAPER = 230
private const val PALE = 205
private const val DARK = 90

class AreaEdgesTest {
    private val bar = Box(60, 200, 740, 240)
    private val rows = listOf(500, 600, 700).map { Box(60, it, 480, it + 50) }
    private val note = Box(520, 500, 740, 900)

    private class Box(val left: Int, val top: Int, val right: Int, val bottom: Int) {
        fun contains(x: Double, y: Double) = x >= left && x < right && y >= top && y < bottom
    }

    private fun page(gray: (x: Int, y: Int) -> Int) = Pixels(WIDTH, HEIGHT, IntArray(WIDTH * HEIGHT) { index ->
        gray(index % WIDTH, index / WIDTH).let { opaqueColor(it, it, it) }
    })

    /** Pale boxes on paper that rises in the middle and was photographed at an angle. */
    private fun bentBoxes() = page { x, y ->
        val flatX = x - 0.02 * (y - HEIGHT / 2)
        val flatY = y + 12 * sin(PI * x / WIDTH)
        if ((rows + bar + note).any { it.contains(flatX, flatY) }) PALE else PAPER
    }

    private fun lit(page: Pixels) = LitPage(page, checkNotNull(PaperLight.measure(page)))

    private fun List<LinePoint>.spread() = maxOf { it.across } - minOf { it.across }

    @Test
    fun `colored boxes get right angles again`() {
        val page = bentBoxes()
        assertTrue(lit(page).horizontalAreaEdges().maxOf { it.spread() } > 7)
        assertTrue(lit(page).verticalAreaEdges().maxOf { it.spread() } > 5)
        val straight = page.straightened(assertNotNull(lit(page).findBend(lines = emptyList())))
        straight.cleanMargins(checkNotNull(PaperLight.measure(page)))
        val edges = lit(straight).let { it.horizontalAreaEdges() + it.verticalAreaEdges() }
        assertTrue(edges.size >= 10, "${edges.size}")
        assertTrue(edges.all { it.spread() <= 2.5 }, "${edges.map { it.spread() }}")
    }

    @Test
    fun `what is inside of a picture has no edge to go by`() {
        val picture = Box(100, 200, 700, 700)
        val page = page { x, y -> if (!picture.contains(x.toDouble(), y.toDouble())) PAPER else if (y < 400 + x / 20) 150 else DARK }
        assertEquals(listOf(200, 700), lit(page).horizontalAreaEdges().map { it.first().across.toInt() }.sorted())
    }

    @Test
    fun `the side of the paper is not a box`() =
        assertEquals(emptyList(), lit(page { x, _ -> if (x < 10) DARK else PAPER }).verticalAreaEdges())
}
