package io.hildebrandt.slopscanner.recognition

import org.junit.Assert.assertEquals
import org.junit.Test

private const val HEIGHT = 20
private const val PADDING = 12

class PhotoExcerptTest {
    private val invoice = page("Rechnung", "Übernachtung Doppelzimmer", "Frühstück zwei", "Kurtaxe zwei", "Übernachtung Suite")

    @Test
    fun `the excerpt shows the line of the words`() = assertEquals(
        Box(0, 200 - HEIGHT / 2 - PADDING, 210 + PADDING, 200 + HEIGHT / 2 + PADDING),
        find("Rechnung Übernachtung Doppelzimmer Frühstück drei Kurtaxe zwei", 3..4).copy(right = 210 + PADDING),
    )

    @Test
    fun `words from elsewhere on the page do not enlarge it`() {
        val excerpt = find("Rechnung Kurtaxe zwei Übernachtung", 1..3)
        assertEquals(300, (excerpt.top + excerpt.bottom) / 2)
    }

    @Test
    fun `unreadable words are between their neighbours`() {
        val excerpt = find("Rechnung Übernachtung Doppelzimmer xyz Kurtaxe zwei", 3..3)
        assertEquals(100 + HEIGHT / 2 - PADDING to 300 - HEIGHT / 2 + PADDING, excerpt.top to excerpt.bottom)
        assertEquals("full width", 0 to 1000, excerpt.left to excerpt.right)
    }

    @Test
    fun `a paragraph with a single readable word is shown as a whole`() {
        val excerpt = find("Rechnung abc Doppelzimmer def ghi Suite", 1..4)
        assertEquals(0 to 400 - HEIGHT / 2 + PADDING, excerpt.top to excerpt.bottom)
    }

    @Test
    fun `without any readable word it is the whole page`() = assertEquals(invoice.size, find("xyz", 0..0))

    @Test
    fun `every cell has its own excerpt, even if its text was missed`() {
        val (service, count) = findExcerpts("Rechnung Frühstück".split(' '), 1, listOf(1, 0), invoice).map { it.box }
        assertEquals(0 to 9 * 15 + PADDING, service.left to service.right)
        assertEquals(9 * 15 - PADDING to 1000, count.left to count.right)
        assertEquals(service.top to service.bottom, count.top to count.bottom)
    }

    private fun find(transcription: String, range: IntRange) =
        findExcerpts(transcription.split(' '), range.first, listOf(range.count()), invoice).single().box

    /** The lines are 100 pixels apart. */
    private fun page(vararg lines: String) = PageReading(
        Box(0, 0, 1000, 1000),
        lines.mapIndexed { row, text ->
            var x = 0
            val words = text.split(' ').map { word ->
                Word(word, Box(x, row * 100 - HEIGHT / 2, x + word.length * 15, row * 100 + HEIGHT / 2)).also { x = it.box.right + 15 }
            }
            listOf(TextLine(words, row * 100, HEIGHT))
        },
        confidence = 1f,
    )
}
