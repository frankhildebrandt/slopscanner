package io.hildebrandt.slopscanner.document

private val SPLIT_WORD_END = Regex("""\p{L}-$""")

/** Words that follow a hyphen which stands for a left out part, as in "Vor- und Nachteile". */
private val CONJUNCTION_START = Regex("""^(und|oder|bis|and|or|to|y|o)\b""")

fun endsInSplitWord(text: String): Boolean = SPLIT_WORD_END.containsMatchIn(text)

/**
 * Continues a sentence with its next line or page. A split word is put together again, where a capital
 * letter means that the hyphen belongs to it. The [mark] goes where the text was broken.
 */
fun joinLines(before: String, after: String, mark: String = ""): String = when {
    !endsInSplitWord(before) || CONJUNCTION_START.containsMatchIn(after) -> "$before $mark$after"
    after.first().isLowerCase() -> before.dropLast(1) + mark + after
    after.first().isLetter() -> before + mark + after
    else -> "$before $mark$after"
}
