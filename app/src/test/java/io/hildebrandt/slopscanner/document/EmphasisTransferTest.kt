package io.hildebrandt.slopscanner.document

import io.hildebrandt.slopscanner.recognition.Box
import io.hildebrandt.slopscanner.recognition.Emphasis
import io.hildebrandt.slopscanner.recognition.Word
import org.junit.Assert.assertEquals
import org.junit.Test

class EmphasisTransferTest {
    private val photo = listOf(
        word("Rechnung", bold = true), word("wir"), word("berechnen"), word("insgesamt", bold = true),
        word("482,3o", bold = true), word("innerhalb", italic = true), word("von", italic = true), word("Tagen"),
    )

    @Test
    fun `emphasis is added to the matching words but not to headings`() = assertEquals(
        "# Rechnung\n\nwir berechnen **insgesamt 482,30** *innerhalb von* Tagen",
        transferEmphasis("# Rechnung\n\nwir berechnen insgesamt 482,30 innerhalb von Tagen", photo),
    )

    @Test
    fun `text without emphasis stays exactly as it is`() =
        assertEquals("Das [?] Museum\n", transferEmphasis("Das [?] Museum\n", photo))

    private fun word(text: String, bold: Boolean = false, italic: Boolean = false) =
        Word(text, Box(0, 0, 1, 1), Emphasis(bold, italic))
}
