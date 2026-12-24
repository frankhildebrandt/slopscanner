package io.hildebrandt.slopscanner.rebuild

import io.hildebrandt.slopscanner.recognition.Box
import io.hildebrandt.slopscanner.recognition.PageReading
import io.hildebrandt.slopscanner.recognition.TextLine
import io.hildebrandt.slopscanner.recognition.Word
import kotlin.test.assertEquals
import kotlin.test.Test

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

    @Test
    fun `a deleted line is gone`() = assertEquals(
        listOf("Hotel", "Adler", "", "", "", "Viele", "Grüße"),
        edited("Hotel Adler\n\nViele Grüße", "Hotel Adler\n\nIBAN DE00 1234\n\nViele Grüße", "Hotel Adler", "IBAN DE00 1234", "Viele Grüße"),
    )

    @Test
    fun `only the page number is left if the whole text is deleted`() =
        assertEquals(listOf("", "", "42"), edited("", "Samsa erwachte", "Samsa erwachte", "42"))

    @Test
    fun `a new text is not mixed with the old one`() = assertEquals(
        listOf("Ein", "Mensch", "", "", "", "42"),
        edited("Ein Mensch", "Hotel Adler\n\nIBAN DE00 1234", "Hotel Adler", "IBAN DE00 1234", "42"),
    )

    @Test
    fun `words at the end do not replace the page number`() =
        assertEquals(listOf("Samsa", "erwachte heute", "42"), edited("Samsa erwachte heute", "Samsa erwachte", "Samsa erwachte", "42"))

    @Test
    fun `of similar rows the right one is deleted`() = assertEquals(
        listOf("Frühstück", "31,00", "", "", "Frühstück", "33,00"),
        edited(
            "|Leistung|Betrag|\n|-|-|\n|Frühstück|31,00|\n|Frühstück|33,00|", "|Leistung|Betrag|\n|-|-|\n|Frühstück|31,00|\n|Frühstück|32,00|\n|Frühstück|33,00|",
            "Leistung Betrag", "Frühstück 31,00", "Frühstück 32,00", "Frühstück 33,00",
        ).drop(2),
    )

    @Test
    fun `the number of a list item goes together with it`() =
        assertEquals(listOf("1.", "Mehl", "", "", "3.", "Eier"), edited("1. Mehl\n3. Eier", "1. Mehl\n2. Salz\n3. Eier", "1. Mehl", "2. Salz", "3. Eier"))

    @Test
    fun `what the language model has missed stays until the user deletes something else`() = assertEquals(
        listOf("Stempel", "Hotel", "Adler", "", ""),
        edited("Hotel Adler", "Hotel Adler\n\nIBAN DE00", "Stempel", "Hotl Adler", "IBAN DEOO"),
    )

    private fun texts(markdown: String, vararg lines: String): List<String> = edited(markdown, recognized = markdown, *lines)

    /** The words on a page with these [lines] after its text has been changed from [recognized] to [markdown]. */
    private fun edited(markdown: String, recognized: String, vararg lines: String): List<String> {
        val reading = PageReading(Box(0, 0, 1000, 1000), listOf(lines.mapIndexed(::line)), confidence = 1f)
        val texts = textsOfWords(markdown, recognized, reading)
        return reading.blocks.flatten().flatMap { it.words }.map(texts::getValue)
    }

    private fun line(index: Int, text: String) = TextLine(
        text.split(' ').mapIndexed { place, word -> Word(word, Box(place * 100, index * 40, place * 100 + 90, index * 40 + 30)) }, index * 40 + 15, 30,
    )
}
