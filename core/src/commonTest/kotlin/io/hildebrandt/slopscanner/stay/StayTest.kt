package io.hildebrandt.slopscanner.stay

import io.hildebrandt.slopscanner.finding.findAll
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

private val SCAN_DAY = LocalDate(2026, 3, 14)
private val LAST_DAY = LocalDate(2026, 3, 17)

class StayTest {
    private fun stay(markdown: String, scannedOn: LocalDate = SCAN_DAY) = findStay(markdown, findAll(markdown), scannedOn)

    private fun days(text: String, scannedOn: LocalDate = SCAN_DAY) = stay("Hotel Adler\nPIN: 4711\n$text", scannedOn)?.let { it.firstDay to it.lastDay }

    @Test
    fun `a key card tells everything about the stay`() = assertEquals(
        Stay(listOf("4711#"), "Hotel Adler", "Seestraße 14, 88131 Lindau", SCAN_DAY, LAST_DAY),
        stay(
            """
            # Willkommen im Hotel Adler

            Seestraße 14
            88131 Lindau

            Zimmer 204
            **PIN: 4711#**

            Anreise 14.03.2026
            Abreise 17.03.2026
            """.trimIndent(),
        ),
    )

    @Test
    fun `a card filled in by hand may tell nothing but the PIN`() = assertEquals(
        Stay(listOf("580146"), hotel = null, address = null, SCAN_DAY, lastDay = null),
        stay(
            """
            # DEINE ZIMMERKARTE

            **YOUR ROOM CARD**

            |Zimmernummer|Room number|
            |---|---|
            |2041||
            |Zugangscode|Access code|
            |*580146*||

            * Gratis WLAN

            * Nichtraucher-Hotel

            * Non smoking hotel

            * **Kein** Check-out erforderlich

            * (Abreise bis 12 Uhr)

            * (departure by 12 noon)

            Your access code is valid for your room door as well as the hotel's front door outside opening hours.
            """.trimIndent(),
        ),
    )

    @Test
    fun `days are found in all usual forms`() {
        for (text in listOf(
            "14.03.2026 - 17.03.2026", "14.03. - 17.03.2026", "14.03.–17.03.", "14.-17.03.2026", "14.–17. März 2026", "14 – 17 March", "14. März bis 17. März",
            "Check-in: March 14, 15:00\nCheck-out: March 17, 11:00", "Anreise 14.03. 15 Uhr\nAbreise 17.03. 11 Uhr", "03/14/2026 – 03/17/2026", "Anreise: 14.3.\nAbreise: 17.3.",
            "14 de marzo al 17 de marzo de 2026", "|Anreise|Abreise|\n|---|---|\n|14.03.26|17.03.26|",
        )) {
            assertEquals(SCAN_DAY to LAST_DAY, days(text), text)
        }
    }

    @Test
    fun `a stay can last from one year to the next`() =
        assertEquals(LocalDate(2026, 12, 30) to LocalDate(2027, 1, 2), days("30.12. – 02.01.", LocalDate(2026, 12, 31)))

    @Test
    fun `a single day is the first one unless the card says otherwise`() {
        assertEquals(LocalDate(2026, 3, 13) to null, days("13.03.2026"))
        for (text in listOf("gültig bis 17.03.2026", "Abreise\n17.03.", "Check-out: 17 March", "Valid until 17.03.2026")) {
            assertEquals(SCAN_DAY to LAST_DAY, days(text), text)
        }
    }

    @Test
    fun `without a day the stay starts with the scan and ends some time`() {
        val stay = stay("Hotel Adler, Markt 14\nPIN 4711")
        assertEquals(SCAN_DAY to null, stay?.run { firstDay to lastDay })
        assertEquals(LocalDate(2026, 3, 28), stay?.endsOn)
    }

    @Test
    fun `the name of the hotel is separated from the greeting`() {
        val names = mapOf(
            "WILLKOMMEN IM HOTEL ADLER" to "HOTEL ADLER", "Welcome to the Grand Hotel Adler!" to "Grand Hotel Adler", "Gasthof zum Goldenen Löwen" to "Gasthof zum Goldenen Löwen",
            "Parkhotel Lindau GmbH" to "Parkhotel Lindau GmbH", "Seaside Inn" to "Seaside Inn", "Ihr Hotel" to null, "Zimmer 204" to null,
        )
        for ((line, name) in names) assertEquals(name, findHotelName(listOf(line)), line)
    }

    @Test
    fun `a PIN by the hotel name or city stays out of the search suggestion`() {
        for (line in listOf("Hotel Adler PIN4711", "PIN4711 Hotel Adler", "Hotel Adler Türcode 4711", "Hotel Adler Código de acceso 4711")) {
            val card = stay("$line\n88131 Lindau")
            assertEquals(listOf("4711"), card?.pins, line)
            assertEquals("Hotel Adler", card?.hotel, line)
            assertNull(card?.address, line)
        }
        assertNull(stay("Hotel Adler\nPIN 4711\n88131 Lindau")?.address)
    }

    @Test
    fun `only a PIN for a room is a stay`() {
        assertNull(stay("Ihre neue PIN: 4711\nBewahren Sie sie getrennt von der Karte auf."))
        assertNull(stay("Hotel Adler\nZimmer 204"))
    }
}
