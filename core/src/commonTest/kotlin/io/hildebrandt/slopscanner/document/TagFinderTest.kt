package io.hildebrandt.slopscanner.document

import kotlin.test.assertEquals
import kotlin.test.Test

class TagFinderTest {
    private val prose = "Als Gregor Samsa eines Morgens aus unruhigen Träumen erwachte, fand er sich verwandelt."

    @Test
    fun `receipts and invoices are recognized even with a salutation`() {
        assertTags(setOf(DocumentTag.RECEIPT, DocumentTag.PET), "Fressnapf Köln-Ehrenfeld\n\n|Summe|EUR|34,09|")
        assertTags(setOf(DocumentTag.INVOICE), "# Rechnung Nr. 118\n\nSehr geehrter Herr Weber,\n\n|Inspektion|249,00 €|\n\nMit freundlichen Grüßen")
    }

    @Test
    fun `recipes are recognized in all languages`() {
        assertTags(setOf(DocumentTag.RECIPE), "# Apfelkuchen\n\n- 200 g Mehl\n- 125 g Butter\n- ½ TL Salz\n- 3 Eier\n\nAlles verrühren.")
        assertTags(setOf(DocumentTag.RECIPE), "## Zutaten\n\n1,5 kg Äpfel\n250ml Sahne\n1 Pck. Vanillezucker")
        assertTags(setOf(DocumentTag.RECIPE), "Pancakes\n\n2 cups flour\n1 1/2 tbsp sugar\n1 pinch salt\n300 ml milk")
        assertTags(setOf(DocumentTag.RECIPE), "Gazpacho\n\nIngredientes\n\n1 kg de tomates\n2 dientes de ajo\n3 cucharadas de aceite")
    }

    @Test
    fun `a recipe from a cookbook is a recipe`() =
        assertTags(setOf(DocumentTag.RECIPE), "Zutaten\n\n200 g Mehl\n\n100 g Zucker\n\n2 EL Öl", 142)

    @Test
    fun `a single ingredient does not make a recipe and a date no receipt`() =
        assertTags(emptySet(), "# Apfelkuchen\n\n14.03.2026\n\n200 g Mehl")

    @Test
    fun `weights alone do not make a recipe`() =
        assertTags(emptySet(), "Nährwerte\n\n12 g Fett\n\n3 g Salz\n\n200 g Inhalt")

    @Test
    fun `pages from the middle of something long are a book`() {
        assertTags(setOf(DocumentTag.BOOK), prose, 42, 43)
        assertTags(setOf(DocumentTag.BOOK), prose, null, 13, 14)
    }

    @Test
    fun `low or few numbers do not make a book`() {
        assertTags(emptySet(), prose, 2)
        assertTags(emptySet(), prose, *(1..12).toList().toTypedArray())
        assertTags(emptySet(), prose, null, null, 42)
    }

    @Test
    fun `letters are recognized in all languages`() {
        assertTags(setOf(DocumentTag.LETTER, DocumentTag.ENERGY), "Stadtwerke\n\nSehr geehrte Damen und Herren,\n\nunsere Rechnung vom 01.04.2026 über 96,20 € ist noch offen.")
        assertTags(setOf(DocumentTag.LETTER), "Liebe Oma,\n\ndanke für das Paket!\n\nViele liebe Grüße aus Köln\n\nDein Jonas")
        assertTags(setOf(DocumentTag.LETTER), "Dear Anna,\n\nthank you.\n\nKind regards,\n\nTom")
        assertTags(setOf(DocumentTag.LETTER), "Querida Ana:\n\nGracias por todo.\n\nUn abrazo,\n\nLuis")
    }

    @Test
    fun `a salutation in a text is no letter`() =
        assertTags(emptySet(), "# Hallo Welt!\n\n$prose\n\nLiebe Gäste, das Fest beginnt um acht.")

    @Test
    fun `a receipt says what was paid for`() {
        assertTags(setOf(DocumentTag.RECEIPT, DocumentTag.FUEL), "ARAL Tankstelle\n\nSäule 4\n\n|Super E10|42,10 l|1,759 EUR/l|74,05|\n\nSumme EUR 74,05")
        assertTags(setOf(DocumentTag.RECEIPT, DocumentTag.GROCERIES), "REWE\n\n|Vollmilch|1,19|\n|Brot|2,49|\n\n|SUMME|EUR|3,68|")
        assertTags(setOf(DocumentTag.RECEIPT, DocumentTag.RESTAURANT), "Restaurante La Encina\n\n|TOTAL EUR|34,70|")
        assertTags(setOf(DocumentTag.INVOICE, DocumentTag.TRAVEL), "Hotel Adler\n\n## Rechnung\n\n|Anreise|03.03.2026|\n|Gesamt|124,00 €|")
        assertTags(setOf(DocumentTag.INVOICE, DocumentTag.ENERGY), "RheinEnergie\n\nJahresabrechnung Strom\n\nZählernummer 12\n\nVerbrauch 2.310 kWh\n\nGesamtbetrag 912,33 €")
        assertTags(setOf(DocumentTag.INVOICE, DocumentTag.CAR), "Autohaus Weber GmbH\n\nRechnung Nr. 12\n\n|Ölwechsel|89,00|\n\nGesamtbetrag 89,00 €")
    }

