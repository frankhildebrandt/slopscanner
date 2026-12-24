package io.hildebrandt.slopscanner.recognition

import kotlin.test.assertEquals
import kotlin.test.Test

private const val HEIGHT = 20

class TableDetectorTest {
    private val nights = listOf(listOf("03.03.", "Zimmer", "124,00"), listOf("03.03.", "Frühstück", "31,00"), listOf("04.03.", "Zimmer", "124,00"))

    @Test
    fun `the rows of a tilted table stay together`() =
        assertEquals(listOf(nights), tables(nights.flatMapIndexed { row, cells -> row(cells, y = row * 32, slope = 8) }))

    @Test
    fun `a footer below a gap is not part of the table`() {
        val footer = row(listOf("Hotel Adler", "Sparkasse", "Seite 1"), y = 700)
        assertEquals(listOf(nights), tables(nights.flatMapIndexed { row, cells -> row(cells, y = row * 32) } + footer))
    }

    @Test
    fun `the wide spaces of typewriter letters do not make a table`() {
        val address = List(3) { y -> TextLine(listOf(word("Tel.", 0, y * 32), word("0221", 72, y * 32), word("5550", 144, y * 32)), y * 32, HEIGHT) }
        assertEquals(emptyList<Any>(), tables(address))
    }

    @Test
    fun `text beside a table does not cut it`() {
        val address = TextLine(listOf(word("50668 Köln", -400, 16)), 16, HEIGHT)
        assertEquals(listOf(nights), tables(nights.flatMapIndexed { row, cells -> row(cells, y = row * 32) } + address))
    }

    @Test
    fun `a line of an address that is as high as a row is no cell of it`() {
        val address = List(3) { line -> (line * 20 - 28).let { y -> TextLine(listOf(word("Allee 7", -400, y)), y, HEIGHT) } }
        assertEquals(listOf(nights), tables(nights.flatMapIndexed { row, cells -> row(cells, y = row * 32) } + address))
    }

    @Test
    fun `a title keeps its place in a table below a text although the first row leaves its column empty`() {
        val address = TextLine(listOf(word("Allee 7", 0, -80)), -80, HEIGHT)
        val table = listOf(listOf("Datum", "Leistung", "Menge"), listOf("", "Übertrag", "870,40"), listOf("08.03.", "Frühstück", "2"))
        val cells = table.flatMapIndexed { row, cells -> row(cells, y = row * 32).filter { it.text.isNotEmpty() } }
        assertEquals(listOf(table), tables(cells + address))
    }

    @Test
    fun `one cell of a row may be a long description`() {
        val items = List(2) { listOf("0$it.03.", "Übernachtung im Doppelzimmer mit Frühstück", "1", "124,00") }
        assertEquals(listOf(items), tables(items.flatMapIndexed { row, cells -> row(cells, y = row * 32, width = 600) }))
    }

    private fun tables(lines: List<TextLine>) = findTables(lines).map { it.rows }

    /** Every cell stands [slope] pixels higher than the one before it. */
    private fun row(cells: List<String>, y: Int, slope: Int = 0, width: Int = 300) = cells.mapIndexed { column, text ->
        val centerY = y - column * slope
        TextLine(listOf(word(text, column * width, centerY)), centerY, HEIGHT)
    }

    private fun word(text: String, x: Int, y: Int) = Word(text, Box(x, y - HEIGHT / 2, x + text.length * 12, y + HEIGHT / 2))
}
