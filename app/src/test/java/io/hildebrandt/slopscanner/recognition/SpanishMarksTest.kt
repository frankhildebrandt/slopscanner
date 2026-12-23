package io.hildebrandt.slopscanner.recognition

import org.junit.Assert.assertEquals
import org.junit.Test

class SpanishMarksTest {
    @Test
    fun `exclamations get their first mark back`() =
        assertEquals("¿Quién? ¡Qué alegría! ¡Ven!", restoreSpanishMarks("¿Quién? iQué alegría! iVen!"))

    @Test
    fun `other words stay as they are`() =
        listOf("Mein iPhone klingelt!", "iPhone. Toll!", "in Spanien!").forEach { assertEquals(it, restoreSpanishMarks(it)) }
}
