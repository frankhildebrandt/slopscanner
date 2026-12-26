package io.hildebrandt.slopscanner.storage

import io.hildebrandt.slopscanner.page.PageStyle
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.Test
import okio.Path.Companion.toPath

class ScanSearchTest {
    private val invoice = scan(1, "# Hotel Adler\n\nHotelrechnung für Zimmer 12", "|Übernachtung|124,00 €|\n|---|---|\n|**Frühstück**|31,00 €|")
    private val recipe = scan(2, "# Apfelkuchen\n\nMehl und Äpfel in eine große Schüssel geben")
    private val scans = listOf(invoice, recipe)

    @Test
    fun `an empty query finds everything`() = assertEquals(scans, scans.search(" ").map { it.scan })

    @Test
    fun `neither case nor accents nor the rest of a word matter`() {
        assertFound(invoice, "RECHNUNG")
        assertFound(invoice, "fruhstuck")
        assertFound(recipe, "grosse schüssel")
    }

    @Test
    fun `all words have to be there but not on the same page`() {
        assertFound(invoice, "adler frühstück")
        assertEquals(emptyList<Scan>(), scans.search("adler mehl").map { it.scan })
    }

    @Test
    fun `the excerpt shows the page and the words around the first hit without markup`() {
        val excerpt = scans.search("frühstück").single().excerpt!!
        assertEquals(1, excerpt.index)
        assertEquals("Übernachtung 124,00 € Frühstück 31,00 €", excerpt.words.joinToString(" "))
        assertEquals(setOf(3), excerpt.hits)
    }

    @Test
    fun `search and excerpt see the same words across formatting and table boundaries`() {
        val document = scan(3, "|Rech**nung**|Ma`ß`e|\n|:---|---:|\n|12|14|").copy(name = "Beleg")
        val excerpt = listOf(document).search("rechnung masse").single().excerpt!!
        assertEquals(listOf("Rechnung", "Maße", "12", "14"), excerpt.words)
        assertEquals(setOf(0, 1), excerpt.hits)
        for (markup in listOf("**", "---", "|")) assertEquals(emptyList(), listOf(document).search(markup))
    }

    @Test
    fun `editing a page replaces the text used for a previous search`() {
        val before = scan(3, "Rech**nung**").copy(name = "Beleg")
        assertEquals(1, listOf(before).search("rechnung").size)
        val after = before.copy(pages = listOf(before.pages.single().copy(markdown = "Quit**tung**")))
        assertEquals(emptyList(), listOf(after).search("rechnung"))
        assertEquals(listOf("Quittung"), listOf(after).search("quittung").single().excerpt?.words)
    }

    @Test
    fun `a title that is not in the text has no excerpt`() =
        assertNull(listOf(recipe.copy(name = "Omas Bester")).search("omas").single().excerpt)

    private fun assertFound(expected: Scan, query: String) = assertEquals(listOf(expected), scans.search(query).map { it.scan }, query)

    private fun scan(id: Int, vararg pages: String) =
        Scan(id.toString(), null, PageStyle(), pages.map { ScanPage("page".toPath(), "page".toPath(), null, it, null) })
}
