package io.hildebrandt.slopscanner.rebuild

import io.hildebrandt.slopscanner.page.Pixels
import io.hildebrandt.slopscanner.page.opaqueColor
import io.hildebrandt.slopscanner.recognition.Box
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val WIDTH = 700
private const val HEIGHT = 1000

private val gray = opaqueColor(180, 180, 180)
private val black = opaqueColor(0, 0, 0)

class PageGraphicsTest {
    private val page = Pixels(WIDTH, HEIGHT, IntArray(WIDTH * HEIGHT) { WHITE })

    @Test
    fun `the lines of a table are found and erased`() {
        page.fill(Box(100, 200, 600, 202), gray)
        page.fill(Box(300, 210, 302, 400), gray)
        val (level, upright) = page.takeRules(words = emptyList())
        assertEquals(Rule(isUpright = false, 100, 599, 201.0, 2.0, gray), level)
        assertEquals(Rule(isUpright = true, 210, 399, 301.0, 2.0, gray), upright)
        assertTrue(page.colors.all { it == WHITE })
    }

    @Test
    fun `a blurred word is no line`() {
        page.fill(Box(100, 200, 200, 203), gray)
        assertEquals(emptyList<Rule>(), page.takeRules(words = listOf(Box(95, 190, 205, 212))))
    }

    @Test
    fun `an area is no line`() {
        page.fill(Box(100, 200, 600, 400), black)
        assertEquals(emptyList<Rule>(), page.takeRules(words = emptyList()))
    }

    @Test
    fun `pictures and bullets stay, dirt and the edge of the table do not`() {
        val picture = Box(100, 300, 400, 500)
        val bullet = Box(100, 700, 107, 707)
        page.fill(picture, black)
        page.fill(bullet, black)
        page.fill(Box(400, 800, 407, 807), gray)
        page.fill(Box(0, 100, 10, 900), black)
        assertEquals(listOf(picture, bullet), page.findPictures(unread = emptyList()))
    }

    @Test
    fun `print at the edge that could not be read is not taken for dirt`() {
        val print = Box(200, 985, 500, 995)
        page.fill(print, black)
        assertEquals(emptyList<Box>(), page.findPictures(unread = emptyList()))
        assertEquals(listOf(print), page.findPictures(unread = listOf(print)))
    }

    @Test
    fun `the ink of a word knows its place, color and baseline`() {
        val red = opaqueColor(200, 20, 20)
        for (x in 100..156 step 8) page.fill(Box(x, 100, x + 6, 130), red)
        page.fill(Box(100, 130, 106, 138), red)
        val ink = checkNotNull(page.inkOf(Box(104, 100, 160, 136)))
        assertEquals(Box(100, 100, 162, 138), ink.box)
        assertEquals(red, ink.color)
        assertEquals(130.0, ink.baseline, 1.0)
    }

    @Test
    fun `the label of a drawing is not a word of its own`() {
        for (x in 0 until 300 step 6) page.fill(Box(100 + x, 100, 103 + x, 300), black)
        assertNull(page.inkOf(Box(200, 180, 260, 200)))
    }

    private fun Pixels.fill(box: Box, color: Int) {
        for (y in box.top until box.bottom) for (x in box.left until box.right) colors[y * width + x] = color
    }
}
