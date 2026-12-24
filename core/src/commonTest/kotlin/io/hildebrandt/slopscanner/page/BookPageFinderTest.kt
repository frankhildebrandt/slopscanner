package io.hildebrandt.slopscanner.page

import io.hildebrandt.slopscanner.recognition.Box
import io.hildebrandt.slopscanner.recognition.Corner
import io.hildebrandt.slopscanner.recognition.PageCorners
import io.hildebrandt.slopscanner.recognition.TextLine
import io.hildebrandt.slopscanner.recognition.Word
import kotlin.test.assertEquals
import kotlin.test.Test

private const val WIDTH = 400
private const val HEIGHT = 600

private val paper = opaqueColor(240, 235, 215)
private val table = opaqueColor(90, 70, 50)
private val white = opaqueColor(250, 250, 250)
private val shadedPaper = opaqueColor(210, 206, 188)
private val text = Box(120, 150, 280, 450)
private val upperText = Box(120, 150, 280, 330)

class BookPageFinderTest {
    @Test
    fun `the page ends where the table begins`() {
        val photo = photo { x, y -> if (x in 60..<340 && y in 80..<520) paper else table }
        assertCorners(findPage(photo), 60 to 80, 340 to 80, 340 to 520, 60 to 520)
    }

    @Test
    fun `old paper ends on a white table too`() {
        val photo = photo { x, y -> if (x in 60..<340 && y in 80..<520) paper else white }
        assertCorners(findPage(photo), 60 to 80, 340 to 80, 340 to 520, 60 to 520)
    }

    @Test
    fun `an edge may lean`() {
        val photo = photo { x, y -> if (x in 60..<340 && y < 520 && y > 80 + 0.1 * (x - 200)) paper else table }
        assertCorners(findPage(photo), 60 to 66, 340 to 94, 340 to 520, 60 to 520)
    }

    @Test
    fun `a picture is no edge`() {
        val photo = photo { x, y ->
            if (x in 120..<280 && y in 100..<140) opaqueColor(40, 60, 120) else if (x in 60..<340 && y in 80..<520) paper else table
        }
        assertCorners(findPage(photo), 60 to 80, 340 to 80, 340 to 520, 60 to 520)
    }

    @Test
    fun `an edge that cannot be seen runs along with the text`() {
        val photo = photo { x, y -> if (y < 520 && x < 340) paper else table }
        val lines = List(10) { index -> line(y = 160 + index * 30, lean = 0.1) }
        val (topLeft, topRight) = findBookPage(photo, text, TextLean(lines, 1.0), Binding.LEFT, isCropped = false).corners
        assertEquals(0.1, (topRight.y - topLeft.y) / (topRight.x - topLeft.x), 0.02)
    }

    @Test
    fun `a letter does not end at its folds`() {
        val photo = photo { x, y -> if (x in 20..<380 && y in 30..<570) (if (y < 380) paper else shadedPaper) else table }
        assertCorners(findLetter(photo), 20 to 30, 380 to 30, 380 to 570, 20 to 570)
    }

    @Test
    fun `a letter that fills the photo does not end at its folds`() =
        assertCorners(findLetter(photo { _, y -> if (y < 380) shadedPaper else paper }), 0 to 0, 400 to 0, 400 to 600, 0 to 600)

    @Test
    fun `a page ends where another one begins`() {
        val photo = photo { x, y -> if (x in 60..<340 && y in 80..<520) paper else shadedPaper }
        assertCorners(findLetter(photo), 60 to 80, 340 to 80, 340 to 520, 60 to 520)
    }

    @Test
    fun `a page ends on a large table that looks like paper`() {
        val photo = photo { x, y -> if (x < 370 && y < 380) paper else shadedPaper }
        assertCorners(findLetter(photo), 0 to 0, 370 to 0, 370 to 380, 0 to 380)
    }

    @Test
    fun `a letter ends on a white table that is much larger`() =
        assertCorners(findLetter(photo { _, y -> if (y < 440) paper else white }), 0 to 0, 400 to 0, 400 to 440, 0 to 440)

    private fun findLetter(photo: Pixels) =
        findBookPage(photo, upperText, TextLean(emptyList(), 1.0), binding = null, isCropped = false)

    private fun findPage(photo: Pixels) = findBookPage(photo, text, TextLean(emptyList(), 1.0), Binding.LEFT, isCropped = false)

    private fun line(y: Int, lean: Double) = TextLine(
        List(4) { index -> (y + lean * index * 40).toInt().let { Word("word", Box(120 + index * 40, it - 5, 150 + index * 40, it + 5)) } }, y, 10,
    )

    private fun photo(color: (x: Int, y: Int) -> Int) = Pixels(WIDTH, HEIGHT, IntArray(WIDTH * HEIGHT) { color(it % WIDTH, it / WIDTH) })

    private fun assertCorners(page: PageCorners, vararg corners: Pair<Int, Int>) =
        corners.zip(page.corners).forEach { (expected, actual) ->
            assertEquals(0.0, actual.distanceTo(Corner(expected.first.toDouble(), expected.second.toDouble())), 6.0, "$expected is $actual")
        }
}
