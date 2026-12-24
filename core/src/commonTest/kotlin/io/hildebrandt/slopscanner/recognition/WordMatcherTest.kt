package io.hildebrandt.slopscanner.recognition

import kotlin.test.assertEquals
import kotlin.test.Test

class WordMatcherTest {
    @Test
    fun `misread characters and punctuation do not matter`() =
        assertMatches(listOf(0, 1, 2), "März 2026, Müller", "März 2o26 Müler")

    @Test
    fun `a table read by column is found by row`() =
        assertMatches(listOf(0, 2, 1, 3), "Position Betrag Handscanner Lieferung", "Position Handscanner Betrag Lieferung")

    @Test
    fun `repeated words are matched in order`() =
        assertMatches(listOf(0, 1, 2, 3), "der Hund der Katze", "der Hund der Katze")

    @Test
    fun `unknown words have no match`() =
        assertMatches(listOf(null, 1), "Maultrommeln Museum", "hutrmmla Museum")

    @Test
    fun `an edited text keeps its order`() =
        assertEquals(listOf(0, 4, null, 5), alignWords("Rechnung vom neuen Betrag".split(" "), "Rechnung Betrag über Ihre vom Betrag".split(" ")))

    private fun assertMatches(expected: List<Int?>, transcription: String, photo: String) =
        assertEquals(expected, matchWords(transcription.split(" "), photo.split(" ")))
}
