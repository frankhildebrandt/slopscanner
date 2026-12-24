package io.hildebrandt.slopscanner.document

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DocumentTitleTest {
    @Test
    fun `the title is the first heading without markup`() =
        assertEquals("Einkauf am Montag", documentTitle("Köln\n\n## Einkauf **am** Montag\n\nMilch", DocumentKind.OTHER))

    @Test
    fun `without a heading the title is the first line`() = assertEquals("Milch", documentTitle("\nMilch\nBrot", DocumentKind.OTHER))

    @Test
    fun `a table is read like text`() = assertEquals("Mehl 200 g", documentTitle("|Mehl|200 g|\n|---|---|\n|Salz|5 g|", DocumentKind.OTHER))

    @Test
    fun `an empty document has no title`() = assertNull(documentTitle("\n \n", DocumentKind.OTHER))

    @Test
    fun `only a receipt is named after its date and issuer`() {
        val text = "Hotel Adler\n\n# Übernachtung\n\n14.03.2026"
        assertEquals("2026-03-14 Hotel Adler", documentTitle(text, DocumentKind.RECEIPT))
        assertEquals("Übernachtung", documentTitle(text, DocumentKind.LETTER))
    }

    @Test
    fun `file names are valid on every system`() = assertEquals("Rechnung 2026 118", fileNameOf("Rechnung 2026/118 …"))
}
