package io.hildebrandt.slopscanner.event

import kotlin.test.Test
import kotlin.test.assertEquals

class TimeFinderTest {
    private fun times(line: String) = findTimes(line).map { listOfNotNull(it.start, it.end).joinToString("-") }

    @Test
    fun `times are found in every common notation`() {
        for (notation in listOf("um 19 Uhr", "19:00", "19.00 Uhr", "19:00h", "7 pm", "7:00 p.m.", "a las 19")) assertEquals(listOf("19:00"), times(notation), notation)
    }

    @Test
    fun `the end is found if there is one`() {
        for (notation in listOf("19–22 Uhr", "19:00 - 22:00", "von 19 bis 22 Uhr", "19.00 bis 22.00 Uhr", "7-10 pm", "from 7 pm to 10 pm")) {
            assertEquals(listOf("19:00-22:00"), times(notation), notation)
        }
        assertEquals(listOf("10:00-14:00"), times("10 - 2 pm"))
        assertEquals(listOf("19:00"), times("19:00 - 5 Personen"))
    }

    @Test
    fun `other numbers are no times`() {
        for (text in listOf("19.30 €", "ab 18 Jahren", "2 h", "148:30:12", "Zimmer 12", "14.03.2026", "1.129,00")) assertEquals(emptyList(), times(text), text)
    }
}
