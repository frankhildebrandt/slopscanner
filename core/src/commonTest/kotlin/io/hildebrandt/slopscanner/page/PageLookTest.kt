package io.hildebrandt.slopscanner.page

import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.Test

private const val WIDTH = 600
private const val HEIGHT = 850

class PageLookTest {
    private val blue = Triple(0.25f, 0.4f, 0.8f)
    private val beige = Triple(0.93f, 0.87f, 0.75f)
    private val white = Triple(1f, 1f, 1f)
    private val black = Triple(0.1f, 0.1f, 0.1f)

    @Test
    fun `paper in warm light and shadow becomes white pictures keep their colors`() {
        val page = photograph { x, y -> if (x in 200..400 && y in 300..500) blue else Triple(1f, 1f, 1f) }
        page.applyLook(PageLook.COLOR, PaperLight.measureWhite(page))
        for ((x, y) in listOf(20 to 20, 580 to 20, 20 to 830, 580 to 830, 300 to 700)) {
            assertEquals(opaqueColor(255, 255, 255), page.at(x, y))
        }
        val picture = page.at(300, 400)
        assertTrue(picture.channel(BLUE) > 1.5 * picture.channel(GREEN) && picture.channel(GREEN) > picture.channel(RED))
    }

    @Test
    fun `black and white has nothing in between for paper and ink`() {
        val page = photograph { x, y -> if (y % 40 < 6 && x in 100..500) Triple(.2f, .2f, .2f) else Triple(1f, 1f, 1f) }
        page.applyLook(PageLook.BLACK_WHITE, PaperLight.measureWhite(page))
        assertEquals(setOf(0, 255), page.colors.map { it.channel(GREEN) }.toSet())
    }

    @Test
    fun `pale print becomes darker`() {
        val page = photograph { x, y -> if (y % 40 < 6 && x in 100..500) Triple(.7f, .7f, .7f) else Triple(1f, 1f, 1f) }
        page.applyLook(PageLook.COLOR, PaperLight.measureWhite(page))
        assertTrue(page.at(300, 402).channel(GREEN) < 150)
    }

    @Test
    fun `thin pale letters become as dark as print next to black ones`() {
        val gray = Triple(.6f, .6f, .6f)
        val page = photograph { x, y -> if (y in 100..160 && x in 100..500) black else if (y > 300 && y % 20 < 3 && x in 100..500) gray else white }
        page.applyLook(PageLook.COLOR, PaperLight.measureWhite(page))
        assertTrue(page.at(300, 401).channel(GREEN) < 110)
        assertEquals(opaqueColor(255, 255, 255), page.at(300, 410))
    }

    @Test
    fun `thin branches in a photo keep their shade while the same strokes on a map get dark`() {
        fun branches(y: Int) = if (y % 20 < 3) Triple(.5f, .5f, .5f) else Triple(.7f, .75f, .7f)
        val page = photograph { x, y ->
            if (x !in 100..500) white
            else if (y in 100..250) (if (y < 160) black else branches(y))
            else if (y in 400..550) branches(y)
            else white
        }
        page.applyLook(PageLook.COLOR, PaperLight.measureWhite(page))
        assertTrue(page.at(300, 201).channel(GREEN) in 115..150)
        assertTrue(page.at(300, 501).channel(GREEN) < 100)
    }

    @Test
    fun `a thin red line stays red`() {
        val page = photograph { x, y -> if (y % 40 < 3 && x in 100..500) Triple(.8f, .3f, .3f) else white }
        page.applyLook(PageLook.COLOR, PaperLight.measureWhite(page))
        assertTrue(page.at(300, 401).channel(RED) > 180 && page.at(300, 401).channel(BLUE) < 100)
    }

    @Test
    fun `white letters on a pale box stay readable`() {
        val page = photograph { x, y -> if (x in 100..500 && y in 300..380 && !(x % 40 < 6 && y in 320..360)) beige else white }
        page.applyLook(PageLook.COLOR, PaperLight.measureWhite(page))
        assertTrue(page.at(300, 310).channel(BLUE) < 220)
        assertTrue(page.at(283, 340).channel(BLUE) > page.at(300, 340).channel(BLUE) + 30)
    }

    @Test
    fun `paper next to a picture that fills half of the page becomes white`() {
        val page = photograph { _, y -> if (y < 400) blue else white }
        page.applyLook(PageLook.COLOR, PaperLight.measureWhite(page))
        for ((x, y) in listOf(20 to 440, 580 to 440, 300 to 600, 580 to 830)) assertEquals(opaqueColor(255, 255, 255), page.at(x, y))
        assertTrue(page.at(300, 200).channel(RED) < 100)
    }

    @Test
    fun `the shadow of a hand and the folds of a letter become white`() {
        fun light(x: Int, y: Int) = (if (x + y / 2 > 650) .7f else 1f) * (if (y < 280) 1f else if (y < 560) .86f else .94f)
        val page = photograph { x, y -> light(x, y).let { Triple(it, it, it) } }
        page.applyLook(PageLook.COLOR, PaperLight.measureWhite(page))
        for ((x, y) in listOf(100 to 100, 100 to 420, 100 to 700, 560 to 420, 560 to 700)) {
            assertEquals(opaqueColor(255, 255, 255), page.at(x, y))
        }
    }

    @Test
    fun `white letters on a narrow gray strip do not make it paper`() {
        val gray = Triple(.86f, .86f, .86f)
        val page = photograph { x, y -> if (x in 50..550 && y in 300..325 && !(x % 12 < 3 && y in 305..320)) gray else white }
        page.applyLook(PageLook.COLOR, PaperLight.measureWhite(page))
        for (x in 56..540 step 12) assertTrue(page.at(x, 312).channel(GREEN) < 243)
    }

    @Test
    fun `a gray box keeps its shade`() {
        val page = photograph { x, y -> if (x in 100..500 && y in 300..400) Triple(.85f, .85f, .85f) else white }
        page.applyLook(PageLook.COLOR, PaperLight.measureWhite(page))
        assertTrue(page.at(300, 350).channel(GREEN) in 190..240)
    }

    @Test
    fun `the sky in a photo that fills the page is not paper`() {
        val page = photograph { x, y -> if (y < 280) Triple(.6f, .75f, .95f) else Triple(x % 47 / 97f, .3f + y % 39 / 89f, (x + y) % 43 / 83f) }
        assertNull(PaperLight.measureWhite(page))
    }

    @Test
    fun `a photo that fills the page has no paper`() =
        assertNull(PaperLight.measureWhite(photograph { x, y -> Triple(x % 97 / 97f, y % 89 / 89f, (x + y) % 83 / 83f) }))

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
