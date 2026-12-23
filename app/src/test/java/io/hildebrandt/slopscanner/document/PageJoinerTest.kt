package io.hildebrandt.slopscanner.document

import org.junit.Assert.assertEquals
import org.junit.Test

class PageJoinerTest {
    @Test
    fun `a sentence goes on over the page break`() =
        assertEquals("Der Vertrag beginnt am Montag.", joinPages(listOf("Der Vertrag beginnt", "am Montag.")))

    @Test
    fun `finished paragraphs, headings and tables stay separate`() {
        assertEquals("Ende.\n\nam Montag", joinPages(listOf("Ende.", "am Montag")))
        assertEquals("Ende\n\n# Neu", joinPages(listOf("Ende", "# Neu")))
        assertEquals("| a |\n\nam Montag", joinPages(listOf("| a |", "am Montag")))
    }

    @Test
    fun `empty pages leave no gap`() = assertEquals("eins.\n\nzwei.", joinPages(listOf("eins.", "", "zwei.")))

    @Test
    fun `a word split by the page break is joined`() {
        assertEquals("Wenn ich zum Beispiel im", joinPages(listOf("Wenn ich zum Bei-", "spiel im")))
        assertEquals("zwischen Nord-Süd", joinPages(listOf("zwischen Nord-", "Süd")))
    }

    @Test
    fun `a sentence can go on with a noun`() {
        val paragraph = "Mit welcher Kraft er sich auch auf die rechte Seite warf, immer wieder schaukelte er in die"
        assertEquals("$paragraph Rückenlage zurück.", joinPages(listOf(paragraph, "Rückenlage zurück.")))
        assertEquals("Peter Müller\n\nAnlage", joinPages(listOf("Peter Müller", "Anlage")))
        assertEquals("$paragraph\n\n# Kapitel", joinPages(listOf(paragraph, "# Kapitel")))
    }
}
