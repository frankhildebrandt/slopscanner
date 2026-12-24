package io.hildebrandt.slopscanner.document

import org.junit.Assert.assertEquals
import org.junit.Test

class DateFinderTest {
    @Test
    fun `dates are found in every common notation`() {
        val notations = listOf("14.03.2026", "14.3.26", "14/03/2026", "2026-03-14", "14. März 2026", "14 March 2026", "March 14, 2026", "14 de marzo de 2026")
        for (notation in notations) assertEquals(notation, listOf("2026-03-14"), dates("Köln, $notation 17:42"))
    }

    @Test
    fun `other numbers are no dates`() {
        for (text in listOf("148/230/40837", "02 21 / 56 79 73 98", "31.02.2026", "1.775,40 €", "192.168.10.20", "Zimmer 12 im Jahr 2026")) {
            assertEquals(text, emptyList<String>(), dates(text))
        }
    }

    private fun dates(line: String) = findDates(line, isMonthFirst = false).map { it.date.toString() }
}
