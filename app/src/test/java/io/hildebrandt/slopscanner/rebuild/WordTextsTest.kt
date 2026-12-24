package io.hildebrandt.slopscanner.rebuild

import io.hildebrandt.slopscanner.recognition.Box
import io.hildebrandt.slopscanner.recognition.PageReading
import io.hildebrandt.slopscanner.recognition.TextLine
import io.hildebrandt.slopscanner.recognition.Word
import org.junit.Assert.assertEquals
import org.junit.Test

class WordTextsTest {
    @Test
    fun `corrections replace what was recognized`() =
        assertEquals(listOf("Als", "Gregor", "Samsa"), texts("Als **Gregor** Samsa", "Als Grego Samsa"))

    @Test
    fun `a word that was joined for the text is split again`() =
        assertEquals(listOf("unruhigen", "Träu-", "men", "erwachte"), texts("unruhigen Träumen erwachte", "unruhigen Träu-", "men erwachte"))

    @Test
    fun `a corrected word is split at the same place`() =
        assertEquals(listOf("aus", "Träu-", "men", "erwachte"), texts("aus Träumen erwachte", "aus Trau-", "men erwachte"))

    @Test
    fun `the page number is not in the text but on the page`() =
        assertEquals(listOf("Samsa", "erwachte", "42"), texts("Samsa erwachte", "Samsa erwachte", "42"))

    private fun texts(markdown: String, vararg lines: String): List<String> {
        val reading = PageReading(Box(0, 0, 1000, 1000), listOf(lines.mapIndexed(::line)), confidence = 1f)
        val texts = textsOfWords(markdown, reading)
        return reading.blocks.flatten().flatMap { it.words }.map(texts::getValue)
    }

    private fun line(index: Int, text: String) = TextLine(
        text.split(' ').mapIndexed { place, word -> Word(word, Box(place * 100, index * 40, place * 100 + 90, index * 40 + 30)) }, index * 40 + 15, 30,
    )
}
