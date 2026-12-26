package io.hildebrandt.slopscanner.event

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.datetime.LocalDateTime

class CalendarPageTest {
    private fun describe(markdown: String) = findEvents(markdown.trimIndent(), "Kalender", LocalDateTime(2026, 2, 13, 12, 0)).map { it.describe() }

    private val events = listOf("2026-03-03 10:30 Zahnarzt", "2026-03-11 19:00 Elternabend", "2026-03-14 Oma Geburtstag")

    @Test
    fun `an entry stands behind the number of its day`() = assertEquals(
        events,
        describe(
            """
            # März 2026

            |Mo|Di|Mi|Do|Fr|Sa|So|
            |---|---|---|---|---|---|---|
            |2|3 Zahnarzt 10:30|4|5|6|7|8|
            |9|10|11 Elternabend 19 Uhr|12|13|14 Oma Geburtstag|15|
            """,
        ),
    )

    @Test
    fun `an entry stands below the number of its day`() = assertEquals(
        events,
        describe(
            """
            März

            |Mo|Di|Mi|Do|Fr|Sa|So|
            |---|---|---|---|---|---|---|
            |2|3|4|5|6|7|8|
            ||Zahnarzt 10:30||||||
            |9|10|11|12|13|14|15|
            |||Elternabend 19 Uhr|||Oma Geburtstag||
            """,
        ),
    )

    @Test
    fun `every day has a line of its own`() = assertEquals(
        events,
        describe("März 2026\n\n1 So\n2 Mo\n3 Di Zahnarzt 10:30\n4 Mi\n5 Do\n6 Fr\n|Mi|11|Elternabend 19 Uhr|\n12 Do\n14 Sa Oma Geburtstag\n15 So"),
    )

    @Test
    fun `a numbered list below a month is no calendar`() =
        assertEquals(emptyList(), describe("Protokoll März 2026\n\n" + (1..9).joinToString("\n") { "$it. Punkt" }))
}
