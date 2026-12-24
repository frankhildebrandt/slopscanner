package io.hildebrandt.slopscanner.recognition

import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.test.Test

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
        assertFalse(endsInHyphen(line(letter), COLUMNS), "nothing")
        assertFalse(endsInHyphen(line(), COLUMNS), "blank")
        assertFalse(endsInHyphen(line(letter, Box(18, 28, 22, 32)), COLUMNS), "full stop")
        assertFalse(endsInHyphen(line(letter, Box(18, 34, 30, 37)), COLUMNS), "underscore")
        assertFalse(endsInHyphen(line(letter, Box(30, 19, 45, 23)), COLUMNS), "dash after a space")
        assertFalse(endsInHyphen(line(letter, Box(20, 14, 32, 32)), COLUMNS), "another letter")
        assertFalse(endsInHyphen(line(letter, Box(20, 19, 60, 23)), COLUMNS), "line that goes on")
    }

    private fun line(vararg marks: Box) = IntArray(COLUMNS * ROWS) { index ->
        val isInk = marks.any { index % COLUMNS in it.left until it.right && index / COLUMNS in it.top until it.bottom }
        if (isInk) INK else PAPER
    }
}
