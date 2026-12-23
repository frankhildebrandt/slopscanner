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
}
