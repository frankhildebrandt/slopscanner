package io.hildebrandt.slopscanner.event

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.datetime.LocalDateTime

class EventNotesTest {
    private val scannedAt = LocalDateTime(2026, 2, 13, 12, 0)

    private fun read(lines: String, text: String) = readEvents(EventNotes.of(text, lines), text, scannedAt)

    @Test
    fun `a line has all that is known about an event`() = assertEquals(
        listOf(Event("Fest", day(2026, 3, 14), day(2026, 3, 15), time(19), time(22), "Vereinsheim", "14. – 15. März, 19-22 Uhr")),
        read("2026-03-14 | 2026-03-15 | 19:00 | 22:00 | Fest | Vereinsheim", "14. – 15. März, 19-22 Uhr"),
    )

    @Test
    fun `what a text does not say is left out`() {
        assertEquals(emptyList(), read("2026-03-15 | - | - | - | Fest | -", "Fest am 14. März"))
        assertEquals("2026-03-14 Fest", read("2026-03-14 | - | 19:00 | - | Fest | -", "Fest am 14. März").single().describe())
    }

    @Test
    fun `the year is corrected`() =
        assertEquals("2027-01-16 Fest", read("2026-01-16 | - | - | - | Fest | -", "Fest am 16. Januar").single().describe())

    @Test
    fun `only days of a calendar with an entry count`() {
        val calendar = "# März 2026\n\n|9|10|11|12|13|14 Fest|15|\n|---|---|---|---|---|---|---|"
        assertEquals(listOf("2026-03-14 Party"), read("2026-03-14 | - | - | - | Party | -\n2026-03-13 | - | - | - | Fest | -", calendar).map { it.describe() })
    }

    @Test
    fun `a line in another form is ignored`() {
        for (line in listOf("-", "", "There are no events.", "2026-03-14 | Fest", "14.03. | - | - | - | Fest | -", "2026-03-14 | - | - | - | - | -")) {
            assertTrue(read(line, "Fest am 14. März").isEmpty(), line)
        }
        assertEquals(1, read("| 2026-03-14 | - | - | - | Fest | - |", "Fest am 14. März").size)
    }

    @Test
    fun `what the language model has missed is added`() {
        val fest = Event("Fest", day(2026, 3, 14), startTime = time(19))
        val others = listOf(fest.copy(title = "Vereinsheim"), fest.copy(startTime = time(10)), Event("Ausflug", day(2026, 3, 1)))
        assertEquals(listOf("2026-03-01 Ausflug", "2026-03-14 10:00 Fest", "2026-03-14 19:00 Fest"), listOf(fest).with(others).map { it.describe() })
    }
}
