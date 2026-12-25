package io.hildebrandt.slopscanner.recognition

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AgreementTest {
    @Test
    fun `units and punctuation may stand apart`() {
        assertTrue(agrees("6,40", listOf("6,40€")))
        assertTrue(agrees("6,40€", listOf("6,40", "€")))
        assertTrue(agrees("Adler", listOf("Adler·")))
        assertTrue(agrees("·", listOf(".")))
    }

    @Test
    fun `other letters and digits do not agree`() {
        assertFalse(agrees("Ubernachtung", listOf("Übernachtung")))
        assertFalse(agrees("124.00", listOf("124,00")))
        assertFalse(agrees("6,40", listOf("16,40")))
        assertFalse(agrees("Mustertadt", listOf("Musterstadt")))
    }
}
