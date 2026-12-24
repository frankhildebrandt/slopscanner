package io.hildebrandt.slopscanner.page

import io.hildebrandt.slopscanner.recognition.Box
import io.hildebrandt.slopscanner.recognition.TextLine
import io.hildebrandt.slopscanner.recognition.Word
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TextColumnsTest {
    @Test
    fun `lines that begin and end below each other form columns`() =
        assertEquals(listOf(20, 20), findColumns(lines(), distance = 10.0).map { it.size })

    @Test
    fun `a leaning column is not mixed up with its indented lines`() {
        val lines = lines(lean = 0.04) { if (it % 4 == 0) 18 else 0 }
        assertEquals(listOf(5, 15, 20), findColumns(lines, distance = 10.0).map { it.size }.sorted())
    }

    @Test
    fun `ragged text has only one straight side`() {
        val columns = findColumns(lines { 0 }.mapIndexed { index, line -> line.endingAt(400 + index * 37 % 200) }, distance = 10.0)
        assertTrue(columns.any { column -> column.size == 20 && column.all { it.across == 100.0 } })
        assertEquals(1, columns.size)
    }

    private fun lines(lean: Double = 0.0, indent: (Int) -> Int = { 0 }) = List(20) { index ->
        val shift = (lean * index * 40).toInt()
        line(100 + shift + indent(index), 600 + shift, index * 40)
    }

    private fun TextLine.endingAt(right: Int) = line(left, right, centerY)

    private fun line(left: Int, right: Int, y: Int) = TextLine(listOf(Word("words", Box(left, y - 10, right, y + 10))), y, 20)
}
