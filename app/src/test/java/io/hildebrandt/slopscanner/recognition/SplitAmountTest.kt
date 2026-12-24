package io.hildebrandt.slopscanner.recognition

import org.junit.Assert.assertEquals
import org.junit.Test

class SplitAmountTest {
    @Test
    fun `an amount that was torn apart is joined`() {
        assertEquals("Vollkornbrot 4,80 B", join("Vollkornbrot 4, 80 B", gap = 8))
        assertEquals("Karte -1.022,88", join("Karte -1.022, 88", gap = 8))
    }

    @Test
    fun `lists of numbers stay as they are`() {
        assertEquals("Seite 12, 20 und 30", join("Seite 12, 20 und 30", gap = 8))
        assertEquals("Seite 12, 20", join("Seite 12, 20", gap = 14))
    }

    /** Every letter is ten pixels wide. */
    private fun join(line: String, gap: Int): String {
        var x = 0
        val words = line.split(' ').map { text ->
            Word(text, Box(x, 0, x + text.length * 10, 20)).also { x = it.box.right + gap }
        }
        return words.joinAmount().joinToString(" ") { it.text }
    }
}
