package io.hildebrandt.slopscanner.storage

import io.hildebrandt.slopscanner.document.DocumentTag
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
    fun `only tags that occur can be chosen always in the same order`() =
        assertEquals(listOf(DocumentTag.RECEIPT, DocumentTag.LETTER, DocumentTag.TRAVEL), scans.select(null, "").tags)

    @Test
    fun `without a tag all scans are shown`() = assertEquals(scans, scans.select(null, "").scans())

    @Test
    fun `a scan is found by each of its tags`() {
        assertEquals(listOf(receipt), scans.select(DocumentTag.RECEIPT, "").scans())
        assertEquals(listOf(receipt), scans.select(DocumentTag.TRAVEL, "").scans())
    }

    @Test
    fun `the tag and the query both have to fit`() {
        assertEquals(listOf(receipt), scans.select(DocumentTag.RECEIPT, "adler").scans())
        assertEquals(emptyList<Scan>(), scans.select(DocumentTag.RECEIPT, "frau").scans())
    }

    @Test
    fun `a tag whose last scan is gone is ignored`() {
        val selection = scans.select(DocumentTag.RECIPE, "")
        assertNull(selection.tag)
        assertEquals(scans, selection.scans())
    }

    @Test
    fun `the choice of the user counts more than the text`() {
        assertEquals(emptySet(), receipt.copy(chosenTags = emptySet()).tags)
        assertEquals(setOf(DocumentTag.RECIPE), note.copy(chosenTags = setOf(DocumentTag.RECIPE)).tags)
    }

    private fun ScanSelection.scans() = matches.map { it.scan }

    private fun scan(id: Int, text: String) =
        Scan(id.toString(), null, PageStyle(), listOf(ScanPage("page".toPath(), "page".toPath(), null, text, null)))
}
