package io.hildebrandt.slopscanner.recognition

private val IMAGE = Regex("""!\[[^]]*]\([^)]*\)""")
private val HTML_BREAK = Regex("""<br\s*/?>""", RegexOption.IGNORE_CASE)
private val CODE_FENCE = Regex("""\A```(?:markdown|md)?\n(.*?)(?:\n```)?\z""", RegexOption.DOT_MATCHES_ALL)

/**
 * Removes what a language model adds although it is not on the page: invented image links,
 * HTML line breaks and a code fence around the whole answer.
 */
internal fun cleanModelOutput(output: String): String =
    output.trim()
        .replace(CODE_FENCE, "$1")
        .replace(IMAGE, "")
        .replace(HTML_BREAK, " ")
        .trim()
