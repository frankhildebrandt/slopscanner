package io.hildebrandt.slopscanner.finding

private val FORMATTING = Regex("""[*`\\]|^\s*#+\s""")
private val TABLE_RULE = Regex("""[\s|:-]*""")

/** The lines of a text without their formatting. The cells of a table are divided by tabs, even empty ones. */
internal fun textLines(markdown: String): List<String> = markdown.lines().filterNot { TABLE_RULE.matches(it) }.map { line ->
    line.replace(FORMATTING, "").trim().removeSurrounding("|").replace('|', '\t').trim(' ')
}

/**
 * The whole text with its tables read column by column. In a letterhead that is how the lines of an address
 * belong together.
 */
internal fun columnText(markdown: String): String {
    val text = mutableListOf<String>()
    val rows = mutableListOf<List<String>>()
    for (line in textLines(markdown)) {
        val cells = line.split('\t')
        if (cells.size > 1) {
            rows += cells
        } else {
            text += rows.columns() + line
            rows.clear()
        }
    }
    return (text + rows.columns()).map { it.trim() }.filter { it.isNotEmpty() }.joinToString("\n")
}

private fun List<List<String>>.columns(): List<String> =
    (0 until (maxOfOrNull { it.size } ?: 0)).flatMap { column -> mapNotNull { it.getOrNull(column) } }
