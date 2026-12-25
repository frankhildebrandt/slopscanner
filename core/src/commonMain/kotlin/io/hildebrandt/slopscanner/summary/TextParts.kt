package io.hildebrandt.slopscanner.summary

private const val LETTERS_PER_TOKEN = 3

/** Splits a text between its lines into parts that a language model can take in at once. */
internal fun splitText(text: String, maxTokens: Int): List<String> {
    val parts = mutableListOf(StringBuilder())
    var used = 0
    for (line in text.lines().flatMap { if (estimateTokens(it) > maxTokens) it.chunked(maxTokens) else listOf(it) }) {
        val tokens = estimateTokens(line)
        if (used > 0 && used + tokens > maxTokens) {
            parts += StringBuilder()
            used = 0
        }
        parts.last().appendLine(line)
        used += tokens
    }
    return parts.map { it.trim().toString() }.filter { it.isNotEmpty() }
}

/** Several letters make up one token, but every digit and every sign is one of its own. A line also has its end. */
private fun estimateTokens(line: String): Int {
    val letters = line.count { it.isLetter() }
    return letters / LETTERS_PER_TOKEN + line.count { !it.isLetter() && !it.isWhitespace() } + 1
}
