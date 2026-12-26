package io.hildebrandt.slopscanner.event

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.datetime.LocalDateTime

class EventFinderTest {
    /** A Friday. */
    private val scannedAt = LocalDateTime(2026, 2, 13, 12, 0)

    private fun find(markdown: String, title: String? = "Einladung") = findEvents(markdown.trimIndent(), title, scannedAt)

    private fun describe(markdown: String, title: String? = "Einladung") = find(markdown, title).map { it.describe() }

    /** The days without a year. */
    private fun days(markdown: String) = find(markdown).map { "${it.firstDay}".drop(5) + if (it.lastDay > it.firstDay) "/" + "${it.lastDay}".drop(5) else "" }

    @Test
    fun `an invitation is one event with a time and a place`() = assertEquals(
        listOf(Event("Sommerfest", day(2026, 7, 18), startTime = time(15), endTime = time(22, 30), place = "Vereinsheim am See", note = "Samstag, 18. Juli 2026\nvon 15 bis 22.30 Uhr\nOrt: Vereinsheim am See")),
        find(
            """
            # Einladung zum Sommerfest

            Samstag, 18. Juli 2026

            von 15 bis 22.30 Uhr

            Ort: Vereinsheim am See
            """,
            title = "Sommerfest",
        ),
    )

    @Test
    fun `an appointment in a letter is not mixed up with its date`() = assertEquals(
        listOf("2026-03-10 10:30 Praxis Dr. Adler"),
        describe("Köln, 12.02.2026\n\nIhr nächster Termin ist am Dienstag, den 10.03.2026 um 10:30 Uhr. Bitte bringen Sie Ihre Karte mit.", "Praxis Dr. Adler"),
    )

    @Test
    fun `a deadline is called like its sentence and has no time of another event`() = assertEquals(
        listOf("2026-03-01 Bitte gebt uns bis zum 1. März Bescheid.", "2026-03-14 19:00 Einladung"),
        describe("Wir feiern am Samstag, 14. März 2026 um 19 Uhr. Bitte gebt uns bis zum 1. März Bescheid.\n\nWir öffnen um 18 Uhr."),
    )

    @Test
    fun `every row of a list has its own name`() = assertEquals(
        listOf("2026-03-02 Restmüll", "2026-03-09 Papier, Biotonne", "2026-03-16 19:30 Mitgliederversammlung, Vereinsheim"),
        describe(
            """
            Abfuhrkalender 2026

            | Tag | Datum | Tonne |
            |---|---|---|
            | Mo | 02.03. | Restmüll |
            | Mo | 09.03. | Papier | Biotonne |
            | 16.03.2026 | 19.30 Uhr | Mitgliederversammlung | Vereinsheim |
            """,
        ),
    )

    @Test
    fun `several days in a row of a list share their name`() =
        assertEquals(listOf("2026-03-14 Altpapier", "2026-04-11 Altpapier"), describe("Altpapier: 14.03., 11.04."))

    @Test
    fun `events in running text are told apart`() = assertEquals(
        listOf("2026-03-15 das Geld überweisen Sie bitte bis 15.03.2026.", "2026-05-04 Die Klassenfahrt geht", "2026-06-12 14:00 Schulfest"),
        describe("Die Klassenfahrt geht vom 4. bis 8. Mai; das Geld überweisen Sie bitte bis 15.03.2026. Am 12. Juni ist Schulfest, Beginn 14 Uhr."),
    )

    @Test
    fun `a line with nothing but a date is followed by its name`() = assertEquals(
        listOf("2026-03-14 19:30 Konzert im Park", "2026-03-21 Ausflug"),
        describe("## 14. März\n\n19:30 Uhr Konzert im Park\n\n## 21. März\n\nAusflug\n"),
    )

    @Test
    fun `several days in a row are one event`() {
        for (notation in listOf("14.–16. August 2026", "14.08. bis 16.08.2026", "14.08.-16.08.", "14 to 16 August 2026", "del 14 al 16 de agosto", "Fr 14. – So 16. August")) {
            assertEquals(listOf("08-14/08-16"), days(notation), notation)
        }
        assertEquals(listOf("2026-12-28", "2027-01-03"), find("28. Dezember bis 3. Januar").single().let { listOf("${it.firstDay}", "${it.lastDay}") })
    }

    @Test
    fun `a day is understood without its year in every language`() {
        for (notation in listOf("14.03.", "am 14.3. um 9 Uhr", "14. März", "March 14", "March 14th at 7 pm", "14 March", "14 de marzo", "Sat 14/03", "Sa., 14.03. 19 Uhr")) {
            assertEquals(listOf("03-14"), days(notation), notation)
        }
    }

    @Test
    fun `a missing year is the next one or the one of the calendar or the one that fits the weekday`() {
        assertEquals(listOf("2027-01-16 Einladung"), describe("Wir feiern am 16. Januar"))
        assertEquals(listOf("2028-03-14 Einladung"), describe("Jahresplan 2028\n\n14.03. Fest"))
        assertEquals(listOf("2026-09-14 Reise", "2027-01-16 Fest"), describe("Schuljahr 2026/27\n\n14.09. Reise\n16.01. Fest"))
        assertEquals(listOf("2027-02-14 Einladung"), describe("Seit 1998 feiern wir am Sonntag, 14. Februar"))
        assertEquals(emptyList(), describe("Wir feiern am Freitag, 16. Januar"))
    }

    @Test
    fun `what is over is left out`() {
        assertEquals(emptyList(), describe("Rechnung vom 13.02.2026\n\nLeistung am 03.01.2026\n\n13.02.2026 11:58"))
        assertEquals(listOf("2026-02-13 20:00 Einladung"), describe("Heute, 13.02.2026, 20 Uhr"))
    }

    @Test
    fun `other numbers are no days`() {
        for (text in listOf("3.1. Kündigung", "3 Marken und 5 Junge", "19.30 € und 1/2 Liter", "Seite 12/14", "Martin 12", "ab 18 Jahren", "im März 19 Kinder")) {
            assertEquals(emptyList(), describe(text), text)
        }
    }

    @Test
    fun `an event starts when it begins and not when the doors open`() =
        assertEquals(listOf("2026-03-14 20:00 Einladung"), describe("14. März 2026, Einlass 19 Uhr, Beginn 20 Uhr"))

    @Test
    fun `an event that is mentioned twice is listed once`() =
        assertEquals(listOf("2026-03-14 19:00 Einladung"), describe("Fest am 14. März\n\nWir sehen uns am 14.03.2026 um 19 Uhr"))
}
