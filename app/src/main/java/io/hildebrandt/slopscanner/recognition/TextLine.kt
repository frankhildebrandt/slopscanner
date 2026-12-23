package io.hildebrandt.slopscanner.recognition

private const val BULLETS = "•·.●○◦▪■*–-"
private val NUMBER = Regex("""(\d{1,2})[.)]""")

/** A line of words. [height] is measured along the text, so it does not grow if the photo is tilted. */
class TextLine(val words: List<Word>, val centerY: Int, val height: Int) {
    val left: Int get() = words.first().box.left
    val right: Int get() = words.last().box.right
    val text: String get() = words.joinToString(" ") { it.text }
    val textAfterMarker: String get() = words.drop(1).joinToString(" ") { it.text }

    val isBold: Boolean get() = words.all { it.emphasis.bold }

    val hasBullet: Boolean get() = words.size > 1 && words.first().text.let { it.length == 1 && it in BULLETS }

    /** The number of an ordered list item, or null for any other line. */
    val listNumber: Int?
        get() = if (words.size > 1) NUMBER.matchEntire(words.first().text)?.groupValues?.get(1)?.toInt() else null
}
