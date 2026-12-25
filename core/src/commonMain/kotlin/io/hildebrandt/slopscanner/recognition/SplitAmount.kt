package io.hildebrandt.slopscanner.recognition

private val WHOLE_PART = Regex("""-?\d{1,3}(\.\d{3})*,""")
private val CENTS = Regex("""\d{2}""")
private val UNIT = Regex("""€|EUR|%|\p{Lu}""")

/** The gap after the comma is narrower than a space, relative to the width of a digit. */
private const val MAX_GAP = 1.2

/**
 * Puts amounts like "4, 80" together, which the recognizer tears apart in the wide type of receipts. Only the
 * end of a line can be one, or else a list of numbers would be taken for an amount.
 */
fun List<Word>.joinAmount(): List<Word> {
    val end = if (last().text.matches(UNIT)) size - 1 else size
    if (end < 2) return this
    val (whole, cents) = subList(end - 2, end)
    val isSplit = whole.text.matches(WHOLE_PART) && cents.text.matches(CENTS) &&
        cents.box.left - whole.box.right < MAX_GAP * cents.box.width / 2
    return if (isSplit) take(end - 2) + (whole + cents) + drop(end) else this
}

private operator fun Word.plus(next: Word) = copy(
    text = text + next.text,
    box = Box(box.left, minOf(box.top, next.box.top), next.box.right, maxOf(box.bottom, next.box.bottom)),
    isSure = isSure && next.isSure,
)
