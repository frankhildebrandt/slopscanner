package io.hildebrandt.slopscanner.finding

import kotlin.test.Test
import kotlin.test.assertEquals

class PinFinderTest {
    private fun pins(markdown: String) = findPins(markdown).map { it.text }

    @Test
    fun `a label stands in front of the PIN or above it`() {
        for (text in listOf("PIN: 4711", "**PIN-Code** 4711", "Ihr Türcode lautet: 4711", "Your door code is 4711.", "Room PIN\n\n4711", "Código de acceso: 4711", "# PIN\n# 4711", "Code 4 7 1 1")) {
            assertEquals(listOf("4711"), pins(text), text)
        }
    }

    @Test
    fun `keys that belong to the PIN are kept`() {
        assertEquals(listOf("4711#"), pins("Haustür-Code: **4711#**"))
        assertEquals(listOf("*4711#"), pins("PIN: *4711#"))
        assertEquals(listOf("4711*"), pins("**PIN:** 4711\\*"))
        assertEquals(listOf("4711"), pins("PIN: *4711*"))
    }

    @Test
    fun `every door has its own PIN`() =
        assertEquals(listOf("1234#", "567890"), pins("Eingangscode: 1234#\nPIN für Zimmer 2041: 567890"))

    @Test
    fun `a table is read by rows or by columns`() {
        assertEquals(listOf("4711"), pins("|Zimmer|1204|\n|---|---|\n|PIN|4711|"))
        assertEquals(listOf("4711"), pins("|PIN|Zimmer|\n|---|---|\n|4711|1204|"))
        assertEquals(listOf("4711"), pins("|Zimmer|PIN|\n|---|---|\n|1204|4711|"))
        assertEquals(listOf("1234", "4711"), pins("Türcode: 1234\n|Zimmer|PIN|\n|---|---|\n|1204|4711|"))
    }

    @Test
    fun `the hotel name does not turn its PIN into a postal code`() {
        assertEquals(listOf("4711"), pins("Hotel Post PIN 4711"))
        assertEquals(emptyList(), pins("Hotel Adler Postal Code 88131"))
    }

    @Test
    fun `other codes and numbers open no door`() {
        for (text in listOf("WLAN-Code: 12345678", "Buchungscode 123456", "Booking code: 123456", "Postcode 88131", "PIN 14.03.2026", "PIN 2026-03-14", "Zimmer 1204", "Spinne 4711", "PIN 123", "PIN: 123456789")) {
            assertEquals(emptyList(), pins(text), text)
        }
    }
}
