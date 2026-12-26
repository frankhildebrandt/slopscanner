package io.hildebrandt.slopscanner.storage

private val SPACE = Regex("""\s+""")
private val TABLE_LINE = Regex("""\|?(-{3,}\|?)+""")
private val ACCENTS = Regex("""\p{M}+""")
private const val MARKUP = "*#\\"

/** How many words of the excerpt are before the first one that was searched for, and how many come after it. */
private const val WORDS_BEFORE = 3
private const val WORDS_AFTER = 10

/** Some [words] of the page with this [index]. The places of those that were searched for are [hits]. */
class Excerpt(val index: Int, val words: List<String>, val hits: Set<Int>)

/** A scan that was found. The [excerpt] shows why. It is null if only the title fits or nothing was searched for. */
class ScanMatch(val scan: Scan, val excerpt: Excerpt? = null)

/**
 * Finds the scans with all words of the [query] in their title or text. The words may be parts of longer ones,
 * and neither case nor accents matter. An empty query finds everything.
 */
fun List<Scan>.search(query: String): List<ScanMatch> {
    val terms = query.searchForm().split(SPACE).filter { it.isNotEmpty() }
    return if (terms.isEmpty()) map { ScanMatch(it) } else mapNotNull { it.match(terms) }
}

/** The excerpt comes from the first page with most of the [terms]. */
private fun Scan.match(terms: List<String>): ScanMatch? {
    val title = title.orEmpty().searchForm()
    val texts = pages.map { it.markdown.orEmpty().searchForm() }
    if (!terms.all { term -> term in title || texts.any { term in it } }) return null
    val index = texts.indices.maxBy { page -> terms.count { it in texts[page] } }
    return ScanMatch(this, findExcerpt(index, pages[index].markdown.orEmpty(), terms))
}

private fun findExcerpt(index: Int, markdown: String, terms: List<String>): Excerpt? {
    val words = markdown.replace(TABLE_LINE, " ").replace('|', ' ').filterNot { it in MARKUP }.split(SPACE).filter { it.isNotEmpty() }
    val isHit = words.map { word -> word.searchForm().let { form -> terms.any { it in form } } }
    val first = isHit.indexOf(true).takeIf { it >= 0 } ?: return null
    val range = maxOf(0, first - WORDS_BEFORE)..minOf(words.lastIndex, first + WORDS_AFTER)
    return Excerpt(index, words.slice(range), range.filter { isHit[it] }.map { it - range.first }.toSet())
}

/** What two spellings of the same word have in common. */
private fun String.searchForm(): String =
    withoutAccents().lowercase().replace("ß", "ss")

internal fun String.withoutAccents(): String = decomposed().replace(ACCENTS, "")

/** Writes accents as characters of their own behind their letters. */
internal expect fun String.decomposed(): String
