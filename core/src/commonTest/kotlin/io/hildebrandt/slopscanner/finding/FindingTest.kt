package io.hildebrandt.slopscanner.finding

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FindingTest {
    private fun texts(kind: FindingKind, markdown: String) = findAll(markdown).filter { it.kind == kind }.map { it.text }

    private fun phones(markdown: String) = texts(FindingKind.PHONE, markdown)

    private fun addresses(markdown: String) = texts(FindingKind.ADDRESS, markdown)

    @Test
    fun `a letterhead is taken apart`() = assertEquals(
        listOf(
            FindingKind.PHONE to "0221 555-0142", FindingKind.EMAIL to "info@hotel-adler.example", FindingKind.WEBSITE to "www.hotel-adler.de",
            FindingKind.ADDRESS to "Seestraße 14, 88131 Lindau", FindingKind.IBAN to "DE89 3704 0044 0532 0130 00",
        ),
        findAll(
            """
            # Hotel Adler

            **Seestraße 14**
            88131 Lindau

            Telefon: 0221 *555-0142* E-Mail: info@hotel-adler.example
            www. hotel-adler.de

            IBAN: DE89 3704 0044 0532 0130 00 BIC: COBADEFFXXX
            """.trimIndent(),
        ).map { it.kind to it.text },
    )

    @Test
    fun `a phone number needs a label or an area code`() {
        assertEquals(listOf("040 / 555 0199"), phones("040 / **555 0199**"))
        assertEquals(listOf("040 555 01 230", "0171 5550 123"), phones("Telefon 040 555 01 230 Mobil 0171 5550 123"))
        assertEquals(listOf("912 345 678"), phones("|Teléfono|912 345 678|\n|---|---|"))
        assertEquals(listOf("912 345 678"), phones("T. 912 345 678 · F +34 912 345 679"))
        assertEquals(listOf("+49 221 5550142"), phones("T+49 221 5550142\nF+49 221 5550143\nDIN+49 221 5550144"))
        assertEquals(listOf("+1 (555) 010-4477"), phones("Call us: +1 (555) 010-4477."))
    }

    @Test
    fun `other numbers are not called`() = assertEquals(
        emptyList(),
        phones(
            """
            Fax: 040/5550188
            Kunden-Nr. 0123 456789
            0001/0003 00012345
            14.03.2026 17:20
            05-11-2026 10:20:30
            |Beleg|100000000009999|
            |Summe|1.129,00|
            07 1234 5678 9B 0001
            IBAN NL91 ABNA 0417 1643 00
            """.trimIndent(),
        ),
    )

    @Test
    fun `a number is dialed without its formatting`() = assertEquals(
        listOf("tel:+4940555019", "tel:0405550199"), findAll("+49 (0)40 555-019 oder 040/5550199").map { it.link },
    )

    @Test
    fun `the same thing is only found once`() =
        assertEquals(1, findAll("Tel. 040/5550199\n\n040 555 0199").size)

    @Test
    fun `a website ends with its sentence`() {
        assertEquals(listOf("https://adler.example/a?b=1"), texts(FindingKind.WEBSITE, "Siehe https://adler.example/a?b=1."))
        assertEquals(listOf("hotel-adler.de/zimmer"), texts(FindingKind.WEBSITE, "Mehr auf hotel-adler.de/zimmer, z.B. im Mai.Es gilt"))
    }

    @Test
    fun `an address keeps the whole name of its street`() {
        assertEquals(listOf("Weg am Deich 3b, 20095 Hamburg"), addresses("Jonas Weber\nWeg am Deich 3b\n\n20095 Hamburg"))
        assertEquals(listOf("Alte Dorfstraße 5, 60311 Frankfurt am Main"), addresses("Adler GmbH & Co. KG, Alte Dorfstraße 5, 60311 Frankfurt am Main Telefon"))
        assertEquals(listOf("C/ Mayor 18, 28013 Madrid"), addresses("C/ Mayor 18, 28013 Madrid"))
        assertEquals(listOf("LINDENSTR. 8, 20095 HAMBURG"), addresses("LINDENSTR. 8\n20095 HAMBURG"))
    }

    @Test
    fun `the rest of a sentence does not belong to the address`() = assertEquals(
        listOf("Lindenstraße 9, 50668 Köln"), addresses("Umtausch nur mit Bon möglich Adler GmbH Lindenstraße 9\n50668 Köln, Germany"),
    )

    @Test
    fun `addresses side by side are not mixed up`() = assertEquals(
        listOf("Seestraße 14, 88131 Lindau", "Lindenallee 7, 50668 Köln"),
        addresses("|Hotel Adler|Jonas Weber|\n|---|---|\n|Seestraße 14|Lindenallee 7|\n|88131 Lindau|50668 Köln|"),
    )

    @Test
    fun `an empty cell does not move the others to another column`() = assertEquals(
        listOf("Lindenallee 7, 50668 Köln"), addresses("|Hotel Adler|Jonas Weber|\n|---|---|\n||Lindenallee 7|\n|Zimmer 12|50668 Köln|"),
    )

    @Test
    fun `a number above a city is no street`() =
        assertTrue(addresses("11.222.333/4444\n20095 Hamburg\n\nRechnung Nr. 118\n50668 Köln").isEmpty())

    @Test
    fun `a labelled PIN above a city never becomes a map link`() {
        for (line in listOf("PIN 4711", "Türcode 4711", "Door code 4711", "Código de acceso 4711")) {
            assertEquals(emptyList(), addresses("$line\n88131 Lindau"), line)
        }
        assertEquals(listOf("Seestraße 1267, 88131 Lindau"), addresses("PIN 4711\n88131 Lindau\nSeestraße 1267\n88131 Lindau"))
    }

    @Test
    fun `an account with a wrong or hidden digit is left out`() {
        assertEquals(listOf("DE89 3704 0044 0532 0130 00"), texts(FindingKind.IBAN, "DE89370400440532013000"))
        assertTrue(findAll("DE89 3704 0044 0532 0130 01").isEmpty())
        assertTrue(findAll("DE89 3704 0044 XXXX XXX0 00").isEmpty())
    }
}
