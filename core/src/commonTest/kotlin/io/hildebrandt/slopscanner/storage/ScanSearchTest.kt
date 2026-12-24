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
    fun `a title that is not in the text has no excerpt`() =
        assertNull(listOf(recipe.copy(name = "Omas Bester")).search("omas").single().excerpt)

    private fun assertFound(expected: Scan, query: String) = assertEquals(listOf(expected), scans.search(query).map { it.scan }, query)

    private fun scan(id: Int, vararg pages: String) =
        Scan(id.toString(), null, PageStyle(), pages.map { ScanPage("page".toPath(), "page".toPath(), null, it, null) })
}
