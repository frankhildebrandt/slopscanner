package io.hildebrandt.slopscanner.document

import org.junit.Assert.assertEquals
import org.junit.Test

private const val INVOICE = """# Rechnung

Sehr geehrter
Herr Weber,

- Zimmer
- **Früh** stück

|Leistung|Betrag|
|---|---|
|Kurtaxe||
|Zimmer \| Bad|124,00 €|"""

class MarkdownBlockTest {
    @Test
    fun `every passage is a block, and a table row has a part for each cell`() = assertEquals(
        listOf(
            listOf("# Rechnung"),
            listOf("Sehr geehrter\nHerr Weber,"),
            listOf("Zimmer"),
            listOf("**Früh** stück"),
            listOf("Leistung", "Betrag"),
            listOf("Kurtaxe", ""),
            listOf("Zimmer \\| Bad", "124,00 €"),
        ),
        findBlocks(INVOICE).map { block -> block.parts.map { it.text } },
    )

    @Test
    fun `only the block is replaced`() {
        assertEquals(INVOICE.replace("- Zimmer\n", "- Suite\n"), replace(2, "Suite"))
        assertEquals(INVOICE.replace("|Kurtaxe||", "|Kurtaxe|6,40 €|"), replace(5, "Kurtaxe", "6,40 €"))
        assertEquals("the same text changes nothing", INVOICE, replace(6, "Zimmer \\| Bad", "124,00 €"))
    }

    @Test
    fun `a table row stays a row whatever is typed`() =
        assertEquals(INVOICE.replace("|Kurtaxe||", "|Kur \\| taxe|6,40 €|"), replace(5, "Kur | taxe", "6,40\n€"))

    private fun replace(block: Int, vararg parts: String) = findBlocks(INVOICE)[block].replaceIn(INVOICE, parts.toList())
}
