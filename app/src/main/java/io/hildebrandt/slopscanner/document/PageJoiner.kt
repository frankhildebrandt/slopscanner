package io.hildebrandt.slopscanner.document

private val UNFINISHED_END = Regex("""[\p{L},]$""")
private val CONTINUING_START = Regex("""^\p{Ll}""")

/** Puts the pages of a document together. A sentence that runs over the page break stays in one paragraph. */
fun joinPages(pages: List<String>): String =
    pages.map { it.trim() }.filter { it.isNotEmpty() }.reduceOrNull(::joinTwo).orEmpty()

private fun joinTwo(before: String, after: String): String {
    val continues = UNFINISHED_END.containsMatchIn(before) && CONTINUING_START.containsMatchIn(after)
    return before + (if (continues) " " else "\n\n") + after
}
