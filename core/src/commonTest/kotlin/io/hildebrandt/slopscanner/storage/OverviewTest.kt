package io.hildebrandt.slopscanner.storage

import io.hildebrandt.slopscanner.document.DocumentKind
import io.hildebrandt.slopscanner.finding.FindingKind
import io.hildebrandt.slopscanner.page.PageStyle
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.Test
import okio.Path.Companion.toPath

class OverviewTest {
    private val letter = scan(3, "Sehr geehrte Frau Adler,\n\nTelefon: 0221 5679739")
    private val receipt = scan(2, "Hotel Adler\n\nTel. 0221/5679739\n\ninfo@hotel-adler.example\n\nSumme 12,50 €")
    private val note = scan(1, "Adler gesehen", SavedCode("https://example.org/adler", "code".toPath()))
    private val overview = listOf(letter, receipt, note).toOverview()

    @Test
    fun `only the newest scans are recent`() {
        val scans = (20 downTo 1).map { scan(it, "Notiz") }
        assertEquals(scans.take(8), scans.toOverview().recent)
    }

    @Test
    fun `kinds are counted in their order and scans without one are left out`() = assertEquals(
        listOf(DocumentKind.RECEIPT to 1, DocumentKind.LETTER to 1),
        overview.kinds.map { it.kind to it.count },
    )

    @Test
    fun `the same number in two spellings is one entry that knows both scans`() =
        assertEquals(listOf(letter, receipt), overview.entriesOf(FindingKind.PHONE).single().scans)

    @Test
    fun `the directory only has what occurs and includes codes`() {
        assertEquals(listOf(FindingKind.PHONE, FindingKind.EMAIL, FindingKind.CODE), overview.directory.map { it.kind })
        assertEquals("https://example.org/adler", overview.entriesOf(FindingKind.CODE).single().finding.link)
    }

    @Test
    fun `a code and a website with the same address are two entries`() {
        val both = scan(1, "https://example.org/adler", SavedCode("https://example.org/adler", "code".toPath()))
        assertEquals(listOf(FindingKind.WEBSITE, FindingKind.CODE), listOf(both).toOverview().directory.map { it.kind })
    }

    @Test
    fun `without scans there is nothing to show`() {
        val empty = emptyList<Scan>().toOverview()
        assertTrue(empty.recent.isEmpty() && empty.kinds.isEmpty() && empty.directory.isEmpty())
    }

    private fun scan(id: Int, text: String, vararg codes: SavedCode) = Scan(
        id.toString(), null, PageStyle(), listOf(ScanPage("page".toPath(), "page".toPath(), null, text, null, codes = codes.toList())),
    )
}
