package io.hildebrandt.slopscanner.recognition

private const val MAX_NUMBER = 4999
private val PLAIN = Regex("""[-–—|\[\]()·•\s]*(\d{1,4})[-–—|\[\]()·•\s]*""")
private val LABELLED = Regex("""\W*(?:Seite|S|Blatt|Page|P|Página|Pág|Hoja)\W*(\d{1,4})(?:\s*(?:von|of|de|/)\s*\d{1,4})?\W*""", RegexOption.IGNORE_CASE)
private val OF_TOTAL = Regex("""\W*(\d{1,3})\s*(?:/|von|of)\s*\d{1,3}\W*""")

/** The number of a page in a line that holds nothing else. It [isCertain] if the line also says what it is. */
class PageNumber(val line: TextLine, val value: Int, val isCertain: Boolean)

/** Finds a page number, or a line that could be one. */
fun TextLine.pageNumber(): PageNumber? {
    val certain = LABELLED.matchEntire(text) ?: OF_TOTAL.matchEntire(text)
    val match = certain ?: PLAIN.matchEntire(text) ?: return null
    return PageNumber(this, match.groupValues[1].toInt(), certain != null).takeIf { it.value in 1..MAX_NUMBER }
}
