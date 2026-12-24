package io.hildebrandt.slopscanner.recognition

import org.junit.Assert.assertEquals
import org.junit.Test

/** The measurements are taken from a blurred and tilted photo of a letter. */
class EmphasisDetectorTest {
    @Test
    fun `bold and italic words are recognized`() {
        val inks = listOf(
            "berechnen" to Ink(1.03, -0.05), "wir" to Ink(0.84, 0.20), "insgesamt" to Ink(1.23, 0.0),
            "482,30" to Ink(1.17, -0.05), "Es" to Ink(0.99, 0.0), "Betrag" to Ink(1.15, 0.0),
            "innerhalb" to Ink(0.90, 0.20), "von" to Ink(0.87, 0.20), "Tagen" to Ink(1.0, 0.20), "Konto" to Ink(1.0, -0.05),
        ).mapIndexed { index, (text, ink) -> Word(text, Box(index, 0, index + 1, 1)) to ink }

        val words = EmphasisDetector(inks.toMap()).detect(inks.map { it.first })

        assertEquals(listOf("insgesamt", "482,30"), words.filter { it.emphasis.bold }.map { it.text })
        assertEquals(listOf("innerhalb", "von", "Tagen"), words.filter { it.emphasis.italic }.map { it.text })
    }

    @Test
    fun `slanted letters are no proof of italics`() {
        val weber = Word("Weber", Box(0, 0, 1, 1))
        val words = EmphasisDetector(mapOf(weber to Ink(1.0, 0.25))).detect(listOf(weber))
        assertEquals(Emphasis(), words.single().emphasis)
    }
}
