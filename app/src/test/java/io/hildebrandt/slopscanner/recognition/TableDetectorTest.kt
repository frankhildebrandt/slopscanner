package io.hildebrandt.slopscanner.recognition

import org.junit.Assert.assertEquals
import org.junit.Test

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

    private fun tables(lines: List<TextLine>) = findTables(lines).map { it.rows }

    /** Every cell stands [slope] pixels higher than the one before it. */
    private fun row(cells: List<String>, y: Int, slope: Int = 0) = cells.mapIndexed { column, text ->
        val centerY = y - column * slope
        TextLine(listOf(word(text, column * 300, centerY)), centerY, HEIGHT)
    }

    private fun word(text: String, x: Int, y: Int) = Word(text, Box(x, y - HEIGHT / 2, x + text.length * 12, y + HEIGHT / 2))
}
