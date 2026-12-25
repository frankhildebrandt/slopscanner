package io.hildebrandt.slopscanner.recognition

import io.hildebrandt.slopscanner.page.Pixels
import io.hildebrandt.slopscanner.page.opaqueColor
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

private const val WIDTH = 300
private const val HEIGHT = 400
private const val PAPER = 215
private const val INK = 50
private const val NOISE = 6

/** Gray is the hardest color for a table, because paper in a shadow has it as well. */
class PageOnGrayTest {
    @Test
    fun `finds a page on gray tables`() = GRAYS.forEach { table ->
        assertFinds(PAGE, photo { x, y -> PAGE.levelAt(x, y) ?: table })
    }

    @Test
    fun `finds a page on gray tables although the light fades`() = GRAYS.forEach { table ->
        assertFinds(PAGE, photo { x, y -> ((PAGE.levelAt(x, y) ?: table) * (1 - 0.2 * x / WIDTH - 0.2 * y / HEIGHT)).toInt() })
    }

    @Test
    fun `finds a small page on gray tables`() = GRAYS.forEach { table ->
        assertFinds(SMALL_PAGE, photo { x, y -> SMALL_PAGE.levelAt(x, y) ?: table })
    }

    @Test
    fun `a white box is not cut out of a gray form`() = GRAYS.forEach { form ->
        assertNull(findPage(photo { x, y -> if (x in 40..260 && y in 180..330) SMALL_PAGE.levelAt(x, y) ?: PAPER else inkAt(x, y) ?: form }))
    }

    @Test
    fun `a page that fills the photo is not cropped to its lit part`() = listOf(0.5, 0.65, 0.8).forEach { shade ->
        assertNull(findPage(photo { x, y -> ((inkAt(x, y) ?: PAPER) * if (x > 90 && y > 120) shade else 1.0).toInt() }))
        assertNull(findPage(photo { x, y -> ((inkAt(x, y) ?: PAPER) * if (x + y > 350) shade else 1.0).toInt() }))
    }

    private fun assertFinds(page: PaintedPage, photo: Pixels) {
        val found = checkNotNull(findPage(photo)).outline.corners
        page.corners.zip(found).forEach { (corner, actual) -> assertEquals(0.0, corner.distanceTo(actual), 4.0) }
    }

    private fun photo(level: (x: Int, y: Int) -> Int): Pixels {
        val random = Random(1)
        return Pixels(WIDTH, HEIGHT, IntArray(WIDTH * HEIGHT) { index ->
            (level(index % WIDTH, index / WIDTH) + random.nextInt(-NOISE, NOISE + 1)).let { opaqueColor(it, it, it) }
        })
    }

    private companion object {
        val GRAYS = listOf(100, 130, 155, 175)
        val PAGE = PaintedPage(25, 30, 270, 370)
        val SMALL_PAGE = PaintedPage(75, 90, 225, 302)
    }
}

/** A sheet of paper with a blank margin around its text. */
private class PaintedPage(val left: Int, val top: Int, val right: Int, val bottom: Int) {
    val corners = listOf(corner(left, top), corner(right, top), corner(right, bottom), corner(left, bottom))

    /** Null outside of the paper. */
    fun levelAt(x: Int, y: Int): Int? = when {
        x !in left..right || y !in top..bottom -> null
        x in left + 20..right - 20 && y in top + 20..bottom - 20 -> inkAt(x, y) ?: PAPER
        else -> PAPER
    }

    private fun corner(x: Int, y: Int) = Corner(x.toDouble(), y.toDouble())
}

/** Lines of words. Null between them. */
private fun inkAt(x: Int, y: Int): Int? = INK.takeIf { y % 12 < 4 && (x + y / 12 * 17) % 23 < 15 && x % 3 != 0 }
