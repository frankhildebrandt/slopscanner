package io.hildebrandt.slopscanner.document

import org.junit.Assert.assertEquals
import org.junit.Test

class DocumentKindTest {
    private val prose = "Als Gregor Samsa eines Morgens aus unruhigen Träumen erwachte, fand er sich verwandelt."

    @Test
    fun `receipts and invoices are recognized, even with a salutation`() {
        assertKind(DocumentKind.RECEIPT, "Fressnapf Köln-Ehrenfeld\n\n|Summe|EUR|34,09|")
        assertKind(DocumentKind.RECEIPT, "# Rechnung Nr. 118\n\nSehr geehrter Herr Weber,\n\n|Inspektion|249,00 €|\n\nMit freundlichen Grüßen")
    }

    @Test
    fun `recipes are recognized in all languages`() {
        assertKind(DocumentKind.RECIPE, "# Apfelkuchen\n\n- 200 g Mehl\n- 125 g Butter\n- ½ TL Salz\n- 3 Eier\n\nAlles verrühren.")
        assertKind(DocumentKind.RECIPE, "## Zutaten\n\n1,5 kg Äpfel\n250ml Sahne\n1 Pck. Vanillezucker")
        assertKind(DocumentKind.RECIPE, "Pancakes\n\n2 cups flour\n1 1/2 tbsp sugar\n1 pinch salt\n300 ml milk")
        assertKind(DocumentKind.RECIPE, "Gazpacho\n\nIngredientes\n\n1 kg de tomates\n2 dientes de ajo\n3 cucharadas de aceite")
    }

    @Test
    fun `a recipe from a cookbook is a recipe`() =
        assertKind(DocumentKind.RECIPE, "Zutaten\n\n200 g Mehl\n\n100 g Zucker\n\n2 EL Öl", 142)

    @Test
    fun `a single ingredient does not make a recipe, and a date no receipt`() =
        assertKind(DocumentKind.OTHER, "# Apfelkuchen\n\n14.03.2026\n\n200 g Mehl")

    @Test
    fun `weights alone do not make a recipe`() =
        assertKind(DocumentKind.OTHER, "Nährwerte\n\n12 g Fett\n\n3 g Salz\n\n200 g Inhalt")

    @Test
    fun `pages from the middle of something long are a book`() {
        assertKind(DocumentKind.BOOK, prose, 42, 43)
        assertKind(DocumentKind.BOOK, prose, null, 13, 14)
    }

    @Test
    fun `low or few numbers do not make a book`() {
        assertKind(DocumentKind.OTHER, prose, 2)
        assertKind(DocumentKind.OTHER, prose, *(1..12).toList().toTypedArray())
        assertKind(DocumentKind.OTHER, prose, null, null, 42)
    }

    @Test
    fun `letters are recognized in all languages`() {
        assertKind(DocumentKind.LETTER, "Stadtwerke\n\nSehr geehrte Damen und Herren,\n\nunsere Rechnung vom 01.04.2026 über 96,20 € ist noch offen.")
        assertKind(DocumentKind.LETTER, "Liebe Oma,\n\ndanke für das Paket!\n\nViele liebe Grüße aus Köln\n\nDein Jonas")
        assertKind(DocumentKind.LETTER, "Dear Anna,\n\nthank you.\n\nKind regards,\n\nTom")
        assertKind(DocumentKind.LETTER, "Querida Ana:\n\nGracias por todo.\n\nUn abrazo,\n\nLuis")
    }

    @Test
    fun `a salutation in a text is no letter`() =
        assertKind(DocumentKind.OTHER, "# Hallo Welt!\n\n$prose\n\nLiebe Gäste, das Fest beginnt um acht.")

    private fun assertKind(expected: DocumentKind, markdown: String, vararg numbers: Int?) =
        assertEquals(markdown, expected, kindOf(markdown, numbers.toList()))
}
