package io.hildebrandt.slopscanner.document

import org.junit.Assert.assertEquals
import org.junit.Test

class MarkdownEditingTest {
    @Test
    fun `a marker is added and removed again`() {
        val plain = TextSelection("ein Wort hier", 4, 8)
        val bold = TextSelection("ein **Wort** hier", 6, 10)
        assertEquals(bold, plain.toggleMarker("**"))
        assertEquals(plain, bold.toggleMarker("**"))
    }

    @Test
    fun `without a selection the word at the cursor is marked`() =
        assertEquals(TextSelection("ein **Wort** hier", 6, 10), TextSelection("ein Wort hier", 6, 6).toggleMarker("**"))

    @Test
    fun `a line prefix applies to all selected lines`() {
        val list = TextSelection("- a\n- b\nc", 0, 7)
        assertEquals(list, TextSelection("a\n- b\nc", 0, 4).toggleLinePrefix("- "))
        assertEquals(TextSelection("a\nb\nc", 0, 3), list.toggleLinePrefix("- "))
    }
}
