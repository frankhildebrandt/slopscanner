package io.hildebrandt.slopscanner.document

import io.hildebrandt.slopscanner.recognition.Box
import io.hildebrandt.slopscanner.recognition.Word
import kotlin.test.Test
import kotlin.test.assertEquals

class DoubtsTest {
    private val bill = "# Hotel\n\n|Kurtaxe|36,00 €|\n|---|---|\n|Gesamt|1.816,00 €|"

    @Test
    fun `a word is in doubt if it was in the photo`() {
        val photo = listOf("Hotel", "Kurtaxe", "36,00", "€", "Gesamt", "1.816,00", "€").map { word(it, isSure = it != "1.816,00") }
        assertEquals(setOf(5), findDoubts(bill, photo))
    }

    @Test
    fun `half of a word that was hyphenated puts all of it in doubt`() =
        assertEquals(setOf(1), findDoubts("zum Beispiel", listOf(word("zum"), word("Bei-"), word("spiel", isSure = false))))

    @Test
    fun `a punctuation mark is never in doubt`() =
        assertEquals(emptySet(), findDoubts("Hotel · Adler", listOf(word("Hotel"), word("·", isSure = false), word("Adler"))))

    @Test
    fun `a changed word is not in doubt any more`() =
        assertEquals(emptyMap(), remainingDoubts(bill, bill.replace("1.816", "1.876"), setOf(5)))

    @Test
    fun `a doubt moves with its word`() =
        assertEquals(mapOf(7 to 5), remainingDoubts(bill, "Eine Rechnung\n\n$bill", setOf(5)))

    @Test
    fun `a doubt is gone with its word`() = assertEquals(emptyMap(), remainingDoubts(bill, "# Hotel", setOf(5)))

    private fun word(text: String, isSure: Boolean = true) = Word(text, Box(0, 0, 10, 10), isSure = isSure)
}
