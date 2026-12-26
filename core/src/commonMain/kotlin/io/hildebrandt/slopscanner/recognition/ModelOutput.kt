package io.hildebrandt.slopscanner.recognition

private val IMAGE = Regex("""!\[[^]]*]\([^)]*\)""")
private val HTML_BREAK = Regex("""<br\s*/?>""", RegexOption.IGNORE_CASE)
private val CODE_FENCE = Regex("""```(?:markdown|md)?""", RegexOption.IGNORE_CASE)

/**
 * Removes what a language model adds although it is not part of the text: invented image links,
 * HTML line breaks and a code fence around the whole answer.
 */
fun cleanModelOutput(output: String): String {
    val text = output.trim()
    val body = if (CODE_FENCE.matches(text.substringBefore('\n').trimEnd())) {
        val content = text.substringAfter('\n', "")
        if (content == "```") "" else content.removeSuffix("\n```")
    } else text
    return body.replace(IMAGE, "").replace(HTML_BREAK, " ").trim()
}
