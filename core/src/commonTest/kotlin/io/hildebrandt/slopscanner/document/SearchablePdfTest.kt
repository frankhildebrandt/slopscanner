package io.hildebrandt.slopscanner.document

import io.hildebrandt.slopscanner.page.PageFormat
import io.hildebrandt.slopscanner.page.Sheet
import io.hildebrandt.slopscanner.recognition.Box
import io.hildebrandt.slopscanner.recognition.Word
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.Test

class SearchablePdfTest {
    private val page = Box(0, 0, 100, 200)

    @Test
    fun `corrected words take the place of the misread ones`() {
        val photo = listOf(word("Das", 0), word("hutrmmla", 20), word("Museum", 40))
        val placed = placeText(listOf("Das", "Maultrommel", "Museum"), photo, page)
        assertEquals(listOf("Das" to 0, "Maultrommel" to 20, "Museum" to 40), placed.map { it.text to it.box.left })
    }

    @Test
    fun `no text is lost if nothing was found in the photo`() =
        assertEquals(listOf(PlacedText("nur Handschrift", page)), placeText(listOf("nur", "Handschrift"), emptyList(), page))

    @Test
    fun `the object table points to every object`() {
        val pdf = SearchablePdf(listOf(page("Grüße €"), page("Seite zwei"))).write()
        val text = pdf.toLatin1()
        val offsets = Regex("""(\d{10}) 00000 n""").findAll(text).map { it.groupValues[1].toInt() }.toList()
        assertEquals(10, offsets.size)
        offsets.forEachIndexed { index, offset -> assertTrue(text.startsWith("${index + 1} 0 obj", offset)) }
    }

    @Test
    fun `the page has the size of its format`() {
        val sheet = Sheet.of(PageFormat.A5, 100, 140)
        val pdf = SearchablePdf(listOf(PdfPage(JpegPhoto(byteArrayOf(1), 100, 140), sheet, emptyList()))).write()
        assertTrue("/MediaBox [0 0 419.53 595.28]" in pdf.toLatin1())
    }

    private fun ByteArray.toLatin1() = map { (it.toInt() and 0xFF).toChar() }.toCharArray().concatToString()

    private fun page(text: String) =
        PdfPage(JpegPhoto(byteArrayOf(1, 2, 3), 100, 200), Sheet.of(null, 100, 200), listOf(PlacedText(text, Box(0, 0, 50, 10))))

    private fun word(text: String, left: Int) = Word(text, Box(left, 0, left + 15, 10))
}
