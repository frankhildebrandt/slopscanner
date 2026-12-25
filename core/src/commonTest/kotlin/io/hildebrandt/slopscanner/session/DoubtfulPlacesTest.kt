package io.hildebrandt.slopscanner.session

import io.hildebrandt.slopscanner.document.BlockPlace
import io.hildebrandt.slopscanner.recognition.Box
import io.hildebrandt.slopscanner.recognition.PageReading
import io.hildebrandt.slopscanner.recognition.TextLine
import io.hildebrandt.slopscanner.recognition.Word
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import okio.Path.Companion.toPath

class DoubtfulPlacesTest {
    private val page = DocumentPage("1".toPath(), "1".toPath(), null, "Hotel Adler\n\nGesamt 1.816,00 €\n\nfür ihren Besuch", doubts = setOf(3, 6))

    @Test
    fun `every block in doubt is looked at one after another`() {
        val state = DocumentState(pages = listOf(page, page.copy(doubts = setOf(0))))
        assertEquals(listOf(BlockPlace(0, 1), BlockPlace(0, 2), BlockPlace(1, 0)), state.doubtfulPlaces)
        assertEquals(BlockPlace(1, 0), state.nextDoubtfulPlace(BlockPlace(0, 2)))
        assertEquals(null, state.nextDoubtfulPlace(BlockPlace(1, 0)))
    }

    @Test
    fun `a block that has been checked leaves the other doubts`() {
        val comparison = checkNotNull(compare(page, 1, reading("Hotel", "Adler", "Gesamt", "1.816,00", "€", "für", "ihren", "Besuch")))
        assertEquals(listOf("1.816,00"), comparison.doubtfulWords)
        assertEquals(setOf(6), comparison.otherDoubts)
    }

    @Test
    fun `with too many doubts the whole page is uncertain`() {
        assertFalse(reading("eins", "zwei", "drei", "vier?").isUncertain)
        assertTrue(reading("eins", "zwei", "drei?", "vier?").isUncertain)
    }

    private fun reading(vararg words: String): PageReading {
        val line = words.mapIndexed { index, text -> Word(text, Box(index * 50, 0, index * 50 + 40, 20), isSure = !text.endsWith("?")) }
        return PageReading(Box(0, 0, 500, 700), listOf(listOf(TextLine(line, 10, 20))), confidence = 1f)
    }
}
