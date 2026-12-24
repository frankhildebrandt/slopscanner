package io.hildebrandt.slopscanner.recognition

import kotlin.test.assertEquals
import kotlin.test.Test

class SpanishMarksTest {
    @Test
    fun `exclamations get their first mark back`() =
        assertEquals("¿Quién? ¡Qué alegría! ¡Ven!", restoreSpanishMarks("¿Quién? iQué alegría! iVen!"))

    @Test
    fun `other words stay as they are`() =
        listOf("Mein iPhone klingelt!", "iPhone. Toll!", "in Spanien!").forEach { assertEquals(it, restoreSpanishMarks(it)) }
}