    @Test
    fun `an invoice does not become an offer or a delivery by referring to one`() =
        assertTags(setOf(DocumentTag.INVOICE), "Muster GmbH\n\nRechnung 118\n\nLieferschein Nr. 7\n\nUnser Angebot vom 02.03.2026\n\nGesamt 90,00 €")

    @Test
    fun `not everything with a total is a receipt`() {
        assertTags(setOf(DocumentTag.OFFER), "Muster GmbH\n\nAngebot Nr. 5\n\nGesamt 1.200,00 €")
        assertTags(setOf(DocumentTag.SALARY), "Entgeltabrechnung März 2026\n\n|Rentenversicherung|279,00|\n|Lohnsteuer|312,00|\n|Gesamtbrutto|3.000,00|")
        assertTags(setOf(DocumentTag.BANK), "Kontoauszug 3/2026\n\nGesamtumsatz 512,00")
    }

    @Test
    fun `papers from offices and companies are recognized`() {
        assertTags(setOf(DocumentTag.TAX, DocumentTag.AUTHORITY), "Finanzamt Köln-Mitte\n\nBescheid für 2025 über Einkommensteuer\n\nRechtsbehelfsbelehrung")
        assertTags(setOf(DocumentTag.INSURANCE), "Versicherungsschein\n\nIhre Hausratversicherung")
        assertTags(setOf(DocumentTag.INVITATION, DocumentTag.CLUB), "Turnverein Sülz e.V.\n\nEinladung zur Mitgliederversammlung")
        assertTags(setOf(DocumentTag.CONTRACT, DocumentTag.HOME), "# Mietvertrag\n\nzwischen dem Vermieter und dem Mieter")
        assertTags(setOf(DocumentTag.CANCELLATION), "Kündigung\n\nHiermit kündige ich fristgerecht zum 31.12.2026.")
        assertTags(setOf(DocumentTag.TAX), "Income Tax Return 2025")
        assertTags(setOf(DocumentTag.AUTHORITY, DocumentTag.FINE), "Ayuntamiento de Madrid\n\nMulta por exceso de velocidad")
    }

    @Test
    fun `the footer of a letter does not say what it is about`() = assertTags(
        setOf(DocumentTag.LETTER),
        "Sehr geehrte Frau Weber,\n\ndanke für Ihre Nachricht.\n\nSparkasse Köln IBAN DE02\n\nFinanzamt Köln Steuernummer 214/1\n\nAmtsgericht Köln HRB 12",
    )

    @Test
    fun `a sentence and a cost item only mention things`() {
        assertTags(emptySet(), "Gestern kam eine Mahnung vom Krankenhaus, obwohl ich die Haftpflichtversicherung längst gebeten hatte, sich zu melden.")
        assertTags(setOf(DocumentTag.HOME), "Nebenkostenabrechnung\n\n|Grundsteuer|210,00|\n|Gebäudeversicherung|98,50|")
    }

    @Test
    fun `what comes after the first page does not matter`() =
        assertTags(emptySet(), "$prose\n\n".repeat(40) + "# Mietvertrag")

    @Test
    fun `a book or an application is about many things and has one tag`() {
        assertTags(setOf(DocumentTag.BOOK), "# Mietvertrag\n\n$prose", 42, 43)
        assertTags(setOf(DocumentTag.APPLICATION), "# Lebenslauf\n\nGymnasium Köln\n\nHotel Adler\n\nUniversität Bonn")
    }

    @Test
    fun `shopping lists are recognized with and without a heading`() {
        assertTags(setOf(DocumentTag.SHOPPING_LIST), "Einkaufszettel\n\nKerzen")
        assertTags(setOf(DocumentTag.SHOPPING_LIST), "- Milch\n- 6 Eier\n- Brot\n- Batterien")
        assertTags(setOf(DocumentTag.SHOPPING_LIST), "milk\nbread\n2 toothpaste")
    }

    @Test
    fun `food with prices or in sentences is no shopping list`() {
        assertTags(emptySet(), "Milch 1,20\nKaffee 2,50\nTee 2,20")
        assertTags(emptySet(), "Milch\nBrot\nEier\n\n$prose\n\n$prose\n\n$prose\n\n$prose")
    }

    @Test
    fun `business cards have little more than ways to reach someone`() {
        assertTags(setOf(DocumentTag.BUSINESS_CARD), "Jonas Weber\nLeiter Vertrieb\n\nTel. 0221 5550142\njonas@adler.example")
        assertTags(emptySet(), "Jonas Weber\nSeestraße 14\n88131 Lindau")
        assertTags(emptySet(), "$prose\n\n$prose\n\n$prose\n\nTel. 0221 5550142\njonas@adler.example")
        assertTags(setOf(DocumentTag.RECEIPT), "Tel. 0221 5550142\nwww.adler.example\n\n|Summe|12,40|")
    }

    private fun assertTags(expected: Set<DocumentTag>, markdown: String, vararg numbers: Int?) =
        assertEquals(expected, tagsOf(markdown, numbers.toList()), markdown)
}
