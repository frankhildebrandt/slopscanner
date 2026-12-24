package io.hildebrandt.slopscanner.page

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val WIDTH = 600
private const val HEIGHT = 850

class PageLookTest {
    private val blue = Triple(0.25f, 0.4f, 0.8f)

    @Test
    fun `paper in warm light and shadow becomes white, pictures keep their colors`() {
        val page = photograph { x, y -> if (x in 200..400 && y in 300..500) blue else Triple(1f, 1f, 1f) }
        page.applyLook(PageLook.COLOR, PaperLight.measure(page))
        for ((x, y) in listOf(20 to 20, 580 to 20, 20 to 830, 580 to 830, 300 to 700)) {
            assertEquals(opaqueColor(255, 255, 255), page.at(x, y))
        }
        val picture = page.at(300, 400)
        assertTrue(picture.channel(BLUE) > 1.5 * picture.channel(GREEN) && picture.channel(GREEN) > picture.channel(RED))
    }

    @Test
    fun `black and white has nothing in between for paper and ink`() {
        val page = photograph { x, y -> if (y % 40 < 6 && x in 100..500) Triple(.2f, .2f, .2f) else Triple(1f, 1f, 1f) }
        page.applyLook(PageLook.BLACK_WHITE, PaperLight.measure(page))
        assertEquals(setOf(0, 255), page.colors.map { it.channel(GREEN) }.toSet())
    }

    @Test
    fun `pale print becomes darker`() {
        val page = photograph { x, y -> if (y % 40 < 6 && x in 100..500) Triple(.7f, .7f, .7f) else Triple(1f, 1f, 1f) }
        page.applyLook(PageLook.COLOR, PaperLight.measure(page))
        assertTrue(page.at(300, 402).channel(GREEN) < 150)
    }

    @Test
    fun `a photo that fills the page has no paper`() =
        assertNull(PaperLight.measure(photograph { x, y -> Triple(x % 97 / 97f, y % 89 / 89f, (x + y) % 83 / 83f) }))

    @Test
    fun `leftovers of the table are painted over but pictures at the edge stay`() {
        val wood = Triple(0.5f, 0.3f, 0.2f)
        val page = photograph { x, y -> if (x < 12) wood else if (y < 200 && x > 300) blue else Triple(1f, 1f, 1f) }
        val picture = page.at(450, 10)
        page.cleanMargins(checkNotNull(PaperLight.measure(page)))
        assertTrue(page.at(2, 600).channel(BLUE) > 100)
        assertEquals(picture, page.at(450, 10))
    }

    /** Takes a photo in the light of a warm lamp that fades to the bottom right. */
    private fun photograph(document: (x: Int, y: Int) -> Triple<Float, Float, Float>) =
        Pixels(WIDTH, HEIGHT, IntArray(WIDTH * HEIGHT) { index ->
            val x = index % WIDTH
            val y = index / WIDTH
            val light = 235 * (1 - 0.3f * x / WIDTH - 0.2f * y / HEIGHT)
            val (red, green, blue) = document(x, y)
            opaqueColor((red * light).toInt(), (green * light * 0.94f).toInt(), (blue * light * 0.8f).toInt())
        })

    private fun Pixels.at(x: Int, y: Int) = colors[y * width + x]
}
