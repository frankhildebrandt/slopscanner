package io.hildebrandt.slopscanner.recognition

import org.junit.Assert.assertEquals
import org.junit.Test

private const val HEIGHT = 20

/** The order in which the blocks are given is the one ML Kit has found them in. */
class ReadingOrderTest {
    @Test
    fun `text above a table comes before it, whatever has been found first`() = assertOrder(
        listOf("Rechnung", "Datum", "03.03.", "04.03.", "Betrag", "124,00", "31,00", "vielen Dank", "Seite 1"),
        listOf("Rechnung", "vielen Dank", "Datum", "Betrag", "03.03.", "124,00", "04.03.", "31,00", "Seite 1"),
        block(0, 0, "Rechnung"),
        block(0, 100, "Datum", "03.03.", "04.03."),
        block(600, 100, "Betrag", "124,00", "31,00"),
        block(0, 50, "vielen Dank"),
        block(600, 300, "Seite 1"),
    )

    @Test
    fun `an address is not torn apart by the dates next to it`() = assertOrder(
        listOf("Rechnungsdatum", "Anreise", "Abreise", "Herrn", "Jonas Weber", "50668 Köln", "14.03.2026", "03.03.2026", "14.03.2026"),
        listOf("Herrn", "Jonas Weber", "50668 Köln", "Rechnungsdatum", "14.03.2026", "Anreise", "03.03.2026", "Abreise", "14.03.2026"),
        block(600, 15, "Rechnungsdatum", "Anreise", "Abreise"),
        block(0, 0, "Herrn", "Jonas Weber"),
        block(0, 64, "50668 Köln"),
        block(900, 15, "14.03.2026", "03.03.2026", "14.03.2026"),
    )

    @Test
    fun `lines that touch are still below each other`() = assertOrder(
        listOf("second", "first"),
        listOf("first", "second"),
        listOf(line("second", 0, 16)),
        listOf(line("first", 40, 0)),
    )

    @Test
    fun `an empty page stays empty`() = assertEquals(emptyList<Any>(), emptyList<List<TextLine>>().sortRows())

    private fun assertOrder(before: List<String>, after: List<String>, vararg blocks: List<TextLine>) {
        assertEquals(before, blocks.toList().texts())
        assertEquals(after, blocks.toList().sortRows().texts())
    }

    private fun List<List<TextLine>>.texts() = flatten().map { it.text }

    private fun block(x: Int, y: Int, vararg lines: String) = lines.mapIndexed { row, text -> line(text, x, y + row * 32) }

    private fun line(text: String, x: Int, y: Int) =
        TextLine(listOf(Word(text, Box(x, y - HEIGHT / 2, x + text.length * 12, y + HEIGHT / 2))), y, HEIGHT)
}
