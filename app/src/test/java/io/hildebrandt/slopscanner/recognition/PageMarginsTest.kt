package io.hildebrandt.slopscanner.recognition

import org.junit.Assert.assertEquals
import org.junit.Test

private const val LINE_HEIGHT = 20
private const val PITCH = 30

class PageMarginsTest {
    @Test
    fun `numbers and repeated titles of a book are found`() = assertMargins(
        listOf(42 to "", 43 to "Erstes Kapitel", 44 to "Die Verwandlung", 45 to "Erstes Kapitel"),
        page("Die Verwandlung", "eins", "zwei", "drei", "vier", footer = "42"),
        page("Erstes Kapitel", "fünf", "sechs", "sieben", "acht", footer = "43"),
        page("Die Verwandlung", "neun", "zehn", "elf", "zwölf", footer = "- 44 -"),
        page("Erstes Kapitel", "dreizehn", "vierzehn", "fünfzehn", "sechzehn", footer = "45"),
    )

    @Test
    fun `two pages of a book are enough`() = assertMargins(
        listOf(42 to "", 43 to "Erstes Kapitel"),
        page("Die Verwandlung", "eins", "zwei", "drei", "vier", footer = "42"),
        page("Erstes Kapitel", "fünf", "sechs", "sieben", "acht", footer = "43"),
    )

    @Test
    fun `a title next to the page number needs no distance to the text`() {
        val left = page(listOf(line("328", 100), line("Manuel", 100, x = 300), line("eins", 130), line("zwei", 160)))
        val right = page(listOf(line("Appareils", 104), line("329", 100, x = 500), line("drei", 130), line("vier", 160)))
        assertMargins(listOf(328 to "", 329 to "Appareils"), left, right)
    }

    @Test
    fun `a letterhead stays on the first page of an invoice`() = assertMargins(
        listOf(1 to "", 2 to "Hotel Adler", null to "", 4 to "Hotel Adler"),
        page("Hotel Adler", "Zimmer", "Frühstück", "Parkplatz", "Minibar", footer = "Seite 1 von 4"),
        page("Hotel Adler", "Übertrag 120", "Sauna", "Wäsche", "Telefon", footer = "Seite 2 von 4"),
        null,
        page("Hotel Adler", "Summe", "Steuer", "Betrag", "Dank", footer = "Seite 4 von 4"),
    )

    @Test
    fun `a page number can stand next to a footer of many lines`() {
        val footer = List(5) { line("Bank", 880 + it * 25) } + line("Seite 1 von 1", 880, x = 400)
        assertMargins(listOf(1 to ""), page(listOf(line("Hotel", 50), line("Summe", 130)) + footer))
    }

    @Test
    fun `text at the top of an invoice is no title`() = assertMargins(
        listOf(1 to "", 2 to ""),
        page("Autohaus Müller", "Reifen", "Öl", "Filter", "Lampe", footer = "Seite 1 von 2"),
        page("Weitere Leistungen", "Arbeit", "Summe", "Steuer", "Betrag", footer = "Seite 2 von 2"),
    )

    @Test
    fun `amounts are no page numbers`() = assertMargins(
        listOf(null to "", null to ""),
        page("Rechnung", "eins", "zwei", "drei", "vier", footer = "135 €"),
        page("Anlage", "fünf", "sechs", "sieben", "acht", footer = "1."),
    )

    @Test
    fun `a page that was scanned twice keeps its text`() = assertMargins(
        listOf(null to "", null to ""),
        page("Titel", "eins", "zwei", "drei", "vier", footer = "Ende"),
        page("Titel", "eins", "zwei", "drei", "vier", footer = "Ende"),
    )

    /** Expects a number and the removed titles for every page. */
    private fun assertMargins(expected: List<Pair<Int?, String>>, vararg pages: PageReading?) =
        assertEquals(
            expected,
            findMargins(pages.toList()).map { margins ->
                margins.number to margins.lines.filter { it.pageNumber() == null }.joinToString { it.text }
            },
        )

    /** The title and the footer keep some distance to the text. */
    private fun page(title: String, vararg text: String, footer: String): PageReading {
        val lines = listOf(line(title, 50)) + text.mapIndexed { i, it -> line(it, 130 + i * PITCH) } + line(footer, 900)
        return page(lines)
    }

    private fun page(lines: List<TextLine>) = PageReading(Box(0, 0, 700, 1000), lines.map { listOf(it) }, confidence = 1f)

    private fun line(text: String, y: Int, x: Int = 0) = TextLine(
        text.split(' ').mapIndexed { i, word ->
            Word(word, Box(x + i * 100, y - LINE_HEIGHT / 2, x + i * 100 + 90, y + LINE_HEIGHT / 2))
        },
        y,
        LINE_HEIGHT,
    )
}
