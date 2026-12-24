package io.hildebrandt.slopscanner.recognition

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private const val ROWS = 10
private const val LINE_HEIGHT = 20
private const val LETTER_WIDTH = 10
private const val RIGHT_COLUMN = 280

class PageColumnsTest {
    @Test
    fun `columns are read one after the other and the title comes first`() {
        val title = line("a title above both of the columns", x = 120, row = -2)
        val rows = List(ROWS) { listOf(left(it), right(it)) }

        val sorted = sortColumns(listOf(listOf(title)) + rows).orEmpty()

        assertEquals(listOf(title.text) + texts(::left) + texts(::right), sorted.flatten().map { it.text })
        assertEquals(listOf(0, 1, 2), sorted.flatten().map { it.column }.distinct())
    }

    @Test
    fun `lines that were joined across the gap are cut`() {
        val rows = List(ROWS) { listOf(left(it), right(it)) }
        val joined = TextLine(left(ROWS).words + right(ROWS).words, left(ROWS).centerY, LINE_HEIGHT)

        val sorted = sortColumns(rows + listOf(listOf(joined))).orEmpty()

        assertEquals(texts(::left, ROWS + 1) + texts(::right, ROWS + 1), sorted.flatten().map { it.text })
    }

    @Test
    fun `text that reaches from side to side has no columns`() {
        val blocks = listOf(List(2 * ROWS) { line("every line of this text reaches from side to side", x = it % 3, row = it) })
        assertNull(sortColumns(blocks))
    }

    @Test
    fun `the cells of a table are no columns`() {
        val blocks = List(2 * ROWS) { listOf(line("an item with a long name", x = 0, row = it), line("12,50", x = RIGHT_COLUMN, row = it)) }
        assertNull(sortColumns(blocks))
    }

    private fun left(row: Int) = line("left column has row ${'a' + row}", x = 0, row)

    private fun right(row: Int) = line("right column has row ${'a' + row}", x = RIGHT_COLUMN, row)

    private fun texts(line: (Int) -> TextLine, rows: Int = ROWS) = List(rows) { line(it).text }

    private fun line(text: String, x: Int, row: Int): TextLine {
        val centerY = 100 + row * 2 * LINE_HEIGHT
        val words = Regex("""\S+""").findAll(text).map {
            val left = x + it.range.first * LETTER_WIDTH
            Word(it.value, Box(left, centerY - LINE_HEIGHT / 2, left + it.value.length * LETTER_WIDTH, centerY + LINE_HEIGHT / 2))
        }
        return TextLine(words.toList(), centerY, LINE_HEIGHT)
    }
}
