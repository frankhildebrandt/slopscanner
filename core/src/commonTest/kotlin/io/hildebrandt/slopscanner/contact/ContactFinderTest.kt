package io.hildebrandt.slopscanner.contact

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ContactFinderTest {
    private fun holder(markdown: String) = findContact(markdown)!!.let { listOf(it.name, it.company, it.jobTitle) }

    @Test
    fun `everything on a card is taken over`() = assertEquals(
        Contact(
            name = "Dr. Jonas Weber",
            company = "Adler Maschinenbau GmbH",
            jobTitle = "Leiter Vertrieb",
            phones = listOf(ContactPhone("+49 221 5550142", isMobile = false), ContactPhone("+49 171 5550123", isMobile = true)),
            emails = listOf("jonas.weber@adler-maschinenbau.example"),
            websites = listOf("www.adler-maschinenbau.example"),
            address = ContactAddress("Seestraße 14", "88131", "Lindau"),
        ),
        findContact(
            """
            # Adler Maschinenbau GmbH

            **Dr. Jonas Weber**
            Leiter Vertrieb

            Seestraße 14
            88131 Lindau

            T +49 221 5550142
            F +49 221 5550143
            M +49 171 5550123
            jonas.weber@adler-maschinenbau.example
            www.adler-maschinenbau.example
            """.trimIndent(),
        ),
    )

    @Test
    fun `the email address tells the person from other names`() {
        assertEquals(listOf("Jürgen Groß", null, null), holder("Blumen Schmitt\nAlles Blüht\nJürgen Groß\njuergen.gross@web.example"))
        assertEquals(listOf("Ana de la Peña", null, "Directora Comercial"), holder("Grupo Norte\nAna de la Peña\nDirectora Comercial\napena@correo.example"))
    }

    @Test
    fun `a company is called like its website`() {
        assertEquals(listOf("Jonas Weber", "Hotel Adler", null), holder("Hotel Adler\nJonas Weber\ninfo@adler-hotel.example"))
        assertEquals(listOf("Eva Muster", "Lerche Bio-Markt", "Inhaberin"), holder("Lerche Bio-Markt\nEva Muster, Inhaberin\nTel. 030 5550147\nlerche.example\nwww.lerche.example"))
    }

    @Test
    fun `someone with their own website is no company`() =
        assertEquals(listOf("Jonas Weber", null, "Fotograf"), holder("JONAS WEBER\nFotograf\nmail@jonasweber.example"))

    @Test
    fun `a card can belong to a company alone`() =
        assertEquals(listOf(null, "Dach & Wand GmbH", null), holder("Dach & Wand GmbH\nTel. 0221 5550142"))

    @Test
    fun `lines that were read as one are taken apart`() {
        assertEquals(listOf("Eva Muster", "Lerche Bio-Markt", null), holder("Eva Muster\n\nLerche Bio-Markt eva@lerche.example"))
        assertEquals(
            listOf("Jonas Weber", "Adler Maschinenbau Süd GmbH & Co. KG", null),
            holder("Jonas Weber E-Mail: jonas@adler.example\nAdler Maschinenbau Süd GmbH & Co. KG Seestraße 14\n88131 Lindau"),
        )
    }

    @Test
    fun `mobile phones are told by their label or their number`() = assertEquals(
        listOf(false, true, true, true),
        findContact("Tel. 0221 5550142\nMobil 0221 5550143\n0171 5550123\n|Móvil|612 345 678|")?.phones?.map { it.isMobile },
    )

    @Test
    fun `nobody can be reached without a number or an address`() = assertNull(findContact("Jonas Weber\nAdler GmbH"))

    @Test
    fun `without a name there is still a label`() =
        assertEquals("0221 5550142, info@adler.example", findContact("Tel. 0221 5550142\ninfo@adler.example")?.label)
}
