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
        val html = toHtmlPages("Eins.", "[zwei](page:0)")
        assertTrue("""<a class="page" href="page:0">Seite 42</a><p>Eins.</p>""" in html)
        assertTrue("""<a class="page" href="page:1">Seite 43</a>""" in html)
        assertEquals("links in the text", 2, html.split("href=\"page:").size - 1)
    }

    @Test
    fun `the link is part of a sentence that runs over the page break`() {
        assertTrue("""zum Bei<a class="turn" href="page:1">43</a>spiel im""" in toHtmlPages("zum Bei-", "spiel im"))
        assertTrue("""auf der <a class="turn" href="page:1">43</a>rechten""" in toHtmlPages("auf der", "rechten"))
    }

    @Test
    fun `an empty page keeps its link`() =
        assertTrue("""href="page:1">Seite 43</a><a class="page" href="page:2">Seite 44</a>""" in toHtmlPages("eins", "", "zwei"))

    private fun toHtmlPages(vararg pages: String) =
        MarkdownDocument.toHtmlPages(pages.toList()) { PageLabel("Seite ${it + 42}", "${it + 42}") }.replace("\n", "")
}
