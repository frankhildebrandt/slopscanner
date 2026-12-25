package io.hildebrandt.slopscanner.document

private const val MAX_TITLE_WORDS = 8
private const val MIN_HINTS = 2

/** Around a page. Further back a long document mentions many things that it is not about. */
private const val FIRST_PAGE_LENGTH = 2_500

/**
 * What gives a tag away. One of the [titles] is enough if it stands in a short line without a price, like a heading, a
 * subject or a letterhead. The [hints] may stand anywhere, but it takes two different ones.
 *
 * The terms are separated by | and written like [termForm]. They also match a part of a word, because German puts words
 * together. A space at the edge of a term stands for the edge of a word.
 */
internal class TagTerms(titles: String, hints: String = "") {
    val titles: List<String> = splitTerms(titles)
    val hints: List<String> = splitTerms(hints)

    fun fit(titleLines: String, text: String): Boolean =
        titles.any { it in titleLines } || hints.count { it in text } >= MIN_HINTS
}

/** The tags whose terms are on the first page. */
internal fun namedTags(markdown: String): Set<DocumentTag> {
    val lines = plainLines(markdown.take(FIRST_PAGE_LENGTH))
    val text = lines.joinToString("\n", transform = ::termForm)
    val titleLines = lines.filterNot(::hasPrice).map(::termForm).filter { it.wordCount <= MAX_TITLE_WORDS }.joinToString("\n")
    return TERMS.filterValues { it.fit(titleLines, text) }.keys
}

internal fun splitTerms(terms: String): List<String> = terms.split('|').filter { it.isNotEmpty() }

/** Leaves only lower case words with one space around each of them. */
internal fun termForm(line: String): String =
    line.lowercase().map { if (it.isLetterOrDigit()) it else ' ' }.joinToString("")
        .split(' ').filter { it.isNotEmpty() }.joinToString(" ", prefix = " ", postfix = " ")

/** How many words a line in [termForm] has. */
internal val String.wordCount: Int get() = count { it == ' ' } - 1

internal val TERMS: Map<DocumentTag, TagTerms> = PAPER_TERMS + TOPIC_TERMS
