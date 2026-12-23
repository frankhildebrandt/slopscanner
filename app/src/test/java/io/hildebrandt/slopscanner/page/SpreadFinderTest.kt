package io.hildebrandt.slopscanner.page

import io.hildebrandt.slopscanner.recognition.Box
import io.hildebrandt.slopscanner.recognition.TextLine
import io.hildebrandt.slopscanner.recognition.Word
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private const val WIDTH = 1200
private const val HEIGHT = 850
private const val FOLD = 620

class SpreadFinderTest {
    @Test
    fun `the fold is where the shadow is darkest`() =
        assertEquals(FOLD.toDouble(), findFold(photo(shadow = 0.3), columns())!!.toDouble(), 5.0)

    @Test
    fun `the cut never goes through text even if the shadow is darkest there`() {
        val columns = List(15) { 80 + it * 40 }.flatMap { y -> listOf(line(80..560, y), line(600..1120, y)) }
        assertEquals(599, findFold(photo(shadow = 0.3), columns))
    }

    @Test
    fun `without a shadow the page numbers show that it is a book`() {
        assertEquals(600.0, findFold(photo(), columns() + number("42", 200) + number("43", 900))!!.toDouble(), 5.0)
        assertNull(findFold(photo(), columns() + number("43", 200) + number("44", 900)))
        assertNull(findFold(photo(), columns() + number("42", 200) + number("57", 900)))
    }

    @Test
    fun `a sheet with two columns stays in one piece`() = assertNull(findFold(photo(), columns()))

    @Test
    fun `light from one side is no fold`() = assertNull(findFold(photo(gradient = 0.5), columns()))

    @Test
    fun `text across the shadow means that there is no fold`() =
        assertNull(findFold(photo(shadow = 0.3), columns() + List(5) { line(500..750, 100 + it * 40) }))

    @Test
    fun `an upright page is no open book`() =
        assertNull(findFold(Pixels(HEIGHT, WIDTH, IntArray(WIDTH * HEIGHT)), columns()))

    /** Paper that is lit evenly except for a [shadow] around the fold and a [gradient] from left to right. */
    private fun photo(shadow: Double = 0.0, gradient: Double = 0.0) = Pixels(
        WIDTH,
        HEIGHT,
        IntArray(WIDTH * HEIGHT) {
            val x = it % WIDTH
            val light = (1 - shadow * maxOf(0.0, 1 - abs(x - FOLD) / 60.0)) * (1 - gradient * x / WIDTH)
            (220 * light).toInt().let { level -> opaqueColor(level, level, level) }
        },
    )

    private fun columns() = List(15) { 80 + it * 40 }.flatMap { y -> listOf(line(80..540, y), line(660..1120, y)) }

    private fun line(x: IntRange, y: Int) =
        TextLine(x.step(70).map { Word("wort", Box(it, y - 10, minOf(it + 60, x.last), y + 10)) }, y, 20)

    private fun number(text: String, x: Int) = TextLine(listOf(Word(text, Box(x, 790, x + 30, 810))), 800, 20)
}
