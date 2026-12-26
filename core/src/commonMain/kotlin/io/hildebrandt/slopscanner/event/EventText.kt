package io.hildebrandt.slopscanner.event

import io.hildebrandt.slopscanner.document.WEEKDAY

/** Stands for a date or a time that was taken out. */
private const val GAP = '\uFFFC'
private const val MIN_LETTERS = 3
private const val PUNCTUATION = " \t,.;:–—-|/•·*"

/** What only introduces a date or a time. */
private const val INTRODUCTION =
    """am|an|den|dem|der|um|ab|von|vom|bis|zum|und|wann|datum|termin|beginn|uhrzeit|zeit|jeweils|on|at|from|to|the|and|when|date|time|starts?|el|del|al?|las|de|desde|hasta|y|cu[áa]ndo|fecha|hora"""
private val GAPS = Regex(
    """(?:(?<!\p{L})(?:$WEEKDAY|(?:$INTRODUCTION)(?!\p{L}))[\s.,:]*)*$GAP(?:[\s.,()]*(?:$WEEKDAY|$GAP))*""", RegexOption.IGNORE_CASE,
)

/** A dot after a short word or a day does not end a sentence. */
private val END_OF_SENTENCE = Regex("""(?:(?<=\p{L}{3}[.!?])|(?<=\d{4}[.!?]))\s+(?=\p{Lu})|;\s+""")

/** What is left of "Am 14. März ist Schulfest" begins with it. */
private val VERB = Regex("""^(?:ist|sind|findet|finden|is|are|es|son)(?:\s+(?:der|die|das|the|el|la|los|las))?\s+""", RegexOption.IGNORE_CASE)

internal fun sentencesOf(line: String): List<String> = line.split(END_OF_SENTENCE).filter { it.isNotBlank() }

/**
 * What a line says besides the dates and times at the given [places]. If they are in the middle of a sentence, that is
 * left as it is. Null if there is nothing else.
 */
internal fun textBesides(line: String, places: List<IntRange>): String? {
    val gaps = StringBuilder(line)
    for (place in places) for (index in place) gaps[index] = GAP
    val parts = gaps.split(GAPS).map { it.trim { char -> char in PUNCTUATION }.replace(VERB, "") }.filter { it.hasWords() }
    return when {
        parts.isEmpty() -> null
        parts.size == 1 || '\t' in line -> parts.joinToString(", ").withoutTabs()
        else -> line.withoutTabs()
    }
}

/** The cells of a table are only divided by commas. */
internal fun String.withoutTabs(): String = split('\t').map { it.trim() }.filter { it.isNotEmpty() }.joinToString(", ")

internal fun String.hasWords(): Boolean = count { it.isLetter() } >= MIN_LETTERS
