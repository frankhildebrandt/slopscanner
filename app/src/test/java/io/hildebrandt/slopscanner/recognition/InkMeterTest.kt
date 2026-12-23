package io.hildebrandt.slopscanner.recognition

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private const val COLUMNS = 60
private const val ROWS = 20
private const val PAPER = 230
private const val INK = 20

class InkMeterTest {
    @Test
    fun `the stroke width is measured in pixels`() {
        assertEquals(2.0, strokes(width = 2, slant = 0.0).strokeWidth, 0.1)
        assertEquals(4.0, strokes(width = 4, slant = 0.0).strokeWidth, 0.1)
    }

    @Test
    fun `the slant tells italic from upright text`() {
        assertEquals(0.0, strokes(width = 3, slant = 0.0).slant, 0.06)
        assertEquals(0.25, strokes(width = 3, slant = 0.25).slant, 0.06)
    }

    @Test
    fun `a horizontal bar is as thick as an upright stroke`() {
        val pixels = IntArray(COLUMNS * ROWS) { if (it / COLUMNS in 8..10 && it % COLUMNS in 5..50) INK else PAPER }
        assertEquals(3.0, checkNotNull(measureInk(pixels, COLUMNS)).strokeWidth, 0.3)
    }

    @Test
    fun `an empty area has no ink`() = assertNull(measureInk(IntArray(COLUMNS * ROWS) { PAPER }, COLUMNS))

    /** Draws three parallel strokes that lean to the right. */
    private fun strokes(width: Int, slant: Double): Ink {
        val pixels = IntArray(COLUMNS * ROWS) { PAPER }
        for (row in 0 until ROWS) {
            for (start in listOf(10, 25, 40)) {
                val left = start + ((ROWS / 2.0 - row) * slant).toInt()
                for (column in left until left + width) pixels[row * COLUMNS + column] = INK
            }
        }
        return checkNotNull(measureInk(pixels, COLUMNS))
    }
}
