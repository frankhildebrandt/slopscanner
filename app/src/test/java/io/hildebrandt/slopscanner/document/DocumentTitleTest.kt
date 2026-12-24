package io.hildebrandt.slopscanner.document

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DocumentTitleTest {
    @Test
    fun `the title is the first heading without markup`() =
        assertEquals("Einkauf am Montag", documentTitle("Köln\n\n## Einkauf **am** Montag\n\nMilch"))

    @Test
    fun `without a heading the title is the first line`() = assertEquals("Milch", documentTitle("\nMilch\nBrot"))

    @Test
    fun `a table is read like text`() = assertEquals("Mehl 200 g", documentTitle("|Mehl|200 g|\n|---|---|\n|Salz|5 g|"))

    @Test
    fun `an empty document has no title`() = assertNull(documentTitle("\n \n"))

    @Test
    fun `file names are valid on every system`() = assertEquals("Rechnung 2026 118", fileNameOf("Rechnung 2026/118 …"))
}
