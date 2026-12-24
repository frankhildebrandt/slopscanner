package io.hildebrandt.slopscanner.recognition

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReadingPositionTest {
    /** Every word is a line of its own, 100 pixels below the previous one. */
    private val photo = PageReading(
        Box(0, 0, 1000, 1000),
        listOf("Mehl", "Zucker", "Butter", "Zimt", "Rosinen", "Vanille").mapIndexed { row, word ->
            listOf(TextLine(listOf(Word(word, Box(0, row * 100, 100, row * 100 + 50))), row * 100 + 25, 50))
        },
        confidence = 1f,
    )

    @Test
    fun `it follows the last words`() = assertPosition(0.25f, "Mehl Zucker Butter Zimt")

    @Test
    fun `a word from further down does not make it jump`() = assertPosition(0.25f, "Mehl Zucker Butter Vanille")

    @Test
    fun `unreadable words leave it where it was`() = assertPosition(0.15f, "Mehl Zucker xyz abc")

    @Test
    fun `it is unknown until a word is found`() = assertNull(findReadingPosition(listOf("xyz"), photo))

    private fun assertPosition(expected: Float, transcription: String) =
        assertEquals(expected, findReadingPosition(transcription.split(' '), photo)!!, 0.001f)
}
