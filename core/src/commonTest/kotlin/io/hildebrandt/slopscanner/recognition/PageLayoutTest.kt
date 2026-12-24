package io.hildebrandt.slopscanner.recognition

import io.hildebrandt.slopscanner.document.MarkdownDocument
import kotlin.test.assertEquals
import kotlin.test.Test

/** The positions are taken from real ML Kit results, including the bullets it missed. */
class PageLayoutTest {
    @Test
    fun `minutes with headings lists and a table`() = assertMarkdown(
        """
        # Protokoll der Teamsitzung

        Es ging um die Einführung der neuen Lagerverwaltung und um offene Fragen zur Schnittstelle.

        ## Beschlüsse

        - Schnittstelle bis Ende April fertigstellen
        - Schulung für zwölf Mitarbeiter planen
        - Größere Lieferungen vorab ankündigen

        ## Kosten

        |Position|Menge|Betrag|
        |---|---|---|
        |Handscanner|12|3.480,00 €|
        |Schulung|2|1.150,50 €|

        1. Angebot einholen
        2. Budget freigeben
        """.trimIndent(),
        listOf(line("Protokoll der Teamsitzung", 111..838, y = 137, height = 52)),
        listOf(
            line("Es ging um die Einführung der neuen", 109..1114, y = 230, height = 25),
            line("Lagerverwaltung und um offene Fragen zur", 109..1281, y = 269, height = 26),
            line("Schnittstelle.", 110..493, y = 308, height = 27),
        ),
        listOf(line("Beschlüsse", 110..335, y = 386, height = 31, bold = true)),
        listOf(line("Schnittstelle bis Ende April fertigstellen", 173..637, y = 472, height = 27)),
        listOf(
            TextLine(listOf(word("•", 145, 153)) + words("Schulung für zwölf Mitarbeiter planen", 173..618), 511, 27),
            line("Größere Lieferungen vorab ankündigen", 173..634, y = 550, height = 27),
        ),
        listOf(line("Kosten", 108..252, y = 630, height = 35)),
        listOf(line("Position", 154..261, y = 719, height = 20)),
        listOf(TextLine(listOf(word("Handscanner", 133, 290), word("12", 327, 349)), 768, 23)),
        listOf(line("Schulung", 133..236, y = 819, height = 27)),
        listOf(line("Menge", 327..412, y = 722, height = 24)),
        listOf(line("2", 328..339, y = 821, height = 14)),
        listOf(line("1. Angebot einholen", 140..376, y = 1040, height = 27)),
        listOf(line("Betrag", 477..562, y = 721, height = 25)),
        listOf(line("3.480,00 €", 458..580, y = 769, height = 27)),
        listOf(line("1.150,50 €", 459..570, y = 820, height = 27)),
        listOf(line("2. Budget freigeben", 137..371, y = 1082, height = 26)),
    )

    @Test
    fun `short lines of an address stay separate`() = assertMarkdown(
        "Hauptstraße 12\n50667 Köln\n\nfür die Reparatur Ihres Fahrzeugs berechnen wir den Betrag.",
        listOf(
            line("Hauptstraße 12", 98..283, y = 146, height = 26),
            line("50667 Köln", 97..232, y = 184, height = 24),
        ),
        listOf(
            line("für die Reparatur Ihres Fahrzeugs berechnen", 96..946, y = 451, height = 25),
            line("wir den Betrag.", 96..400, y = 492, height = 25),
        ),
    )

    @Test
    fun `words split at the end of a line are joined`() = assertMarkdown(
        "Die Schnittstelle ist fertig.",
        listOf(line("Die Schnitt-", 0..200, y = 10, height = 20), line("stelle ist fertig.", 0..190, y = 40, height = 20)),
    )

    @Test
    fun `a line that seems larger is no heading if its last word goes on in the text`() = assertMarkdown(
        "Der Teufel soll das alles holen und zwar sofort.\n\nDies frühzeitige Aufstehen macht einen ganz blödsinnig.",
        listOf(line("Der Teufel soll das alles holen und zwar sofort.", 0..400, y = 10, height = 20)),
        listOf(
            line("Dies frühzeitige Aufste-", 20..400, y = 40, height = 27),
            line("hen macht einen ganz blödsinnig.", 0..300, y = 70, height = 20),
        ),
    )

    @Test
    fun `the number of an account that seems larger is no heading`() = assertMarkdown(
        "Musterbank für alle Gäste des Hauses\n\nIBAN DE00 0000 0000 0000 0000 00",
        listOf(line("Musterbank für alle Gäste des Hauses", 0..400, y = 10, height = 20)),
        listOf(line("IBAN DE00 0000 0000 0000 0000 00", 0..300, y = 80, height = 34)),
    )

    @Test
    fun `long texts side by side are page columns and not a table`() = assertMarkdown(
        "Hier beginnt die linke Spalte der Seite mit langem Text.\n\nHier beginnt die rechte Spalte der Seite und geht weiter.",
        listOf(
            line("Hier beginnt die linke Spalte der", 0..400, y = 10, height = 20),
            line("Seite mit langem Text.", 0..300, y = 40, height = 20),
        ),
        listOf(
            line("Hier beginnt die rechte Spalte der", 500..900, y = 10, height = 20),
            line("Seite und geht weiter.", 500..800, y = 40, height = 20),
        ),
    )

    @Test
    fun `empty cells do not shift the table`() = assertMarkdown(
        "|Name|Ort|Alter|\n|---|---|---|\n|Eva||31|",
        listOf(line("Name", 0..80, y = 10, height = 20)),
        listOf(line("Ort", 200..260, y = 10, height = 20)),
        listOf(line("Alter", 400..480, y = 10, height = 20)),
        listOf(line("Eva", 0..60, y = 50, height = 20)),
        listOf(line("31", 420..450, y = 50, height = 20)),
    )

    @Test
    fun `characters with a meaning in Markdown are escaped`() = assertMarkdown(
        "\\# 5 \\* 3",
        listOf(line("# 5 * 3", 0..100, y = 10, height = 20)),
    )

    @Test
    fun `an empty page gives empty text`() = assertMarkdown("")

    private fun assertMarkdown(expected: String, vararg blocks: List<TextLine>) =
        assertEquals(expected, MarkdownDocument.render(PageLayout(blocks.toList()).toDocument()))

    private fun line(text: String, x: IntRange, y: Int, height: Int, bold: Boolean = false) =
        TextLine(words(text, x).map { it.copy(emphasis = Emphasis(bold = bold)) }, y, height)

    private fun word(text: String, left: Int, right: Int) = Word(text, Box(left, 0, right, 0))

    /** Spreads the words of a line evenly over its width. */
    private fun words(text: String, x: IntRange): List<Word> {
        val characterWidth = (x.last - x.first).toDouble() / text.length
        return Regex("""\S+""").findAll(text).map {
            word(
                it.value,
                left = (x.first + it.range.first * characterWidth).toInt(),
                right = (x.first + (it.range.last + 1) * characterWidth).toInt(),
            )
        }.toList()
    }
}
