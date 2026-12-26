package io.hildebrandt.slopscanner.document

import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.Test

class DocumentTitleTest {
    @Test
    fun `the title is the first heading without markup`() =
        assertEquals("Einkauf am Montag", documentTitle("Köln\n\n## Einkauf **am** Montag\n\nMilch", emptySet()))

    @Test
    fun `without a heading the title is the first line`() = assertEquals("Milch", documentTitle("\nMilch\nBrot", emptySet()))

    @Test
    fun `a table is read like text`() = assertEquals("Mehl 200 g", documentTitle("|Mehl|200 g|\n|---|---|\n|Salz|5 g|", emptySet()))

    @Test
    fun `an empty document has no title`() = assertNull(documentTitle("\n \n", emptySet()))

    @Test
    fun `only receipts and invoices are named after their date and issuer`() {
        val text = "Hotel Adler\n\n# Übernachtung\n\n14.03.2026"
        assertEquals("2026-03-14 Hotel Adler", documentTitle(text, setOf(DocumentTag.RECEIPT)))
        assertEquals("2026-03-14 Hotel Adler", documentTitle(text, setOf(DocumentTag.INVOICE, DocumentTag.TRAVEL)))
        assertEquals("Übernachtung", documentTitle(text, setOf(DocumentTag.LETTER)))
    }

    @Test
    fun `a business card is named after its owner`() =
        assertEquals("Jonas Weber", documentTitle("# Adler GmbH\n\nJonas Weber\n\nTel. 0221 5550142", setOf(DocumentTag.BUSINESS_CARD)))

    @Test
    fun `several business cards are named after the first one`() = assertEquals(
        "Julia Brandt", documentTitle("JULIA BRANDT\nj.brandt@adler.example\n\nJonas Weber\njonas.weber@adler.example", setOf(DocumentTag.BUSINESS_CARD)),
    )

    @Test
    fun `file names are valid on every system`() = assertEquals("Rechnung 2026 118", fileNameOf("Rechnung 2026/118 …"))
}
