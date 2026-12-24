package io.hildebrandt.slopscanner.storage

import io.hildebrandt.slopscanner.document.DocumentKind
import io.hildebrandt.slopscanner.page.PageStyle
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.Test
import okio.Path.Companion.toPath

class ScanSelectionTest {
    private val letter = scan(1, "Sehr geehrte Frau Adler,")
    private val receipt = scan(2, "Hotel Adler\n\nSumme 12,50 €")
    private val note = scan(3, "Adler gesehen")
    private val scans = listOf(letter, receipt, note)

    @Test
    fun `only kinds that occur can be chosen always in the same order`() =
        assertEquals(listOf(DocumentKind.RECEIPT, DocumentKind.LETTER), scans.select(null, "").kinds)

    @Test
    fun `without a kind all scans are shown`() = assertEquals(scans, scans.select(null, "").scans())

    @Test
    fun `the kind and the query both have to fit`() {
        assertEquals(listOf(receipt), scans.select(DocumentKind.RECEIPT, "adler").scans())
        assertEquals(emptyList<Scan>(), scans.select(DocumentKind.RECEIPT, "frau").scans())
    }

    @Test
    fun `a kind whose last scan is gone is ignored`() {
        val selection = scans.select(DocumentKind.RECIPE, "")
        assertNull(selection.kind)
        assertEquals(scans, selection.scans())
    }

    @Test
    fun `the choice of the user counts more than the text`() {
        assertEquals(DocumentKind.OTHER, receipt.copy(chosenKind = DocumentKind.OTHER).kind)
        assertEquals(DocumentKind.RECIPE, note.copy(chosenKind = DocumentKind.RECIPE).kind)
    }

    private fun ScanSelection.scans() = matches.map { it.scan }

    private fun scan(id: Int, text: String) =
        Scan(id.toString(), null, PageStyle(), listOf(ScanPage("page".toPath(), "page".toPath(), null, text, null)))
}
