package io.hildebrandt.slopscanner.document

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReceiptTitleTest {
    @Test
    fun `an invoice is named after its date and issuer, not after the guest or the nights`() = assertEquals(
        "2026-03-14 Hotel Adler",
        receiptTitle(
            """
            # Hotel Adler

            Seestraße 14 - 88131 Lindau

            Herrn

            Jonas Weber

            ## Rechnung

            |03.03.2026|Übernachtung|124,00 €|
            |---|---|---|
            |04.03.2026|Übernachtung|124,00 €|

            |Anreise|03.03.2026|
            |---|---|
            |Rechnungsdatum|14.03.2026|
            |Zahlbar bis|28.03.2026|
            """,
        ),
    )

    @Test
    fun `a till receipt does not need to say what it is`() = assertEquals(
        "2020-12-04 Fressnapf Köln-Ehrenfeld",
        receiptTitle("Fressnapf Köln-Ehrenfeld Subbelratherstraße 387\n50825 Köln\n\n|Summe|EUR|34,09|\n\n4. 12\\.20 09:36 0005027"),
    )

    @Test
    fun `receipts in English and Spanish are recognized`() {
        assertEquals(
            "2026-02-05 Riverside Books",
            receiptTitle("## Riverside Books Ltd\n\nBill to: Jonas Weber\n\nDue date: 7 March 2026\n\nInvoice date: 5 February 2026\n\n## Total £88.48"),
        )
        assertEquals(
            "2026-10-09 Restaurante La Encina",
            receiptTitle("Restaurante La Encina\n\nC/ Mayor 18, 28013 Madrid\n\nFactura simplificada 004512 Fecha: 09/10/2026\n\n|TOTAL EUR|34, 70|"),
        )
    }

    @Test
    fun `the month comes first where dollars are paid`() =
        assertEquals("2005-07-11 Tapas Bar", receiptTitle("Tapas Bar\n\n***CHECK***\n\nTOTAL $97.23\n\n7/11/2005"))

    @Test
    fun `without a letterhead the guest is not taken for the issuer`() =
        assertNull(receiptTitle("Herrn\nJonas Weber\nLindenallee 7\n50668 Köln\n\nRechnung Nr. 118\n\n14.03.2026\n\n12,50 €"))

    @Test
    fun `without a letterhead the table is not taken for the issuer`() =
        assertNull(receiptTitle("## Rechnung 4711\n\n|Datum|Leistung|Betrag|\n|---|---|---|\n|01.03.2026|Übernachtung|90,00 €|"))

    @Test
    fun `other documents are no receipts`() {
        assertNull("reminder", receiptTitle("Stadtwerke\n\nKöln, 2. Mai 2026\n\nunsere Rechnung vom 01.04.2026 über 96,20 € ist noch offen."))
        assertNull("recipe", receiptTitle("# Apfelkuchen\n\n14.03.2026\n\n200 g Mehl"))
        assertNull("no date", receiptTitle("Hotel Adler\n\nRechnung\n\nSumme 12,50 €"))
    }
}
