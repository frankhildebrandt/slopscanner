package io.hildebrandt.slopscanner.document

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TextPageTest {
    @Test
    fun `every page starts with a link to it`() {
        val html = toHtmlPages("Eins.", "[zwei](page:0)")
        assertTrue("""<a class="page" href="page:0" data-place="0:0">Seite 42</a><p data-place="0:0">Eins.</p>""" in html)
        assertTrue("""<a class="page" href="page:1" data-place="1:0">Seite 43</a>""" in html)
        assertEquals("links in the text", 2, html.split("href=\"page:").size - 1)
    }

    @Test
    fun `the link is part of a sentence that runs over the page break`() {
        assertTrue("""zum Bei<a class="turn" href="page:1" data-place="1:0">43</a>spiel im""" in toHtmlPages("zum Bei-", "spiel im"))
        assertTrue("""auf der <a class="turn" href="page:1" data-place="1:0">43</a>rechten""" in toHtmlPages("auf der", "rechten"))
    }

    @Test
    fun `an empty page keeps its link`() =
        assertTrue("""href="page:1" data-place="1:0">Seite 43</a><a class="page" href="page:2" data-place="2:0">Seite 44</a>""" in toHtmlPages("eins", "", "zwei"))

    @Test
    fun `every block knows its place`() {
        val html = toHtmlPages("# Titel\n\n- eins\n- zwei\n\nauf der", "rechten Seite\n\n|a|b|\n|---|---|\n|c|d|")
        for (expected in listOf(
            """<h1 data-place="0:0">Titel""", """<li data-place="0:1">eins""", """<li data-place="0:2">zwei""",
            """<p data-place="0:3">auf der""", """<tr data-place="1:1"><th>a""", """<tr data-place="1:2"><td>c""",
        )) assertTrue(expected, expected in html)
    }

    @Test
    fun `a page on its own has no link but the same places`() {
        val html = renderPage("Eins.\n\nZwei.", index = 4, hint = "Tippe")
        assertTrue("""<p data-place="4:1">Zwei.""" in html)
        assertFalse("page:" in html)
    }

    @Test
    fun `a link in the text can neither run a script nor imitate a place`() {
        val html = renderPage("[a](javascript:alert) [b](block:x) [c](page:x)", 0, "")
        assertFalse(html.contains(Regex("""href="(javascript|block|page):""")))
    }

    @Test
    fun `text cannot add a script`() =
        assertEquals(1, toHtmlPages("<script>alert(1)</script>").split("<script>").size - 1)

    private fun toHtmlPages(vararg pages: String) =
        renderPages(pages.toList(), "Tippe") { PageLabel("Seite ${it + 42}", "${it + 42}") }.replace("\n", "")
}
