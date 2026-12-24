package io.hildebrandt.slopscanner.document

private val UNFINISHED_END = Regex("""[\p{L},;–-]$""")
private val CONTINUING_START = Regex("""^\p{Ll}""")
private val TEXT_START = Regex("""^[\p{L}»„"“(]""")

/** A paragraph has at least this many characters, unlike the last line of an address. */
private const val MIN_PARAGRAPH = 60

/**
 * Puts the pages of a document together. A sentence or word that runs over the page break stays in one
 * paragraph. The [mark] of a page is put in front of its text.
 */
fun joinPages(pages: List<String>, mark: (Int) -> String = { "" }): String =
    pages.foldIndexed("") { index, before, page -> joinTwo(before, page.trim(), mark(index)) }

private fun joinTwo(before: String, after: String, mark: String): String =
    if (continues(before, after)) joinLines(before, after, mark)
    else listOf(before, mark, after).filter { it.isNotEmpty() }.joinToString("\n\n")

/** Nouns are capitalized in German, so a capital letter only starts a new sentence after a finished one. */
private fun continues(before: String, after: String): Boolean {
    if (!UNFINISHED_END.containsMatchIn(before)) return false
    if (CONTINUING_START.containsMatchIn(after)) return true
    return TEXT_START.containsMatchIn(after) && (endsInSplitWord(before) || endsInParagraph(before))
}

private fun endsInParagraph(text: String): Boolean =
    text.substringAfterLast('\n').let { it.length >= MIN_PARAGRAPH && it.first() !in "#|-" }
