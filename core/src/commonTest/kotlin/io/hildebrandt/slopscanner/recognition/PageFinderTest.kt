package io.hildebrandt.slopscanner.recognition

import io.hildebrandt.slopscanner.page.Pixels
import io.hildebrandt.slopscanner.page.opaqueColor
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.Test

private const val WIDTH = 300
private const val HEIGHT = 400
private const val TABLE = 90
private const val PAPER = 220

class PageFinderTest {
    @Test
    fun `finds the corners of a tilted page`() {
        val page = checkNotNull(findPage(photo { x, y -> if (isOnTiltedPage(x, y)) PAPER else TABLE }))
        val expected = listOf(Corner(60.0, 40.0), Corner(258.7, 59.9), Corner(238.8, 357.9), Corner(40.1, 338.0))
        expected.zip(page.outline.corners).forEach { (corner, found) -> assertEquals(0.0, corner.distanceTo(found), 2.0) }
    }

    @Test
    fun `text and a dark heading on the page do not matter`() {
        assertNotNull(findPage(photo { x, y -> if (isOnTiltedPage(x, y) && y % 10 > 2) PAPER else TABLE }.withSolidRim()))
    }

    @Test
    fun `a page that fills the photo is not cropped`() = assertNull(findPage(photo { x, y -> if (x in 50..60 && y > 50) 0 else PAPER }))

    @Test
    fun `a shadow is not mistaken for the edge of the page`() =
        assertNull(findPage(photo { x, _ -> PAPER - x * 150 / WIDTH }))

    @Test
    fun `finds a page with a shadow across it on a bright table`() {
        val photo = Pixels(WIDTH, HEIGHT, IntArray(WIDTH * HEIGHT) { index ->
            val x = index % WIDTH
            val y = index / WIDTH
            val light = 0.55 + 0.45 * ((230 - y) / 60.0).coerceIn(0.0, 1.0)
            val (red, green, blue) = if (isOnTiltedPage(x, y)) listOf(220, 220, 215) else listOf(195, 165, 125)
            opaqueColor((red * light).toInt(), (green * light).toInt(), (blue * light).toInt())
        })
        val page = checkNotNull(findPage(photo))
        assertEquals(0.0, Corner(238.8, 357.9).distanceTo(page.outline.corners[2]), 2.0)
    }

    @Test
    fun `finds a narrow receipt on a smooth gray table`() {
        val photo = Pixels(WIDTH, HEIGHT, IntArray(WIDTH * HEIGHT) { index ->
            val level = if (index % WIDTH in 110..190 && index / WIDTH in 30..370) PAPER else TABLE
            opaqueColor(level, level, level)
        })
        val page = checkNotNull(findPage(photo))
        assertEquals(0.0, Corner(190.0, 370.0).distanceTo(page.outline.corners[2]), 2.0)
    }

    @Test
    fun `finds the smallest rectangle around crumpled paper`() {
        val page = checkNotNull(findPage(photo { x, y -> if (isOnTornPage(x, y)) PAPER else TABLE }))
        assertEquals(listOf(true, false), listOf(52 to 42, 150 to 200).map { (x, y) -> page.isTable!![y * WIDTH + x] })
        val expected = listOf(Corner(50.0, 40.0), Corner(249.0, 40.0), Corner(249.0, 339.0), Corner(50.0, 339.0))
        expected.zip(page.outline.corners).forEach { (corner, found) -> assertEquals(0.0, corner.distanceTo(found), 3.0) }
    }

    @Test
    fun `crumpled paper that fades into a shadow is not cropped`() =
        assertNull(findPage(photo { x, y -> if (isOnTornPage(x, y)) PAPER - y * 130 / 340 else TABLE }))

    /** Two corners are torn off and the sides are wavy. */
    private fun isOnTornPage(x: Int, y: Int): Boolean {
        val wave = if (y / 40 % 2 == 0) 0 else 8
        val isTornOff = (x - 50) + (y - 40) < 60 || (249 - x) + (339 - y) < 60
        return x in 50 + wave..249 - wave && y in 40..339 && !isTornOff
    }

    private fun photo(pixel: (Int, Int) -> Int) =
        Whiteness(WIDTH, HEIGHT, IntArray(WIDTH * HEIGHT) { pixel(it % WIDTH, it / WIDTH) })

    /** Inside of the four lines that connect the expected corners. */
    private fun isOnTiltedPage(x: Int, y: Int, margin: Int = 0): Boolean {
        val left = 60 - (y - 40) / 15.0
        val top = 40 + (x - 60) / 10.0
        return x >= left + margin && x <= left + 200 - margin && y >= top + margin && y <= top + 300 - margin
    }

    /** Paper has blank margins, so the lines of text never touch its edge. */
    private fun Whiteness.withSolidRim() = photo { x, y ->
        if (isOnTiltedPage(x, y) && !isOnTiltedPage(x, y, margin = 15)) PAPER else this[y * WIDTH + x]
    }
}
