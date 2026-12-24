package io.hildebrandt.slopscanner.storage

private const val ESCAPE = '\\'
private val ESCAPED = mapOf('n' to '\n', 't' to '\t', 'r' to '\r', 'f' to '\u000C')
private val CODES = ESCAPED.entries.associate { (code, char) -> char to code }

/** Writes one entry per line, in the format of Java's Properties. */
internal fun Map<String, String>.toProperties(): String =
    entries.joinToString("") { (key, value) -> "$key=${value.escaped()}\n" }

/** Reads what [toProperties] or Java's Properties have written. Lines that start with # are comments. */
internal fun parseProperties(text: String): Map<String, String> =
    text.lines().filter { '=' in it && !it.startsWith('#') }.associate { line ->
        line.substringBefore('=') to line.substringAfter('=').unescaped()
    }

/** Spaces only matter at the beginning, where they would be skipped. */
private fun String.escaped(): String = buildString {
    this@escaped.forEachIndexed { index, char ->
        val code = CODES[char] ?: char
        if (char == ESCAPE || char in CODES || index == 0 && char == ' ') append(ESCAPE)
        append(code)
    }
}

private fun String.unescaped(): String = buildString {
    var isEscaped = false
    for (char in this@unescaped) {
        when {
            isEscaped -> append(ESCAPED[char] ?: char).also { isEscaped = false }
            char == ESCAPE -> isEscaped = true
            else -> append(char)
        }
    }
}
