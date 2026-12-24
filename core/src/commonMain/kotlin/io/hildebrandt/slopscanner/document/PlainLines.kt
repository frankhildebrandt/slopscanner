package io.hildebrandt.slopscanner.document

private val MARKUP = Regex("""[|*#\\\s]+""")

/** The lines that have any text, without their formatting. */
fun plainLines(markdown: String): List<String> =
    markdown.lines().map { it.replace(MARKUP, " ").trim() }.filter { it.isNotEmpty() }
