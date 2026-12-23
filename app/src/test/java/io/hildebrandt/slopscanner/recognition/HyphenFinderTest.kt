package io.hildebrandt.slopscanner.recognition

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private const val COLUMNS = 60
private const val ROWS = 40
private const val INK = 40
private const val PAPER = 220

class HyphenFinderTest {
    private val letter = Box(0, 8, 15, 32)

    @Test
    fun `a short stroke after the letters is a hyphen`() = assertTrue(endsInHyphen(line(letter, Box(20, 19, 32, 23)), COLUMNS))

    @Test
    fun `other marks are no hyphens`() {
        assertFalse("nothing", endsInHyphen(line(letter), COLUMNS))
        assertFalse("blank", endsInHyphen(line(), COLUMNS))
        assertFalse("full stop", endsInHyphen(line(letter, Box(18, 28, 22, 32)), COLUMNS))
        assertFalse("underscore", endsInHyphen(line(letter, Box(18, 34, 30, 37)), COLUMNS))
        assertFalse("dash after a space", endsInHyphen(line(letter, Box(30, 19, 45, 23)), COLUMNS))
        assertFalse("another letter", endsInHyphen(line(letter, Box(20, 14, 32, 32)), COLUMNS))
        assertFalse("line that goes on", endsInHyphen(line(letter, Box(20, 19, 60, 23)), COLUMNS))
    }

    private fun line(vararg marks: Box) = IntArray(COLUMNS * ROWS) { index ->
        val isInk = marks.any { index % COLUMNS in it.left until it.right && index / COLUMNS in it.top until it.bottom }
        if (isInk) INK else PAPER
    }
}
