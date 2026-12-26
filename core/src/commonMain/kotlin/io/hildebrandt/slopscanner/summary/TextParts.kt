package io.hildebrandt.slopscanner.summary

private const val LETTERS_PER_TOKEN = 3

/** Splits a text between its lines into parts that a language model can take in at once. */
internal fun splitText(text: String, maxTokens: Int): List<String> {
    require(maxTokens > 0)
    val parts = mutableListOf<String>()
    val part = StringBuilder()
    var used = 0
    fun finish() {
        if (part.isNotBlank()) parts += part.trim().toString()
        part.clear()
        used = 0
    }
    for (line in text.lineSequence()) {
        var tokens = estimateTokens(line)
        if (used + tokens > maxTokens) finish()
        var start = 0
        if (tokens > maxTokens) {
            // A long OCR paragraph may have no line breaks. Prefer spaces and keep UTF-16 pairs together.
            while (line.length - start > maxTokens) {
                val end = line.breakBefore(start, start + maxTokens)
                part.append(line, start, end)
                finish()
                start = end
                while (start < line.length && line[start].isWhitespace()) start++
            }
            tokens = estimateTokens(line.substring(start))
        }
        part.append(line, start, line.length).appendLine()
        used += tokens
    }
    finish()
    return parts
}

/** Look only in this part, even if a long line has no spaces at all. */
private fun String.breakBefore(start: Int, limit: Int): Int {
    for (index in limit downTo start + 1) if (this[index].isWhitespace()) return index
    if (!this[limit - 1].isHighSurrogate()) return limit
    return if (limit > start + 1) limit - 1 else limit + 1
}

/** Several letters make up one token, but every digit and every sign is one of its own. A line also has its end. */
private fun estimateTokens(line: String): Int {
    val letters = line.count { it.isLetter() }
    return letters / LETTERS_PER_TOKEN + line.count { !it.isLetter() && !it.isWhitespace() } + 1
}
