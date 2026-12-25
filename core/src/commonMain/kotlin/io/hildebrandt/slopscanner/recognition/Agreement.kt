package io.hildebrandt.slopscanner.recognition

/** Letters and digits, and whatever stands between them, as in "1.816,00". */
private val WORD_CORE = Regex("""[\p{L}\p{N}]+(?:[^\p{L}\p{N}\s€$%]+[\p{L}\p{N}]+)*""")

/**
 * Whether a [word] has been read the same way in [others], which are at the same place. It does not matter if a unit or
 * a punctuation mark stands apart from its word or not.
 */
fun agrees(word: String, others: List<String>): Boolean {
    val seen = others.flatMap(::coresOf).toSet()
    return coresOf(word).all { it in seen }
}

private fun coresOf(word: String): List<String> = WORD_CORE.findAll(word).map { it.value }.toList()
