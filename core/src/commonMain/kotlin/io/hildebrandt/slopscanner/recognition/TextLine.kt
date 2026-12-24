package io.hildebrandt.slopscanner.recognition

private const val BULLETS = "•·.●○◦▪■*–-"
private val NUMBER = Regex("""(\d{1,2})[.)]""")

/** How far letters reach beyond a capital letter, as a share of its height. */
private const val ACCENTS = "ÄÖÜÁÉÍÓÚÑ"
private const val DESCENDERS = "gjpqyQß"
private const val COMMAS = ",;()"
private const val LETTER_REACH = 0.25
private const val COMMA_REACH = 0.12

/**
 * A line of words. [height] is measured along the text, so it does not grow if the photo is tilted. The
 * [column] counts the columns of a page and the parts above and below them in the order in which they are read.
 */
class TextLine(val words: List<Word>, val centerY: Int, val height: Int, val column: Int = 0) {
    val left: Int get() = words.first().box.left
    val right: Int get() = words.last().box.right
    val text: String get() = words.joinToString(" ") { it.text }
    val textAfterMarker: String get() = words.drop(1).joinToString(" ") { it.text }

    /** The height of a capital letter. Unlike [height], it does not depend on which letters the line has. */
    val letterHeight: Double
        get() {
            val above = if (text.any { it in ACCENTS }) LETTER_REACH else 0.0
            val below = if (text.any { it in DESCENDERS }) LETTER_REACH else if (text.any { it in COMMAS }) COMMA_REACH else 0.0
            return height / (1 + above + below)
        }

    /** The same place on the page with other words. */
    fun with(words: List<Word>) = TextLine(words, centerY, height, column)

    val isBold: Boolean get() = words.all { it.emphasis.bold }

    val hasBullet: Boolean get() = words.size > 1 && words.first().text.let { it.length == 1 && it in BULLETS }

    /** The number of an ordered list item, or null for any other line. */
    val listNumber: Int?
        get() = if (words.size > 1) NUMBER.matchEntire(words.first().text)?.groupValues?.get(1)?.toInt() else null
}
