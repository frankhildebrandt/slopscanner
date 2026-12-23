package io.hildebrandt.slopscanner.document

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkdownDocumentTest {
    @Test
    fun `line breaks are kept`() =
        assertTrue("Hauptstraße 12<br>50667 Köln" in MarkdownDocument.toHtmlPage("Hauptstraße 12\n50667 Köln"))

    @Test
    fun `raw HTML is shown as text`() =
        assertFalse("<script>" in MarkdownDocument.toHtmlPage("<script>alert(1)</script>"))

    @Test
    fun `every page starts with a link to it`() {
        val html = MarkdownDocument.toHtmlPages(listOf("eins", "[zwei](page:0)")) { "Seite ${it + 1}" }
        assertTrue("""href="page:0">Seite 1</a><p>eins</p>""" in html)
        assertTrue("""href="page:1">Seite 2</a><p>""" in html)
        assertEquals("links in the text", 2, html.split("href=\"page:").size - 1)
    }
}
