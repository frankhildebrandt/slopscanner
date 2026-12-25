package io.hildebrandt.slopscanner.document

import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.test.Test

class TextPageTest {
    @Test
    fun `every page starts with links to look at it and to edit it`() {
        val html = toHtmlPages("Eins.", "[zwei](page:0)")
        assertTrue("""${heading(0)}<p data-place="0:0">Eins.</p>""" in html)
        assertTrue(heading(1) in html)
        assertEquals(2, html.split("href=\"page:").size - 1, "links in the text")
    }

    @Test
    fun `the link is part of a sentence that runs over the page break`() {
        assertTrue("""zum Bei<a class="turn" id="page1" href="page:1" data-place="1:0">43</a>spiel im""" in toHtmlPages("zum Bei-", "spiel im"))
        assertTrue("""auf der <a class="turn" id="page1" href="page:1" data-place="1:0">43</a>rechten""" in toHtmlPages("auf der", "rechten"))
    }

    @Test
    fun `an empty page keeps its links`() = assertTrue(heading(1) + heading(2) in toHtmlPages("eins", "", "zwei"))

    @Test
    fun `every block knows its place`() {
        val html = toHtmlPages("# Titel\n\n- eins\n- zwei\n\nauf der", "rechten Seite\n\n|a|b|\n|---|---|\n|c|d|")
        for (expected in listOf(
            """<h1 data-place="0:0">Titel""", """<li data-place="0:1">eins""", """<li data-place="0:2">zwei""",
            """<p data-place="0:3">auf der""", """<tr data-place="1:1"><th>a""", """<tr data-place="1:2"><td>c""",
        )) assertTrue(expected in html, expected)
    }

    @Test
    fun `a link in the text can neither run a script nor imitate a place`() {
        val html = toHtmlPages("[a](javascript:alert) [b](block:x) [c](page:x) [d](edit:x)")
        assertFalse(html.contains(Regex("""href="(javascript:|block:|page:x|edit:x)""")))
    }

    @Test
    fun `every page can be scrolled to even in the middle of a sentence`() {
        val html = toHtmlPages("eins.", "auf der", "rechten")
        for (page in 0..2) assertTrue(scrollToPage(page).substringAfter("('").substringBefore("')").let { """id="$it"""" in html })
    }

    @Test
    fun `words in doubt are marked on their page`() {
        val html = renderPages(listOf("eins **zwei** zum Bei-", "spiel drei\n\nvier"), "", { page, word -> (page to word) in setOf(0 to 1, 1 to 0, 1 to 2) }) {
            PageLabel("", "", "", "$it")
        }
        for (expected in listOf("eins <strong><mark>zwei</mark></strong> zum Bei<a", "</a><mark>spiel</mark> drei", "><mark>vier</mark></p>"))
            assertTrue(expected in html, expected)
    }

    @Test
    fun `text cannot add a script`() =
        assertEquals(1, toHtmlPages("<script>alert(1)</script>").split("<script>").size - 1)

    private fun heading(page: Int) =
        """<p class="page" id="page$page"><span>Seite ${page + 42}</span><a href="page:$page">Original</a><a href="edit:$page">Bearbeiten</a></p>"""

    private fun toHtmlPages(vararg pages: String) =
        renderPages(pages.toList(), "Tippe") { PageLabel("Seite ${it + 42}", "Original", "Bearbeiten", "${it + 42}") }.replace("\n", "")
}
