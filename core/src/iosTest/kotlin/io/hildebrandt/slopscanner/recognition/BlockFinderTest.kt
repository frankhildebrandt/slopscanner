package io.hildebrandt.slopscanner.recognition

import kotlin.test.Test
import kotlin.test.assertEquals

private const val HEIGHT = 30
private const val SPACING = 40

/** The positions are taken from real results of Vision. */
class BlockFinderTest {
    @Test
    fun `lines below each other are a paragraph`() =
        assertBlocks(listOf("Herrn", "Max Muster"), lines = listOf(line("Herrn", y = 0), line("Max Muster", y = SPACING)))

    @Test
    fun `columns of a table do not mix`() = assertBlocks(
        listOf("Datum", "14.03.2026"), listOf("Betrag", "124,00 €"),
        lines = listOf(line("Datum", y = 0), line("Betrag", y = 1, left = 900), line("14.03.2026", y = 57), line("124,00 €", y = 58, left = 900)),
    )

    @Test
    fun `a larger gap ends a block`() = assertBlocks(
        listOf("Zutaten"), listOf("250 g Mehl", "125 g Butter", "100 g Zucker"),
        lines = listOf(line("Zutaten", y = 0), line("250 g Mehl", y = 56), line("125 g Butter", y = 96), line("100 g Zucker", y = 136)),
    )

    @Test
    fun `a line without high and low letters stays in its block`() = assertBlocks(
        listOf("2 EL Milch", "1 Prise Salz", "1 TL Zimt"),
        lines = listOf(line("2 EL Milch", y = 773, height = 43), line("1 Prise Salz", y = 842, height = 36), line("1 TL Zimt", y = 908, height = 40)),
    )

    @Test
    fun `an indented line begins a paragraph`() = assertBlocks(
        listOf("leichten, dumpfen Schmerz zu fühlen begann."),
        listOf("»Ach Gott«, dachte er, »was für einen anstrengenden", "Beruf habe ich gewählt! Tag aus, Tag ein auf"),
        lines = listOf(
            line("leichten, dumpfen Schmerz zu fühlen begann.", y = 0),
            line("»Ach Gott«, dachte er, »was für einen anstrengenden", y = SPACING, left = 33),
            line("Beruf habe ich gewählt! Tag aus, Tag ein auf", y = 2 * SPACING),
        ),
    )

    @Test
    fun `a line that begins with a lower case letter goes on with the paragraph on a curved page`() = assertBlocks(
        listOf("früheren Lage zurück. »Dies frühzeitige Aufste-", "hen«, dachte er, »macht einen ganz blödsinnig.", "Der Mensch muß seinen Schlaf haben."),
        lines = listOf(
            line("früheren Lage zurück. »Dies frühzeitige Aufste-", y = 0),
            line("hen«, dachte er, »macht einen ganz blödsinnig.", y = 56),
            line("Der Mensch muß seinen Schlaf haben.", y = 56 + SPACING),
        ),
    )

    private fun assertBlocks(vararg expected: List<String>, lines: List<TextLine>) =
        assertEquals(expected.toList(), findBlocks(lines).map { block -> block.map { it.text } })

    private fun line(text: String, y: Int, left: Int = 0, height: Int = HEIGHT) =
        TextLine(listOf(Word(text, Box(left, y - height / 2, left + text.length * HEIGHT / 2, y + height / 2))), y, height)
}
