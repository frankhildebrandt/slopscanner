package io.hildebrandt.slopscanner.contact

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class VCardTest {
    @Test
    fun `everything in a code is taken over`() = assertEquals(
        Contact(
            name = "Dr. Jonas Weber",
            company = "Adler; Söhne",
            jobTitle = "Leiter Vertrieb",
            phones = listOf(ContactPhone("+49 221 5550142", isMobile = false), ContactPhone("+491715550123", isMobile = true)),
            emails = listOf("jonas@adler.example"),
            websites = listOf("https://adler.example"),
            address = ContactAddress("Seestraße 14", "88131", "Lindau"),
        ),
        readVCard(
            "BEGIN:VCARD\r\nVERSION:3.0\r\nN:Weber;Jonas;;Dr.;\r\nFN:Dr. Jonas\r\n  Weber\r\nORG:Adler\\; Söhne;Vertrieb\r\nTITLE:Leiter Vertrieb\r\n" +
                "TEL;TYPE=WORK:+49 221 5550142\r\nitem1.TEL;VALUE=uri;TYPE=\"cell,voice\":tel:+491715550123\r\nEMAIL:jonas@adler.example\r\n" +
                "URL:https://adler.example\r\nADR;TYPE=WORK:;;Seestraße 14;Lindau;;88131;Germany\r\nEND:VCARD",
        ),
    )

    @Test
    fun `the full name can be put together from its parts`() =
        assertEquals("Dr. Jonas Maria Weber", readVCard("BEGIN:VCARD\nN:Weber;Jonas;Maria;Dr.;\nEND:VCARD")?.name)

    @Test
    fun `other codes are no contacts`() {
        assertNull(readVCard("https://adler.example"))
        assertNull(readVCard("BEGIN:VCARD\nTEL:112\nEND:VCARD"))
    }
}
